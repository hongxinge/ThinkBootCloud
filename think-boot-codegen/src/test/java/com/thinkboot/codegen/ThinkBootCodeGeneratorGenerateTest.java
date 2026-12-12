package com.thinkboot.codegen;

import com.baomidou.mybatisplus.generator.FastAutoGenerator;
import com.baomidou.mybatisplus.generator.config.DataSourceConfig;
import com.baomidou.mybatisplus.generator.config.GlobalConfig;
import com.baomidou.mybatisplus.generator.config.PackageConfig;
import com.baomidou.mybatisplus.generator.config.StrategyConfig;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Answers;
import org.mockito.MockedStatic;

import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("代码生成器主体测试（静态 mock 拦截，绝不连库或写文件）")
class ThinkBootCodeGeneratorGenerateTest {

    /**
     * 让 FastAutoGenerator 的链式配置方法执行传入的 Consumer，
     * 从而覆盖 generate() 内的全部配置 lambda；execute() 留在 mock 上，不产生任何 IO。
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private void runGenerate(ThinkBootCodeGenerator generator) {
        FastAutoGenerator fake = mock(FastAutoGenerator.class);
        DataSourceConfig.Builder dataSource = mock(DataSourceConfig.Builder.class, Answers.RETURNS_DEEP_STUBS);
        GlobalConfig.Builder global = mock(GlobalConfig.Builder.class, Answers.RETURNS_DEEP_STUBS);
        PackageConfig.Builder pkg = mock(PackageConfig.Builder.class, Answers.RETURNS_DEEP_STUBS);
        StrategyConfig.Builder strategy = mock(StrategyConfig.Builder.class, Answers.RETURNS_DEEP_STUBS);

        when(fake.dataSourceConfig(any(Consumer.class))).thenAnswer(inv -> {
            ((Consumer) inv.getArgument(0)).accept(dataSource);
            return fake;
        });
        when(fake.globalConfig(any(Consumer.class))).thenAnswer(inv -> {
            ((Consumer) inv.getArgument(0)).accept(global);
            return fake;
        });
        when(fake.packageConfig(any(Consumer.class))).thenAnswer(inv -> {
            ((Consumer) inv.getArgument(0)).accept(pkg);
            return fake;
        });
        when(fake.strategyConfig(any(Consumer.class))).thenAnswer(inv -> {
            ((Consumer) inv.getArgument(0)).accept(strategy);
            return fake;
        });
        when(fake.templateEngine(any())).thenReturn(fake);

        try (MockedStatic<FastAutoGenerator> mocked = mockStatic(FastAutoGenerator.class)) {
            mocked.when(() -> FastAutoGenerator.create(anyString(), anyString(), anyString()))
                    .thenReturn(fake);
            generator.generate();
            mocked.verify(() -> FastAutoGenerator.create(anyString(), anyString(), anyString()));
        }
        verify(fake).execute();
    }

    @Test
    @DisplayName("默认配置下走完全部配置 lambda 并调用 execute")
    void generatesWithDefaultOptions() {
        runGenerate(new ThinkBootCodeGenerator().tableName("sys_user"));
    }

    @Test
    @DisplayName("关闭各类文件、基类与逻辑删除时走完所有条件分支")
    void generatesWithAllOptionalPartsDisabled() {
        runGenerate(new ThinkBootCodeGenerator()
                .tableName("sys_user", "sys_role")
                .moduleName("core")
                .dbType("POSTGRE_SQL")
                .useBaseEntity(false)
                .useLogicDelete(false)
                .disableEntity()
                .disableMapper()
                .disableService()
                .disableServiceImpl()
                .disableController());
    }

    @Test
    @DisplayName("未设表名时首行短路，不创建生成器")
    void rejectsEmptyTableNamesBeforeCreatingGenerator() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> new ThinkBootCodeGenerator().generate());

        assertThat(ex.getMessage()).contains("请设置至少一个表名");
    }
}
