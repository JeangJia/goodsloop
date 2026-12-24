package com.jeang.glserver.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jeang.glcommon.context.BaseContext;
import com.jeang.glcommon.result.PageResult;
import com.jeang.glcommon.utils.PageUtil;
import com.jeang.glpojo.dto.AdminLogPageQueryDTO;
import com.jeang.glpojo.entity.AdminOperationLog;
import com.jeang.glpojo.entity.User;
import com.jeang.glpojo.vo.AdminLogVO;
import com.jeang.glserver.mapper.AdminOperationLogMapper;
import com.jeang.glserver.mapper.UserMapper;
import com.jeang.glserver.service.AdminLogService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;

@Service
@Slf4j
public class AdminLogServiceImpl implements AdminLogService {

    @Autowired
    private AdminOperationLogMapper logMapper;

    @Autowired
    private UserMapper userMapper;

    @Override
    public void record(String action, String targetType, Long targetId, String detail) {
        Long adminId = BaseContext.getCurrentId();
        String adminName = "系统";
        if (adminId != null) {
            User user = userMapper.selectById(adminId);
            if (user != null) {
                adminName = user.getUsername();
            }
        }
        logMapper.insert(AdminOperationLog.builder()
                .adminId(adminId == null ? 0L : adminId)
                .adminName(adminName)
                .action(action)
                .targetType(targetType)
                .targetId(targetId)
                .detail(StringUtils.hasText(detail) ? detail.substring(0, Math.min(detail.length(), 500)) : null)
                .createTime(LocalDateTime.now())
                .build());
        log.info("记录管理员操作：{} {} {} {}", adminName, action, targetType, targetId);
    }

    @Override
    public PageResult page(AdminLogPageQueryDTO queryDTO) {
        int pageNo = PageUtil.page(queryDTO.getPage());
        int pageSize = PageUtil.pageSize(queryDTO.getPageSize());
        Page<AdminLogVO> page = new Page<>(pageNo, pageSize);
        IPage<AdminLogVO> result = logMapper.selectLogPage(page, queryDTO);
        return new PageResult(result.getTotal(), result.getRecords());
    }
}
