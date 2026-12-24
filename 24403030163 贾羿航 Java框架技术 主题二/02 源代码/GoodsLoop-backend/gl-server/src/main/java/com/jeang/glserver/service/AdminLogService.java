package com.jeang.glserver.service;

import com.jeang.glcommon.result.PageResult;
import com.jeang.glpojo.dto.AdminLogPageQueryDTO;

public interface AdminLogService {

    void record(String action, String targetType, Long targetId, String detail);

    PageResult page(AdminLogPageQueryDTO queryDTO);
}
