package com.jeang.glserver.task;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.jeang.glcommon.constant.NotificationRelatedType;
import com.jeang.glcommon.enumeration.BorrowStatus;
import com.jeang.glcommon.enumeration.NotificationType;
import com.jeang.glpojo.entity.BorrowRecord;
import com.jeang.glpojo.entity.ShareItem;
import com.jeang.glpojo.entity.UserNotification;
import com.jeang.glserver.mapper.BorrowRecordMapper;
import com.jeang.glserver.mapper.ShareItemMapper;
import com.jeang.glserver.mapper.UserNotificationMapper;
import com.jeang.glserver.service.NotificationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * 归还提醒任务：每小时扫描借用中的记录，
 * 对 24 小时内到期的借用向借用人推送提醒（按借用记录幂等，重复运行不重复发送）
 */
@Component
@Slf4j
public class ReturnReminderTask {

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    @Autowired
    private BorrowRecordMapper borrowRecordMapper;

    @Autowired
    private ShareItemMapper shareItemMapper;

    @Autowired
    private UserNotificationMapper notificationMapper;

    @Autowired
    private NotificationService notificationService;

    @Scheduled(cron = "0 30 * * * ?")
    public void scanDueSoon() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime deadline = now.plusHours(24);
        List<BorrowRecord> dueSoonRecords = borrowRecordMapper.selectList(Wrappers.<BorrowRecord>lambdaQuery()
                .eq(BorrowRecord::getStatus, BorrowStatus.BORROWED.getCode())
                .gt(BorrowRecord::getEndTime, now)
                .le(BorrowRecord::getEndTime, deadline));
        if (dueSoonRecords.isEmpty()) {
            return;
        }

        int sent = 0;
        for (BorrowRecord record : dueSoonRecords) {
            // 幂等：同一条借用记录只提醒一次
            Long exists = notificationMapper.selectCount(Wrappers.<UserNotification>lambdaQuery()
                    .eq(UserNotification::getType, NotificationType.RETURN_REMIND.getCode())
                    .eq(UserNotification::getRelatedType, NotificationRelatedType.BORROW)
                    .eq(UserNotification::getRelatedId, record.getId()));
            if (exists != null && exists > 0) {
                continue;
            }
            ShareItem item = shareItemMapper.selectById(record.getItemId());
            String itemName = item == null ? "物品" : item.getTitle();
            notificationService.sendAfterCommit(record.getBorrowerId(), NotificationType.RETURN_REMIND,
                    "归还提醒",
                    "你借用的「" + itemName + "」将于 " + record.getEndTime().format(TIME_FORMAT)
                            + " 到期归还，请按时归还或与物主协商。",
                    NotificationRelatedType.BORROW, record.getId());
            sent++;
        }
        log.info("归还提醒扫描完成，新增提醒 {} 条", sent);
    }
}
