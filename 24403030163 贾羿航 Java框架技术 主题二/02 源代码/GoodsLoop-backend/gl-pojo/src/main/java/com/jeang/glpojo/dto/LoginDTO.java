package com.jeang.glpojo.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.io.Serializable;

@Data
@Schema(description = "登录参数")
public class LoginDTO implements Serializable {

    @NotBlank(message = "用户名不能为空")
    @Schema(description = "登录账号")
    private String username;

    @NotBlank(message = "密码不能为空")
    @Schema(description = "登录密码")
    private String password;

    @Schema(description = "管理端登录身份：ADMIN-管理员，HANDOVER-交接员；不传时按账号角色判断")
    private String role;
}
