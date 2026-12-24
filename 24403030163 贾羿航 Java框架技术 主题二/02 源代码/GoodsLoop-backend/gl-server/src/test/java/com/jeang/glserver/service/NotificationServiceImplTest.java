package com.jeang.glserver.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jeang.glcommon.context.BaseContext;
import com.jeang.glcommon.enumeration.NotificationType;
import com.jeang.glcommon.exception.BaseException;
import com.jeang.glpojo.dto.NotificationPageQueryDTO;
import com.jeang.glpojo.entity.UserNotification;
import com.jeang.glpojo.vo.NotificationVO;
import com.jeang.glserver.mapper.UserNotificationMapper;
import com.jeang.glserver.service.impl.NotificationServiceImpl;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationServiceImplTest {

    @Mock
    private UserNotificationMapper notificationMapper;

    @InjectMocks
    private NotificationServiceImpl notificationService;

    @BeforeAll
    static void initTableInfo() {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""),
                UserNotification.class);
    }

    @BeforeEach
    void setUp() {
        BaseContext.setCurrentId(3L);
    }

    @AfterEach
    void tearDown() {
        BaseContext.remove();
    }

    @Test
    @DisplayName("正常：无事务时直接写入站内通知并截断超长内容")
    void sendInsertsNotification() {
        notificationService.sendAfterCommit(2L, NotificationType.RESERVATION_CREATED,
                "收到新的借用预约", "a".repeat(600), "BORROW", 9L);

        ArgumentCaptor<UserNotification> captor = ArgumentCaptor.forClass(UserNotification.class);
        verify(notificationMapper).insert(captor.capture());
        UserNotification saved = captor.getValue();
        assertEquals(2L, saved.getUserId());
        assertEquals("RESERVATION_CREATED", saved.getType());
        assertEquals(0, saved.getReadStatus());
        assertEquals(500, saved.getContent().length());
    }

    @Test
    @DisplayName("正常：未读数量按当前用户统计")
    void unreadCountUsesCurrentUser() {
        when(notificationMapper.selectCount(any())).thenReturn(4L);

        assertEquals(4L, notificationService.unreadCount());
    }

    @Test
    @DisplayName("正常：通知分页返回类型描述与未读状态")
    void pageMineMapsView() {
        UserNotification notification = UserNotification.builder()
                .id(1L).userId(3L).type("BORROW_LENT").title("物品已借出")
                .content("请按时归还").readStatus(0).createTime(LocalDateTime.now()).build();
        Page<UserNotification> page = new Page<>();
        page.setTotal(1);
        page.setRecords(List.of(notification));
        when(notificationMapper.selectPage(any(), any())).thenReturn(page);

        var result = notificationService.pageMine(new NotificationPageQueryDTO());

        assertEquals(1L, result.getTotal());
        NotificationVO vo = (NotificationVO) result.getRecords().get(0);
        assertEquals("确认借出", vo.getTypeDesc());
        assertEquals(0, vo.getReadStatus());
    }

    @Test
    @DisplayName("边界：不能读取其他用户的通知")
    void markReadRejectsOtherUser() {
        when(notificationMapper.selectById(1L)).thenReturn(UserNotification.builder()
                .id(1L).userId(99L).readStatus(0).build());

        assertThrows(BaseException.class, () -> notificationService.markRead(1L));
        verify(notificationMapper, never()).update(any(), any());
    }

    @Test
    @DisplayName("正常：标记单条通知已读")
    void markReadUpdatesStatus() {
        when(notificationMapper.selectById(1L)).thenReturn(UserNotification.builder()
                .id(1L).userId(3L).readStatus(0).build());

        notificationService.markRead(1L);

        verify(notificationMapper).update(any(), any());
    }

    @Test
    @DisplayName("正常：全部标记已读只更新当前用户未读通知")
    void markAllReadUpdatesCurrentUser() {
        notificationService.markAllRead();

        verify(notificationMapper).update(any(), any());
    }
}
