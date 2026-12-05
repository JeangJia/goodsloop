package com.jeang.glserver.controller.admin;

import com.jeang.glcommon.result.PageResult;
import com.jeang.glcommon.result.Result;
import com.jeang.glpojo.dto.AdminLogPageQueryDTO;
import com.jeang.glserver.service.AdminLogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/log")
@Slf4j
@Tag(name = "管理端-操作日志")
public class AdminLogController {

    @Autowired
    private AdminLogService adminLogService;

    @GetMapping("/page")
    @Operation(summary = "操作日志分页查询")
    public Result<PageResult> page(AdminLogPageQueryDTO queryDTO) {
        return Result.success(adminLogService.page(queryDTO));
    }
}
