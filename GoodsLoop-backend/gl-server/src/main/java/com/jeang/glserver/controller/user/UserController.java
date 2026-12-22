package com.jeang.glserver.controller.user;

import com.jeang.glcommon.result.Result;
import com.jeang.glpojo.vo.UserPublicProfileVO;
import com.jeang.glserver.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/user/user")
@Slf4j
@Tag(name = "用户端-用户公开主页")
public class UserController {

    @Autowired
    private UserService userService;

    @GetMapping("/{id}")
    @Operation(summary = "查看用户公开主页")
    public Result<UserPublicProfileVO> profile(@PathVariable Long id) {
        return Result.success(userService.getPublicProfile(id));
    }
}
