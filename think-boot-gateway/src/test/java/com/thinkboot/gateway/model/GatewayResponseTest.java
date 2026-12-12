package com.thinkboot.gateway.model;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

@DisplayName("网关统一响应测试")
class GatewayResponseTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Test
    @DisplayName("success 填充 200 / success / data / timestamp")
    void buildsSuccessResponse() {
        long before = System.currentTimeMillis();
        GatewayResponse<String> response = GatewayResponse.success("ok");

        assertEquals(200, response.getCode());
        assertEquals("success", response.getMessage());
        assertEquals("ok", response.getData());
        assertThat(response.getTimestamp()).isBetween(before, System.currentTimeMillis());
    }

    @Test
    @DisplayName("fail 单参与双参重载、error 都走统一错误结构")
    void buildsErrorResponses() {
        GatewayResponse<Void> oneArg = GatewayResponse.fail("失败");
        assertEquals(500, oneArg.getCode());
        assertEquals("失败", oneArg.getMessage());
        assertNull(oneArg.getData());

        GatewayResponse<Void> twoArg = GatewayResponse.fail(429, "限流");
        assertEquals(429, twoArg.getCode());
        assertEquals("限流", twoArg.getMessage());

        GatewayResponse<Void> error = GatewayResponse.error(401, "未登录");
        assertEquals(401, error.getCode());
        assertEquals("未登录", error.getMessage());
        assertThat(error.getTimestamp()).isPositive();
    }

    @Test
    @DisplayName("toJson 输出完整四字段的合法 JSON")
    void serializesToJson() throws Exception {
        GatewayResponse<String> response = GatewayResponse.success("data");

        JsonNode node = MAPPER.readTree(response.toJson());

        assertThat(node.get("code").asInt()).isEqualTo(200);
        assertThat(node.get("message").asText()).isEqualTo("success");
        assertThat(node.get("data").asText()).isEqualTo("data");
        assertThat(node.get("timestamp").asLong()).isPositive();
    }

    @Test
    @DisplayName("字段可读写")
    void settersAndGetters() {
        GatewayResponse<Integer> response = new GatewayResponse<>();
        response.setCode(503);
        response.setMessage("不可用");
        response.setData(7);
        response.setTimestamp(123L);

        assertEquals(503, response.getCode());
        assertEquals("不可用", response.getMessage());
        assertEquals(7, response.getData());
        assertEquals(123L, response.getTimestamp());
    }
}
