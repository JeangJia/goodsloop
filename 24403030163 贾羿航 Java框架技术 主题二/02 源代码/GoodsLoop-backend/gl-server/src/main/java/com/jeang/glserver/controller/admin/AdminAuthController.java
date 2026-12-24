package com.jeang.glserver.controller.admin;

import com.jeang.glcommon.result.Result;
import com.jeang.glpojo.dto.LoginDTO;
import com.jeang.glpojo.vo.LoginVO;
import com.jeang.glpojo.vo.UserVO;
import com.jeang.glserver.service.AuthTokenService;
import com.jeang.glserver.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端登录认证
 */
@RestController
@RequestMapping("/admin/auth")
@Slf4j
@Tag(name = "管理端-认证")
public class AdminAuthController {

    @Autowired
    private UserService userService;

    @Autowired
    private AuthTokenService authTokenService;

    @PostMapping("/login")
    @Operation(summary = "管理员登录")
    public Result<LoginVO> login(@RequestBody @Valid LoginDTO loginDTO) {
        log.info("管理员登录：{}", loginDTO.getUsername());
        return Result.success(userService.adminLogin(loginDTO));
    }

    @GetMapping("/me")
    @Operation(summary = "查询当前管理员")
    public Result<UserVO> me() {
        return Result.success(userService.getCurrentUser());
    }

    @PostMapping("/logout")
    @Operation(summary = "管理员退出")
    public Result<String> logout(HttpServletRequest request) {
        authTokenService.revokeCurrentToken(request);
        return Result.success();
    }
}
