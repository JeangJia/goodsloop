package com.jeang.glpojo.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
public class AdminLogPageQueryDTO {

    @Schema(description = "页码")
    private Integer page = 1;

    @Schema(description = "每页条数")
    private Integer pageSize = 10;

    @Schema(description = "关键字：管理员名称或详情")
    private String keyword;

    @Schema(description = "操作动作")
    private String action;
}
