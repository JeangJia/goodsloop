package com.jeang.glpojo.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;

@Data
@Schema(description = "物品分页查询参数")
public class ItemPageQueryDTO implements Serializable {

    private Integer page = 1;

    private Integer pageSize = 10;

    @Schema(description = "名称关键字")
    private String keyword;

    private Long categoryId;

    @Schema(description = "状态：0-待审核，1-可借，2-借出中，3-已下架，4-已驳回")
    private Integer status;

    @Schema(description = "物主ID")
    private Long ownerId;

    @Schema(description = "排序：latest-最新发布，popular-最热借用")
    private String sort = "latest";

    /**
     * 服务端内部标记：物品广场只展示可借/借出中的物品，避免用户过滤到待审核、已下架等状态。
     */
    @Schema(hidden = true)
    private Boolean publicView;
}
