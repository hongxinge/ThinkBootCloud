package com.thinkboot.mybatis.config;

import com.baomidou.mybatisplus.annotation.DbType;

import java.util.Locale;

/**
 * 解析 MyBatis-Plus 分页方言。
 *
 * <p>优先级：显式配置 {@code thinkboot.mybatis.db-type} &gt; 从 JDBC URL 自动推断 &gt; 回退 MYSQL。
 * 自动推断让「换库只改 spring.datasource.url + 引入对应驱动」成为默认路径，
 * 不需要使用方额外学习框架私有配置项。</p>
 */
public final class DbTypeResolver {

    private DbTypeResolver() {
    }

    /**
     * @param configured 显式配置值，可为 null / 空串；非空时必须是 MyBatis-Plus DbType 枚举名
     * @param jdbcUrl    {@code spring.datasource.url}，可为 null / 空串
     * @return 解析后的数据库类型，永不为 null
     * @throws IllegalArgumentException 显式配置值不是合法 DbType 枚举名
     */
    public static DbType resolve(String configured, String jdbcUrl) {
        if (configured != null && !configured.isBlank()) {
            DbType explicit = parse(configured);
            if (explicit == null) {
                throw new IllegalArgumentException(
                        "不支持的 thinkboot.mybatis.db-type: " + configured
                                + "；请使用 MyBatis-Plus DbType 枚举名（如 MYSQL / POSTGRE_SQL / ORACLE / DM / KINGBASE_ES）");
            }
            return explicit;
        }
        DbType inferred = fromJdbcUrl(jdbcUrl);
        return inferred != null ? inferred : DbType.MYSQL;
    }

    /**
     * 按枚举名解析，兼容大小写、连字符与下划线两种写法（如 postgre-sql、POSTGRE_SQL）。
     *
     * @return 无法识别时返回 null，不抛异常
     */
    public static DbType parse(String name) {
        if (name == null || name.isBlank()) {
            return null;
        }
        String key = name.trim().toUpperCase(Locale.ROOT).replace('-', '_');
        try {
            return DbType.valueOf(key);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /**
     * 从 JDBC URL 前缀推断数据库类型。
     *
     * @return 无法识别时返回 null（由调用方决定是否回退并告警）
     */
    public static DbType fromJdbcUrl(String jdbcUrl) {
        if (jdbcUrl == null || jdbcUrl.isBlank()) {
            return null;
        }
        String url = jdbcUrl.toLowerCase(Locale.ROOT);
        if (url.startsWith("jdbc:mariadb")) {
            return DbType.MARIADB;
        }
        if (url.startsWith("jdbc:mysql") || url.startsWith("jdbc:tidb")) {
            return DbType.MYSQL;
        }
        if (url.startsWith("jdbc:postgresql") || url.startsWith("jdbc:pgsql")) {
            return DbType.POSTGRE_SQL;
        }
        if (url.startsWith("jdbc:oracle")) {
            return DbType.ORACLE;
        }
        if (url.startsWith("jdbc:sqlserver") || url.startsWith("jdbc:microsoft:sqlserver")) {
            return DbType.SQL_SERVER;
        }
        if (url.startsWith("jdbc:dm")) {
            return DbType.DM;
        }
        if (url.startsWith("jdbc:kingbase")) {
            return DbType.KINGBASE_ES;
        }
        if (url.startsWith("jdbc:oceanbase")) {
            return DbType.OCEAN_BASE;
        }
        if (url.startsWith("jdbc:opengauss")) {
            return DbType.OPENGAUSS;
        }
        if (url.startsWith("jdbc:gaussdb")) {
            return DbType.GAUSS;
        }
        if (url.startsWith("jdbc:highgo")) {
            return DbType.HIGH_GO;
        }
        if (url.startsWith("jdbc:oscar")) {
            return DbType.OSCAR;
        }
        if (url.startsWith("jdbc:gbase")) {
            return DbType.GBASE;
        }
        if (url.startsWith("jdbc:clickhouse")) {
            return DbType.CLICK_HOUSE;
        }
        if (url.startsWith("jdbc:h2")) {
            return DbType.H2;
        }
        if (url.startsWith("jdbc:sqlite")) {
            return DbType.SQLITE;
        }
        if (url.startsWith("jdbc:db2")) {
            return DbType.DB2;
        }
        return null;
    }
}
