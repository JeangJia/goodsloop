package com.jeang.glserver.service;

import com.jeang.glcommon.result.PageResult;
import com.jeang.glpojo.dto.AbnormalDTO;
import com.jeang.glpojo.dto.AbnormalHandleDTO;
import com.jeang.glpojo.dto.AbnormalPageQueryDTO;

/**
 * 异常记录服务
 */
public interface AbnormalService {

    /**
     * 登记异常（借用双方可操作）
     */
    void report(AbnormalDTO abnormalDTO);

    /**
     * 我上报的异常
     */
    PageResult pageMine(AbnormalPageQueryDTO queryDTO);

    /**
     * 管理端全量分页
     */
    PageResult pageAll(AbnormalPageQueryDTO queryDTO);

    /**
     * 管理端处理异常
     */
    void handle(AbnormalHandleDTO handleDTO);
}
