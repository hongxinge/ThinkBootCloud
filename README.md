# ThinkBootCloud

> 📖 **官网文档**：[https://think.hongxinge.com/](https://think.hongxinge.com/)

> 🚀 轻量级微服务开发框架，专为C端客户端场景设计

**技术栈**: Spring Boot 4.0.11 | Spring Cloud 2025.1.6 | Spring Cloud Alibaba 2025.1.0.0 | Java 21 | RabbitMQ | RocketMQ

**开源协议**: [MIT](LICENSE) | 完全免费 | 可自由商用

> **版本维护线**：项目同时维护 Spring Boot 3 与 Spring Boot 4 两条版本线：

| 分支 | 版本线 | 基础框架 | 说明 |
|------|--------|----------|------|
| `main` | 3.x | Spring Boot 3.2.5（Java 17） | Spring Boot 3 维护线 |
| `springboot4` | 4.x | Spring Boot 4.0.11（Java 21） | Spring Boot 4 维护线（当前分支） |

两条版本线**独立迭代、分别发布与验证**；通用问题修复可同步到两条分支，框架级差异（starter / Jackson / 依赖坐标）只在对应分支处理。业务项目按所需 Spring Boot 版本选择对应分支与版本号。

> 当前组合均为已发布正式版：`Spring Boot 4.0.11 + Spring Cloud 2025.1.6 + Spring Cloud Alibaba 2025.1.0.0`。
> 说明：Boot 4.2.1 对应的 Spring Cloud 2026.0.1 已发布，但 Spring Cloud Alibaba 2026.0.0.0（配套 Boot 4.2.x）截至 2026-12-31 尚未发布到 Maven Central，因此先以全 GA 的 4.0.x 组合为准，待 SCA 2026.0.0.0 正式版发布后再升级至 4.2.1。
> **Java 版本**：`springboot4` 分支编译使用 `release 21`。框架代码未使用 Java 21 专属 API；使用方若需在 JDK 17 上运行该版本线，覆盖 `<java.version>17</java.version>` 重新编译即可。

---

## 📖 项目简介

ThinkBootCloud 是一款基于 Spring Cloud Alibaba + Spring Boot 4 的轻量级微服务开发框架。

与若依等后台管理系统不同，本框架**专注于C端客户端场景**（移动端App、Web前端、小程序等），去除了复杂的角色权限体系，仅保留基础的 Token 验证，让开发者能够**开箱即用，快速开发业务逻辑**。

### 设计理念

- **开箱即用**：引入依赖，简单配置即可开始开发
- **轻量灵活**：模块化设计，按需引入，不臃肿
- **约定优于配置**：提供合理默认值，减少配置工作量
- **开发者友好**：统一响应格式、全局异常处理、自动装配
- **安全优先**：默认所有接口需要认证，明确标记才放行

## 🔐 定位与认证信任边界（v1.0.0）

**定位**：本框架**只做面向客户端的服务端 API 开发框架**（App / Web 前端 / 小程序等 C 端场景），
**不是管理端 / 后台管理系统 API 框架**。设计上主动去除角色权限体系，仅保留基础 Token 验证；
质量目标是企业级标准（安全、契约一致、可观测），同时保持引入依赖即可用、配置项尽量少。

**信任边界**：

- 网关是唯一对外入口。所有请求（含免认证白名单）进入网关后，外部自带的
  `X-User-Id` / `X-Internal-Call` 一律被剥离；Token 验签通过后由网关重新注入 `X-User-Id`。
- 下游微服务信任该头建立 `UserContext`，**不得直接暴露公网**；所有外部流量必须经网关。
- `X-Internal-Call` 只是内部调用标记，不参与是否放行的判断，不能作为免认证凭证。
- 单体直连部署请使用 `Authorization: Bearer <access-token>`，并由防火墙或反向代理阻止外部伪造 `X-User-Id`。
- 网关白名单（`thinkboot.gateway.skip-auth-paths`）与单体 `@IgnoreAuth` / `skip-paths` 是**两套独立配置**，公开接口需分别放行。

**Token 契约**：access / refresh Token 均携带 `type` claim，`validateToken` 只接受 `access`，
`validateRefreshToken` 只接受 `refresh`；三处密钥统一由环境变量 `JWT_SECRET` 注入。

---

## 🏗️ 技术栈

| 组件 | 版本 | 说明 |
|------|------|------|
| Spring Boot | 4.0.11 | 核心框架（Boot 4 版本线） |
| Spring Cloud | 2025.1.6 | 微服务框架 |
| Spring Cloud Alibaba | 2025.1.0.0 | 阿里微服务组件 |
| Nacos | 3.x（客户端 3.1.1） | 注册中心 + 配置中心 |
| MyBatis-Plus | 3.5.19 | ORM框架（`mybatis-plus-spring-boot4-starter`） |
| Redis (Redisson) | 4.5.0 | 缓存 + 分布式锁 |
| RabbitMQ | 3.12.x | 消息队列 |
| RocketMQ | 5.3.x | 消息队列 |
| JWT (JJWT) | 0.12.5 | Token认证 |
| OpenFeign | 5.1.x | 服务间通信 |
| Sentinel | 1.8.9 | 限流熔断 |
| Gateway | 5.1.x | API网关（`spring-cloud-starter-gateway-server-webflux`） |
| Druid | 1.2.28 | 数据库连接池（`druid-spring-boot-4-starter`） |
| Knife4j | 5.0.0 | API文档（`knife4j-openapi3-boot4-spring-boot-starter`） |

> **Spring Boot 4 主要适配点**：
> - JSON 默认迁移到 Jackson 3（`tools.jackson`），MVC 统一序列化通过 `JsonMapperBuilderCustomizer` 定制 Boot 自动装配的 `JsonMapper`
> - MyBatis-Plus 3.5.19 起 starter 不再传递 `mybatis-plus-extension` / `mybatis-plus-jsqlparser`，框架已显式引入；`IService` / `ServiceImpl` 包名迁至 `com.baomidou.mybatisplus.spring.service`
> - 网关坐标更名为 `spring-cloud-starter-gateway-server-webflux`；Sentinel 限流处理器使用 `webmvc_v6x` 适配包
> - Redis 序列化改用 Spring Data Redis 4 的 `GenericJacksonJsonRedisSerializer`；缓存自动配置拆分为独立模块，`think-boot-redis` 显式引入 `spring-boot-starter-cache`（保证 `@EnableCaching` 可创建 `CacheManager`）；RabbitMQ 使用 `JacksonJsonMessageConverter`
> - Spring Framework 7：`HttpHeaders#containsKey` → `containsHeader`、`MappedInterceptor#getPathPatterns` → `getIncludePathPatterns`、`ErrorWebExceptionHandler` 包路径调整
> - 测试：`spring-boot-webmvc-test` 提供 `@AutoConfigureMockMvc`，`@MockBean` 替换为 `@MockitoBean`

---

## 📦 模块结构

```
think-boot-cloud/
├── pom.xml                                    # 父POM（统一版本管理）
├── LICENSE                                    # MIT 开源协议
├── README.md                                  # 使用文档
├── templates/                                 # 部署模板目录
├── think-boot-common/                         # 公共模块
├── think-boot-core/                           # 核心模块（Web配置）
├── think-boot-auth/                           # JWT认证模块
├── think-boot-feign/                          # OpenFeign集成模块
├── think-boot-sentinel/                       # Sentinel限流熔断模块
├── think-boot-file/                           # 文件上传模块
├── think-boot-codegen/                        # 代码生成器模块
├── think-boot-mq-rabbitmq/                    # RabbitMQ消息队列模块
├── think-boot-mq-rocketmq/                    # RocketMQ消息队列模块
├── think-boot-gateway/                        # API网关模块
├── think-boot-nacos/                          # Nacos注册配置模块
├── think-boot-mybatis/                        # MyBatis-Plus集成模块
├── think-boot-redis/                          # Redis缓存模块
└── think-boot-example/                        # 示例模块（演示用法）
```

### 模块说明

| 模块 | 说明 | 核心功能 |
|------|------|----------|
| **think-boot-common** | 公共基础模块 | 统一响应R、分页支持、业务异常、全局异常处理 |
| **think-boot-core** | 核心配置模块 | CORS配置、Jackson时间序列化、请求日志 |
| **think-boot-auth** | 认证模块 | JWT Token生成/验证、@IgnoreAuth注解、拦截器、UserContext |
| **think-boot-feign** | 服务通信模块 | OpenFeign集成、Token自动传递、全局日志 |
| **think-boot-sentinel** | 限流熔断模块 | Sentinel集成、统一 429 限流/降级响应（规则源使用 SCA 原生配置） |
| **think-boot-gateway** | API网关模块 | 网关路由、Token验证、CORS、全局错误处理 |
| **think-boot-nacos** | 服务注册模块 | Nacos服务发现、动态配置 |
| **think-boot-mybatis** | 数据库模块 | MyBatis-Plus、BaseEntity、分页、自动填充 |
| **think-boot-redis** | 缓存模块 | RedisTemplate封装、Redisson分布式锁 |
| **think-boot-file** | 文件上传模块 | 本地存储、阿里云OSS、文件上传下载 |
| **think-boot-codegen** | 代码生成器模块 | 基于数据库表自动生成CRUD代码 |
| **think-boot-mq-rabbitmq** | 消息队列模块 | RabbitMQ集成、消息发送消费、延迟消息 |
| **think-boot-mq-rocketmq** | 消息队列模块 | RocketMQ集成、普通/顺序/延迟/事务消息（事务消息需业务注册 TransactionListener） |
| **think-boot-example** | 示例模块 | 完整演示框架用法 |

---

## 🚀 快速开始

### 环境要求

- JDK 21（`springboot4` 版本线要求；`main` 版本线 JDK 17 即可。多 JDK 环境请显式设置 `JAVA_HOME`，例如 `JAVA_HOME=D:/JavaSdk/jdk-21 mvn clean verify`）
- Maven 3.6+
- 编译器需开启 `-parameters`（以本框架为父 POM 时已默认配置）。否则 Spring MVC 无法反射读取
  `@RequestParam` / `@PathVariable` 的参数名，简写注解的接口会返回 500
- MySQL 8.0+（默认，真机实测 8.4.13 可用；PostgreSQL 18.6 亦已真机验证；切换其它数据库见「数据库支持与切换」）
- Redis 6.0+
- Nacos 2.x（可选，微服务场景需要）
- RabbitMQ 3.12.x（可选，使用 RabbitMQ 消息队列时需要）
- RocketMQ 5.3.4 LTS（可选，使用 RocketMQ 消息队列时推荐此稳定版本）

### 第一步：编译安装框架

```bash
# 克隆项目（任选一个仓库）
# GitHub:
git clone https://github.com/hongxinge/ThinkBootCloud.git
# Gitee（国内镜像）:
git clone https://gitee.com/hongxinge/think-boot-cloud.git

cd think-boot-cloud

# 编译并安装到本地Maven仓库（含全量测试与覆盖率门禁）
mvn clean install

# 仅验证、不安装到本地仓库
mvn clean verify
```

### 第二步：创建你的业务项目

在你的项目中引入框架作为父POM：

```xml
<parent>
    <groupId>com.thinkboot</groupId>
    <artifactId>think-boot-cloud</artifactId>
    <version>1.0.0</version>
</parent>
```

引入需要的模块依赖：

```xml
<dependencies>
    <!-- 必选：公共模块 + 核心配置 -->
    <dependency>
        <groupId>com.thinkboot</groupId>
        <artifactId>think-boot-common</artifactId>
    </dependency>
    <dependency>
        <groupId>com.thinkboot</groupId>
        <artifactId>think-boot-core</artifactId>
    </dependency>
    
    <!-- 必选：认证模块 -->
    <dependency>
        <groupId>com.thinkboot</groupId>
        <artifactId>think-boot-auth</artifactId>
    </dependency>
    
    <!-- 按需引入：数据库 -->
    <dependency>
        <groupId>com.thinkboot</groupId>
        <artifactId>think-boot-mybatis</artifactId>
    </dependency>
    
    <!-- 按需引入：缓存 -->
    <dependency>
        <groupId>com.thinkboot</groupId>
        <artifactId>think-boot-redis</artifactId>
    </dependency>
    
    <!-- 按需引入：服务间通信 -->
    <dependency>
        <groupId>com.thinkboot</groupId>
        <artifactId>think-boot-feign</artifactId>
    </dependency>
    
    <!-- 按需引入：限流熔断 -->
    <dependency>
        <groupId>com.thinkboot</groupId>
        <artifactId>think-boot-sentinel</artifactId>
    </dependency>
    
    <!-- 按需引入：文件上传 -->
    <dependency>
        <groupId>com.thinkboot</groupId>
        <artifactId>think-boot-file</artifactId>
    </dependency>

    <!-- 按需引入：RabbitMQ消息队列 -->
    <dependency>
        <groupId>com.thinkboot</groupId>
        <artifactId>think-boot-mq-rabbitmq</artifactId>
    </dependency>

    <!-- 按需引入：RocketMQ消息队列 -->
    <dependency>
        <groupId>com.thinkboot</groupId>
        <artifactId>think-boot-mq-rocketmq</artifactId>
    </dependency>
</dependencies>
```

### 第三步：配置 application.yml

在 `src/main/resources/application.yml` 中添加配置：

```yaml
server:
  port: 8080

spring:
  application:
    name: your-service-name

  # 数据库配置（如果使用数据库）
  datasource:
    type: com.alibaba.druid.pool.DruidDataSource
    driver-class-name: com.mysql.cj.jdbc.Driver
    url: jdbc:mysql://localhost:3306/your_db?useUnicode=true&characterEncoding=utf-8&useSSL=false&serverTimezone=Asia/Shanghai
    username: root
    password: your_password

  # Redis配置（如果使用缓存）
  data:
    redis:
      host: localhost
      port: 6379
      password:
      database: 0
```

### 第四步：配置 application.yml（续）

#### Sentinel 限流配置（可选）

```yaml
spring:
  cloud:
    alibaba:
      sentinel:
        transport:
          dashboard: localhost:8080  # Sentinel 控制台地址
        eager: true                  # 应用启动时立即初始化
```

> **说明**：以上 Redis 和 Sentinel 配置均使用 Spring Cloud Alibaba 原生配置标准，开发者无需学习新的配置方式。

#### 框架增强配置（原生没有的便捷功能）

```yaml
thinkboot:
  auth:
    jwt:
      # Base64编码的密钥（至少32位）
      # 可用在线工具生成：https://www.base64encode.org/
      secret: dGhpbmstYm9vdC1qd3Qtc2VjcmV0LWtleS1tdXN0LWJlLWF0LWxlYXN0LTI1Ni1iaXRzLWxvbmc=
      # Token有效期（默认2小时）
      expiration: 7200000
      # 刷新Token有效期（默认7天）
      refresh-expiration: 604800000
      # 不需要Token验证的路径（白名单）
      skip-paths:
        - /api/auth/login
        - /api/auth/register
        - /doc.html
        - /swagger-resources/**
        - /v3/api-docs/**
```

### 第四步：编写业务代码

#### 4.1 创建启动类

```java
package com.yourcompany.yourproject;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class YourProjectApplication {
    public static void main(String[] args) {
        SpringApplication.run(YourProjectApplication.class, args);
    }
}
```

#### 4.2 创建实体类

继承 `BaseEntity`，自动包含 `id`、`createTime`、`updateTime`、`deleted` 等字段：

```java
package com.yourcompany.yourproject.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.thinkboot.mybatis.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_user")
public class User extends BaseEntity {
    private String username;
    private String password;
    private String nickname;
    private String email;
    private String phone;
    private Integer status;
}
```

#### 4.3 创建 Mapper 和 Service

```java
// Mapper - 继承 BaseMapper，自动拥有 CRUD 方法
package com.yourcompany.yourproject.mapper;

import com.thinkboot.mybatis.base.BaseMapper;
import com.yourcompany.yourproject.model.entity.User;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface UserMapper extends BaseMapper<User> {
}
```

```java
// Service 接口 - 继承 BaseService
package com.yourcompany.yourproject.service;

import com.thinkboot.mybatis.base.BaseService;
import com.yourcompany.yourproject.model.entity.User;

public interface UserService extends BaseService<User> {
    User getByUsername(String username);
}
```

```java
// Service 实现 - 继承 BaseServiceImpl
package com.yourcompany.yourproject.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.thinkboot.mybatis.base.BaseServiceImpl;
import com.yourcompany.yourproject.mapper.UserMapper;
import com.yourcompany.yourproject.model.entity.User;
import com.yourcompany.yourproject.service.UserService;
import org.springframework.stereotype.Service;

@Service
public class UserServiceImpl extends BaseServiceImpl<UserMapper, User> implements UserService {
    
    @Override
    public User getByUsername(String username) {
        return getOne(new LambdaQueryWrapper<User>().eq(User::getUsername, username));
    }
}
```

#### 4.4 创建 Controller

```java
package com.yourcompany.yourproject.controller;

import com.thinkboot.auth.annotation.IgnoreAuth;
import com.thinkboot.auth.context.UserContext;
import com.thinkboot.common.result.R;
import com.yourcompany.yourproject.model.entity.User;
import com.yourcompany.yourproject.service.UserService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    // 默认需要登录（无需添加任何注解）
    @GetMapping("/{id}")
    public R<User> getById(@PathVariable Long id) {
        User user = userService.getById(id);
        if (user == null) {
            return R.error(404, "用户不存在");
        }
        return R.success(user);
    }

    // 不需要登录（使用 @IgnoreAuth 注解）
    @IgnoreAuth
    @GetMapping("/public/info")
    public R<String> publicInfo() {
        return R.success("这是公开信息");
    }

    // 获取当前登录用户（默认需要登录）
    @GetMapping("/me")
    public R<String> getCurrentUser() {
        String userId = UserContext.getCurrentUserId();
        return R.success("当前用户ID: " + userId);
    }
}
```

### 第五步：运行测试

框架采用测试保障：**14 个子模块全部有测试**，当前共 **448** 个用例，全部通过。
其中 1 个为 Spring 容器级集成测试，其余为不依赖外部中间件的单元测试。

```bash
# 运行全部测试并生成覆盖率报告
mvn clean test

# 完整质量门禁：测试 + JaCoCo 覆盖率校验 + 打包（提交前 / CI 中使用）
mvn clean verify
```

**测试覆盖情况**：

| 模块 | 测试数 | 覆盖内容 |
|------|--------|----------|
| think-boot-common | 58 | 统一响应、分页、全局异常、幂等键契约、Token 端点、拦截器全分支、条件装配 |
| think-boot-core | 38 | 配置属性、条件装配、Jackson/CORS 契约、三个 Filter 真实行为、客户端 IP 回退 |
| think-boot-auth | 50 | JWT配置、Token类型与验签、拦截器、参数解析器 |
| think-boot-gateway | 36 | 身份认证全分支、黑名单、限流、CORS、全局异常、统一响应、配置属性 |
| think-boot-mq-rocketmq | 31 | 13 个发送方法、Tag/Key/延迟/事务/请求应答、异常重抛、示例与装配契约 |
| think-boot-file | 26 | 配置绑定、本地存储上传/删除全分支、OSS 客户端 mock 下的上传删除、路径安全 |
| think-boot-example | 15 | **Spring 容器级集成测试**（MockMvc）：自动装配、统一响应、全局异常、认证信任边界、幂等全链路、TraceId |
| think-boot-feign | 12 | 请求头透传分支、降级工厂、条件装配 |
| think-boot-sentinel | 9 | 429 限流/降级响应三分支、开关条件装配 |
| think-boot-redis | 40 | 静态工具委托、分布式锁异常路径、序列化配置、Redisson 参数校验 |
| think-boot-nacos | 21 | Nacos SDK 委托与异常分支、metadata 定制 |
| think-boot-codegen | 29 | 链式配置、默认值、方言解析、`generate()` 全部配置 lambda（静态 mock，不连库不写文件） |
| think-boot-mybatis | 51 | 分页方言解析、插件配置、字段填充、PageUtils、BaseEntity、条件装配 |
| think-boot-mq-rabbitmq | 32 | 交换机/队列/死信拓扑、延迟消息头与 TTL、发送委托与异常路径 |
| **总计** | **448** | 覆盖率报告位于各模块 `target/site/jacoco/` |

**集成测试说明**：`FrameworkIntegrationTest` 启动真实 Spring 容器（排除数据库 / Redis / Nacos 等外部依赖，
Redis 以 Mock 提供），通过 classpath 上的 `AutoConfiguration.imports` 加载自动配置类，
验证「引入依赖即生效」；其中 `missingRequestParameterReturns400` 同时是 `-parameters` 编译开关的回归哨兵。

**覆盖率门禁**（`mvn clean verify` 阶段由 `jacoco:check` 执行，未达标即构建失败）：

| 模块 | 实测行覆盖率 | 门禁下限 | 说明 |
|------|--------------|----------|------|
| think-boot-core | 97.98% | 90% | Web 契约与过滤器，回归下限 |
| think-boot-file | 97.86% | 90% | 本地/OSS 存储全分支，回归下限 |
| think-boot-common | 97.44% | 90% | 统一契约与幂等链路，回归下限 |
| think-boot-mq-rocketmq | 97.01% | 90% | 发送封装全方法，回归下限 |
| think-boot-mybatis | 96.94% | 90% | 分页方言与基础层，回归下限 |
| think-boot-feign | 96.55% | 90% | 头透传契约，回归下限 |
| think-boot-gateway | 93.89% | 90% | 认证/限流/异常链路，回归下限 |
| think-boot-sentinel | 93.75% | 90% | 429 响应契约，回归下限 |
| think-boot-mq-rabbitmq | 91.14% | 85% | 消息拓扑，回归下限 |
| think-boot-codegen | 91.10% | 85% | `generate()` 主体已由静态 mock 覆盖，不再是不可测盲区 |
| think-boot-auth | 84.40% | 80% | 核心认证，回归下限 |
| think-boot-nacos | 77.14% | 70% | 注册发现工具，回归下限 |
| think-boot-redis | 76.12% | 65% | 缓存与锁，回归下限 |
| think-boot-example | 0.00% | 豁免 | 演示模块，集成测试使用独立测试配置 |

> **诚实说明**：按行加权整体覆盖率约 **85.1%**，早期文档曾写的「覆盖率 80%+」现已由实测达成。
> 门禁按实测值设置为「防下滑下限」而非虚高目标；13 个模块设真实下限（65%~90%），
> example 演示模块显式豁免；相对低点 `example` / `redis` / `nacos` 是后续提升重点。
> 根 `pom.xml` 的 1% 默认值只作为未覆写模块的地板。

> **重要**：每次提交代码前必须通过 `mvn clean verify`，确保框架质量。

### 第六步：启动项目

```bash
# 编译打包（含全量测试与覆盖率门禁）
mvn clean verify

# 启动
java -jar target/your-project-1.0.0.jar
```

启动成功后，访问以下地址：

- API文档：http://localhost:8080/doc.html
- 接口测试：使用 Postman 或 curl

---

## 📖 使用指南

### 统一响应格式

所有接口自动返回统一格式，前端无需特殊处理：

```json
{
  "code": 200,
  "message": "success",
  "data": { ... },
  "timestamp": 1700000000000
}
```

常用方法：

```java
// 成功响应（带数据）
return R.success(user);

// 成功响应（无数据）
return R.success();

// 错误响应（自定义状态码）
return R.error(404, "资源不存在");

// 错误响应（默认500）
return R.error("服务器异常");
```

### 分页查询

```java
@GetMapping("/list")
public PageResponse<User> list(@RequestParam(defaultValue = "1") int pageNo,
                                @RequestParam(defaultValue = "10") int pageSize) {
    // 创建分页对象
    Page<User> page = PageUtils.toPage(pageNo, pageSize);
    // 执行分页查询
    Page<User> result = userService.page(page);
    // 返回分页结果
    return PageUtils.toPageResponse(result);
}
```

前端请求：`GET /api/users/list?pageNo=1&pageSize=10`

返回结果：

```json
{
  "code": 200,
  "message": "success",
  "data": {
    "records": [...],
    "total": 100,
    "pages": 10,
    "pageNo": 1,
    "pageSize": 10,
    "hasPrevious": false,
    "hasNext": true
  },
  "timestamp": 1700000000000
}
```

### Token 认证

框架**默认所有接口都需要 Token 验证**，只有以下两种情况会放行：

#### 放行条件

**方式1：配置免认证路径（批量管理）**

```yaml
thinkboot:
  auth:
    jwt:
      skip-paths:
        - /api/auth/login          # 登录接口
        - /api/auth/register       # 注册接口
        - /api/public/**           # 所有公开接口
        - /doc.html                # API文档
        - /swagger-resources/**
```

**方式2：使用 @IgnoreAuth 注解（单个接口）**

```java
@IgnoreAuth
@PostMapping("/login")
public R<LoginResponse> login(@RequestBody LoginRequest request) {
    // 免认证接口
}
```

#### 前端携带 Token

```
GET /api/users/1
Authorization: Bearer eyJhbGciOiJIUzI1NiJ9...
```

> **说明**：默认使用 `Authorization: Bearer <token>` 格式，这是 OAuth 2.0 标准格式。

#### 自定义 Token Header（可选）

如果你的前端不使用标准 Authorization 头，可以自定义：

```yaml
thinkboot:
  auth:
    jwt:
      # 自定义请求头名称（默认 Authorization）
      token-header: X-Token
      # 自定义前缀（默认 "Bearer "），如果头名直接传token则留空
      token-prefix: ""
```

前端请求示例（自定义后）：
```
GET /api/users/1
X-Token: eyJhbGciOiJIUzI1NiJ9...
```

#### 获取当前登录用户

```java
// 方式1：使用 UserContext（推荐）
@GetMapping("/me")
public R<User> getCurrentUser() {
    String userId = UserContext.getCurrentUserId();
    User user = userService.getById(Long.valueOf(userId));
    return R.success(user);
}

// 方式2：使用 @CurrentUserId 注解（更简洁）
@GetMapping("/me")
public R<User> getCurrentUser(@CurrentUserId String userId) {
    User user = userService.getById(Long.valueOf(userId));
    return R.success(user);
}
```

### 微服务认证架构

框架采用**网关验证 + 内部信任**的设计，符合 Spring Cloud Alibaba 微服务规范。

#### 认证流程

```
客户端请求 → 网关（验证Token + 注入X-User-Id） → 服务A（信任X-User-Id） →[Feign + X-Internal-Call]→ 服务B（信任内部调用）
               ✅ 唯一安全验证点                  ✅ 直接使用              ✅ 跳过验证
```

**认证判断（3种模式）**：

1. **网关模式** - 网关验签后注入 `X-User-Id`，下游据此建立用户上下文，不再重复验签
2. **内部调用** - Feign 自动携带 `X-Internal-Call: true` 与上游 `X-User-Id`；该标记**不是**独立免认证通道，是否放行由 `X-User-Id` 决定
3. **单体模式** - 无 `X-User-Id` 时走 `Authorization: Bearer <access-token>` 验签

> **设计说明**：C端 API 场景下网关是唯一公网入口，所有路径（含白名单）都会先剥离外部自带的身份头，验签通过后再由网关注入 `X-User-Id`。因此**下游服务不得直接暴露公网**，部署与防火墙约束见「定位与认证信任边界」。

### 性能优化说明

框架在多个层面进行了性能优化：

#### 1. JWT认证优化

- **网关验证 + 内部信任**：网关是唯一验证JWT的地方，微服务通过 `X-User-Id` 头直接获取用户信息，无需重复解析Token
- **ThreadLocal清理**：`afterCompletion` 中自动清理，防止内存泄漏

#### 2. 数据库连接池优化

- **Druid连接池**：默认配置 `initial-size=5, max-active=20, max-wait=60000ms`
- **连接池监控**：自动统计连接使用情况，便于排查慢查询

#### 3. Redis缓存优化

- **Redisson分布式锁**：基于Redisson的高性能分布式锁，支持可重入锁
- **声明式缓存**：Spring Cache + Redis，自动缓存热点数据
- **JSON序列化**：自动处理对象序列化，支持复杂类型

#### 4. 网关限流优化

- **IP限流**：网关层基于滑动窗口实现IP限流，防止恶意请求
- **令牌桶算法**：支持自定义限流策略，保护下游服务

#### 5. 链路追踪优化

- **TraceId自动注入**：每个请求自动生成唯一TraceId，便于日志追踪
- **MDC集成**：TraceId自动注入到日志上下文，无需手动传递

#### 6. 响应优化

- **统一响应格式**：所有接口自动返回统一格式，减少前端处理
- **全局异常处理**：自动捕获异常并转换为友好响应，生产环境隐藏异常详情

---

### OpenFeign 服务间调用

#### 1. 定义 Feign 接口

```java
package com.yourcompany.orderservice.feign;

import com.thinkboot.common.result.R;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "user-service", path = "/api/users")
public interface UserFeignClient {
    
    @GetMapping("/{id}")
    R<User> getUserById(@PathVariable Long id);
}
```

#### 2. 使用 Feign 接口

```java
@RestController
@RequestMapping("/api/orders")
public class OrderController {
    
    private final UserFeignClient userFeignClient;

    public OrderController(UserFeignClient userFeignClient) {
        this.userFeignClient = userFeignClient;
    }
    
    @GetMapping("/{id}")
    public R<Order> getOrder(@PathVariable Long id) {
        // Token 会自动传递到 user-service
        R<User> userResult = userFeignClient.getUserById(1L);
        
        Order order = orderService.getById(id);
        return R.success(order);
    }
}
```

> **注意**：Token 传递是自动的，无需手动设置 Header。当 A 服务调用 B 服务时，当前请求的 Token 会自动传递到 B 服务。

### Sentinel 限流熔断

#### 1. 配置文件（使用原生配置）

```yaml
spring:
  cloud:
    alibaba:
      sentinel:
        transport:
          dashboard: localhost:8080  # Sentinel 控制台地址
        eager: true                  # 应用启动时立即初始化
        # 规则持久化使用 SCA 原生 datasource 配置（模块已引入 sentinel-datasource-nacos）
        # datasource:
        #   flow:
        #     nacos:
        #       server-addr: localhost:8848
        #       group-id: SENTINEL_GROUP
        #       data-id: your-service-flow-rules
        #       rule-type: flow

# 框架增强：是否注册统一的 429 限流/降级响应（默认 true）
thinkboot:
  sentinel:
    enabled: true
```

#### 2. 使用限流注解

```java
@SentinelResource(value = "getUserById", blockHandler = "handleBlock")
@GetMapping("/{id}")
public R<User> getById(@PathVariable Long id) {
    return R.success(userService.getById(id));
}

// 限流后的降级方法
public R<User> handleBlock(Long id, BlockException ex) {
    return R.error(429, "请求过于频繁，请稍后再试");
}
```

### Redis 缓存使用

#### 配置说明

框架使用 **Spring Boot 4 原生 `spring.data.redis.*` 配置**（旧版 `spring.redis.*` 已废弃），开发者无需学习新的配置方式：

```yaml
spring:
  data:
    redis:
      host: localhost        # Redis 地址（原生配置）
      port: 6379             # Redis 端口（原生配置）
      password:              # Redis 密码（原生配置）
      database: 0            # Redis 数据库（原生配置）
      timeout: 10000ms       # 连接超时（原生配置）
```

Redisson 高级配置（可选，原生没有的功能）：

```yaml
thinkboot:
  redis:
    redisson:
      mode: single                    # single/cluster/sentinel
      connection-pool-size: 64        # 连接池大小
      connection-minimum-idle-size: 10 # 最小空闲连接
      timeout: 3000                   # 超时时间（毫秒）
      # 集群模式节点列表
      cluster:
        node-addresses:
          - redis://192.168.1.100:6379
          - redis://192.168.1.101:6379
```

#### 基本操作

```java
// 设置缓存（30分钟过期）
RedisUtils.set("user:1", userObject, 30, TimeUnit.MINUTES);

// 获取缓存
User user = (User) RedisUtils.get("user:1");

// 删除缓存
RedisUtils.delete("user:1");

// 判断是否存在
boolean exists = RedisUtils.hasKey("user:1");

// 设置过期时间
RedisUtils.expire("user:1", 1, TimeUnit.HOURS);
```

#### 分布式锁

```java
// 方式1：手动加锁解锁（waitTime/leaseTime 单位：毫秒）
boolean locked = DistributedLock.tryLock("lock:order:create", 3000, 10000);
try {
    if (locked) {
        // 执行业务逻辑
    }
} finally {
    DistributedLock.unlock("lock:order:create");
}

// 方式2：函数式API（推荐，自动加锁/解锁）
String result = DistributedLock.executeWithLock(
    "lock:order:create",
    3000,   // 等待时间（毫秒）
    10000,  // 锁持有时间（毫秒）
    () -> {
        // 执行业务逻辑
        return "success";
    }
);
```

### RabbitMQ 消息队列

框架集成了 RabbitMQ 消息队列，**自动配置，开箱即用**。开发者只需关注业务逻辑（发送消息和消费消息），其他全部由框架自动处理。

#### 1. 引入依赖

在你的项目中添加 RabbitMQ 模块依赖：

```xml
<dependency>
    <groupId>com.thinkboot</groupId>
    <artifactId>think-boot-mq-rabbitmq</artifactId>
</dependency>
```

#### 2. 配置 application.yml

```yaml
spring:
  rabbitmq:
    host: localhost          # RabbitMQ 地址
    port: 5672               # RabbitMQ 端口
    username: guest          # 用户名
    password: guest          # 密码
    virtual-host: /          # 虚拟主机

thinkboot:
  mq:
    rabbitmq:
      enable: true                              # 启用 RabbitMQ
      exchange: thinkboot.default.exchange      # 默认交换机名称
      queue-prefix: thinkboot.                  # 队列前缀（自动创建的队列会使用此前缀）
```

#### 3. 自动配置说明

**框架自动完成以下配置，开发者无需关心**：

- ✅ 自动创建 DirectExchange（默认交换机）
- ✅ 自动创建默认队列（带死信队列配置）
- ✅ 自动创建队列绑定关系
- ✅ 自动配置 JSON 序列化器
- ✅ 自动配置 RabbitTemplate

**开发者只需要做两件事**：
1. 注入 `RabbitMessageSender` 发送消息
2. 使用 `@RabbitListener` 消费消息

#### 4. 发送消息（生产者）

注入 `RabbitMessageSender` 即可发送消息，**消息对象会自动序列化为 JSON**：

```java
import com.thinkboot.mq.rabbitmq.core.RabbitMessageSender;
import org.springframework.stereotype.Service;

@Service
public class OrderService {
    
    @Autowired
    private RabbitMessageSender messageSender;
    
    // 发送普通消息
    public void createOrder(Order order) {
        // 1. 创建订单（你的业务逻辑）
        saveOrder(order);
        
        // 2. 发送消息（框架自动序列化）
        messageSender.send("order.created", order);
    }
    
    // 发送延迟消息（30分钟后超时取消）
    public void sendTimeoutMessage(Order order) {
        messageSender.sendDelay(
            "order.timeout", 
            order, 
            30 * 60 * 1000  // 30分钟，单位毫秒
        );
    }
    
    // 发送到自定义交换机
    public void sendToCustom(String exchange, String routingKey, Object data) {
        messageSender.send(exchange, routingKey, data);
    }
}
```

#### 5. 消费消息（消费者）

使用 Spring 原生 `@RabbitListener` 注解，**框架自动反序列化为 Java 对象**：

```java
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class OrderMessageConsumer {
    
    // 消费订单创建消息
    @RabbitListener(queues = "thinkboot.order.created")
    public void handleOrderCreated(Order order) {
        log.info("收到订单创建消息: {}", order);
        // 处理订单创建后的业务逻辑（如发送通知、更新库存等）
    }
    
    // 消费订单超时消息
    @RabbitListener(queues = "thinkboot.order.timeout")
    public void handleOrderTimeout(Order order) {
        log.info("收到订单超时消息: {}", order);
        // 处理订单超时取消业务逻辑
    }
}
```

#### 6. 配置项说明

| 配置项 | 默认值 | 说明 |
|--------|--------|------|
| `thinkboot.mq.rabbitmq.enable` | false | 是否启用 RabbitMQ |
| `thinkboot.mq.rabbitmq.exchange` | thinkboot.default.exchange | 默认交换机名称 |
| `thinkboot.mq.rabbitmq.queue-prefix` | thinkboot. | 队列前缀 |

#### 7. 完整使用流程

```
1. 引入依赖 → think-boot-mq-rabbitmq
2. 配置连接 → spring.rabbitmq.*
3. 启用功能 → thinkboot.mq.rabbitmq.enable: true
4. 发送消息 → @Autowired + messageSender.send()
5. 消费消息 → @RabbitListener + 处理方法
```

**总结：开发者只需关注第 4 步和第 5 步的业务逻辑，其他全部自动配置！**

### RocketMQ 消息队列

框架集成了 RocketMQ 消息队列，**自动配置，开箱即用**。支持普通消息、Tag/Key、顺序、延迟、异步/单向/请求应答与事务消息。事务消息通过 `RocketMessageSender.sendMessageInTransaction(...)` 发送，**使用方需自行注册 `RocketMQLocalTransactionListener`** 实现本地事务与回查；生产者参数使用 `rocketmq.producer.*` 原生配置。

#### 1. 引入依赖

在你的项目中添加 RocketMQ 模块依赖：

```xml
<dependency>
    <groupId>com.thinkboot</groupId>
    <artifactId>think-boot-mq-rocketmq</artifactId>
</dependency>
```

#### 2. 配置 application.yml

```yaml
# RocketMQ 连接配置（使用原生配置）
rocketmq:
  name-server: 127.0.0.1:9876    # NameServer 地址
  producer:
    group: your-producer-group   # 生产者组名称

thinkboot:
  mq:
    rocketmq:
      enable: true                                    # 启用 RocketMQ
      producer-group: your-producer-group             # 生产者组名称
      send-message-timeout: 3000                      # 发送超时（毫秒）
      retry-times-when-send-failed: 2                 # 同步发送失败重试次数
      max-message-size: 4194304                       # 最大消息大小（字节，默认4MB）
      # 延迟消息配置（框架增强）
      delay-message:
        enabled: true
        default-delay-level: 3                        # 默认延迟级别（1-18，对应不同延迟时间）
```

#### 3. 自动配置说明

**框架自动完成以下配置，开发者无需关心**：

- ✅ 自动配置 RocketMQTemplate
- ✅ 自动配置生产者（Producer）
- ✅ 自动配置 JSON 序列化器
- ✅ 自动注册消费者监听器

**开发者只需要做两件事**：
1. 注入 `RocketMessageSender` 发送消息
2. 使用 `@RocketMQMessageListener` 消费消息

#### 4. 发送消息（生产者）

注入 `RocketMessageSender` 即可发送消息，**消息对象会自动序列化为 JSON**：

```java
import com.thinkboot.mq.rocketmq.core.RocketMessageSender;
import org.springframework.stereotype.Service;

@Service
public class OrderService {
    
    private final RocketMessageSender sender;
    
    public OrderService(RocketMessageSender sender) {
        this.sender = sender;
    }
    
    // 发送普通消息
    public void createOrder(Order order) {
        saveOrder(order);
        sender.send("order-topic", order);
    }
    
    // 发送带 Tag 的消息
    public void sendWithTag(Order order) {
        sender.send("order-topic", order, "TagA");
    }
    
    // 发送顺序消息（保证同一订单的消息顺序消费）
    public void sendOrderly(Order order) {
        sender.sendOrderly("order-topic", order, String.valueOf(order.getId()));
    }
    
    // 发送延迟消息（延迟级别 1-18，对应不同延迟时间）
    // 级别3 = 10秒，级别4 = 30秒，级别5 = 1分钟，...
    public void sendDelay(Order order) {
        sender.sendDelay("delay-topic", order, 3);  // 10秒后消费
    }
    
    // 发送异步消息
    public void sendAsync(Order order) {
        sender.sendAsync("async-topic", order);
    }
    
    // 发送单向消息（不等待响应，适合日志收集等场景）
    public void sendOneway(String logData) {
        sender.sendOneway("log-topic", logData);
    }
}
```

#### 5. 消费消息（消费者）

使用 RocketMQ 原生 `@RocketMQMessageListener` 注解，**框架自动反序列化为 Java 对象**：

```java
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RocketMQMessageListener(
    topic = "order-topic",
    consumerGroup = "order-consumer-group"
)
public class OrderMessageConsumer implements RocketMQListener<Order> {
    
    @Override
    public void onMessage(Order order) {
        log.info("收到订单消息: {}", order);
    }
}
```

**消费带 Tag 的消息**：

```java
@Slf4j
@Component
@RocketMQMessageListener(
    topic = "order-topic",
    consumerGroup = "order-consumer-group",
    selectorExpression = "TagA || TagB"  // 只消费指定 Tag 的消息
)
public class OrderTagConsumer implements RocketMQListener<Order> {
    
    @Override
    public void onMessage(Order order) {
        log.info("收到指定 Tag 的订单消息: {}", order);
    }
}
```

**消费顺序消息**：

```java
@Slf4j
@Component
@RocketMQMessageListener(
    topic = "order-topic",
    consumerGroup = "order-orderly-consumer-group",
    consumeMode = ConsumeMode.ORDERLY  // 顺序消费
)
public class OrderOrderlyConsumer implements RocketMQListener<Order> {
    
    @Override
    public void onMessage(Order order) {
        log.info("按顺序收到订单消息: {}", order);
    }
}
```

#### 6. RocketMQ 延迟级别说明

RocketMQ 默认支持 18 个延迟级别（不支持自定义延迟时间）：

| 级别 | 延迟时间 | 级别 | 延迟时间 |
|------|----------|------|----------|
| 1 | 1秒 | 10 | 6分钟 |
| 2 | 5秒 | 11 | 7分钟 |
| 3 | 10秒 | 12 | 8分钟 |
| 4 | 30秒 | 13 | 9分钟 |
| 5 | 1分钟 | 14 | 10分钟 |
| 6 | 2分钟 | 15 | 20分钟 |
| 7 | 3分钟 | 16 | 30分钟 |
| 8 | 4分钟 | 17 | 1小时 |
| 9 | 5分钟 | 18 | 2小时 |

#### 7. 配置项说明

| 配置项 | 默认值 | 说明 |
|--------|--------|------|
| `rocketmq.name-server` | 必填 | NameServer 地址 |
| `rocketmq.producer.group` | 必填 | 生产者组名称 |
| `thinkboot.mq.rocketmq.enable` | false | 是否启用 RocketMQ |
| `thinkboot.mq.rocketmq.producer-group` | thinkboot_default_producer_group | 生产者组名称 |
| `thinkboot.mq.rocketmq.send-message-timeout` | 3000 | 发送超时（毫秒） |
| `thinkboot.mq.rocketmq.retry-times-when-send-failed` | 2 | 同步发送失败重试次数 |
| `thinkboot.mq.rocketmq.max-message-size` | 4194304 | 最大消息大小（字节） |

#### 8. 完整使用流程

```
1. 引入依赖 → think-boot-mq-rocketmq
2. 配置连接 → rocketmq.name-server、rocketmq.producer.group
3. 启用功能 → thinkboot.mq.rocketmq.enable: true
4. 发送消息 → @Autowired + sender.send()
5. 消费消息 → @RocketMQMessageListener + 实现 RocketMQListener
```

**总结：开发者只需关注第 4 步和第 5 步的业务逻辑，其他全部自动配置！**

### XSS 防护（可选）

框架内置 XSS 过滤器，可对**请求参数和请求头**中的 HTML 特殊字符自动转义（防存储型 XSS）。默认关闭，按需开启：

```yaml
thinkboot:
  core:
    xss-filter-enabled: true
```

**防护范围说明**：

- ✅ 覆盖：URL 查询参数、表单参数、请求头
- ⚠️ 不覆盖：JSON 请求体（`@RequestBody`）——JSON 中的富文本内容建议由前端渲染框架（React/Vue 默认转义）或输出编码防护

> **建议**：C 端应用若存在用户输入回显场景（如评论、昵称），开启此过滤器作为纵深防御的一层；富文本内容请在业务层做白名单过滤。

### 幂等性机制

框架提供 `@Idempotent` 注解，基于 Redis + Token 机制自动防止接口重复提交。

#### 1. 引入依赖

在你的项目中添加公共模块依赖（已包含幂等性功能）：

```xml
<dependency>
    <groupId>com.thinkboot</groupId>
    <artifactId>think-boot-common</artifactId>
</dependency>
```

#### 2. 前端获取 Token

前端在提交表单前，先调用接口获取幂等 Token：

```bash
GET /api/idempotent/token?key=create_order&ttl=300
Authorization: Bearer <access-token>
```

> `key` 必须与目标接口 `@Idempotent(key = "...")` 一致；`ttl` 为 Token 有效期（秒，1~3600），
> 默认取 `thinkboot.core.idempotent-token-ttl`（300）。
>
> **该端点默认需要登录**：`thinkboot.auth.jwt.skip-paths` 未放行它，未携带有效 Token 会返回
> HTTP 401。这样可避免未认证请求无限申请 Token 占满 Redis；请勿在未评估风险的情况下把它加入免认证白名单。

响应示例：
```json
{
  "code": 200,
  "message": "success",
  "data": "550e8400e29b41d4a716446655440000",
  "timestamp": 1700000000000
}
```

#### 3. 后端使用注解

在需要防重复提交的接口上添加 `@Idempotent` 注解，并在请求头中携带 Token：

```java
import com.thinkboot.common.idempotent.Idempotent;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    // 防止订单重复提交
    @Idempotent(key = "create_order", expire = 60, message = "订单正在处理中，请勿重复提交")
    @PostMapping
    public R<Order> createOrder(@RequestBody OrderDTO dto) {
        Order order = orderService.createOrder(dto);
        return R.success(order);
    }
}
```

前端请求示例：
```bash
POST /api/orders
X-Idempotent-Token: 550e8400e29b41d4a716446655440000
Content-Type: application/json

{"productId": 1, "quantity": 2}
```

#### 4. 注解参数说明

| 参数 | 类型 | 默认值 | 说明 |
|------|------|--------|------|
| key | String | "" | 业务键前缀，用于区分不同场景 |
| expire | long | 60 | 业务异常后的可重试窗口（秒），Token 有效期由获取接口控制 |
| message | String | "请勿重复提交" | 重复提交时的错误提示 |

#### 5. 工作原理

1. 前端**携带有效 access Token** 调用 `GET /api/idempotent/token?key=...&ttl=...` 获取幂等 Token（服务端用 `SETNX` 写入 Redis）
2. 前端携带 `X-Idempotent-Token` 请求头提交请求
3. 拦截器用与生成端同源的 `IdempotentKeys.build(key, token)` 计算键并原子删除：
   - 删除成功：放行请求
   - 删除失败（不存在 / 已过期 / Redis 返回 null）：返回 **HTTP 400 + 业务码 400**
4. 业务方法抛出异常时，Token 会在 `expire()` 窗口内放回 Redis 以便重试；正常返回（含 `R.error(...)`）不归还

#### 6. 配置项

```yaml
thinkboot:
  core:
    idempotent-enabled: true  # 是否启用幂等性机制（默认 true）
```

### Feign Fallback 防级联失败

框架提供 Fallback 示例，当服务调用失败时自动降级，防止级联雪崩。

#### 1. 使用 FallbackFactory（推荐）

```java
import com.thinkboot.feign.fallback.ExampleFeignFallbackFactory;

@FeignClient(
    name = "user-service",
    path = "/api/users",
    fallbackFactory = UserFeignFallbackFactory.class
)
public interface UserFeignClient {
    @GetMapping("/{id}")
    R<User> getUserById(@PathVariable Long id);
}

@Component
public class UserFeignFallbackFactory implements FallbackFactory<UserFeignClient> {
    private static final Logger log = LoggerFactory.getLogger(UserFeignFallbackFactory.class);

    @Override
    public UserFeignClient create(Throwable cause) {
        return new UserFeignClient() {
            @Override
            public R<User> getUserById(Long id) {
                log.error("getUserById fallback, id={}, error={}", id, cause.getMessage());
                return R.error(503, "用户服务暂时不可用");
            }
        };
    }
}
```

#### 2. 启用 Fallback 配置

在 `application.yml` 中启用 Fallback：

```yaml
spring:
  cloud:
    openfeign:
      circuitbreaker:
        enabled: true
```

#### 3. TraceId 自动传递

框架已配置 Feign 请求拦截器，自动传递以下请求头：
- `Authorization` - Token 认证
- `X-User-Id` - 用户 ID
- `X-Trace-Id` - 链路追踪 ID

### 响应缓存

框架基于 Spring Cache + Redis 提供声明式缓存。

#### 1. 基本使用

```java
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.CacheEvict;

@Service
public class ProductService {

    // 查询时缓存结果
    @Cacheable(value = "product", key = "#id", unless = "#result == null")
    public Product getById(Long id) {
        return productMapper.selectById(id);
    }

    // 更新时刷新缓存
    @CachePut(value = "product", key = "#product.id")
    public Product update(Product product) {
        productMapper.updateById(product);
        return product;
    }

    // 删除时清除缓存
    @CacheEvict(value = "product", key = "#id")
    public void delete(Long id) {
        productMapper.deleteById(id);
    }

    // 批量清除缓存
    @CacheEvict(value = "product", allEntries = true)
    public void clearCache() {
        // 清除 product 缓存下所有条目
    }
}
```

#### 2. 缓存注解说明

| 注解 | 作用 | 适用场景 |
|------|------|----------|
| @Cacheable | 先查缓存，没有则执行方法并缓存 | 查询接口 |
| @CachePut | 执行方法并更新缓存 | 更新接口 |
| @CacheEvict | 执行方法并清除缓存 | 删除接口 |

#### 3. 完整示例

参考 `think-boot-redis` 模块中的 [CacheExampleService](file:///G:/ThinkBootCloud/think-boot-redis/src/main/java/com/thinkboot/redis/example/CacheExampleService.java) 文件。

---

### 代码生成器

框架提供了独立的代码生成器模块 `think-boot-codegen`，可以基于数据库表自动生成 Entity、Mapper、Service、ServiceImpl、Controller 等 CRUD 代码。

#### 1. 引入依赖

在你的项目中添加代码生成器模块依赖：

```xml
<dependency>
    <groupId>com.thinkboot</groupId>
    <artifactId>think-boot-codegen</artifactId>
</dependency>
```

#### 2. 使用代码生成器

创建代码生成器类并运行：

```java
package com.yourcompany.yourproject;

import com.baomidou.mybatisplus.annotation.IdType;
import com.thinkboot.codegen.ThinkBootCodeGenerator;

public class CodeGenerator {

    public static void main(String[] args) {
        ThinkBootCodeGenerator generator = new ThinkBootCodeGenerator();
        
        generator.url("jdbc:mysql://localhost:3306/your_db?useUnicode=true&characterEncoding=utf-8&serverTimezone=Asia/Shanghai")
                .username("root")
                .password("your_password")
                .tableName("tb_user", "tb_order")
                .moduleName("system")
                .author("YourName")
                .outputPath("D:/project/your-project/src/main/java")
                .parentPackage("com.yourcompany")
                .useBaseEntity(true)
                .useLogicDelete(true)
                .logicDeleteField("deleted")
                .idType(IdType.ASSIGN_ID)
                .ignoreTablePrefix("tb_")
                .generate();
    }
}
```

#### 3. 生成结果

运行后会自动生成以下文件：

```
src/main/java/com/yourcompany/system/
├── domain/entity/
│   ├── User.java
│   └── Order.java
├── mapper/
│   ├── UserMapper.java
│   ├── OrderMapper.java
│   └── xml/
│       ├── UserMapper.xml
│       └── OrderMapper.xml
├── service/
│   ├── UserService.java
│   └── OrderService.java
├── service/impl/
│   ├── UserServiceImpl.java
│   └── OrderServiceImpl.java
└── controller/
    ├── UserController.java
    └── OrderController.java
```

#### 4. 常用配置项

| 配置项 | 说明 | 默认值 |
|--------|------|--------|
| url | 数据库连接URL | jdbc:mysql://localhost:3306/thinkboot |
| username | 数据库用户名 | root |
| password | 数据库密码 | root |
| tableName | 要生成的表名（支持多个） | 必填 |
| moduleName | 模块名称（如system、order） | 空 |
| author | 作者名 | thinkboot |
| outputPath | 代码输出路径 | 当前目录/src/main/java |
| parentPackage | 父包名 | com.thinkboot |
| useBaseEntity | 是否继承BaseEntity | true |
| useLogicDelete | 是否启用逻辑删除 | true |
| ignoreTablePrefix | 忽略的表前缀 | tb_ |
| idType | 主键类型 | ASSIGN_ID |

#### 5. 选择性生成

可以通过 `disable*` 方法控制生成哪些文件：

```java
generator.tableName("tb_user")
         .disableController()
         .disableService()
         .disableServiceImpl()
         .generate();
```

> **提示：** 生成代码后，请根据实际业务需求调整生成的代码，尤其是Controller中的接口逻辑。

---

## 🔧 完整配置参考

```yaml
server:
  port: 8080

spring:
  application:
    name: your-service-name

  # 数据库
  datasource:
    type: com.alibaba.druid.pool.DruidDataSource
    driver-class-name: com.mysql.cj.jdbc.Driver
    url: jdbc:mysql://localhost:3306/your_db?useUnicode=true&characterEncoding=utf-8&useSSL=false&serverTimezone=Asia/Shanghai
    username: root
    password: your_password
    druid:
      initial-size: 5
      min-idle: 5
      max-active: 20
      max-wait: 60000

  # Redis（使用原生配置）
  data:
    redis:
      host: localhost
      port: 6379
      password:
      database: 0
      timeout: 10000ms
      # 哨兵模式配置（如需使用哨兵）
      # sentinel:
      #   master: mymaster
      #   nodes: 192.168.1.100:26379,192.168.1.101:26379,192.168.1.102:26379

  # Nacos（微服务场景）
  cloud:
    nacos:
      discovery:
        server-addr: localhost:8848
        namespace: dev
      config:
        server-addr: localhost:8848
        namespace: dev
        file-extension: yml
    
    # Sentinel（使用原生配置）
    alibaba:
      sentinel:
        transport:
          dashboard: localhost:8080
        eager: true

# MyBatis-Plus
mybatis-plus:
  mapper-locations: classpath*:mapper/**/*.xml
  type-aliases-package: com.yourcompany.yourproject.model.entity
  configuration:
    map-underscore-to-camel-case: true
    cache-enabled: false
  global-config:
    db-config:
      id-type: ASSIGN_ID
      logic-delete-field: deleted
      logic-delete-value: 1
      logic-not-delete-value: 0

# Knife4j API文档
knife4j:
  enable: true
  openapi:
    title: Your Project API
    description: API 文档
    version: 1.0.0

# ThinkBoot 框架配置（v1.0.0：与代码实现一致）
spring:
  # Redis 基础配置：Spring Boot 4 原生前缀
  data:
    redis:
      host: localhost
      port: 6379
      password:
      database: 0
  # 上传大小限制使用原生配置：spring.servlet.multipart.max-file-size

  cloud:
    alibaba:
      sentinel:
        transport:
          dashboard: localhost:8080
        eager: true

thinkboot:
  core:
    enable-cors: true
    cors-allowed-origins: ["*"]
    enable-trace-id: true
    xss-filter-enabled: false
    idempotent-enabled: true
    idempotent-token-ttl: 300        # 幂等 Token 默认有效期（秒）

  auth:
    jwt:
      # auth / gateway / example 三处统一由 JWT_SECRET 注入
      secret: ${JWT_SECRET:dGhpbmstYm9vdC1jbG91ZC1qd3Qtc2VjcmV0LWtleS1tdXN0LWJlLWF0LWxlYXN0LTI1Ni1iaXRz}
      expiration: 7200000
      refresh-expiration: 604800000
      skip-paths:
        - /api/auth/login
        - /api/auth/register
        - /doc.html
        - /webjars/**
        - /swagger-resources/**
        - /v3/api-docs/**

  redis:
    redisson:
      mode: single                    # single/cluster/sentinel
      # cluster/sentinel 模式的节点列表
      # node-addresses:
      #   - redis://192.168.1.100:6379
      connection-pool-size: 64
      connection-minimum-idle-size: 10
      timeout: 3000

  sentinel:
    enabled: true                     # 统一 429 限流/降级响应开关
```

---

## 💾 数据源配置

### 数据库支持与切换

框架默认面向 **MySQL 8.0+**，MySQL 用户零配置即可使用。分页方言由
`DbTypeResolver` 按 `spring.datasource.url` 自动推断；底层 MyBatis-Plus 3.5.6 的
`DbType` 枚举覆盖 47 种数据库（含 PostgreSQL、Oracle、SQL Server、达梦 DM、人大金仓
KINGBASE_ES、OceanBase、openGauss、H2 等），因此**换库不需要修改框架代码**，只需三步：

1. **加驱动**：在业务项目 pom 中引入目标数据库 JDBC 驱动（父 POM 只管理了 MySQL 驱动版本）。
2. **改连接**：修改 `spring.datasource.driver-class-name` 与 `spring.datasource.url`（及账号密码）。
3. **建表**：执行对应方言脚本 —— `sql/init.sql`（MySQL）、`sql/init-postgresql.sql`（PostgreSQL）；
   其它数据库按该脚本转换 DDL。
   PostgreSQL 的完整连接配置可直接参考
   `think-boot-example/src/main/resources/datasource-examples/postgresql-example.yml`。

自动推断不符合预期时可显式指定：

```yaml
thinkboot:
  mybatis:
    db-type: POSTGRE_SQL   # MyBatis-Plus DbType 枚举名，优先级高于 URL 推断
```

| 数据库 | 分页方言 | 初始化脚本 | 状态 |
|---|---|---|---|
| MySQL 8.x | MYSQL（默认） | `sql/init.sql` | 开箱即用，已真机验证启动 |
| MariaDB | MARIADB | 沿用 MySQL 脚本 | 协议兼容，未实测 |
| PostgreSQL 12+ | POSTGRE_SQL | `sql/init-postgresql.sql` | 需加驱动 + 改连接；本机 18.6 已完成框架级真机实测 |
| Oracle / SQL Server | ORACLE / SQL_SERVER | 需自行转换 DDL | 需加驱动 + 改连接 |
| 达梦 / 人大金仓 / OceanBase / openGauss | DM / KINGBASE_ES / OCEAN_BASE / OPENGAUSS | 需自行转换 DDL | 需加驱动 + 改连接 |
| H2 / SQLite | H2 / SQLITE | 需自行转换 DDL | 需加驱动 + 改连接 |

> **真机实测（2026-12-12）**：本机 PostgreSQL **18.6** 新建独立测试库 `think_boot_example`，
> 执行 `sql/init-postgresql.sql`（13 列与实体一致、2 行示例数据）；临时 JDBC 驱动
> （42.7.4，置于系统临时目录、**未入仓库**）以外挂 classpath 方式启动 example，
> 日志确认 `MyBatis-Plus 分页方言: POSTGRE_SQL`（URL 自动推断生效，未设 `db-type`）；
> `GET /api/users/1`、`GET /api/users` 真实返回 PG 中的 admin 数据，
> 401 / 404 / `@IgnoreAuth` / 幂等 Token 契约全部正确，启动日志 0 个 ERROR。
> 驱动仍由使用方引入；MySQL 与 PostgreSQL 之外的数据库未做框架级实测。

> **代码生成器**：`ThinkBootCodeGenerator.url(...)` 换成目标库 URL 即按 URL 自动选择元数据查询方言；
> 少数驱动推断不准时可用 `.dbType("POSTGRE_SQL")` 显式覆盖，并把对应驱动加入 classpath。

> **Schema 一致性**：框架**不做**自动建表与表结构迁移（未引入 Flyway / Liquibase）。
> 升级实体字段时必须同步执行 DDL。真机冒烟曾出现 `sys_user` 缺 `avatar` 列导致
> `Unknown column 'avatar' in 'field list'`，请以 `sql/init.sql` 与 `BaseEntity` / `User`
> 的字段清单核对表结构。

> **多数据源 / 读写分离**：框架**未内置** `dynamic-datasource` 依赖，也没有 `@DS` 的 Java 实现；
> `datasource-examples/` 下只有参考配置，需使用方自行引入
> `dynamic-datasource-spring-boot4-starter:4.6.0` 并配置路由。
>
> **Oracle 等库的注意点**：示例里的 `spring.datasource.druid.validation-query: SELECT 1`
> 在 Oracle 上不合法，需改为 `SELECT 1 FROM DUAL`。主键使用 `IdType.ASSIGN_ID` 由应用生成雪花 ID，
> 各库都不需要自增列或序列；`deleted` 用整型字段表达逻辑删除，跨库通用。

框架默认使用**单数据源**配置（满足 90%+ 的项目需求）。

### 单数据源（默认）

在 `application.yml` 中配置即可：

```yaml
spring:
  datasource:
    type: com.alibaba.druid.pool.DruidDataSource
    driver-class-name: com.mysql.cj.jdbc.Driver
    url: jdbc:mysql://localhost:3306/your_db
    username: root
    password: your_password
```

### 多数据源（读写分离）

框架提供了现成的示例配置文件，位于：

```
think-boot-example/src/main/resources/datasource-examples/
├── single-datasource-example.yml      # 单数据源示例
├── multi-datasource-example.yml       # 读写分离示例
└── dynamic-datasource-example.yml     # 分库示例
```

**使用步骤：**

1. 在 `pom.xml` 中添加依赖：

```xml
<dependency>
    <groupId>com.baomidou</groupId>
    <artifactId>dynamic-datasource-spring-boot4-starter</artifactId>
    <version>4.6.0</version>
</dependency>
```

2. 将 `multi-datasource-example.yml` 中的配置复制到 `application.yml`

3. 在代码中使用 `@DS` 注解切换数据源：

```java
@Service
public class UserServiceImpl extends BaseServiceImpl<UserMapper, User> {
    
    // 默认使用主库（写操作）
    public void createUser(User user) {
        this.save(user);
    }
    
    // 使用从库（读操作）
    @DS("slave_1")
    public User getUserById(Long id) {
        return this.getById(id);
    }
}
```

### 分库配置（按业务分离）

参考 `dynamic-datasource-example.yml`，适用于用户库、订单库、日志库分离的场景：

```java
@Service
@DS("order_db")                    // 整个类使用订单库
public class OrderServiceImpl extends BaseServiceImpl<OrderMapper, Order> {
    public Order createOrder(Order order) {
        this.save(order);          // 使用 order_db
        return order;
    }
}
```

> **注意事项：**
> - 同一事务中只能使用一个数据源
> - 跨数据源无法使用本地事务，需要使用分布式事务（如 Seata）
> - 建议避免跨库事务，使用消息队列等方式异步处理

---

## 📋 部署模板

框架提供开箱即用的部署模板，位于 `templates/` 目录，开发者可按需复制到项目中使用。

### Docker Compose 一键部署

```bash
cd templates/docker
cp .env.example .env  # 修改环境变量
docker-compose up -d
```

包含服务：Nacos、MySQL、Redis、RabbitMQ、Gateway

### CI/CD 配置

- **GitHub Actions**: 复制 `templates/ci-cd/.github-workflows.yml` 到 `.github/workflows/`
- **GitLab CI**: 复制 `templates/ci-cd/gitlab-ci.yml` 到项目根目录

### Nginx 反向代理

复制 `templates/nginx/gateway.conf` 到 Nginx 配置目录，修改域名和 SSL 证书路径。

---

## 📝 项目结构建议

```
your-project/
├── src/main/java/com/yourcompany/yourproject/
│   ├── YourProjectApplication.java    # 启动类
│   ├── controller/                    # 控制器
│   │   ├── UserController.java
│   │   └── AuthController.java
│   ├── service/                       # 服务接口
│   │   ├── UserService.java
│   │   └── impl/                      # 服务实现
│   │       └── UserServiceImpl.java
│   ├── mapper/                        # 数据访问层
│   │   └── UserMapper.java
│   ├── model/
│   │   ├── entity/                    # 数据库实体
│   │   │   └── User.java
│   │   └── dto/                       # 数据传输对象
│   │       ├── LoginRequest.java
│   │       └── UserDTO.java
│   └── config/                        # 项目特定配置
│       └── YourConfig.java
└── src/main/resources/
    ├── application.yml                # 配置文件
    └── mapper/                        # XML Mapper（可选）
        └── UserMapper.xml
```

---

## 🐛 常见问题

### Q1: JWT密钥怎么生成？

**方式1：在线生成**
访问 https://www.base64encode.org/ ，输入任意字符串（至少32位），点击编码。

**方式2：代码生成**
```java
import cn.hutool.crypto.SecureUtil;
import cn.hutool.codec.Base64;

String key = SecureUtil.generateKey("HmacSHA256").toString();
String base64Key = Base64.encode(key.getBytes());
System.out.println(base64Key);
```

### Q2: 如何关闭某个接口的Token验证？

有两种方式：

**方式1**：在配置文件的 `skip-paths` 中添加路径：

```yaml
thinkboot:
  auth:
    jwt:
      skip-paths:
        - /api/users/public/**
```

**方式2**：在方法或类上添加 `@IgnoreAuth` 注解：

```java
@IgnoreAuth
@GetMapping("/public/info")
public R<String> publicInfo() {
    return R.success("这是公开信息");
}
```

### Q3: 如何自定义分页大小限制？

在请求中传递 `pageNo` 和 `pageSize` 参数，框架默认限制 pageSize 最大为 100：

```java
// 修改 PageRequest 中的默认限制
public class CustomPageRequest extends PageRequest {
    @Override
    public int getPageSize() {
        return pageSize < 1 ? 10 : (pageSize > 500 ? 500 : pageSize);
    }
}
```

### Q4: Gateway网关如何配置路由？

```yaml
spring:
  cloud:
    gateway:
      routes:
        - id: user-service
          uri: lb://user-service
          predicates:
            - Path=/api/users/**
        - id: order-service
          uri: lb://order-service
          predicates:
            - Path=/api/orders/**
```

### Q5: 如何获取当前登录用户信息？

```java
@GetMapping("/me")
public R<User> getCurrentUser() {
    String userId = UserContext.getCurrentUserId();
    User user = userService.getById(Long.valueOf(userId));
    return R.success(user);
}
```

### Q6: 微服务之间如何通信？

推荐使用 **OpenFeign**（已内置）：

1. 定义 `@FeignClient` 接口
2. 注入接口直接调用
3. **Token自动传递**，无需手动处理

### Q7: 如何自定义 Token 请求头？

默认使用 `Authorization: Bearer <token>`，如需自定义：

```yaml
thinkboot:
  auth:
    jwt:
      token-header: X-Token    # 自定义头名称
      token-prefix: ""          # 留空表示不用前缀
```

---

## 📄 开源协议

本项目采用 [MIT License](LICENSE) 开源协议。

**MIT 协议是最宽松的开源协议之一，意味着：**

- ✅ 完全免费使用
- ✅ 可自由修改源码
- ✅ 可自由分发
- ✅ 可自由商用
- ✅ 无需支付任何费用
- ✅ 无强制开源要求

**唯一要求：在软件副本中包含原始版权声明和许可声明即可。**

---

## 🤝 参与贡献

欢迎提交 Issue 和 Pull Request！

1. Fork 本仓库
2. 创建你的特性分支 (`git checkout -b feature/AmazingFeature`)
3. 提交你的改动 (`git commit -m 'Add some AmazingFeature'`)
4. 推送到分支 (`git push origin feature/AmazingFeature`)
5. 提交 Pull Request

---

## 📮 联系方式

- 项目地址：
  - GitHub: https://github.com/hongxinge/ThinkBootCloud
  - Gitee（国内镜像）: https://gitee.com/hongxinge/think-boot-cloud
- 问题反馈：
  - GitHub Issues: https://github.com/hongxinge/ThinkBootCloud/issues
  - Gitee Issues: https://gitee.com/hongxinge/think-boot-cloud/issues

---

> 本框架由虹芯格团队维护。团队产品：[虹芯格便民平台](https://www.hongxinge.com)（本地生活信息免费发布）。
