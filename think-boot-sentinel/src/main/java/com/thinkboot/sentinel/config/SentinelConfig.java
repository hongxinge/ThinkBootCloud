package com.thinkboot.sentinel.config;

import com.alibaba.csp.sentinel.adapter.spring.webmvc_v6x.callback.BlockExceptionHandler;
import com.alibaba.csp.sentinel.slots.block.BlockException;
import com.alibaba.csp.sentinel.slots.block.degrade.DegradeException;
import com.alibaba.csp.sentinel.slots.block.flow.FlowException;
import tools.jackson.databind.json.JsonMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.HashMap;
import java.util.Map;

@Configuration
@ConditionalOnProperty(prefix = "thinkboot.sentinel", name = "enabled", havingValue = "true", matchIfMissing = true)
public class SentinelConfig {

    private static final JsonMapper MAPPER = JsonMapper.builder().build();

    @Bean
    public BlockExceptionHandler thinkBootBlockExceptionHandler() {
        return (HttpServletRequest request, HttpServletResponse response, String resourceName, BlockException e) -> {
            response.setStatus(429);
            response.setContentType("application/json;charset=UTF-8");

            Map<String, Object> result = new HashMap<>();
            result.put("code", 429);
            if (e instanceof FlowException) {
                result.put("message", "请求过于频繁，请稍后再试");
            } else if (e instanceof DegradeException) {
                result.put("message", "服务降级，请稍后再试");
            } else {
                result.put("message", "请求被限流");
            }
            result.put("timestamp", System.currentTimeMillis());

            response.getWriter().write(MAPPER.writeValueAsString(result));
        };
    }
}
