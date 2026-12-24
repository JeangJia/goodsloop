package com.jeang.glpojo.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;

@Data
@Schema(description = "用户分页查询参数")
public class UserPageQueryDTO implements Serializable {

    private Integer page = 1;

    private Integer pageSize = 10;

    @Schema(description = "用户名/姓名/学号关键字")
    private String keyword;

    @Schema(description = "角色：STUDENT / ADMIN")
    private String role;

    @Schema(description = "状态：1-正常，0-禁用")
    private Integer status;
}
