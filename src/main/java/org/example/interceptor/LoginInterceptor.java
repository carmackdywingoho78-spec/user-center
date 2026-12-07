package org.example.interceptor;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.example.common.ClientException;
import org.example.common.UserContext;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
@RequiredArgsConstructor
public class LoginInterceptor implements HandlerInterceptor {

    private final StringRedisTemplate stringRedisTemplate;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        // 1. 从请求头里取 token
        String token = request.getHeader("token");

        // 2. 没带 token → 填空：抛什么异常？提示是什么？
        if (token == null || token.isBlank()) {
            throw new ClientException("未登录");
        }

        // 3. 去 Redis 查：key 怎么拼？（和登录时存的 key 必须一模一样）
        String username = stringRedisTemplate.opsForValue().get("login:token:"+token);

        // 4. 查不到（没登录或已过期）→ 同样抛“未登录”
        if (username == null) {
            throw new ClientException("未登录");
        }

        // 5. 放行：返回 true 还是 false？
        UserContext.set(username);
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        UserContext.remove();
    }
}
