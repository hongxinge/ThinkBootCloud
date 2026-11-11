package com.thinkboot.mybatis.config;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.InnerInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.OptimisticLockerInnerInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.apache.ibatis.reflection.SystemMetaObject;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * {@link MybatisPlusConfig} 纯单元测试：不启动 Spring 容器、不连数据库。
 *
 * <p>MyBatis-Plus 3.5.6 的 strictFill 会向 TableInfoHelper 取实体元数据，
 * 因此填充测试需先手动把测试实体注册进 TableInfoHelper（仅内存反射，无数据源）。</p>
 */
class MybatisPlusConfigTest {

    private final MybatisPlusConfig config = new MybatisPlusConfig();

    @BeforeAll
    static void registerEntityTableInfo() {
        // 避免在同一 JVM 内重复注册导致 ResultMap 冲突
        if (TableInfoHelper.getTableInfo(FillEntity.class) != null) {
            return;
        }
        MybatisConfiguration configuration = new MybatisConfiguration();
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(configuration, "");
        assistant.setCurrentNamespace(FillEntity.class.getName() + "Mapper");
        TableInfoHelper.initTableInfo(assistant, FillEntity.class);
    }

    @Test
    void interceptorContainsPaginationAndOptimisticLockerInOrder() {
        MybatisPlusInterceptor interceptor = config.mybatisPlusInterceptor("", "jdbc:mysql://localhost:3306/demo");

        List<InnerInterceptor> interceptors = interceptor.getInterceptors();
        assertThat(interceptors).hasSize(2);
        assertThat(interceptors.get(0)).isInstanceOf(PaginationInnerInterceptor.class);
        assertThat(interceptors.get(1)).isInstanceOf(OptimisticLockerInnerInterceptor.class);
    }

    @Test
    void paginationInterceptorUsesMySqlDialectAndMaxLimit() {
        MybatisPlusInterceptor interceptor = config.mybatisPlusInterceptor("", "jdbc:mysql://localhost:3306/demo");
        PaginationInnerInterceptor pagination = (PaginationInnerInterceptor) interceptor.getInterceptors().get(0);

        assertThat(pagination.getDbType()).isEqualTo(DbType.MYSQL);
        assertThat(pagination.getMaxLimit()).isEqualTo(1000L);
    }

    @Test
    void explicitPostgreSqlDbTypeIsAcceptedAndApplied() {
        // 显式配置覆盖 URL 推断，且不抛异常
        MybatisPlusInterceptor interceptor = config.mybatisPlusInterceptor("POSTGRE_SQL", "jdbc:mysql://localhost:3306/demo");
        PaginationInnerInterceptor pagination = (PaginationInnerInterceptor) interceptor.getInterceptors().get(0);

        assertThat(pagination.getDbType()).isEqualTo(DbType.POSTGRE_SQL);
    }

    @Test
    void unknownJdbcUrlFallsBackToMySql() {
        MybatisPlusInterceptor interceptor = config.mybatisPlusInterceptor("", "jdbc:vendor:xxx");
        PaginationInnerInterceptor pagination = (PaginationInnerInterceptor) interceptor.getInterceptors().get(0);

        assertThat(pagination.getDbType()).isEqualTo(DbType.MYSQL);
    }

    @Test
    void invalidDbTypeIsRejected() {
        assertThatThrownBy(() -> config.mybatisPlusInterceptor("not-a-db", "jdbc:mysql://localhost:3306/demo"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("thinkboot.mybatis.db-type");
    }

    @Test
    void interceptorIsNewInstancePerCall() {
        assertThat(config.mybatisPlusInterceptor("", ""))
                .isNotSameAs(config.mybatisPlusInterceptor("", ""));
    }

    @Test
    void metaObjectHandlerIsCreated() {
        MetaObjectHandler handler = config.metaObjectHandler();

        assertThat(handler).isNotNull().isInstanceOf(MetaObjectHandler.class);
        assertThat(config.metaObjectHandler()).isNotSameAs(handler);
    }

    @Test
    void insertFillSetsAllAuditFields() {
        FillEntity entity = new FillEntity();

        config.metaObjectHandler().insertFill(SystemMetaObject.forObject(entity));

        assertThat(entity.getCreateTime()).isNotNull().isInstanceOf(LocalDateTime.class);
        assertThat(entity.getUpdateTime()).isNotNull().isInstanceOf(LocalDateTime.class);
        assertThat(entity.getCreateBy()).isEqualTo("system");
        assertThat(entity.getUpdateBy()).isEqualTo("system");
    }

    @Test
    void insertFillDoesNotOverwriteExistingValues() {
        FillEntity entity = new FillEntity();
        LocalDateTime fixed = LocalDateTime.of(2020, 1, 1, 0, 0);
        entity.setCreateBy("alice");
        entity.setCreateTime(fixed);

        config.metaObjectHandler().insertFill(SystemMetaObject.forObject(entity));

        assertThat(entity.getCreateBy()).isEqualTo("alice");
        assertThat(entity.getCreateTime()).isEqualTo(fixed);
        assertThat(entity.getUpdateBy()).isEqualTo("system");
        assertThat(entity.getUpdateTime()).isNotNull();
    }

    @Test
    void updateFillOnlyTouchesUpdateFields() {
        FillEntity entity = new FillEntity();

        config.metaObjectHandler().updateFill(SystemMetaObject.forObject(entity));

        assertThat(entity.getUpdateTime()).isNotNull().isInstanceOf(LocalDateTime.class);
        assertThat(entity.getUpdateBy()).isEqualTo("system");
        assertThat(entity.getCreateTime()).isNull();
        assertThat(entity.getCreateBy()).isNull();
    }

    /** 字段与 BaseEntity 一致，供 strictFill 按 @TableField(fill=...) 策略填充。 */
    @TableName("fill_test_entity")
    public static class FillEntity {

        @TableId(type = IdType.ASSIGN_ID)
        private Long id;

        @TableField(fill = FieldFill.INSERT)
        private LocalDateTime createTime;

        @TableField(fill = FieldFill.INSERT_UPDATE)
        private LocalDateTime updateTime;

        @TableField(fill = FieldFill.INSERT)
        private String createBy;

        @TableField(fill = FieldFill.INSERT_UPDATE)
        private String updateBy;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public LocalDateTime getCreateTime() { return createTime; }
        public void setCreateTime(LocalDateTime createTime) { this.createTime = createTime; }
        public LocalDateTime getUpdateTime() { return updateTime; }
        public void setUpdateTime(LocalDateTime updateTime) { this.updateTime = updateTime; }
        public String getCreateBy() { return createBy; }
        public void setCreateBy(String createBy) { this.createBy = createBy; }
        public String getUpdateBy() { return updateBy; }
        public void setUpdateBy(String updateBy) { this.updateBy = updateBy; }
    }
}
