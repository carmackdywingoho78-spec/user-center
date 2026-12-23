package org.example.mq;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.List;

/** 假打分：带可疑关键词给 8 分，否则 1 分。scorer=mock（默认）时生效，本地调试不花钱 */
@Component
@ConditionalOnProperty(name = "short-link.risk.scorer", havingValue = "mock", matchIfMissing = true)
public class MockLinkAuditScorer implements LinkAuditScorer {

    private static final List<String> SUSPICIOUS_WORDS = List.of("login", "pay", "apk", "verify");

    @Override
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
