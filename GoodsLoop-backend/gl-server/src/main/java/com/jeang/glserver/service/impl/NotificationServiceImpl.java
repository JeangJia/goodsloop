package com.jeang.glserver.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jeang.glcommon.constant.MessageConstant;
import com.jeang.glcommon.context.BaseContext;
import com.jeang.glcommon.enumeration.NotificationType;
import com.jeang.glcommon.exception.BaseException;
import com.jeang.glcommon.result.PageResult;
import com.jeang.glcommon.utils.PageUtil;
import com.jeang.glpojo.dto.NotificationPageQueryDTO;
import com.jeang.glpojo.entity.UserNotification;
import com.jeang.glpojo.vo.NotificationVO;
import com.jeang.glserver.mapper.UserNotificationMapper;
import com.jeang.glserver.service.NotificationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;

@Service
@Slf4j
public class NotificationServiceImpl implements NotificationService {

    private static final int TITLE_MAX_LENGTH = 100;

    private static final int CONTENT_MAX_LENGTH = 500;

    @Autowired
    private UserNotificationMapper notificationMapper;

    @Override
    public void sendAfterCommit(Long userId,
                                NotificationType type,
                                String title,
                                String content,
                                String relatedType,
                                Long relatedId) {
        if (userId == null || type == null) {
            return;
        }
        Runnable task = () -> {
            try {
                send(userId, type, title, content, relatedType, relatedId);
            } catch (Exception e) {
                // 通知属于附加能力，失败只记录日志，不影响已经提交的借还业务
                log.error("发送站内通知失败，userId={}, type={}", userId, type.getCode(), e);
            }
        };
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    task.run();
                }
            });
        } else {
            task.run();
        }
    }

    @Override
    public PageResult pageMine(NotificationPageQueryDTO queryDTO) {
        Long userId = BaseContext.getCurrentId();
        LambdaQueryWrapper<UserNotification> wrapper = Wrappers.<UserNotification>lambdaQuery()
                .eq(UserNotification::getUserId, userId)
                .eq(StringUtils.hasText(queryDTO.getType()), UserNotification::getType, queryDTO.getType())
                .eq(queryDTO.getReadStatus() != null, UserNotification::getReadStatus, queryDTO.getReadStatus())
                .orderByDesc(UserNotification::getCreateTime)
                .orderByDesc(UserNotification::getId);

        Page<UserNotification> page = new Page<>(PageUtil.page(queryDTO.getPage()),
                PageUtil.pageSize(queryDTO.getPageSize()));
        Page<UserNotification> result = notificationMapper.selectPage(page, wrapper);
        List<NotificationVO> records = result.getRecords().stream().map(this::toVO).toList();
        return new PageResult(result.getTotal(), records);
    }

    @Override
    public long unreadCount() {
        Long count = notificationMapper.selectCount(Wrappers.<UserNotification>lambdaQuery()
                .eq(UserNotification::getUserId, BaseContext.getCurrentId())
                .eq(UserNotification::getReadStatus, 0));
        return count == null ? 0L : count;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void markRead(Long id) {
        Long userId = BaseContext.getCurrentId();
        UserNotification notification = notificationMapper.selectById(id);
        if (notification == null || !userId.equals(notification.getUserId())) {
            throw new BaseException(MessageConstant.NOTIFICATION_NOT_FOUND);
        }
        if (notification.getReadStatus() != null && notification.getReadStatus() == 1) {
            return;
        }
        notificationMapper.update(null, Wrappers.<UserNotification>lambdaUpdate()
                .eq(UserNotification::getId, id)
                .eq(UserNotification::getUserId, userId)
                .set(UserNotification::getReadStatus, 1)
                .set(UserNotification::getUpdateTime, LocalDateTime.now()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void markAllRead() {
        notificationMapper.update(null, Wrappers.<UserNotification>lambdaUpdate()
                .eq(UserNotification::getUserId, BaseContext.getCurrentId())
                .eq(UserNotification::getReadStatus, 0)
                .set(UserNotification::getReadStatus, 1)
                .set(UserNotification::getUpdateTime, LocalDateTime.now()));
    }

    private void send(Long userId,
                      NotificationType type,
                      String title,
                      String content,
                      String relatedType,
                      Long relatedId) {
        LocalDateTime now = LocalDateTime.now();
        UserNotification notification = UserNotification.builder()
                .userId(userId)
                .type(type.getCode())
                .title(truncate(title, TITLE_MAX_LENGTH))
                .content(truncate(content, CONTENT_MAX_LENGTH))
                .relatedType(relatedType)
                .relatedId(relatedId)
                .readStatus(0)
                .createTime(now)
                .updateTime(now)
                .build();
        notificationMapper.insert(notification);
        log.debug("站内通知已发送，userId={}, type={}, relatedId={}", userId, type.getCode(), relatedId);
    }

    private NotificationVO toVO(UserNotification notification) {
        return NotificationVO.builder()
                .id(notification.getId())
                .type(notification.getType())
                .typeDesc(NotificationType.descOf(notification.getType()))
                .title(notification.getTitle())
                .content(notification.getContent())
                .relatedType(notification.getRelatedType())
                .relatedId(notification.getRelatedId())
                .readStatus(notification.getReadStatus())
                .createTime(notification.getCreateTime())
                .build();
    }

    private String truncate(String value, int maxLength) {
        if (value == null) {
            return "";
        }
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }
}
