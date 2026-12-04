package com.jeang.glserver.service;

import com.jeang.glcommon.enumeration.NotificationType;
import com.jeang.glcommon.result.PageResult;
import com.jeang.glpojo.dto.NotificationPageQueryDTO;

/**
 * 站内通知服务
 */
public interface NotificationService {

    /**
     * 在业务事务提交后发送通知，避免通知失败影响主业务
     */
    void sendAfterCommit(Long userId,
                         NotificationType type,
                         String title,
                         String content,
                         String relatedType,
                         Long relatedId);

    PageResult pageMine(NotificationPageQueryDTO queryDTO);

    long unreadCount();

    void markRead(Long id);

    void markAllRead();
}
