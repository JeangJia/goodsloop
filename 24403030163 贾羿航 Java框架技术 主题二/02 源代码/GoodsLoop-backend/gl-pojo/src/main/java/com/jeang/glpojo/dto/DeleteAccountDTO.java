package com.jeang.glpojo.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.io.Serializable;

@Data
@Schema(description = "注销账号参数")
public class DeleteAccountDTO implements Serializable {

    @NotBlank(message = "请输入登录密码")
    private String password;
}
