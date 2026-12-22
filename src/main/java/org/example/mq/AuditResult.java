package org.example.mq;

/** 审核结果：风险分 0~10 + 原因。record 是 Java 17 的写法，相当于自动生成构造器和 getter 的不可变类 */
public record AuditResult(int score, String reason) {
}
