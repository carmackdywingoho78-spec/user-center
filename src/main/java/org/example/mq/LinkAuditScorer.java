package org.example.mq;

import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 打分器。3a 阶段先用"假打分"把整条链路跑通，3b 再换成调大模型。
 * 只要方法签名不变（输入长链接，输出 AuditResult），换实现时消费者一行都不用改。
 */
@Component
public class LinkAuditScorer {

    private static final List<String> SUSPICIOUS_WORDS = List.of("login", "pay", "apk", "verify");

    public AuditResult score(String originUrl) {
        String lower = originUrl.toLowerCase();
        for (String word : SUSPICIOUS_WORDS) {
            if (lower.contains(word)) {
                return new AuditResult(8, "【模拟】链接包含可疑关键词：" + word);
            }
        }
        return new AuditResult(1, "【模拟】未发现风险");
    }
}
