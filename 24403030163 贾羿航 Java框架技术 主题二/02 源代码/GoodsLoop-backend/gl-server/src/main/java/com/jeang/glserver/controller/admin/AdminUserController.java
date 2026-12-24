package com.jeang.glserver.controller.admin;

import com.jeang.glcommon.result.PageResult;
import com.jeang.glcommon.result.Result;
import com.jeang.glpojo.dto.UserPageQueryDTO;
import com.jeang.glpojo.vo.UserCreditVO;
import com.jeang.glpojo.vo.UserVO;
import com.jeang.glserver.service.ReviewService;
import com.jeang.glserver.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端用户管理
 */
@RestController
@RequestMapping("/admin/user")
@Slf4j
@Validated
@Tag(name = "管理端-用户管理")
public class AdminUserController {

    @Autowired
    private UserService userService;

    @Autowired
    private ReviewService reviewService;

    @GetMapping("/page")
    @Operation(summary = "用户分页查询")
    public Result<PageResult> page(UserPageQueryDTO queryDTO) {
        return Result.success(userService.pageQuery(queryDTO));
    }

    @GetMapping("/{id}")
    @Operation(summary = "查询用户详情")
    public Result<UserVO> getById(@PathVariable Long id) {
        return Result.success(userService.getById(id));
    }

    @PutMapping("/{id}/status")
    @Operation(summary = "启用/禁用用户")
    public Result<String> updateStatus(@PathVariable Long id,
                                       @RequestParam @Min(0) @Max(1) Integer status) {
        userService.updateStatus(id, status);
        return Result.success();
    }

    @PutMapping("/{id}/reset-password")
    @Operation(summary = "重置用户密码为 123456")
    public Result<String> resetPassword(@PathVariable Long id) {
        userService.resetPassword(id);
        return Result.success();
    }

    @GetMapping("/{id}/credit")
    @Operation(summary = "查询用户信用档案")
    public Result<UserCreditVO> credit(@PathVariable Long id) {
        return Result.success(reviewService.creditOf(id));
    }
}
