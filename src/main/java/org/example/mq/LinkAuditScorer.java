package org.example.mq;

/**
 * 打分器接口。消费者只依赖这个接口，不关心背后是假打分还是大模型。
 * 用哪个实现由 application.yml 里的 short-link.risk.scorer 决定（mock / llm）。
 */
public interface LinkAuditScorer {

    /** 输入长链接，输出风险分 + 原因。失败直接抛异常（消费者不 ACK，消息留在 Pending，短链保持待审） */
    AuditResult score(String originUrl);
}
