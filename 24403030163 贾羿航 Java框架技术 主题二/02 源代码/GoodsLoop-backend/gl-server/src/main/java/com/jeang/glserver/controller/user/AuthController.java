package com.jeang.glserver.controller.user;

import com.jeang.glcommon.result.Result;
import com.jeang.glpojo.dto.ChangePasswordDTO;
import com.jeang.glpojo.dto.DeleteAccountDTO;
import com.jeang.glpojo.dto.LoginDTO;
import com.jeang.glpojo.dto.RegisterDTO;
import com.jeang.glpojo.dto.UserProfileDTO;
import com.jeang.glpojo.vo.LoginVO;
import com.jeang.glpojo.vo.UserVO;
import com.jeang.glserver.service.AuthTokenService;
import com.jeang.glserver.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.servlet.http.HttpServletRequest;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 登录、注册与当前用户
 */
@RestController
@RequestMapping("/user/auth")
@Slf4j
@Tag(name = "用户认证")
public class AuthController {

    @Autowired
    private UserService userService;

    @Autowired
    private AuthTokenService authTokenService;

    @PostMapping("/login")
    @Operation(summary = "登录")
    public Result<LoginVO> login(@RequestBody @Valid LoginDTO loginDTO) {
        log.info("用户登录：{}", loginDTO.getUsername());
        return Result.success(userService.login(loginDTO));
    }

    @PostMapping("/register")
    @Operation(summary = "学生注册")
    public Result<String> register(@RequestBody @Valid RegisterDTO registerDTO) {
        log.info("学生注册：{}", registerDTO.getUsername());
        userService.register(registerDTO);
        return Result.success();
    }

    @GetMapping("/me")
    @Operation(summary = "查询当前登录用户")
    public Result<UserVO> me() {
        return Result.success(userService.getCurrentUser());
    }

    @PostMapping("/logout")
    @Operation(summary = "退出登录")
    public Result<String> logout(HttpServletRequest request) {
        authTokenService.revokeCurrentToken(request);
        return Result.success();
    }

    @PutMapping("/profile")
    @Operation(summary = "修改个人资料")
    public Result<UserVO> updateProfile(@RequestBody @Valid UserProfileDTO profileDTO) {
        return Result.success(userService.updateProfile(profileDTO));
    }

    @PutMapping("/password")
    @Operation(summary = "修改登录密码")
    public Result<String> changePassword(@RequestBody @Valid ChangePasswordDTO passwordDTO) {
        userService.changePassword(passwordDTO);
        return Result.success();
    }

    @DeleteMapping("/account")
    @Operation(summary = "注销账号")
    public Result<String> deleteAccount(@RequestBody @Valid DeleteAccountDTO accountDTO) {
        userService.deleteAccount(accountDTO);
        return Result.success();
    }
}
