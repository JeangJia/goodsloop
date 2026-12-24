package com.jeang.glpojo.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

@Data
@Schema(description = "个人资料修改参数")
public class UserProfileDTO implements Serializable {

    @Size(max = 50, message = "昵称长度不能超过 50 位")
    private String nickname;

    @Email(message = "邮箱格式不正确")
    @Size(max = 100, message = "邮箱长度不能超过 100 位")
    private String email;

    @Size(max = 255, message = "头像地址过长")
    private String avatar;
}
