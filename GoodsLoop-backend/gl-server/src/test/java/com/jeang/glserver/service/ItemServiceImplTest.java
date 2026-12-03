package com.jeang.glserver.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.jeang.glcommon.context.BaseContext;
import com.jeang.glcommon.exception.BaseException;
import com.jeang.glcommon.exception.DeletionNotAllowedException;
import com.jeang.glpojo.dto.AuditDTO;
import com.jeang.glpojo.entity.ShareItem;
import com.jeang.glserver.mapper.BorrowRecordMapper;
import com.jeang.glserver.mapper.ItemCategoryMapper;
import com.jeang.glserver.mapper.ShareItemMapper;
import com.jeang.glserver.service.impl.ItemServiceImpl;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertThrows;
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
        when(shareItemMapper.selectById(1L)).thenReturn(item(1));
        when(borrowRecordMapper.countActiveByItem(1L)).thenReturn(1L);

        assertThrows(DeletionNotAllowedException.class, () -> itemService.delete(1L));
        verify(shareItemMapper, never()).deleteById(1L);
    }

    @Test
    @DisplayName("正常：无有效预约时允许逻辑删除")
    void deleteAllowedWithoutActiveReservation() {
        BaseContext.setCurrentId(2L);
        when(shareItemMapper.selectById(1L)).thenReturn(item(1));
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
}
