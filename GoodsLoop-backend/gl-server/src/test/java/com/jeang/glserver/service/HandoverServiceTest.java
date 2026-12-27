package com.jeang.glserver.service;

import com.jeang.glcommon.exception.BaseException;
import com.jeang.glcommon.context.BaseContext;
import com.jeang.glpojo.dto.HandoverAbnormalDTO;
import com.jeang.glpojo.dto.HandoverDTO;
import com.jeang.glpojo.entity.AbnormalRecord;
import com.jeang.glpojo.entity.HandoverRecord;
import com.jeang.glpojo.entity.HandoverStaff;
import com.jeang.glpojo.vo.BorrowRecordVO;
import com.jeang.glpojo.vo.HandoverStaffStatVO;
import com.jeang.glserver.mapper.HandoverRecordMapper;
import com.jeang.glserver.mapper.HandoverStaffMapper;
import com.jeang.glserver.mapper.AbnormalRecordMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HandoverServiceTest {
    @Mock private HandoverStaffMapper staffMapper;
    @Mock private HandoverRecordMapper recordMapper;
    @Mock private BorrowService borrowService;
    @Mock private AdminLogService adminLogService;
    @Mock private AbnormalRecordMapper abnormalMapper;
    @Mock private NotificationService notificationService;
    @InjectMocks private HandoverService service;

    @AfterEach
    void clearContext() {
        BaseContext.remove();
    }

    private HandoverDTO form() {
        HandoverDTO dto = new HandoverDTO();
        dto.setStaffId(7L);
        dto.setConditionNote("  配件齐全  ");
        dto.setHandoverCode("123456");
        return dto;
    }

    private HandoverStaff staff(int status) {
        return HandoverStaff.builder().id(7L).name("测试交接员").station("东校区服务站").status(status).build();
    }

    @Test
    void rejectsDisabledStaffBeforeChangingBorrow() {
        when(staffMapper.selectForUpdate(7L)).thenReturn(staff(0));
        assertThrows(BaseException.class, () -> service.confirm(11L, "LEND", form()));
        verifyNoInteractions(borrowService, recordMapper);
    }

    @Test
    void recordsStaffAndConditionWhenLending() {
        when(staffMapper.selectForUpdate(7L)).thenReturn(staff(1));
        when(borrowService.detail(11L)).thenReturn(BorrowRecordVO.builder().itemTitle("台灯").build());
        service.confirm(11L, "LEND", form());
        verify(borrowService).lend(11L);
        ArgumentCaptor<HandoverRecord> capture = ArgumentCaptor.forClass(HandoverRecord.class);
        verify(recordMapper).insert(capture.capture());
        HandoverRecord record = capture.getValue();
        assertEquals(11L, record.getBorrowId());
        assertEquals(7L, record.getStaffId());
        assertEquals("测试交接员", record.getStaffName());
        assertEquals("东校区服务站", record.getStation());
        assertEquals("台灯", record.getItemTitle());
        assertEquals("LEND", record.getAction());
        assertEquals("配件齐全", record.getConditionNote());
    }

    @Test
    void forwardsReturnCodeAndRecordsReturn() {
        when(staffMapper.selectForUpdate(7L)).thenReturn(staff(1));
        when(borrowService.detail(11L)).thenReturn(BorrowRecordVO.builder().itemTitle("台灯").build());
        service.confirm(11L, "RETURN", form());
        verify(borrowService).returnItem(11L, "123456");
        ArgumentCaptor<HandoverRecord> capture = ArgumentCaptor.forClass(HandoverRecord.class);
        verify(recordMapper).insert(capture.capture());
        assertEquals("RETURN", capture.getValue().getAction());
    }

    @Test
    void doesNotRecordWhenBorrowTransitionFails() {
        when(staffMapper.selectForUpdate(7L)).thenReturn(staff(1));
        when(borrowService.detail(11L)).thenReturn(BorrowRecordVO.builder().itemTitle("台灯").build());
        doThrow(new BaseException("状态不正确")).when(borrowService).lend(11L);
        assertThrows(BaseException.class, () -> service.confirm(11L, "LEND", form()));
        verify(recordMapper, never()).insert(any(HandoverRecord.class));
    }

    @Test
    void rejectsUnknownAction() {
        assertThrows(BaseException.class, () -> service.confirm(11L, "UNKNOWN", form()));
        verifyNoInteractions(staffMapper, borrowService, recordMapper);
    }

    @Test
    void reportsAbnormalityWithStaffAndOperator() {
        BaseContext.setCurrentId(3L);
        when(staffMapper.selectForUpdate(7L)).thenReturn(staff(1));
        when(borrowService.detail(11L)).thenReturn(BorrowRecordVO.builder()
                .itemId(5L).ownerId(8L).borrowerId(9L).status(5).build());
        HandoverAbnormalDTO dto = new HandoverAbnormalDTO();
        dto.setStaffId(7L);
        dto.setType(1);
        dto.setDescription("外壳有划痕");
        service.reportAbnormal(11L, dto);
        ArgumentCaptor<AbnormalRecord> capture = ArgumentCaptor.forClass(AbnormalRecord.class);
        verify(abnormalMapper).insert(capture.capture());
        assertEquals(3L, capture.getValue().getUserId());
        assertEquals(5L, capture.getValue().getItemId());
        assertEquals(0, capture.getValue().getHandleStatus());
        assertEquals("交接员 测试交接员（东校区服务站）\n外壳有划痕", capture.getValue().getDescription());
    }

    @Test
    void rejectsAbnormalityBeforeLending() {
        when(staffMapper.selectForUpdate(7L)).thenReturn(staff(1));
        when(borrowService.detail(11L)).thenReturn(BorrowRecordVO.builder().status(0).build());
        HandoverAbnormalDTO dto = new HandoverAbnormalDTO();
        dto.setStaffId(7L);
        assertThrows(BaseException.class, () -> service.reportAbnormal(11L, dto));
        verifyNoInteractions(abnormalMapper, notificationService);
    }

    @Test
    void abnormalityCarriesStaffIdForStats() {
        BaseContext.setCurrentId(3L);
        when(staffMapper.selectForUpdate(7L)).thenReturn(staff(1));
        when(borrowService.detail(11L)).thenReturn(BorrowRecordVO.builder()
                .itemId(5L).ownerId(8L).borrowerId(9L).status(1).build());
        HandoverAbnormalDTO dto = new HandoverAbnormalDTO();
        dto.setStaffId(7L);
        dto.setType(2);
        dto.setDescription("物品丢失");
        service.reportAbnormal(11L, dto);
        ArgumentCaptor<AbnormalRecord> capture = ArgumentCaptor.forClass(AbnormalRecord.class);
        verify(abnormalMapper).insert(capture.capture());
        assertEquals(7L, capture.getValue().getStaffId());
    }

    @Test
    void aggregatesStaffPerformanceStats() {
        when(staffMapper.selectList(any())).thenReturn(List.of(staff(1)));
        when(recordMapper.selectList(any())).thenReturn(List.of(
                HandoverRecord.builder().staffId(7L).action("LEND").build(),
                HandoverRecord.builder().staffId(7L).action("RETURN").build(),
                HandoverRecord.builder().staffId(8L).action("LEND").build()));
        when(abnormalMapper.selectList(any())).thenReturn(List.of(
                AbnormalRecord.builder().staffId(7L).build(),
                AbnormalRecord.builder().staffId(9L).build()));

        var stats = service.stats();
        assertEquals(1, stats.size());
        HandoverStaffStatVO stat = stats.get(0);
        assertEquals(1L, stat.getLendCount());
        assertEquals(1L, stat.getReturnCount());
        assertEquals(1L, stat.getAbnormalCount());
        assertEquals(0.5D, stat.getAbnormalRate());
    }
}
