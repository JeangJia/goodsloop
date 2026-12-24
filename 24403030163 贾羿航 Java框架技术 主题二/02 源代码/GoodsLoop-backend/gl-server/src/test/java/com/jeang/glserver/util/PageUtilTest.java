package com.jeang.glserver.util;

import com.jeang.glcommon.utils.PageUtil;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 分页参数边界测试
 */
class PageUtilTest {

    @Test
    @DisplayName("非法页码回退到第 1 页")
    void normalizePage() {
        assertEquals(1, PageUtil.page(null));
        assertEquals(1, PageUtil.page(0));
        assertEquals(1, PageUtil.page(-5));
        assertEquals(3, PageUtil.page(3));
    }

    @Test
    @DisplayName("分页大小限制在 1-100")
    void normalizePageSize() {
        assertEquals(10, PageUtil.pageSize(null));
        assertEquals(10, PageUtil.pageSize(0));
        assertEquals(100, PageUtil.pageSize(1000));
        assertEquals(20, PageUtil.pageSize(20));
    }
}
