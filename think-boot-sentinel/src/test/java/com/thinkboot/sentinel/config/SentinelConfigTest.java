package com.thinkboot.sentinel.config;

import com.alibaba.csp.sentinel.adapter.spring.webmvc_v6x.callback.BlockExceptionHandler;
import com.alibaba.csp.sentinel.slots.block.BlockException;
import com.alibaba.csp.sentinel.slots.block.degrade.DegradeException;
import com.alibaba.csp.sentinel.slots.block.flow.FlowException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

/**
 * SentinelConfig.thinkBootBlockExceptionHandler() 的纯单元测试：
 * 用 MockHttpServletRequest / MockHttpServletResponse 直接驱动 handler.handle(...)，
 * 不启动 Spring 容器、不连接 Sentinel 控制台或任何中间件。
 *
 * <p>三个 instanceof 分支用 Mockito mock 对应异常子类来触发：mock 生成的是该类的子类实例，
 * instanceof 判定与真实实例一致，且无需依赖各异常类不稳定的真实构造器签名。</p>
 */
class SentinelConfigTest {

    private static final JsonMapper MAPPER = new JsonMapper();

    private final BlockExceptionHandler handler = new SentinelConfig().thinkBootBlockExceptionHandler();

    /** 驱动 handler 处理指定异常，返回承载结果的响应 */
    private MockHttpServletResponse doHandle(BlockException e) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();
        handler.handle(request, response, "GET:/test", e);
        return response;
    }

    /** 解析响应体为 JSON 节点 */
    private static JsonNode body(MockHttpServletResponse response) throws Exception {
        return MAPPER.readTree(response.getContentAsString());
    }

    @Test
    @DisplayName("FlowException 分支：429 状态、Content-Type、code=429 与限流文案")
    void flowExceptionFullResponse() throws Exception {
        MockHttpServletResponse response = doHandle(mock(FlowException.class));

        assertThat(response.getStatus()).isEqualTo(429);
        assertThat(response.getContentType()).isEqualTo("application/json;charset=UTF-8");
        JsonNode json = body(response);
        assertThat(json.get("code").asInt()).isEqualTo(429);
        assertThat(json.get("message").asText()).isEqualTo("请求过于频繁，请稍后再试");
        assertThat(json.get("timestamp").asLong()).isGreaterThan(0L);
    }

    @Test
    @DisplayName("DegradeException 分支：返回 429 状态、code=429 与降级文案")
    void degradeExceptionMessageAndStatus() throws Exception {
        MockHttpServletResponse response = doHandle(mock(DegradeException.class));

        assertThat(response.getStatus()).isEqualTo(429);
        JsonNode json = body(response);
        assertThat(json.get("code").asInt()).isEqualTo(429);
        assertThat(json.get("message").asText()).isEqualTo("服务降级，请稍后再试");
    }

    @Test
    @DisplayName("其它 BlockException 分支：返回 429 状态、code=429 与通用文案")
    void otherBlockExceptionMessageAndStatus() throws Exception {
        // 纯 BlockException 既不是 FlowException 也不是 DegradeException，命中 else 分支
        MockHttpServletResponse response = doHandle(mock(BlockException.class));

        assertThat(response.getStatus()).isEqualTo(429);
        JsonNode json = body(response);
        assertThat(json.get("code").asInt()).isEqualTo(429);
        assertThat(json.get("message").asText()).isEqualTo("请求被限流");
    }

    @Test
    @DisplayName("响应为 UTF-8 的合法 JSON，且仅含 code / message / timestamp 三个字段")
    void responseIsUtf8JsonWithExpectedFields() throws Exception {
        MockHttpServletResponse response = doHandle(mock(BlockException.class));

        assertThat(response.getContentType()).isEqualTo("application/json;charset=UTF-8");
        assertThat(response.getCharacterEncoding()).isEqualToIgnoringCase("UTF-8");
        JsonNode json = body(response);
        assertThat(json.size()).isEqualTo(3);
        assertThat(json.has("code")).isTrue();
        assertThat(json.has("message")).isTrue();
        assertThat(json.has("timestamp")).isTrue();
    }

    @Test
    @DisplayName("timestamp 落在 handler 调用前后的时间窗口内")
    void timestampWithinCallWindow() throws Exception {
        long before = System.currentTimeMillis();
        MockHttpServletResponse response = doHandle(mock(FlowException.class));
        long after = System.currentTimeMillis();

        long timestamp = body(response).get("timestamp").asLong();
        assertThat(timestamp).isGreaterThanOrEqualTo(before);
        assertThat(timestamp).isLessThanOrEqualTo(after);
    }
}
