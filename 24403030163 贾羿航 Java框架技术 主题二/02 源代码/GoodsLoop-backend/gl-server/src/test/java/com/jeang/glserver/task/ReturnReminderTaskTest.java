package com.jeang.glserver.task;

import com.jeang.glcommon.constant.NotificationRelatedType;
import com.jeang.glcommon.enumeration.NotificationType;
import com.jeang.glpojo.entity.BorrowRecord;
import com.jeang.glpojo.entity.ShareItem;
import com.jeang.glserver.mapper.BorrowRecordMapper;
import com.jeang.glserver.mapper.ShareItemMapper;
import com.jeang.glserver.mapper.UserNotificationMapper;
import com.jeang.glserver.service.NotificationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReturnReminderTaskTest {

    @Mock private BorrowRecordMapper borrowRecordMapper;
    @Mock private ShareItemMapper shareItemMapper;
    @Mock private UserNotificationMapper notificationMapper;
    @Mock private NotificationService notificationService;
    @InjectMocks private ReturnReminderTask task;

    private BorrowRecord record(Long id) {
        return BorrowRecord.builder()
                .id(id)
                .itemId(5L)
                .ownerId(8L)
                .borrowerId(9L)
                .endTime(LocalDateTime.now().plusHours(20))
                .build();
    }

    @Test
    void remindsBorrowerWhenDueWithin24Hours() {
        when(borrowRecordMapper.selectList(any())).thenReturn(List.of(record(11L)));
        when(notificationMapper.selectCount(any())).thenReturn(0L);
        ShareItem item = ShareItem.builder().id(5L).title("台灯").build();
        when(shareItemMapper.selectById(5L)).thenReturn(item);

        task.scanDueSoon();

        verify(notificationService).sendAfterCommit(
                eq(9L), eq(NotificationType.RETURN_REMIND), eq("归还提醒"), any(),
                eq(NotificationRelatedType.BORROW), eq(11L));
    }

    @Test
    void skipsRecordAlreadyReminded() {
        when(borrowRecordMapper.selectList(any())).thenReturn(List.of(record(11L)));
        when(notificationMapper.selectCount(any())).thenReturn(1L);

        task.scanDueSoon();

        verifyNoInteractions(shareItemMapper, notificationService);
    }

    @Test
    void doesNothingWithoutDueRecords() {
        when(borrowRecordMapper.selectList(any())).thenReturn(List.of());

        task.scanDueSoon();

        verify(notificationMapper, never()).selectCount(any());
        verifyNoInteractions(notificationService);
    }
}
