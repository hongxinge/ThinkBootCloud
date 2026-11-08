package com.thinkboot.example.integration;

import com.thinkboot.auth.annotation.CurrentUserId;
import com.thinkboot.auth.annotation.IgnoreAuth;
import com.thinkboot.common.exception.BusinessException;
import com.thinkboot.common.idempotent.Idempotent;
import com.thinkboot.common.result.R;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 框架契约集成测试专用的最小接口集合。
 *
 * <p>只放在 test 源码目录，不进入交付产物；用于验证自动装配后的统一响应、
 * 全局异常、认证拦截与幂等链路，不依赖 example 的业务 Service / Mapper。</p>
 */
@RestController
@RequestMapping("/it")
public class IntegrationTestController {

    @GetMapping("/public/ping")
    public R<String> ping() {
        return R.success("pong");
    }

    @GetMapping("/protected")
    public R<String> protectedEndpoint(@CurrentUserId String userId) {
        return R.success(userId);
    }

    @GetMapping("/ignored")
    @IgnoreAuth
    public R<String> ignored() {
        return R.success("ignored");
    }

    @GetMapping("/business-error")
    public R<Void> businessError() {
        throw new BusinessException(4001, "业务失败");
    }

    @GetMapping("/unexpected")
    public R<Void> unexpected() {
        throw new IllegalStateException("意外异常");
    }

    @GetMapping("/required")
    public R<String> required(@RequestParam String name) {
        return R.success(name);
    }

    @PostMapping("/idempotent")
    @Idempotent(key = "it", message = "请勿重复提交")
    public R<String> idempotent() {
        return R.success("created");
    }
}
