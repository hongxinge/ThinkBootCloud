package com.thinkboot.example.integration;

import com.thinkboot.auth.context.UserContext;
import com.thinkboot.auth.util.JwtUtils;
import com.thinkboot.common.exception.GlobalExceptionHandler;
import com.thinkboot.common.idempotent.IdempotentConfig;
import com.thinkboot.common.idempotent.IdempotentController;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.thinkboot.core.filter.TraceIdFilter;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 框架级集成测试：启动真实 Spring 容器并用 MockMvc 打 HTTP 请求。
 *
 * <p>设计约束（对应框架定位）：</p>
 * <ul>
 *   <li>不依赖 MySQL / Redis / Nacos 等外部中间件，排除其自动配置，Redis 以 Mock 提供；</li>
 *   <li>自动装配类通过 classpath 上的 {@code AutoConfiguration.imports} 真实加载，
 *       以此验证「引入依赖即生效」，而不是靠测试手工 {@code @Import} 伪装；</li>
 *   <li>覆盖统一响应、全局异常、认证信任边界、幂等链路与 TraceId 透传。</li>
 * </ul>
 */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.MOCK,
        classes = FrameworkIntegrationTest.TestApplication.class,
        properties = {
                "spring.config.name=integration-test",
                "spring.main.banner-mode=off",
                "thinkboot.auth.jwt.secret=dGhpbmstYm9vdC1jbG91ZC1qd3Qtc2VjcmV0LWtleS1tdXN0LWJlLWF0LWxlYXN0LTI1Ni1iaXRz",
                "thinkboot.auth.jwt.skip-paths=/it/public/**,/api/idempotent/token",
                "thinkboot.core.xss-filter-enabled=false"
        })
@AutoConfigureMockMvc
class FrameworkIntegrationTest {

    private static final String TRACE_ID = "X-Trace-Id";
    private static final String USER_ID = "X-User-Id";
    private static final String INTERNAL_CALL = "X-Internal-Call";
    private static final String IDEMPOTENT_TOKEN = "X-Idempotent-Token";

    @SpringBootConfiguration
    @EnableAutoConfiguration(excludeName = {
            // 外部中间件：本测试不启动数据库、连接池、MyBatis 与 Redisson
            "org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration",
            "org.springframework.boot.jdbc.autoconfigure.DataSourceTransactionManagerAutoConfiguration",
            "com.alibaba.druid.spring.boot4.autoconfigure.DruidDataSourceAutoConfigure",
            "com.baomidou.mybatisplus.autoconfigure.MybatisPlusAutoConfiguration",
            "org.springframework.boot.data.redis.autoconfigure.DataRedisAutoConfiguration",
            "org.springframework.boot.data.redis.autoconfigure.DataRedisRepositoriesAutoConfiguration",
            "com.thinkboot.redis.config.ThinkBootRedisAutoConfiguration"
    })
    @Import(IntegrationTestController.class)
    static class TestApplication {
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ApplicationContext context;

    @Autowired
    private JwtUtils jwtUtils;

    /** 替代真实 Redis，仅用于验证幂等键的写入与原子删除行为。 */
    @MockitoBean
    private StringRedisTemplate stringRedisTemplate;

    @Test
    void starterBeansAreRegisteredByAutoConfiguration() {
        assertThat(context.getBeanNamesForType(GlobalExceptionHandler.class)).isNotEmpty();
        assertThat(context.getBeanNamesForType(IdempotentController.class)).isNotEmpty();
        assertThat(context.getBeanNamesForType(IdempotentConfig.class)).isNotEmpty();
        assertThat(context.getBeanNamesForType(TraceIdFilter.class)).isNotEmpty();
        assertThat(context.getBeanNamesForType(JwtUtils.class)).isNotEmpty();
        assertThat(context.getBeanNamesForType(IntegrationTestController.class)).isNotEmpty();
        // 分页方言改为按 URL/配置解析后，自动装配仍须能在无 DataSource 的容器中创建该 Bean
        assertThat(context.getBeanNamesForType(MybatisPlusInterceptor.class)).isNotEmpty();
    }

    @Test
    void publicEndpointReturnsUnifiedResponseWithTraceId() throws Exception {
        mockMvc.perform(get("/it/public/ping"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.message").value("success"))
                .andExpect(jsonPath("$.data").value("pong"))
                .andExpect(jsonPath("$.timestamp").isNumber())
                .andExpect(header().string(TRACE_ID, org.hamcrest.Matchers.not(org.hamcrest.Matchers.emptyOrNullString())));
    }

    @Test
    void incomingTraceIdIsPropagated() throws Exception {
        mockMvc.perform(get("/it/public/ping").header(TRACE_ID, "trace-from-client"))
                .andExpect(status().isOk())
                .andExpect(header().string(TRACE_ID, "trace-from-client"));
    }

    @Test
    void protectedEndpointRejectsMissingToken() throws Exception {
        mockMvc.perform(get("/it/protected"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401));
    }

    @Test
    void protectedEndpointAcceptsAccessToken() throws Exception {
        String token = jwtUtils.generateToken("u-42", Map.of());
        mockMvc.perform(get("/it/protected").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").value("u-42"));
        assertThat(UserContext.getCurrentUser()).isNull();
    }

    @Test
    void refreshTokenCannotAccessBusinessApi() throws Exception {
        String refreshToken = jwtUtils.generateRefreshToken("u-42", Map.of());
        mockMvc.perform(get("/it/protected").header("Authorization", "Bearer " + refreshToken))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401));
    }

    @Test
    void gatewayInjectedUserIdEstablishesUserContext() throws Exception {
        mockMvc.perform(get("/it/protected").header(USER_ID, "gw-7"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").value("gw-7"));
        // afterCompletion 必须清理 ThreadLocal，避免线程复用导致身份串号
        assertThat(UserContext.getCurrentUser()).isNull();
    }

    @Test
    void internalCallHeaderAloneDoesNotBypassAuth() throws Exception {
        mockMvc.perform(get("/it/protected").header(INTERNAL_CALL, "true"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401));
    }

    @Test
    void ignoreAuthAnnotationBypassesAuth() throws Exception {
        mockMvc.perform(get("/it/ignored"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").value("ignored"));
    }

    @Test
    void businessExceptionKeepsHttpOkWithBusinessCode() throws Exception {
        mockMvc.perform(get("/it/business-error").header(USER_ID, "u-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(4001))
                .andExpect(jsonPath("$.message").value("业务失败"));
    }

    @Test
    void unexpectedExceptionReturnsMaskedInternalError() throws Exception {
        mockMvc.perform(get("/it/unexpected").header(USER_ID, "u-1"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value(500))
                .andExpect(jsonPath("$.message").value("Internal server error"));
    }

    /**
     * 同时是 {@code -parameters} 编译开关的回归哨兵：若根 pom 去掉了该配置，
     * 未显式命名的 {@code @RequestParam} 会先抛 IllegalArgumentException 而返回 500。
     */
    @Test
    void missingRequestParameterReturns400() throws Exception {
        mockMvc.perform(get("/it/required").header(USER_ID, "u-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));
    }

    @Test
    void idempotentTokenFlowAllowsFirstSubmitAndRejectsReplay() throws Exception {
        ValueOperations<String, String> valueOperations = mockValueOperations();
        when(valueOperations.setIfAbsent(anyString(), anyString(), anyLong(), any(TimeUnit.class)))
                .thenReturn(true);
        // 第一次删除成功（放行），第二次删除失败（重复提交被拒）
        when(stringRedisTemplate.delete(anyString())).thenReturn(true, false);

        String body = mockMvc.perform(get("/api/idempotent/token").param("key", "it").param("ttl", "60"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data").isNotEmpty())
                .andReturn().getResponse().getContentAsString();
        String token = com.jayway.jsonpath.JsonPath.read(body, "$.data");

        mockMvc.perform(post("/it/idempotent").header(USER_ID, "u-1").header(IDEMPOTENT_TOKEN, token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").value("created"));

        mockMvc.perform(post("/it/idempotent").header(USER_ID, "u-1").header(IDEMPOTENT_TOKEN, token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));
    }

    @Test
    void idempotentEndpointRejectsMissingToken() throws Exception {
        mockMvc.perform(post("/it/idempotent").header(USER_ID, "u-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").value("缺少幂等性 Token"));
    }

    @Test
    void idempotentTokenRejectsInvalidTtl() throws Exception {
        mockMvc.perform(get("/api/idempotent/token").param("ttl", "99999"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(400));
    }

    @SuppressWarnings("unchecked")
    private ValueOperations<String, String> mockValueOperations() {
        ValueOperations<String, String> valueOperations = Mockito.mock(ValueOperations.class);
        when(stringRedisTemplate.opsForValue()).thenReturn(valueOperations);
        return valueOperations;
    }
}
