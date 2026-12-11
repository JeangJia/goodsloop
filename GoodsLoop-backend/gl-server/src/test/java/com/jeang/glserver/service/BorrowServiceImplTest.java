package com.jeang.glserver.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.jeang.glcommon.constant.MessageConstant;
import com.jeang.glcommon.context.BaseContext;
import com.jeang.glcommon.enumeration.UserRole;
import com.jeang.glcommon.exception.BaseException;
import com.jeang.glcommon.exception.BorrowStateException;
import com.jeang.glcommon.exception.ReservationConflictException;
import com.jeang.glpojo.dto.ReservationDTO;
import com.jeang.glpojo.entity.BorrowRecord;
import com.jeang.glpojo.entity.ShareItem;
import com.jeang.glpojo.vo.BorrowRecordVO;
import com.jeang.glserver.mapper.BorrowRecordMapper;
import com.jeang.glserver.mapper.ShareItemMapper;
import com.jeang.glserver.service.NotificationService;
import com.jeang.glserver.service.impl.BorrowServiceImpl;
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

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 预约 / 借出 / 归还核心业务规则单元测试
 */
@ExtendWith(MockitoExtension.class)
class BorrowServiceImplTest {

    @Mock
    private BorrowRecordMapper borrowRecordMapper;

    @Mock
    private ShareItemMapper shareItemMapper;

    @Mock
    private NotificationService notificationService;

    @Mock
    private AdminLogService adminLogService;

    @InjectMocks
    private BorrowServiceImpl borrowService;

    @BeforeAll
    static void initTableInfo() {
        // 单元测试不启动 Spring 容器，需手动初始化实体元数据，Lambda 条件构造器才可用
        MybatisConfiguration configuration = new MybatisConfiguration();
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(configuration, ""), BorrowRecord.class);
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(configuration, ""), ShareItem.class);
    }

    @AfterEach
    void tearDown() {
        BaseContext.remove();
    }

    private ReservationDTO reservation(LocalDateTime start, LocalDateTime end) {
        ReservationDTO dto = new ReservationDTO();
        dto.setItemId(1L);
        dto.setStartTime(start);
        dto.setEndTime(end);
        return dto;
    }

    private ShareItem availableItem() {
        return ShareItem.builder()
                .id(1L)
                .ownerId(2L)
                .status(1)
                .title("测试物品")
                .build();
    }

    @Test
    @DisplayName("边界：结束时间早于开始时间时拒绝预约，且不访问数据库")
    void reserveRejectsInvalidPeriod() {
        LocalDateTime start = LocalDateTime.now().plusDays(2);
        ReservationDTO dto = reservation(start, start.minusHours(1));

        assertThrows(BaseException.class, () -> borrowService.reserve(dto));
        verifyNoInteractions(shareItemMapper, borrowRecordMapper);
    }

    @Test
    @DisplayName("边界：开始时间早于当前时间时拒绝预约")
    void reserveRejectsPastStart() {
        LocalDateTime start = LocalDateTime.now().minusDays(1);
        ReservationDTO dto = reservation(start, start.plusHours(3));

        assertThrows(BaseException.class, () -> borrowService.reserve(dto));
        verifyNoInteractions(shareItemMapper, borrowRecordMapper);
    }

    @Test
    @DisplayName("异常：不能预约自己发布的物品")
    void reserveRejectsOwnItem() {
        BaseContext.setCurrentId(2L);
        when(shareItemMapper.selectByIdForUpdate(1L)).thenReturn(availableItem());

        BaseException ex = assertThrows(BaseException.class,
                () -> borrowService.reserve(reservation(LocalDateTime.now().plusDays(1), LocalDateTime.now().plusDays(2))));
        assertEquals(MessageConstant.CANNOT_RESERVE_SELF, ex.getMessage());
    }

    @Test
    @DisplayName("异常：存在逾期未归还记录时禁止新预约")
    void reserveRejectsOverdueBorrower() {
        BaseContext.setCurrentId(3L);
        when(shareItemMapper.selectByIdForUpdate(1L)).thenReturn(availableItem());
        when(borrowRecordMapper.selectCount(any())).thenReturn(1L);

        BaseException ex = assertThrows(BaseException.class,
                () -> borrowService.reserve(reservation(LocalDateTime.now().plusDays(1), LocalDateTime.now().plusDays(2))));

        assertEquals(MessageConstant.OVERDUE_BORROW_RESTRICTED, ex.getMessage());
        verify(borrowRecordMapper, never()).insert(any(BorrowRecord.class));
    }

    @Test
    @DisplayName("异常：同一物品时段重叠时抛出预约冲突")
    void reserveRejectsOverlappingPeriod() {
        BaseContext.setCurrentId(3L);
        when(shareItemMapper.selectByIdForUpdate(1L)).thenReturn(availableItem());
        when(borrowRecordMapper.countConflict(eq(1L), any(LocalDateTime.class), any(LocalDateTime.class)))
                .thenReturn(1L);

        assertThrows(ReservationConflictException.class,
                () -> borrowService.reserve(reservation(LocalDateTime.now().plusDays(1), LocalDateTime.now().plusDays(2))));
    }

    @Test
    @DisplayName("正常：无冲突时创建待借出记录并返回主键")
    void reserveCreatesPendingRecord() {
        BaseContext.setCurrentId(3L);
        when(shareItemMapper.selectByIdForUpdate(1L)).thenReturn(availableItem());
        when(borrowRecordMapper.countConflict(eq(1L), any(LocalDateTime.class), any(LocalDateTime.class)))
                .thenReturn(0L);
        doAnswer(invocation -> {
            BorrowRecord record = invocation.getArgument(0);
            record.setId(99L);
            return 1;
        }).when(borrowRecordMapper).insert(any(BorrowRecord.class));

        Long id = borrowService.reserve(reservation(LocalDateTime.now().plusDays(1), LocalDateTime.now().plusDays(2)));

        assertEquals(99L, id);
        ArgumentCaptor<BorrowRecord> captor = ArgumentCaptor.forClass(BorrowRecord.class);
        verify(borrowRecordMapper).insert(captor.capture());
        assertEquals(0, captor.getValue().getStatus());
        assertEquals(2L, captor.getValue().getOwnerId());
        assertEquals(3L, captor.getValue().getBorrowerId());
    }

    @Test
    @DisplayName("异常：借用中的记录不能再次借出")
    void lendRejectsBorrowedState() {
        BaseContext.setCurrentId(2L);
        BorrowRecord record = BorrowRecord.builder()
                .id(5L).itemId(1L).ownerId(2L).borrowerId(3L).status(1).build();
        when(borrowRecordMapper.selectById(5L)).thenReturn(record);

        assertThrows(BorrowStateException.class, () -> borrowService.lend(5L));
        verify(borrowRecordMapper, never()).update(any(), any());
    }

    @Test
    @DisplayName("正常：借出时同事务更新借用记录与物品状态")
    void lendUpdatesRecordAndItem() {
        BaseContext.setCurrentId(2L);
        BorrowRecord record = BorrowRecord.builder()
                .id(5L).itemId(1L).ownerId(2L).borrowerId(3L).status(0).build();
        when(borrowRecordMapper.selectById(5L)).thenReturn(record);
        when(shareItemMapper.selectByIdForUpdate(1L)).thenReturn(availableItem());
        when(borrowRecordMapper.update(any(), any())).thenReturn(1);
        when(shareItemMapper.update(any(), any())).thenReturn(1);

        borrowService.lend(5L);

        verify(borrowRecordMapper).update(any(), any());
        verify(shareItemMapper).update(any(), any());
    }

    @Test
    @DisplayName("异常：物品状态更新失败时抛出异常以回滚事务")
    void lendRollsBackWhenItemNotAvailable() {
        BaseContext.setCurrentId(2L);
        BorrowRecord record = BorrowRecord.builder()
                .id(5L).itemId(1L).ownerId(2L).borrowerId(3L).status(0).build();
        when(borrowRecordMapper.selectById(5L)).thenReturn(record);
        when(shareItemMapper.selectByIdForUpdate(1L)).thenReturn(availableItem());
        when(borrowRecordMapper.update(any(), any())).thenReturn(1);
        when(shareItemMapper.update(any(), any())).thenReturn(0);

        assertThrows(BorrowStateException.class, () -> borrowService.lend(5L));
    }

    @Test
    @DisplayName("异常：已借出的记录不能取消")
    void cancelRejectsBorrowedRecord() {
        BaseContext.setCurrentId(3L);
        BorrowRecord record = BorrowRecord.builder()
                .id(6L).itemId(1L).ownerId(2L).borrowerId(3L).status(1).build();
        when(borrowRecordMapper.selectById(6L)).thenReturn(record);

        assertThrows(BorrowStateException.class, () -> borrowService.cancel(6L));
        verify(borrowRecordMapper, never()).update(any(), any());
    }

    @Test
    @DisplayName("正常：借用双方发起归还确认后进入待确认归还")
    void requestReturnChangesStatus() {
        BaseContext.setCurrentId(3L);
        BaseContext.setCurrentRole(UserRole.STUDENT.getCode());
        BorrowRecord record = BorrowRecord.builder()
                .id(8L).itemId(1L).ownerId(2L).borrowerId(3L).status(1).build();
        when(borrowRecordMapper.selectById(8L)).thenReturn(record);
        when(borrowRecordMapper.update(any(), any())).thenReturn(1);

        borrowService.requestReturn(8L);

        verify(borrowRecordMapper).update(any(), any());
        verify(shareItemMapper, never()).update(any(), any());
    }

    @Test
    @DisplayName("正常：管理员待确认归还后同事务更新借用记录与物品状态")
    void returnUpdatesRecordAndItem() {
        BaseContext.setCurrentId(1L);
        BaseContext.setCurrentRole(UserRole.ADMIN.getCode());
        BorrowRecord record = BorrowRecord.builder()
                .id(8L).itemId(1L).ownerId(2L).borrowerId(3L).status(5)
                .handoverCode("123456").build();
        when(borrowRecordMapper.selectById(8L)).thenReturn(record);
        when(shareItemMapper.selectByIdForUpdate(1L)).thenReturn(ShareItem.builder()
                .id(1L).ownerId(2L).status(2).build());
        when(borrowRecordMapper.update(any(), any())).thenReturn(1);
        when(shareItemMapper.update(any(), any())).thenReturn(1);

        borrowService.returnItem(8L, "123456");

        verify(borrowRecordMapper).update(any(), any());
        verify(shareItemMapper).update(any(), any());
    }

    @Test
    @DisplayName("异常：交接码不匹配时管理员不能确认归还")
    void returnRejectsWrongHandoverCode() {
        BaseContext.setCurrentId(1L);
        BaseContext.setCurrentRole(UserRole.ADMIN.getCode());
        BorrowRecord record = BorrowRecord.builder()
                .id(8L).itemId(1L).ownerId(2L).borrowerId(3L).status(5)
                .handoverCode("654321").build();
        when(borrowRecordMapper.selectById(8L)).thenReturn(record);

        BaseException ex = assertThrows(BaseException.class,
                () -> borrowService.returnItem(8L, "123456"));

        assertEquals("交接码不正确，请与借用双方核对", ex.getMessage());
        verify(shareItemMapper, never()).update(any(), any());
    }

    @Test
    @DisplayName("异常：借用中尚未发起归还确认时管理员不能直接确认归还")
    void returnRequiresReturnRequest() {
        BaseContext.setCurrentId(1L);
        BaseContext.setCurrentRole(UserRole.ADMIN.getCode());
        BorrowRecord record = BorrowRecord.builder()
                .id(8L).itemId(1L).ownerId(2L).borrowerId(3L).status(1).build();
        when(borrowRecordMapper.selectById(8L)).thenReturn(record);

        assertThrows(BorrowStateException.class, () -> borrowService.returnItem(8L, "123456"));
        verify(shareItemMapper, never()).update(any(), any());
    }

    @Test
    @DisplayName("边界：非管理员不能确认最终归还")
    void returnRejectsNonAdmin() {
        BaseContext.setCurrentId(3L);
        BaseContext.setCurrentRole(UserRole.STUDENT.getCode());

        BaseException ex = assertThrows(BaseException.class, () -> borrowService.returnItem(7L, "123456"));

        assertEquals(MessageConstant.ONLY_ADMIN_CONFIRM_RETURN, ex.getMessage());
        verify(shareItemMapper, never()).update(any(), any());
    }

    @Test
    @DisplayName("异常：已过期的待借出预约不能确认借出")
    void lendRejectsExpiredReservation() {
        BaseContext.setCurrentId(2L);
        BorrowRecord record = BorrowRecord.builder()
                .id(9L).itemId(1L).ownerId(2L).borrowerId(3L).status(0)
                .startTime(LocalDateTime.now().minusDays(3))
                .endTime(LocalDateTime.now().minusDays(1))
                .build();
        when(borrowRecordMapper.selectById(9L)).thenReturn(record);

        assertThrows(BorrowStateException.class, () -> borrowService.lend(9L));
        verify(borrowRecordMapper, never()).update(any(), any());
        verify(shareItemMapper, never()).update(any(), any());
    }

    @Test
    @DisplayName("边界：已过期的待借出记录不显示确认借出操作")
    void expiredReservationHidesLendAction() {
        BaseContext.setCurrentId(2L);
        BorrowRecordVO vo = new BorrowRecordVO();
        vo.setId(9L);
        vo.setItemId(1L);
        vo.setOwnerId(2L);
        vo.setBorrowerId(3L);
        vo.setStatus(0);
        vo.setEndTime(LocalDateTime.now().minusHours(1));
        when(borrowRecordMapper.selectRecordDetail(9L)).thenReturn(vo);

        BorrowRecordVO detail = borrowService.detail(9L);

        assertFalse(detail.getCanLend());
        assertFalse(detail.getOverdue());
    }

    @Test
    @DisplayName("边界：驳回原因超过 255 个字符时拒绝更新")
    void rejectRejectsTooLongReason() {
        BaseContext.setCurrentId(2L);
        BorrowRecord record = BorrowRecord.builder()
                .id(11L).itemId(1L).ownerId(2L).borrowerId(3L).status(0).build();
        when(borrowRecordMapper.selectById(11L)).thenReturn(record);

        assertThrows(BaseException.class, () -> borrowService.reject(11L, "a".repeat(256)));
        verify(borrowRecordMapper, never()).update(any(), any());
    }

    @Test
    @DisplayName("正常：已归还记录仍允许借用双方补登异常")
    void returnedRecordAllowsAbnormalReport() {
        BaseContext.setCurrentId(3L);
        BorrowRecordVO vo = new BorrowRecordVO();
        vo.setId(10L);
        vo.setItemId(1L);
        vo.setOwnerId(2L);
        vo.setBorrowerId(3L);
        vo.setStatus(2);
        vo.setEndTime(LocalDateTime.now().minusDays(1));
        when(borrowRecordMapper.selectRecordDetail(10L)).thenReturn(vo);

        BorrowRecordVO detail = borrowService.detail(10L);

        assertTrue(detail.getCanReportAbnormal());
        assertFalse(detail.getCanLend());
    }
}
