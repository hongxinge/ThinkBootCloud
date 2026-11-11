package com.thinkboot.codegen;

import com.baomidou.mybatisplus.generator.config.querys.DMQuery;
import com.baomidou.mybatisplus.generator.config.querys.H2Query;
import com.baomidou.mybatisplus.generator.config.querys.KingbaseESQuery;
import com.baomidou.mybatisplus.generator.config.querys.MySqlQuery;
import com.baomidou.mybatisplus.generator.config.querys.OracleQuery;
import com.baomidou.mybatisplus.generator.config.querys.PostgreSqlQuery;
import com.baomidou.mybatisplus.generator.config.querys.SqlServerQuery;
import com.baomidou.mybatisplus.generator.config.querys.SqliteQuery;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DbQueryResolverTest {

    @ParameterizedTest
    @CsvSource({
            "jdbc:mysql://localhost:3306/demo, com.baomidou.mybatisplus.generator.config.querys.MySqlQuery",
            "jdbc:postgresql://localhost:5432/demo, com.baomidou.mybatisplus.generator.config.querys.PostgreSqlQuery",
            "jdbc:oracle:thin:@localhost:1521:orcl, com.baomidou.mybatisplus.generator.config.querys.OracleQuery",
            "jdbc:sqlserver://localhost:1433, com.baomidou.mybatisplus.generator.config.querys.SqlServerQuery",
            "jdbc:dm://localhost:5236/demo, com.baomidou.mybatisplus.generator.config.querys.DMQuery",
            "jdbc:kingbase8://localhost:54321/demo, com.baomidou.mybatisplus.generator.config.querys.KingbaseESQuery",
            "jdbc:h2:mem:demo, com.baomidou.mybatisplus.generator.config.querys.H2Query",
            "jdbc:sqlite:demo.db, com.baomidou.mybatisplus.generator.config.querys.SqliteQuery"
    })
    void infersQueryFromJdbcUrl(String url, String expectedClassName) throws Exception {
        assertThat(DbQueryResolver.resolve("", url)).isInstanceOf(Class.forName(expectedClassName));
    }

    @Test
    void explicitDbTypeWinsOverUrl() {
        assertThat(DbQueryResolver.resolve("MYSQL", "jdbc:postgresql://localhost:5432/demo"))
                .isInstanceOf(MySqlQuery.class);
        assertThat(DbQueryResolver.resolve("postgre-sql", "jdbc:mysql://localhost:3306/demo"))
                .isInstanceOf(PostgreSqlQuery.class);
        assertThat(DbQueryResolver.resolve("oracle", "jdbc:mysql://localhost:3306/demo"))
                .isInstanceOf(OracleQuery.class);
    }

    @Test
    void unknownUrlReturnsNullSoGeneratorCanInferItself() {
        assertThat(DbQueryResolver.resolve("", "jdbc:vendor:xxx")).isNull();
        assertThat(DbQueryResolver.resolve("", "")).isNull();
        assertThat(DbQueryResolver.resolve(null, null)).isNull();
    }

    @Test
    void unsupportedDbTypeFallsBackToGeneratorInference() {
        // DbType 合法但没有内置 Query 映射时，交回生成器自动推断，避免阻断启动
        assertThat(DbQueryResolver.resolve("OCEAN_BASE", "jdbc:oceanbase://localhost:2881/demo"))
                .isNull();
    }

    @Test
    void invalidExplicitDbTypeIsRejected() {
        assertThatThrownBy(() -> DbQueryResolver.resolve("not-a-db", "jdbc:mysql://localhost:3306/demo"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("代码生成器数据库类型");
    }

    @Test
    void knownQueryClassesAreWired() {
        assertThat(DbQueryResolver.resolve("DM", "")).isInstanceOf(DMQuery.class);
        assertThat(DbQueryResolver.resolve("KINGBASE_ES", "")).isInstanceOf(KingbaseESQuery.class);
        assertThat(DbQueryResolver.resolve("SQL_SERVER", "")).isInstanceOf(SqlServerQuery.class);
        assertThat(DbQueryResolver.resolve("H2", "")).isInstanceOf(H2Query.class);
        assertThat(DbQueryResolver.resolve("SQLITE", "")).isInstanceOf(SqliteQuery.class);
    }
}
