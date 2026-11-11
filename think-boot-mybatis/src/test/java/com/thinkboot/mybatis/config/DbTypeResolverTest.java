package com.thinkboot.mybatis.config;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DbTypeResolverTest {

    @ParameterizedTest
    @CsvSource({
            "jdbc:mysql://localhost:3306/demo, MYSQL",
            "jdbc:mariadb://localhost:3306/demo, MARIADB",
            "jdbc:postgresql://localhost:5432/demo, POSTGRE_SQL",
            "jdbc:oracle:thin:@localhost:1521:orcl, ORACLE",
            "jdbc:sqlserver://localhost:1433;databaseName=demo, SQL_SERVER",
            "jdbc:dm://localhost:5236/demo, DM",
            "jdbc:kingbase8://localhost:54321/demo, KINGBASE_ES",
            "jdbc:oceanbase://localhost:2881/demo, OCEAN_BASE",
            "jdbc:opengauss://localhost:5432/demo, OPENGAUSS",
            "jdbc:gaussdb://localhost:5432/demo, GAUSS",
            "jdbc:highgo://localhost:5866/demo, HIGH_GO",
            "jdbc:oscar://localhost:2003/demo, OSCAR",
            "jdbc:gbase://localhost:5258/demo, GBASE",
            "jdbc:clickhouse://localhost:8123/demo, CLICK_HOUSE",
            "jdbc:h2:mem:demo, H2",
            "jdbc:sqlite:demo.db, SQLITE",
            "jdbc:db2://localhost:50000/demo, DB2"
    })
    void infersDbTypeFromJdbcUrl(String url, String expected) {
        assertThat(DbTypeResolver.fromJdbcUrl(url)).isEqualTo(DbType.valueOf(expected));
        assertThat(DbTypeResolver.resolve("", url)).isEqualTo(DbType.valueOf(expected));
    }

    @Test
    void explicitConfigurationWinsOverUrlInference() {
        assertThat(DbTypeResolver.resolve("POSTGRE_SQL", "jdbc:mysql://localhost:3306/demo"))
                .isEqualTo(DbType.POSTGRE_SQL);
        assertThat(DbTypeResolver.resolve("oracle", "jdbc:mysql://localhost:3306/demo"))
                .isEqualTo(DbType.ORACLE);
        assertThat(DbTypeResolver.resolve("postgre-sql", "jdbc:mysql://localhost:3306/demo"))
                .isEqualTo(DbType.POSTGRE_SQL);
    }

    @Test
    void unknownUrlFallsBackToMysql() {
        assertThat(DbTypeResolver.fromJdbcUrl("jdbc:vendor:xxx")).isNull();
        assertThat(DbTypeResolver.fromJdbcUrl("")).isNull();
        assertThat(DbTypeResolver.fromJdbcUrl(null)).isNull();
        assertThat(DbTypeResolver.resolve(null, "jdbc:vendor:xxx")).isEqualTo(DbType.MYSQL);
        assertThat(DbTypeResolver.resolve("", "")).isEqualTo(DbType.MYSQL);
        assertThat(DbTypeResolver.resolve(null, null)).isEqualTo(DbType.MYSQL);
    }

    @Test
    void invalidExplicitConfigurationIsRejected() {
        assertThatThrownBy(() -> DbTypeResolver.resolve("not-a-db", "jdbc:mysql://localhost:3306/demo"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("thinkboot.mybatis.db-type");
        assertThat(DbTypeResolver.parse("not-a-db")).isNull();
        assertThat(DbTypeResolver.parse(null)).isNull();
    }

    @Test
    void interceptorUsesConfiguredDbType() {
        MybatisPlusInterceptor interceptor = new MybatisPlusConfig()
                .mybatisPlusInterceptor("POSTGRE_SQL", "jdbc:mysql://localhost:3306/demo");
        assertThat(interceptor.getInterceptors()).hasSize(2);
        assertThat(interceptor.getInterceptors().get(0))
                .isInstanceOf(PaginationInnerInterceptor.class);

        PaginationInnerInterceptor pagination =
                (PaginationInnerInterceptor) interceptor.getInterceptors().get(0);
        assertThat(pagination.getDbType()).isEqualTo(DbType.POSTGRE_SQL);
        assertThat(pagination.getMaxLimit()).isEqualTo(1000L);
    }
}
