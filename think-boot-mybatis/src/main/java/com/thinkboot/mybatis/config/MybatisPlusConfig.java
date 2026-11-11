package com.thinkboot.mybatis.config;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.OptimisticLockerInnerInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import lombok.extern.slf4j.Slf4j;
import org.apache.ibatis.reflection.MetaObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.LocalDateTime;

@Slf4j
@Configuration
public class MybatisPlusConfig {

    /**
     * 分页方言默认由 JDBC URL 自动推断，MySQL 用户无需任何配置；
     * URL 无法识别或推断结果不符合预期时，可用 {@code thinkboot.mybatis.db-type} 显式指定。
     */
    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor(
            @Value("${thinkboot.mybatis.db-type:}") String configuredDbType,
            @Value("${spring.datasource.url:}") String jdbcUrl) {
        DbType dbType = DbTypeResolver.resolve(configuredDbType, jdbcUrl);
        boolean fallback = (configuredDbType == null || configuredDbType.isBlank())
                && jdbcUrl != null && !jdbcUrl.isBlank()
                && DbTypeResolver.fromJdbcUrl(jdbcUrl) == null;
        if (fallback) {
            log.warn("无法从 JDBC URL 推断数据库类型，分页方言已回退 MYSQL；"
                    + "如使用其它数据库请显式配置 thinkboot.mybatis.db-type");
        }
        log.info("MyBatis-Plus 分页方言: {}", dbType);

        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();

        PaginationInnerInterceptor paginationInterceptor = new PaginationInnerInterceptor(dbType);
        paginationInterceptor.setMaxLimit(1000L);
        interceptor.addInnerInterceptor(paginationInterceptor);
        
        interceptor.addInnerInterceptor(new OptimisticLockerInnerInterceptor());
        
        return interceptor;
    }

    @Bean
    public MetaObjectHandler metaObjectHandler() {
        return new MetaObjectHandler() {
            @Override
            public void insertFill(MetaObject metaObject) {
                this.strictInsertFill(metaObject, "createTime", LocalDateTime.class, LocalDateTime.now());
                this.strictInsertFill(metaObject, "updateTime", LocalDateTime.class, LocalDateTime.now());
                this.strictInsertFill(metaObject, "createBy", String.class, getCurrentUser());
                this.strictInsertFill(metaObject, "updateBy", String.class, getCurrentUser());
            }

            @Override
            public void updateFill(MetaObject metaObject) {
                this.strictUpdateFill(metaObject, "updateTime", LocalDateTime.class, LocalDateTime.now());
                this.strictUpdateFill(metaObject, "updateBy", String.class, getCurrentUser());
            }

            private String getCurrentUser() {
                return "system";
            }
        };
    }
}
