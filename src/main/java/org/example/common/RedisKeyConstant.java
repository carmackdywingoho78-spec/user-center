package org.example.common;

public class RedisKeyConstant {
    public static final String LOGIN_TOKEN_PREFIX = "login:token:";

    public static final String GOTO_SHORT_LINK_KEY = "short-link:goto:";
    public static final String NULL_VALUE = "-";   // 表示"库里没有这个短链"
    public static final String LOCK_GOTO_SHORT_LINK_KEY = "short-link:lock:goto:";

    /** 风控：域名黑名单（Redis Set），运营用 SADD 添加 */
    public static final String RISK_DOMAIN_BLACKLIST_KEY = "short-link:risk:domain-blacklist";
}
