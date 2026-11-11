package com.thinkboot.codegen;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.generator.config.IDbQuery;
import com.baomidou.mybatisplus.generator.config.querys.ClickHouseQuery;
import com.baomidou.mybatisplus.generator.config.querys.DB2Query;
import com.baomidou.mybatisplus.generator.config.querys.DMQuery;
import com.baomidou.mybatisplus.generator.config.querys.FirebirdQuery;
import com.baomidou.mybatisplus.generator.config.querys.GaussQuery;
import com.baomidou.mybatisplus.generator.config.querys.GbaseQuery;
import com.baomidou.mybatisplus.generator.config.querys.H2Query;
import com.baomidou.mybatisplus.generator.config.querys.KingbaseESQuery;
import com.baomidou.mybatisplus.generator.config.querys.MariadbQuery;
import com.baomidou.mybatisplus.generator.config.querys.MySqlQuery;
import com.baomidou.mybatisplus.generator.config.querys.OracleQuery;
import com.baomidou.mybatisplus.generator.config.querys.OscarQuery;
import com.baomidou.mybatisplus.generator.config.querys.PostgreSqlQuery;
import com.baomidou.mybatisplus.generator.config.querys.SqlServerQuery;
import com.baomidou.mybatisplus.generator.config.querys.SqliteQuery;
import com.baomidou.mybatisplus.generator.config.querys.SybaseQuery;
import com.baomidou.mybatisplus.generator.config.querys.XuguQuery;
import com.thinkboot.mybatis.config.DbTypeResolver;

import java.util.Map;
import java.util.function.Supplier;

/**
 * 为代码生成器选择 MyBatis-Plus 内置的元数据查询方言。
 *
 * <p>生成器本身可按 JDBC URL 推断，但显式指定能避免少数驱动元数据不准的情况。
 * 未配置且 URL 无法识别时返回 null，交回生成器自行推断。</p>
 */
public final class DbQueryResolver {

    private static final Map<DbType, Supplier<IDbQuery>> QUERIES = Map.ofEntries(
            Map.entry(DbType.MYSQL, MySqlQuery::new),
            Map.entry(DbType.MARIADB, MariadbQuery::new),
            Map.entry(DbType.POSTGRE_SQL, PostgreSqlQuery::new),
            Map.entry(DbType.ORACLE, OracleQuery::new),
            Map.entry(DbType.ORACLE_12C, OracleQuery::new),
            Map.entry(DbType.SQL_SERVER, SqlServerQuery::new),
            Map.entry(DbType.SQL_SERVER2005, SqlServerQuery::new),
            Map.entry(DbType.DM, DMQuery::new),
            Map.entry(DbType.KINGBASE_ES, KingbaseESQuery::new),
            Map.entry(DbType.GAUSS, GaussQuery::new),
            Map.entry(DbType.OSCAR, OscarQuery::new),
            Map.entry(DbType.GBASE, GbaseQuery::new),
            Map.entry(DbType.CLICK_HOUSE, ClickHouseQuery::new),
            Map.entry(DbType.H2, H2Query::new),
            Map.entry(DbType.SQLITE, SqliteQuery::new),
            Map.entry(DbType.DB2, DB2Query::new),
            Map.entry(DbType.SYBASE, SybaseQuery::new),
            Map.entry(DbType.XU_GU, XuguQuery::new),
            Map.entry(DbType.FIREBIRD, FirebirdQuery::new));

    private DbQueryResolver() {
    }

    /**
     * @param configured 显式配置值，使用 MyBatis-Plus DbType 枚举名；可为空
     * @param jdbcUrl    JDBC URL，用于未显式配置时推断
     * @return 匹配的方言查询实现；无法识别且未显式配置时返回 null
     * @throws IllegalArgumentException 显式配置值不是合法 DbType 枚举名
     */
    public static IDbQuery resolve(String configured, String jdbcUrl) {
        boolean explicit = configured != null && !configured.isBlank();
        DbType dbType = explicit
                ? DbTypeResolver.parse(configured)
                : DbTypeResolver.fromJdbcUrl(jdbcUrl);
        if (explicit && dbType == null) {
            throw new IllegalArgumentException(
                    "不支持的代码生成器数据库类型: " + configured
                            + "；请使用 MyBatis-Plus DbType 枚举名");
        }
        if (dbType == null) {
            return null;
        }
        Supplier<IDbQuery> supplier = QUERIES.get(dbType);
        return supplier == null ? null : supplier.get();
    }
}
