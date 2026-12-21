package org.example.service;

import cn.hutool.core.lang.Validator;
import lombok.RequiredArgsConstructor;
import org.example.common.ClientException;
import org.example.common.RedisKeyConstant;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.net.URI;

/**
 * 风控 · 规则层（同步）。
 * 创建 / 修改短链时调用，任意一条规则命中就抛 ClientException，短链不入库。
 * 只拦"一眼就知道是坏的"链接；规则拦不住的，后面交给大模型异步审核。
 */
@Service
@RequiredArgsConstructor
public class LinkRiskService {

    private final StringRedisTemplate stringRedisTemplate;

    public void checkOriginUrl(String originUrl) {
        // 1. 取出长链接的域名（host）。https://Evil.com/login?x=1 → evil.com
        String host = parseHost(originUrl);

        // 2. 规则一：IP 直连
        // 风控填空 A：host 是 IPv4 格式就拒绝，提示"不支持 IP 直连的链接"
        //   提示：hutool 的 Validator.isIpv4(host) 返回 true 就是 IP
        if (Validator.isIpv4(host)){
            throw new ClientException("不支持IP直连的链接");
        }


        // 3. 规则二：域名黑名单
        // 风控填空 B：去 Redis Set 里查 host 在不在黑名单里
        //   提示：stringRedisTemplate.opsForSet().isMember(key, host)，key 用 RedisKeyConstant 里新加的常量
        //   注意 isMember 返回的是 Boolean（包装类，可能是 null），用 Boolean.TRUE.equals(...) 判断最安全
        //   命中就抛 ClientException("该链接存在风险，禁止创建")
        String key = RedisKeyConstant.RISK_DOMAIN_BLACKLIST_KEY ;
        if (Boolean.TRUE.equals(stringRedisTemplate.opsForSet().isMember(key,host))){
            throw new ClientException("该链接存在风险，禁止创建");
        }

    }

    /** 解析 host：格式不对（比如没写 http://）直接拒绝；统一转小写，避免 Evil.com 绕过黑名单 */
    private String parseHost(String originUrl) {
        String host;
        try {
            host = new URI(originUrl.trim()).getHost();
        } catch (Exception e) {
            throw new ClientException("链接格式不正确");
        }
        if (host == null) {
            throw new ClientException("链接格式不正确，请以 http:// 或 https:// 开头");
        }
        return host.toLowerCase();
    }
}
