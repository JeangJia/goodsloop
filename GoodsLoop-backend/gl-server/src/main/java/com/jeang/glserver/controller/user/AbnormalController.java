package com.jeang.glserver.controller.user;

import com.jeang.glcommon.result.PageResult;
import com.jeang.glcommon.result.Result;
import com.jeang.glpojo.dto.AbnormalDTO;
import com.jeang.glpojo.dto.AbnormalPageQueryDTO;
import com.jeang.glserver.service.AbnormalService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用户端异常上报
 */
@RestController
@RequestMapping("/user/abnormal")
@Slf4j
@Tag(name = "用户端-异常记录")
public class AbnormalController {

    @Autowired
    private AbnormalService abnormalService;

    @PostMapping
    @Operation(summary = "登记异常")
    public Result<String> report(@RequestBody @Valid AbnormalDTO abnormalDTO) {
        abnormalService.report(abnormalDTO);
        return Result.success();
    }

    @GetMapping("/my")
    @Operation(summary = "我上报的异常记录")
    public Result<PageResult> my(AbnormalPageQueryDTO queryDTO) {
        return Result.success(abnormalService.pageMine(queryDTO));
    }
}
