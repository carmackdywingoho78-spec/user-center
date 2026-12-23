package org.example.mq;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.common.RedisKeyConstant;
import org.example.entity.LinkDO;
import org.example.mapper.LinkMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.connection.stream.MapRecord;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.stream.StreamListener;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.Map;
import java.util.Objects;

/**
 * 风控 · 消费者：从 Stream 里取出"待审核"消息 → 打分 → 写回审核结果 → ACK。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LinkAuditConsumer implements StreamListener<String, MapRecord<String, String, String>> {

    private final LinkMapper linkMapper;
    private final StringRedisTemplate stringRedisTemplate;
    private final LinkAuditScorer linkAuditScorer;

    @Value("${short-link.risk.high-score:7}")
    private int highScore;

    @Override
    public void onMessage(MapRecord<String, String, String> record) {
        // 整个方法包在 try 里：监听容器遇到没捕获的异常，默认会【取消订阅】，之后再也收不到消息
        try {
            handle(record);
        } catch (Exception e) {
            // 不 ACK：消息留在 Pending 列表里，后面可以重新投递（3b 再做重试）
            log.error("风控审核失败, recordId={}", record.getId(), e);
        }
    }

    private void handle(MapRecord<String, String, String> record) {
        Map<String, String> msg = record.getValue();
        String fullShortUrl = msg.get("fullShortUrl");
        String gid = msg.get("gid");
        String originUrl = msg.get("originUrl");

        // 1. 幂等检查：同一条消息可能被投递两次（比如处理完、ACK 前服务挂了，重启后会再收到）
        LinkDO link = linkMapper.selectOne(new LambdaQueryWrapper<LinkDO>()
                .eq(LinkDO::getGid, gid)
                .eq(LinkDO::getFullShortUrl, fullShortUrl));
        // 填空 ①：短链不存在（已被删除），或者 auditStatus 已经不是 0（审过了）→ 直接 ACK 并 return，不再重复审核
        //   提示：ACK 用下面写好的 ack(record)；auditStatus 是 Integer，比较用 Integer.valueOf(0).equals(...)
        if(link==null||!Integer.valueOf(0).equals(link.getAuditStatus())){
            log.info("短链不存在或已审核，跳过, fullShortUrl={}", fullShortUrl);
            ack(record);
            return;
        }


        // 1.5 重审填空 ⑤：过期消息检查。消息里的 originUrl 和库里现在的不一样 → 说明审核期间长链接被改过，
        //    这条是旧链接的消息，审它没有意义（改的时候已经发了新消息）→ ACK 并 return
        //    想一想：不加这条，"旧消息"会把一个新的坏链接标成"通过"吗？
        //    提示：!Objects.equals(originUrl, link.getOriginUrl())，记得 import java.util.Objects
        if(!Objects.equals(originUrl, link.getOriginUrl())){
            log.info("长链接已被修改，跳过过期消息, fullShortUrl={}, 消息里={}, 库里={}", fullShortUrl, originUrl, link.getOriginUrl());
            ack(record);
            return;
        }


        // 2. 打分（3a 是假打分，3b 换成大模型）
        AuditResult result = linkAuditScorer.score(originUrl);
        boolean highRisk = result.score() >= highScore;

        // 3. 写回审核结果
        LambdaUpdateWrapper<LinkDO> wrapper = new LambdaUpdateWrapper<LinkDO>()
                .eq(LinkDO::getGid, gid)                      // 分片键，只改 1 张表
                .eq(LinkDO::getFullShortUrl, fullShortUrl)
                .eq(LinkDO::getAuditStatus,0)
                .eq(LinkDO::getOriginUrl, originUrl)          // 写回时长链接也必须还是审的那个，防止审核途中被改
                // 填空 ②：再加一个条件 audit_status = 0。
                //   想一想：第 1 步已经查过了，为什么 update 里还要再判断一次？

                .set(LinkDO::getRiskScore, result.score())
                .set(LinkDO::getRiskReason, result.reason())
                .set(LinkDO::getUpdateTime, new Date());
        // 填空 ③：高风险 → auditStatus 设成 2（拒绝），并且 enableStatus 设成 1（停用）；否则 auditStatus 设成 1（通过）
        //   提示：if (highRisk) { wrapper.set(...).set(...); } else { wrapper.set(...); }
        if(highRisk){
            wrapper.set(LinkDO::getAuditStatus,2)
                    .set(LinkDO::getEnableStatus,1);
        }
        else{
            wrapper.set(LinkDO::getAuditStatus,1);
        }

        int rows = linkMapper.update(null, wrapper);

        // 4. 填空 ④：高风险并且真的改到了（rows > 0），删掉跳转缓存，不然 Redis 里的长链接还会继续跳转
        //   提示：key 和 updateLink 里删缓存的一样
        if (highRisk && rows > 0) {
            String key = RedisKeyConstant.GOTO_SHORT_LINK_KEY + fullShortUrl;
            stringRedisTemplate.delete(key);
        }


        log.info("风控审核完成, fullShortUrl={}, score={}, reason={}, rows={}", fullShortUrl, result.score(), result.reason(), rows);

        // 5. 处理完才 ACK（XACK）：告诉 Redis 这条消息处理好了，从 Pending 列表里移除
        ack(record);
    }

    private void ack(MapRecord<String, String, String> record) {
        stringRedisTemplate.opsForStream().acknowledge(RedisKeyConstant.RISK_AUDIT_GROUP, record);
    }
}
