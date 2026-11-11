package com.thinkboot.mybatis.base;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * {@link BaseEntity} 的注解声明与 getter/setter 往返测试。
 * BaseEntity 是抽象类，用具体子类实例化。
 */
class BaseEntityTest {

    static class TestEntity extends BaseEntity {
    }

    private static Field field(String name) throws NoSuchFieldException {
        return BaseEntity.class.getDeclaredField(name);
    }

    private static void assertFill(String fieldName, FieldFill expected) throws NoSuchFieldException {
        TableField tableField = field(fieldName).getAnnotation(TableField.class);

        assertThat(tableField).isNotNull();
        assertThat(tableField.fill()).isEqualTo(expected);
    }

    @Test
    void idUsesAssignIdStrategy() throws NoSuchFieldException {
        TableId tableId = field("id").getAnnotation(TableId.class);

        assertThat(tableId).isNotNull();
        assertThat(tableId.type()).isEqualTo(IdType.ASSIGN_ID);
    }

    @Test
    void createTimeIsInsertFill() throws NoSuchFieldException {
        assertFill("createTime", FieldFill.INSERT);
    }

    @Test
    void updateTimeIsInsertUpdateFill() throws NoSuchFieldException {
        assertFill("updateTime", FieldFill.INSERT_UPDATE);
    }

    @Test
    void createByIsInsertFill() throws NoSuchFieldException {
        assertFill("createBy", FieldFill.INSERT);
    }

    @Test
    void updateByIsInsertUpdateFill() throws NoSuchFieldException {
        assertFill("updateBy", FieldFill.INSERT_UPDATE);
    }

    @Test
    void deletedIsLogicDeleteAndInsertFill() throws NoSuchFieldException {
        Field deleted = field("deleted");

        assertThat(deleted.getAnnotation(TableLogic.class)).isNotNull();
        assertThat(deleted.getAnnotation(TableField.class).fill()).isEqualTo(FieldFill.INSERT);
    }

    @Test
    void gettersAndSettersRoundTrip() {
        TestEntity entity = new TestEntity();
        LocalDateTime now = LocalDateTime.of(2024, 1, 2, 3, 4, 5);

        entity.setId(42L);
        entity.setCreateTime(now);
        entity.setUpdateTime(now.plusMinutes(1));
        entity.setCreateBy("creator");
        entity.setUpdateBy("updater");
        entity.setDeleted(0);

        assertThat(entity.getId()).isEqualTo(42L);
        assertThat(entity.getCreateTime()).isEqualTo(now);
        assertThat(entity.getUpdateTime()).isEqualTo(now.plusMinutes(1));
        assertThat(entity.getCreateBy()).isEqualTo("creator");
        assertThat(entity.getUpdateBy()).isEqualTo("updater");
        assertThat(entity.getDeleted()).isEqualTo(0);
    }

    @Test
    void entityIsSerializable() {
        assertThat(java.io.Serializable.class.isAssignableFrom(BaseEntity.class)).isTrue();
        assertThat(new TestEntity()).isInstanceOf(BaseEntity.class);
    }
}
