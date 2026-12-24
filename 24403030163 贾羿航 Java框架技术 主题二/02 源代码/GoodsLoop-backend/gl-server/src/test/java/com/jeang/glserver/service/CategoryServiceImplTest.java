package com.jeang.glserver.service;

import com.jeang.glcommon.exception.DeletionNotAllowedException;
import com.jeang.glpojo.entity.ItemCategory;
import com.jeang.glserver.mapper.ItemCategoryMapper;
import com.jeang.glserver.mapper.ShareItemMapper;
import com.jeang.glserver.service.impl.CategoryServiceImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 分类删除保护测试
 */
@ExtendWith(MockitoExtension.class)
class CategoryServiceImplTest {

    @Mock
    private ItemCategoryMapper categoryMapper;

    @Mock
    private ShareItemMapper shareItemMapper;

    @Mock
    private AdminLogService adminLogService;

    @InjectMocks
    private CategoryServiceImpl categoryService;

    private ItemCategory category() {
        return ItemCategory.builder().id(1L).name("数码设备").sort(1).status(1).build();
    }

    @Test
    @DisplayName("异常：分类下存在已逻辑删除的物品时仍禁止删除，避免外键冲突")
    void deleteBlockedByLogicallyDeletedItems() {
        when(categoryMapper.selectById(1L)).thenReturn(category());
        when(shareItemMapper.countByCategoryIdIncludeDeleted(1L)).thenReturn(1L);

        assertThrows(DeletionNotAllowedException.class, () -> categoryService.delete(1L));
        verify(categoryMapper, never()).deleteById(1L);
    }

    @Test
    @DisplayName("正常：分类下没有任何物品（含已删除）时允许删除")
    void deleteAllowedWithoutItems() {
        when(categoryMapper.selectById(1L)).thenReturn(category());
        when(shareItemMapper.countByCategoryIdIncludeDeleted(1L)).thenReturn(0L);

        categoryService.delete(1L);

        verify(categoryMapper).deleteById(1L);
    }
}
