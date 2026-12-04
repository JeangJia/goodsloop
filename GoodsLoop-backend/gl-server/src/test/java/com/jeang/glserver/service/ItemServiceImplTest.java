package com.jeang.glserver.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jeang.glcommon.context.BaseContext;
import com.jeang.glcommon.exception.BaseException;
import com.jeang.glcommon.exception.DeletionNotAllowedException;
import com.jeang.glpojo.dto.AuditDTO;
import com.jeang.glpojo.dto.ItemDTO;
import com.jeang.glpojo.dto.ItemPageQueryDTO;
import com.jeang.glpojo.entity.ShareItem;
import com.jeang.glpojo.vo.ItemVO;
import com.jeang.glserver.mapper.BorrowRecordMapper;
import com.jeang.glserver.mapper.ItemCategoryMapper;
import com.jeang.glserver.mapper.ItemFavoriteMapper;
import com.jeang.glserver.mapper.ShareItemMapper;
import com.jeang.glserver.service.NotificationService;
import com.jeang.glserver.service.impl.ItemServiceImpl;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 物品删除保护与审核规则单元测试
 */
@ExtendWith(MockitoExtension.class)
class ItemServiceImplTest {

    @Mock
    private ShareItemMapper shareItemMapper;

    @Mock
    private ItemCategoryMapper categoryMapper;

    @Mock
    private BorrowRecordMapper borrowRecordMapper;

    @Mock
    private ItemFavoriteMapper favoriteMapper;

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private ItemServiceImpl itemService;

    @BeforeAll
    static void initTableInfo() {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), ShareItem.class);
    }

    @AfterEach
    void tearDown() {
        BaseContext.remove();
    }

    private ShareItem item(int status) {
        return ShareItem.builder()
                .id(1L)
                .ownerId(2L)
                .categoryId(1L)
                .title("测试物品")
                .status(status)
                .build();
    }

    @Test
    @DisplayName("异常：存在有效预约时禁止删除物品")
    void deleteBlockedByActiveReservation() {
        BaseContext.setCurrentId(2L);
        when(shareItemMapper.selectByIdForUpdate(1L)).thenReturn(item(1));
        when(borrowRecordMapper.countActiveByItem(1L)).thenReturn(1L);

        assertThrows(DeletionNotAllowedException.class, () -> itemService.delete(1L));
        verify(shareItemMapper, never()).deleteById(1L);
    }

    @Test
    @DisplayName("正常：无有效预约时允许逻辑删除")
    void deleteAllowedWithoutActiveReservation() {
        BaseContext.setCurrentId(2L);
        when(shareItemMapper.selectByIdForUpdate(1L)).thenReturn(item(1));
        when(borrowRecordMapper.countActiveByItem(1L)).thenReturn(0L);

        itemService.delete(1L);

        verify(shareItemMapper).deleteById(1L);
    }

    @Test
    @DisplayName("异常：驳回审核时必须填写驳回理由")
    void auditRejectRequiresRemark() {
        when(shareItemMapper.selectById(1L)).thenReturn(item(0));
        AuditDTO auditDTO = new AuditDTO();
        auditDTO.setId(1L);
        auditDTO.setApproved(false);
        auditDTO.setAuditRemark(" ");

        assertThrows(BaseException.class, () -> itemService.audit(auditDTO));
        verify(shareItemMapper, never()).update(any(), any());
    }

    @Test
    @DisplayName("异常：非待审核物品不能重复审核")
    void auditRejectsNonPendingItem() {
        when(shareItemMapper.selectById(1L)).thenReturn(item(1));
        AuditDTO auditDTO = new AuditDTO();
        auditDTO.setId(1L);
        auditDTO.setApproved(true);

        assertThrows(BaseException.class, () -> itemService.audit(auditDTO));
        verify(shareItemMapper, never()).update(any(), any());
    }

    @Test
    @DisplayName("正常：物品广场默认查询可借与借出中，不被强制收窄为仅可借")
    void publicPageShowsAvailableAndLent() {
        Page<ItemVO> page = new Page<>();
        page.setRecords(List.of());
        when(shareItemMapper.selectItemPage(any(), any())).thenReturn(page);

        itemService.pageQuery(new ItemPageQueryDTO());

        ArgumentCaptor<ItemPageQueryDTO> captor = ArgumentCaptor.forClass(ItemPageQueryDTO.class);
        verify(shareItemMapper).selectItemPage(any(), captor.capture());
        assertTrue(captor.getValue().getPublicView());
        assertNull(captor.getValue().getStatus());
    }

    @Test
    @DisplayName("异常：存在有效预约时禁止编辑物品，且编辑路径先锁定物品行")
    void updateBlockedByActiveReservation() {
        BaseContext.setCurrentId(2L);
        when(shareItemMapper.selectByIdForUpdate(1L)).thenReturn(item(1));
        when(borrowRecordMapper.countActiveByItem(1L)).thenReturn(1L);
        ItemDTO itemDTO = new ItemDTO();
        itemDTO.setId(1L);
        itemDTO.setCategoryId(1L);
        itemDTO.setTitle("修改后的物品");

        assertThrows(BaseException.class, () -> itemService.update(itemDTO));
        verify(shareItemMapper).selectByIdForUpdate(1L);
        verify(shareItemMapper, never()).update(any(), any());
    }

    @Test
    @DisplayName("边界：物品广场显式筛选借出中时保留状态条件")
    void publicPageKeepsLentFilter() {
        Page<ItemVO> page = new Page<>();
        page.setRecords(List.of());
        when(shareItemMapper.selectItemPage(any(), any())).thenReturn(page);
        ItemPageQueryDTO queryDTO = new ItemPageQueryDTO();
        queryDTO.setStatus(2);

        itemService.pageQuery(queryDTO);

        ArgumentCaptor<ItemPageQueryDTO> captor = ArgumentCaptor.forClass(ItemPageQueryDTO.class);
        verify(shareItemMapper).selectItemPage(any(), captor.capture());
        assertEquals(2, captor.getValue().getStatus());
        assertTrue(captor.getValue().getPublicView());
    }
}
