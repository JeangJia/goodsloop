package com.jeang.glpojo.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;

@Data
@Schema(description = "借用记录分页查询参数")
public class BorrowPageQueryDTO implements Serializable {

    private Integer page = 1;

    private Integer pageSize = 10;

    @Schema(description = "状态：0-待借出，1-借用中，2-已归还，3-已取消，4-已驳回，5-待确认归还")
    private Integer status;

    @Schema(hidden = true)
    private Boolean excludeReturned;

    @Schema(description = "我的借用是否包含已归还记录")
    private Boolean includeReturned;

    private Long itemId;

    @Schema(description = "物品名称/借用人/物主关键字")
    private String keyword;

    @Schema(description = "开始时间范围（yyyy-MM-dd）")
    private String startDate;

    @Schema(description = "结束时间范围（yyyy-MM-dd）")
    private String endDate;

    private Long borrowerId;

    private Long ownerId;
}
