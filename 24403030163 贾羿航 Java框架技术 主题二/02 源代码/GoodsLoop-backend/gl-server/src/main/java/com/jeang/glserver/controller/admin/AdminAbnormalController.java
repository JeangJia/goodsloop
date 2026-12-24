package com.jeang.glserver.controller.admin;

import com.jeang.glcommon.result.PageResult;
import com.jeang.glcommon.result.Result;
import com.jeang.glpojo.dto.AbnormalHandleDTO;
import com.jeang.glpojo.dto.AbnormalPageQueryDTO;
import com.jeang.glserver.service.AbnormalService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端异常处理
 */
@RestController
@RequestMapping("/admin/abnormal")
@Slf4j
@Tag(name = "管理端-异常处理")
public class AdminAbnormalController {

    @Autowired
    private AbnormalService abnormalService;

    @GetMapping("/page")
    @Operation(summary = "异常记录分页查询")
    public Result<PageResult> page(AbnormalPageQueryDTO queryDTO) {
        return Result.success(abnormalService.pageAll(queryDTO));
    }

    @PutMapping("/handle")
    @Operation(summary = "处理异常记录")
    public Result<String> handle(@RequestBody @Valid AbnormalHandleDTO handleDTO) {
        abnormalService.handle(handleDTO);
        return Result.success();
    }
}
