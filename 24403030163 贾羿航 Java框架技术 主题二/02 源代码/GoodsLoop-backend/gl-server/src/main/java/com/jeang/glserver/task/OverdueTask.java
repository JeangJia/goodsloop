package com.jeang.glserver.task;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.jeang.glcommon.constant.NotificationRelatedType;
import com.jeang.glcommon.enumeration.AbnormalType;
import com.jeang.glcommon.enumeration.BorrowStatus;
import com.jeang.glcommon.enumeration.HandleStatus;
import com.jeang.glcommon.enumeration.NotificationType;
import com.jeang.glpojo.entity.AbnormalRecord;
import com.jeang.glpojo.entity.BorrowRecord;
import com.jeang.glserver.mapper.AbnormalRecordMapper;
import com.jeang.glserver.mapper.BorrowRecordMapper;
import com.jeang.glserver.service.NotificationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 逾期扫描任务：每天凌晨将逾期未还的记录登记为异常（幂等）
 */
@Component
@Slf4j
public class OverdueTask {

    @Autowired
    private BorrowRecordMapper borrowRecordMapper;

    @Autowired
    private AbnormalRecordMapper abnormalRecordMapper;

    @Autowired
    private NotificationService notificationService;

    @Scheduled(cron = "0 0 1 * * ?")
    public void scanOverdue() {
        LocalDateTime now = LocalDateTime.now();
        List<BorrowRecord> overdueRecords = borrowRecordMapper.selectList(Wrappers.<BorrowRecord>lambdaQuery()
                .eq(BorrowRecord::getStatus, BorrowStatus.BORROWED.getCode())
                .lt(BorrowRecord::getEndTime, now));
        if (overdueRecords.isEmpty()) {
            return;
        }

        int created = 0;
        for (BorrowRecord record : overdueRecords) {
            Long exists = abnormalRecordMapper.selectCount(Wrappers.<AbnormalRecord>lambdaQuery()
                    .eq(AbnormalRecord::getBorrowId, record.getId())
                    .eq(AbnormalRecord::getType, AbnormalType.OVERDUE.getCode()));
            if (exists != null && exists > 0) {
                continue;
            }
            AbnormalRecord abnormal = AbnormalRecord.builder()
                    .borrowId(record.getId())
                    .itemId(record.getItemId())
                    .userId(record.getBorrowerId())
                    .type(AbnormalType.OVERDUE.getCode())
                    .description("借用已超过约定归还时间 " + record.getEndTime() + "，系统自动登记逾期")
                    .handleStatus(HandleStatus.PENDING.getCode())
                    .createTime(now)
                    .updateTime(now)
                    .build();
            abnormalRecordMapper.insert(abnormal);
            notificationService.sendAfterCommit(record.getBorrowerId(), NotificationType.OVERDUE,
                    "借用已逾期",
                    "你借用的物品已超过约定归还时间，请尽快归还。",
                    NotificationRelatedType.BORROW, record.getId());
            notificationService.sendAfterCommit(record.getOwnerId(), NotificationType.OVERDUE,
                    "出借物品已逾期",
                    "你出借的物品已超过约定归还时间，请及时联系借用人。",
                    NotificationRelatedType.BORROW, record.getId());
            created++;
        }
        log.info("逾期扫描完成，新增逾期异常记录 {} 条", created);
    }
}
