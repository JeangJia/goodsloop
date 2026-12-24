package com.jeang.glserver.controller.user;

import com.jeang.glcommon.result.PageResult;
import com.jeang.glcommon.result.Result;
import com.jeang.glpojo.dto.NotificationPageQueryDTO;
import com.jeang.glserver.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用户端站内通知
 */
@RestController
@RequestMapping("/user/notification")
@Slf4j
@Tag(name = "用户端-站内通知")
public class NotificationController {

    @Autowired
    private NotificationService notificationService;

    @GetMapping("/page")
    @Operation(summary = "我的通知分页")
    public Result<PageResult> page(NotificationPageQueryDTO queryDTO) {
        return Result.success(notificationService.pageMine(queryDTO));
    }

    @GetMapping("/unread-count")
    @Operation(summary = "未读通知数量")
    public Result<Long> unreadCount() {
        return Result.success(notificationService.unreadCount());
    }

    @PutMapping("/{id}/read")
    @Operation(summary = "标记单条通知已读")
    public Result<String> markRead(@PathVariable Long id) {
        notificationService.markRead(id);
        return Result.success();
    }

    @PutMapping("/read-all")
    @Operation(summary = "全部标记已读")
    public Result<String> markAllRead() {
        notificationService.markAllRead();
        return Result.success();
    }
}
