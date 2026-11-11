package com.thinkboot.mybatis.util;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.thinkboot.common.result.PageResponse;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * {@link PageUtils} 纯单元测试，不访问数据库。
 */
class PageUtilsTest {

    @Test
    void toPageTwoArgSetsCurrentAndSize() {
        Page<String> page = PageUtils.toPage(3, 20);

        assertThat(page.getCurrent()).isEqualTo(3);
        assertThat(page.getSize()).isEqualTo(20);
        assertThat(page.getRecords()).isEmpty();
        assertThat(page.getTotal()).isZero();
    }

    @Test
    void toPageTwoArgKeepsDefaultSearchCount() {
        Page<String> page = PageUtils.toPage(1, 10);

        // 与直接构造的 Page 行为保持一致（searchCount 默认开启）
        assertThat(page.searchCount()).isEqualTo(new Page<>(1, 10).searchCount());
        assertThat(page.searchCount()).isTrue();
    }

    @Test
    void toPageThreeArgCanDisableSearchCount() {
        Page<String> page = PageUtils.toPage(2, 5, false);

        assertThat(page.getCurrent()).isEqualTo(2);
        assertThat(page.getSize()).isEqualTo(5);
        assertThat(page.searchCount()).isFalse();
    }

    @Test
    void toPageThreeArgCanEnableSearchCount() {
        Page<String> page = PageUtils.toPage(2, 5, true);

        assertThat(page.searchCount()).isTrue();
    }

    @Test
    void toPageResponseMapsAllFields() {
        List<String> records = Arrays.asList("a", "b", "c", "d", "e");
        Page<String> page = new Page<>(2, 5);
        page.setRecords(records);
        page.setTotal(12);

        PageResponse<String> response = PageUtils.toPageResponse(page);
        PageResponse.PageData<String> data = response.getData();

        assertThat(response.getCode()).isEqualTo(200);
        assertThat(response.getMessage()).isEqualTo("success");
        assertThat(response.getTimestamp()).isPositive();
        assertThat(data.getRecords()).containsExactly("a", "b", "c", "d", "e");
        assertThat(data.getTotal()).isEqualTo(12);
        assertThat(data.getPages()).isEqualTo(3);
        assertThat(data.getPageNo()).isEqualTo(2);
        assertThat(data.getPageSize()).isEqualTo(5);
        assertThat(data.hasPrevious()).isTrue();
        assertThat(data.hasNext()).isTrue();
    }

    @Test
    void toPageResponseFirstPageHasNoPrevious() {
        Page<String> page = new Page<>(1, 5);
        page.setTotal(12);

        PageResponse.PageData<String> data = PageUtils.toPageResponse(page).getData();

        assertThat(data.getPageNo()).isEqualTo(1);
        assertThat(data.getPages()).isEqualTo(3);
        assertThat(data.hasPrevious()).isFalse();
        assertThat(data.hasNext()).isTrue();
    }

    @Test
    void toPageResponseLastPageHasNoNext() {
        Page<String> page = new Page<>(3, 5);
        page.setTotal(12);

        PageResponse.PageData<String> data = PageUtils.toPageResponse(page).getData();

        assertThat(data.getPageNo()).isEqualTo(3);
        assertThat(data.getPages()).isEqualTo(3);
        assertThat(data.hasPrevious()).isTrue();
        assertThat(data.hasNext()).isFalse();
    }

    @Test
    void toPageResponseEmptyPage() {
        Page<String> page = new Page<>(1, 10);

        PageResponse.PageData<String> data = PageUtils.toPageResponse(page).getData();

        assertThat(data.getRecords()).isEmpty();
        assertThat(data.getTotal()).isZero();
        assertThat(data.getPages()).isZero();
        assertThat(data.getPageNo()).isEqualTo(1);
        assertThat(data.getPageSize()).isEqualTo(10);
        assertThat(data.hasPrevious()).isFalse();
        assertThat(data.hasNext()).isFalse();
    }
}
