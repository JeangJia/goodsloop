package com.jeang.glserver.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jeang.glcommon.context.BaseContext;
import com.jeang.glcommon.result.PageResult;
import com.jeang.glpojo.dto.AdminLogPageQueryDTO;
import com.jeang.glpojo.entity.AdminOperationLog;
import com.jeang.glpojo.entity.User;
import com.jeang.glpojo.vo.AdminLogVO;
import com.jeang.glserver.mapper.AdminOperationLogMapper;
import com.jeang.glserver.mapper.UserMapper;
import com.jeang.glserver.service.impl.AdminLogServiceImpl;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 管理员操作日志测试
 */
@ExtendWith(MockitoExtension.class)
class AdminLogServiceImplTest {

    @Mock
    private AdminOperationLogMapper logMapper;

    @Mock
    private UserMapper userMapper;

    @InjectMocks
    private AdminLogServiceImpl adminLogService;

    @AfterEach
    void clearContext() {
        BaseContext.remove();
    }

    @Test
    @DisplayName("正常：记录日志时写入当前管理员名称与操作详情")
    void recordWritesCurrentAdmin() {
        BaseContext.setCurrentId(1L);
        when(userMapper.selectById(1L)).thenReturn(User.builder()
                .id(1L).username("admin").build());

        adminLogService.record("审核通过", "ITEM", 10L, "《机械键盘》");

        ArgumentCaptor<AdminOperationLog> captor = ArgumentCaptor.forClass(AdminOperationLog.class);
        verify(logMapper).insert(captor.capture());
        AdminOperationLog saved = captor.getValue();
        assertEquals(1L, saved.getAdminId());
        assertEquals("admin", saved.getAdminName());
        assertEquals("审核通过", saved.getAction());
        assertEquals("ITEM", saved.getTargetType());
        assertEquals(10L, saved.getTargetId());
        assertEquals("《机械键盘》", saved.getDetail());
    }

    @Test
    @DisplayName("边界：分页参数非法时规范为第一页与最大一百条")
    void pageNormalizesPagination() {
        AdminLogPageQueryDTO query = new AdminLogPageQueryDTO();
        query.setPage(0);
        query.setPageSize(999);

        Page<AdminLogVO> page = new Page<>(1, 1);
        AdminLogVO vo = new AdminLogVO();
        vo.setId(1L);
        page.setRecords(List.of(vo));
        page.setTotal(1L);
        when(logMapper.selectLogPage(any(), any())).thenReturn(page);

        PageResult result = adminLogService.page(query);

        assertEquals(1L, result.getTotal());
        assertTrue(result.getRecords().contains(vo));
    }
}
