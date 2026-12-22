package org.example.config;

import lombok.extern.slf4j.Slf4j;
import org.example.common.RedisKeyConstant;
import org.example.mq.LinkAuditConsumer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.connection.stream.Consumer;
import org.springframework.data.redis.connection.stream.MapRecord;
import org.springframework.data.redis.connection.stream.ReadOffset;
import org.springframework.data.redis.connection.stream.StreamOffset;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.stream.StreamMessageListenerContainer;

import java.nio.charset.StandardCharsets;
import java.time.Duration;

/**
 * Redis Stream 消费端配置（框架代码，读懂即可，不用改）。
 * 做两件事：
 *   1. 启动时建消费者组（已经建过就跳过）
 *   2. 启动一个监听容器：后台线程不停地从 Stream 里拉消息，交给 LinkAuditConsumer 处理
 */
@Slf4j
@Configuration
public class RedisStreamConfig {

    @Bean(destroyMethod = "stop")
    public StreamMessageListenerContainer<String, MapRecord<String, String, String>> linkAuditListenerContainer(
            RedisConnectionFactory connectionFactory,
            StringRedisTemplate stringRedisTemplate,
            LinkAuditConsumer linkAuditConsumer) {

        String key = RedisKeyConstant.RISK_AUDIT_STREAM_KEY;
        String group = RedisKeyConstant.RISK_AUDIT_GROUP;

        // 1. 建消费者组：XGROUP CREATE key group 0 MKSTREAM
        //    0        = 从 Stream 里第一条消息开始消费（之前测试发的消息也会被处理）
        //    MKSTREAM = Stream 不存在就顺手建一个
        try {
            stringRedisTemplate.execute((RedisCallback<Object>) conn -> conn.execute("XGROUP",
                    bytes("CREATE"), bytes(key), bytes(group), bytes("0"), bytes("MKSTREAM")));
            log.info("消费者组创建成功: {}", group);
        } catch (Exception e) {
            // 重启时组已经存在，Redis 会报 BUSYGROUP，属于正常情况
            log.info("消费者组已存在，跳过创建: {}", group);
        }

        // 2. 监听容器：每次最多阻塞等 1 秒拉一批消息
        StreamMessageListenerContainer.StreamMessageListenerContainerOptions<String, MapRecord<String, String, String>> options =
                StreamMessageListenerContainer.StreamMessageListenerContainerOptions.builder()
                        .pollTimeout(Duration.ofSeconds(1))
                        .batchSize(10)
                        .build();
        StreamMessageListenerContainer<String, MapRecord<String, String, String>> container =
                StreamMessageListenerContainer.create(connectionFactory, options);

        // 3. 订阅：以消费者组里 "consumer-1" 的身份读
        //    ReadOffset.lastConsumed() 对应 XREADGROUP 的 ">"：只拿组里还没分给任何人的新消息
        //    用 receive 而不是 receiveAutoAck：处理成功后由我们自己 ACK，失败的消息留在 Pending 列表里不会丢
        container.receive(
                Consumer.from(group, "consumer-1"),
                StreamOffset.create(key, ReadOffset.lastConsumed()),
                linkAuditConsumer);

        container.start();
        return container;
    }

    private static byte[] bytes(String s) {
        return s.getBytes(StandardCharsets.UTF_8);
    }
}
