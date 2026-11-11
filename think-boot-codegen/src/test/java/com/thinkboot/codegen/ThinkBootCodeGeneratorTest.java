package com.thinkboot.codegen;

import com.baomidou.mybatisplus.annotation.IdType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * ThinkBootCodeGenerator 纯单元测试。
 *
 * <p>仅测试 generate() 的「未设置表名即抛异常」安全分支、链式 setter 的返回值与字段写入、
 * 以及各配置默认值。字段均无 getter，统一用 ReflectionTestUtils.getField 读取断言。</p>
 *
 * <p>重要安全约束：一旦 tableNames 非空，generate() 会连接 MySQL 并写出文件，
 * 因此本测试类绝不编写「设置非空表名后调用 generate()」的用例。</p>
 */
class ThinkBootCodeGeneratorTest {

    private ThinkBootCodeGenerator generator;

    @BeforeEach
    void setUp() {
        generator = new ThinkBootCodeGenerator();
    }

    @Test
    void generate_未设置表名_抛出IllegalArgumentException() {
        // tableNames 默认为空数组，方法第一行即抛异常，不会连库或写文件
        assertThatThrownBy(() -> generator.generate())
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("请设置至少一个表名");
    }

    @Test
    void generate_显式空表名数组_同样抛出IllegalArgumentException() {
        ThinkBootCodeGenerator g = generator.tableName();

        assertThatThrownBy(g::generate)
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("请设置至少一个表名");
    }

    @Test
    void 链式setter_字符串参数_返回同一实例() {
        assertThat(generator.url("jdbc:mysql://localhost:3306/demo")).isSameAs(generator);
        assertThat(generator.username("admin")).isSameAs(generator);
        assertThat(generator.password("secret")).isSameAs(generator);
        assertThat(generator.moduleName("system")).isSameAs(generator);
        assertThat(generator.author("me")).isSameAs(generator);
        assertThat(generator.outputPath("/tmp/out")).isSameAs(generator);
        assertThat(generator.parentPackage("com.example")).isSameAs(generator);
        assertThat(generator.entityBaseClass("MyBaseEntity")).isSameAs(generator);
        assertThat(generator.logicDeleteField("isDeleted")).isSameAs(generator);
        assertThat(generator.templatePath("/templates")).isSameAs(generator);
    }

    @Test
    void 链式setter_布尔参数_返回同一实例() {
        assertThat(generator.enableSwagger(false)).isSameAs(generator);
        assertThat(generator.enableLombok(false)).isSameAs(generator);
        assertThat(generator.enableRestStyle(false)).isSameAs(generator);
        assertThat(generator.useBaseEntity(false)).isSameAs(generator);
        assertThat(generator.useLogicDelete(false)).isSameAs(generator);
    }

    @Test
    void 链式setter_数组与枚举参数_返回同一实例() {
        assertThat(generator.tableName("tb_user")).isSameAs(generator);
        assertThat(generator.ignoreTablePrefix("t_", "tb_")).isSameAs(generator);
        assertThat(generator.idType(IdType.AUTO)).isSameAs(generator);
    }

    @Test
    void disable系列_返回同一实例且对应开关置false() {
        assertThat(generator.disableEntity()).isSameAs(generator);
        assertThat(generator.disableMapper()).isSameAs(generator);
        assertThat(generator.disableService()).isSameAs(generator);
        assertThat(generator.disableServiceImpl()).isSameAs(generator);
        assertThat(generator.disableController()).isSameAs(generator);

        assertThat(ReflectionTestUtils.getField(generator, "enableEntityFile")).isEqualTo(false);
        assertThat(ReflectionTestUtils.getField(generator, "enableMapperFile")).isEqualTo(false);
        assertThat(ReflectionTestUtils.getField(generator, "enableServiceFile")).isEqualTo(false);
        assertThat(ReflectionTestUtils.getField(generator, "enableServiceImplFile")).isEqualTo(false);
        assertThat(ReflectionTestUtils.getField(generator, "enableControllerFile")).isEqualTo(false);
    }

    @Test
    void setter_修改后字段值可通过反射读取() {
        generator.username("admin")
                .password("pwd")
                .author("me")
                .parentPackage("com.example")
                .idType(IdType.AUTO)
                .logicDeleteField("isDeleted")
                .useBaseEntity(false);

        assertThat(ReflectionTestUtils.getField(generator, "username")).isEqualTo("admin");
        assertThat(ReflectionTestUtils.getField(generator, "password")).isEqualTo("pwd");
        assertThat(ReflectionTestUtils.getField(generator, "author")).isEqualTo("me");
        assertThat(ReflectionTestUtils.getField(generator, "parentPackage")).isEqualTo("com.example");
        assertThat(ReflectionTestUtils.getField(generator, "idType")).isEqualTo(IdType.AUTO);
        assertThat(ReflectionTestUtils.getField(generator, "logicDeleteField")).isEqualTo("isDeleted");
        assertThat(ReflectionTestUtils.getField(generator, "useBaseEntity")).isEqualTo(false);
    }

    @Test
    void 默认值_数据库连接相关字段() {
        assertThat((String) ReflectionTestUtils.getField(generator, "url"))
                .isEqualTo("jdbc:mysql://localhost:3306/thinkboot?useUnicode=true&characterEncoding=utf-8&serverTimezone=Asia/Shanghai");
        assertThat(ReflectionTestUtils.getField(generator, "username")).isEqualTo("root");
        assertThat(ReflectionTestUtils.getField(generator, "password")).isEqualTo("root");
    }

    @Test
    void 默认值_包与作者相关字段() {
        assertThat(ReflectionTestUtils.getField(generator, "parentPackage")).isEqualTo("com.thinkboot");
        assertThat(ReflectionTestUtils.getField(generator, "author")).isEqualTo("thinkboot");
        assertThat(ReflectionTestUtils.getField(generator, "moduleName")).isEqualTo("");
        assertThat(ReflectionTestUtils.getField(generator, "templatePath")).isEqualTo("");
    }

    @Test
    void 默认值_实体与逻辑删除相关字段() {
        assertThat(ReflectionTestUtils.getField(generator, "entityBaseClass")).isEqualTo("BaseEntity");
        assertThat(ReflectionTestUtils.getField(generator, "useBaseEntity")).isEqualTo(true);
        assertThat(ReflectionTestUtils.getField(generator, "useLogicDelete")).isEqualTo(true);
        assertThat(ReflectionTestUtils.getField(generator, "logicDeleteField")).isEqualTo("deleted");
        assertThat(ReflectionTestUtils.getField(generator, "idType")).isEqualTo(IdType.ASSIGN_ID);
    }

    @Test
    void 默认值_各类开关均为true() {
        assertThat(ReflectionTestUtils.getField(generator, "enableSwagger")).isEqualTo(true);
        assertThat(ReflectionTestUtils.getField(generator, "enableLombok")).isEqualTo(true);
        assertThat(ReflectionTestUtils.getField(generator, "enableRestStyle")).isEqualTo(true);
        assertThat(ReflectionTestUtils.getField(generator, "enableEntityFile")).isEqualTo(true);
        assertThat(ReflectionTestUtils.getField(generator, "enableMapperFile")).isEqualTo(true);
        assertThat(ReflectionTestUtils.getField(generator, "enableServiceFile")).isEqualTo(true);
        assertThat(ReflectionTestUtils.getField(generator, "enableServiceImplFile")).isEqualTo(true);
        assertThat(ReflectionTestUtils.getField(generator, "enableControllerFile")).isEqualTo(true);
    }

    @Test
    void 默认值_表名为空数组且忽略前缀为tb_() {
        assertThat((String[]) ReflectionTestUtils.getField(generator, "tableNames")).isEmpty();
        assertThat((String[]) ReflectionTestUtils.getField(generator, "ignoreTablePrefix"))
                .containsExactly("tb_");
    }

    @Test
    void 默认值_outputPath以指定后缀结尾() {
        // outputPath = System.getProperty("user.dir") + "/src/main/java"，
        // user.dir 随运行环境变化，因此只断言后缀，不做全等比较
        assertThat((String) ReflectionTestUtils.getField(generator, "outputPath"))
                .endsWith("/src/main/java");
    }

    // 无法覆盖点：generate() 在 tableNames 非空时会调用 FastAutoGenerator 连接 MySQL
    // 并写出文件（含各类 builder 策略配置），属于需要真实数据库/文件系统的集成路径，
    // 纯单元测试中绝不执行；链式 setter 与默认值已覆盖其全部入参与状态。
}
