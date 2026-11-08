# ThinkBootCloud Templates

提供开箱即用的部署模板和配置示例，开发者可按需复制到项目中使用。

## 模板列表

### 1. Docker Compose 部署模板
- `docker/docker-compose.yml` - 包含 Nacos、MySQL、Redis、RabbitMQ 完整环境
- `docker/.env.example` - 环境变量配置示例

### 2. CI/CD 模板
- `ci-cd/.github-workflows.yml` - GitHub Actions 构建和部署流程
- `ci-cd/gitlab-ci.yml` - GitLab CI/CD 配置

### 3. Maven Profile 模板
- `profiles/pom-profiles.xml` - 多环境 Maven Profile 配置

### 4. Nginx 配置模板
- `nginx/gateway.conf` - 网关反向代理配置

## 使用须知（v1.0.0 修订）

- 本目录文件均为**模板**，需复制到目标工程后使用；`profiles/pom-profiles.xml` 尚未合并进根 `pom.xml`。
- `docker/docker-compose.yml` 含 Nacos、MySQL、Redis、RabbitMQ 与 Gateway 五个服务，**不含 RocketMQ**，需要时自行补充。
- `docker/Dockerfile.service` 通过 `SERVER_PORT` 构建参数声明端口（默认 8080）；网关实际使用 9000，构建网关镜像时传入 `--build-arg SERVER_PORT=9000`。
- CI 模板统一执行 `mvn clean verify`，测试失败或 `jacoco:check` 覆盖率未达标即阻断流水线；覆盖率报告位于各模块 `target/site/jacoco/`。
- 项目构建要求 **JDK 17**（本机若存在多个 JDK，请显式设置 `JAVA_HOME`）。
