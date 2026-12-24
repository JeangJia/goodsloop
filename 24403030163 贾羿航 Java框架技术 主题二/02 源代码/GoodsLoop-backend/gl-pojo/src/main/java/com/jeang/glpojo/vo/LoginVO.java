package com.jeang.glpojo.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "登录返回数据")
public class LoginVO implements Serializable {

    private Long id;

    private String username;

    private String realName;

    private String nickname;

    private String role;

    private String avatar;

    @Schema(description = "jwt令牌")
    private String token;
}
