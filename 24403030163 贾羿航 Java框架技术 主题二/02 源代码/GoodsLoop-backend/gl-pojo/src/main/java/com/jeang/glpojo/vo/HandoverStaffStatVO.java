package com.jeang.glpojo.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 交接员绩效统计
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "交接员绩效统计")
public class HandoverStaffStatVO implements Serializable {

    private Long staffId;

    private String name;

    private String station;

    @Schema(description = "档案状态：1-启用，0-停用")
    private Integer status;

    @Schema(description = "登记借出次数")
    private Long lendCount;

    @Schema(description = "登记归还次数")
    private Long returnCount;

    @Schema(description = "登记异常次数")
    private Long abnormalCount;

    @Schema(description = "异常上报率：异常次数 / 交接登记次数，保留两位小数")
    private Double abnormalRate;
}
