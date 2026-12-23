package org.example.mq;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.common.RedisKeyConstant;
import org.springframework.data.domain.Range;
import org.springframework.data.redis.connection.stream.MapRecord;
import org.springframework.data.redis.connection.stream.PendingMessage;
import org.springframework.data.redis.connection.stream.PendingMessages;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;

/**
 * 风控 · 失败消息重投。
 * 消费者处理失败时不 ACK，消息会留在 Pending 列表（已投递、未确认）里，但不会自己再来一次。
 * 这个定时任务每 30 秒把 Pending 里"卡住超过 1 分钟"的消息捞出来，重新交给消费者处理。
 * 投递次数超过上限的，不再重试，ACK 掉转人工（短链在库里保持待审 audit_status=0，人工按这个字段查）。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LinkAuditPendingRetryTask {

    private static final int MAX_DELIVERY = 5;                         // 最多投递 5 次（第 1 次 + 重投 4 次）
    private static final Duration MIN_IDLE = Duration.ofSeconds(60);   // 卡住超过 60 秒才算"失败"，避免抢正在处理的消息

    private final StringRedisTemplate stringRedisTemplate;
    private final LinkAuditConsumer linkAuditConsumer;

    @Scheduled(fixedDelay = 30_000)   // 上一次跑完后隔 30 秒再跑（fixedDelay 不会重叠执行）
    public void retryPending() {
        String key = RedisKeyConstant.RISK_AUDIT_STREAM_KEY;
        String group = RedisKeyConstant.RISK_AUDIT_GROUP;

        // 1. XPENDING key group - + 50：查 Pending 列表，一次最多 50 条
        PendingMessages pendings = stringRedisTemplate.opsForStream().pending(key, group, Range.unbounded(), 50);
        if (pendings.isEmpty()) {
            return;
        }

        for (PendingMessage p : pendings) {
            // 还没卡够 60 秒：可能消费者正在处理（比如大模型还在算），先不动它
            if (p.getElapsedTimeSinceLastDelivery().compareTo(MIN_IDLE) < 0) {
                continue;
            }

            // 重投填空 ①：投递次数 >= MAX_DELIVERY → 不再重试
            //   做三件事：log.error 打一条"超过最大投递次数，转人工"（带上 p.getId() 和 p.getTotalDeliveryCount()）
            //            ACK 掉：stringRedisTemplate.opsForStream().acknowledge(key, group, p.getId())
            //            continue 跳到下一条
            //   想一想：为什么超过次数要 ACK？不 ACK 会怎样？
            if (p.getTotalDeliveryCount() >= MAX_DELIVERY) {
                log.error("风控消息超过最大投递次数，转人工, recordId={}, 投递次数={}", p.getId(), p.getTotalDeliveryCount());
                stringRedisTemplate.opsForStream().acknowledge(key, group, p.getId());
                continue;
            }


            // 重投填空 ②：XCLAIM 认领这条消息，拿到消息内容，再交给消费者处理
            //   提示：List<MapRecord<String, Object, Object>> records =
            //           stringRedisTemplate.opsForStream().claim(key, group, "consumer-1", MIN_IDLE, p.getId());
            //   注意：claim 返回的是 Object 类型的 map，消费者要的是 String，所以下面帮你转好了
            List<MapRecord<String, Object, Object>> records =
                    stringRedisTemplate.opsForStream().claim(key, group, "consumer-1", MIN_IDLE, p.getId());

            for (MapRecord<String, Object, Object> r : records) {
                MapRecord<String, String, String> record = r.mapEntries(e -> java.util.Map.entry(
                        String.valueOf(e.getKey()), String.valueOf(e.getValue())));
                log.info("重投风控消息, recordId={}, 第{}次投递", record.getId(), p.getTotalDeliveryCount() + 1);
                linkAuditConsumer.onMessage(record);   // 成功会 ACK；又失败就继续留在 Pending，下一轮再来
            }
        }
    }
}
