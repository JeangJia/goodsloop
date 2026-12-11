package com.jeang.glserver.controller.user;

import com.jeang.glcommon.result.PageResult;
import com.jeang.glcommon.result.Result;
import com.jeang.glpojo.dto.ReviewSubmitDTO;
import com.jeang.glpojo.vo.UserCreditVO;
import com.jeang.glserver.service.ReviewService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/user/review")
@Slf4j
@Tag(name = "用户端-归还评价")
public class ReviewController {

    @Autowired
    private ReviewService reviewService;

    @GetMapping("/pending")
    @Operation(summary = "待评价记录")
    public Result<PageResult> pending(@RequestParam(defaultValue = "1") Integer page,
                                      @RequestParam(defaultValue = "10") Integer pageSize) {
        return Result.success(reviewService.pending(page, pageSize));
    }

    @GetMapping("/received")
    @Operation(summary = "我收到的评价")
    public Result<PageResult> received(@RequestParam(defaultValue = "1") Integer page,
                                       @RequestParam(defaultValue = "10") Integer pageSize) {
        return Result.success(reviewService.received(page, pageSize));
    }

    @PostMapping
    @Operation(summary = "提交评价")
    public Result<String> submit(@RequestBody @Valid ReviewSubmitDTO submitDTO) {
        reviewService.submit(submitDTO);
        return Result.success();
    }

    @GetMapping("/credit")
    @Operation(summary = "我的信用档案")
    public Result<UserCreditVO> credit() {
        return Result.success(reviewService.currentCredit());
    }
}
