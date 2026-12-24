package com.jeang.glpojo.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;

@Data
@Schema(description = "异常记录分页查询参数")
public class AbnormalPageQueryDTO implements Serializable {

    private Integer page = 1;

    private Integer pageSize = 10;

    @Schema(description = "异常类型：1-损坏，2-丢失，3-逾期，4-其他")
    private Integer type;

    @Schema(description = "处理状态：0-待处理，1-已处理")
    private Integer handleStatus;

    @Schema(description = "物品名称/上报人关键字")
    private String keyword;

    @Schema(description = "上报人ID")
    private Long userId;
}
