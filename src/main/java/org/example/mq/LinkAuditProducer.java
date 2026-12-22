package org.example.mq;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.common.RedisKeyConstant;
import org.example.entity.LinkDO;
import org.springframework.data.redis.connection.stream.RecordId;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.HashMap;
import java.util.Map;

/**
 * 风控 · 生产者：短链创建后，往 Redis Stream 里丢一条"待审核"消息。
 * 消费者（下一步写）从 Stream 里读消息，异步去调大模型审核。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LinkAuditProducer {

    private final StringRedisTemplate stringRedisTemplate;

    /**
     * 在 createLink 的事务【提交之后】再发消息。
     * 为什么不能在事务里直接发？
     *   1. 事务还没提交，消费者就可能读到消息去查库 → 查不到这条短链
     *   2. 消息发出去了，事务后面却回滚了 → 消费者审核一条根本不存在的短链
     * 所以注册一个"事务提交后"的回调，提交成功才真正发。
     */
    public void sendAfterCommit(LinkDO link) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    send(link);
                }
            });
        } else {
            send(link);   // 没有事务（比如以后在别处调用），直接发
        }
    }

    private void send(LinkDO link) {
        // 1. 消息内容：消费者审核需要哪些信息？
        //    fullShortUrl：定位是哪条短链（审完要按它更新状态）
        //    gid：t_link 的分片键，更新时带上才只改 1 张分表
        //    originUrl：要审核的长链接本身
        Map<String, String> message = new HashMap<>();
        // 填空 ①：把上面 3 个字段放进 message，key 就用字段名
        //   提示：message.put("fullShortUrl", link.getFullShortUrl());
        message.put("fullShortUrl", link.getFullShortUrl());
        message.put("gid",link.getGid());
        message.put("originUrl", link.getOriginUrl());


        // 2. 填空 ②：发到 Stream 里（对应 Redis 命令 XADD），拿到这条消息的 id
        //   提示：stringRedisTemplate.opsForStream().add(key, message)，key 用 RedisKeyConstant 里新加的常量
        RecordId recordId = stringRedisTemplate.opsForStream().add(RedisKeyConstant.RISK_AUDIT_STREAM_KEY,message);

        log.info("风控审核消息已发送, fullShortUrl={}, recordId={}", link.getFullShortUrl(), recordId);
    }
}
