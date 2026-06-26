package com.example.demo.ratelimit;

import com.example.demo.common.exception.BusinessException;
import com.example.demo.tenant.Tenant;
import com.example.demo.tenant.TenantService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
public class RateLimitFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(RateLimitFilter.class);

    // Lua script: 토큰 버킷 (분당 limit 개)
    private static final String TOKEN_BUCKET_SCRIPT = """
            local key = KEYS[1]
            local limit = tonumber(ARGV[1])
            local now = tonumber(ARGV[2])
            local window = 60
            redis.call('ZREMRANGEBYSCORE', key, 0, now - window)
            local count = redis.call('ZCARD', key)
            if count < limit then
                redis.call('ZADD', key, now, now .. '-' .. math.random())
                redis.call('EXPIRE', key, window + 1)
                return 1
            else
                return 0
            end
            """;

    private final StringRedisTemplate redisTemplate;
    private final TenantService tenantService;
    private final DefaultRedisScript<Long> rateLimitScript;

    public RateLimitFilter(StringRedisTemplate redisTemplate, TenantService tenantService) {
        this.redisTemplate = redisTemplate;
        this.tenantService = tenantService;
        this.rateLimitScript = new DefaultRedisScript<>(TOKEN_BUCKET_SCRIPT, Long.class);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {

        String apiKey = request.getHeader("X-API-Key");
        if (apiKey == null || !request.getRequestURI().startsWith("/api/v1/events")) {
            filterChain.doFilter(request, response);
            return;
        }

        try {
            Tenant tenant = tenantService.getByApiKey(apiKey);
            String key = "rate_limit:" + tenant.getId();
            long now = System.currentTimeMillis() / 1000;
            Long allowed = redisTemplate.execute(
                    rateLimitScript,
                    List.of(key),
                    String.valueOf(tenant.getRateLimit()),
                    String.valueOf(now)
            );

            if (allowed == null || allowed == 0) {
                log.warn("Rate limit 초과 tenantId={}", tenant.getId());
                response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
                response.setContentType("application/json");
                response.getWriter().write("{\"message\":\"요청 한도를 초과했습니다.\"}");
                return;
            }
        } catch (BusinessException e) {
            // API Key 인증 오류는 EventController에서 처리
        }

        filterChain.doFilter(request, response);
    }
}

