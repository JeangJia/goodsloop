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
@Schema(description = "统计概览")
public class StatOverviewVO implements Serializable {

    @Schema(description = "物品总数")
    private Long itemTotal;

    @Schema(description = "可借物品数")
    private Long availableCount;

    @Schema(description = "借出中物品数")
    private Long lentCount;

    @Schema(description = "待审核物品数")
    private Long pendingAuditCount;

    @Schema(description = "有效预约数")
    private Long activeReservationCount;

    @Schema(description = "借用中记录数")
    private Long borrowingCount;

    @Schema(description = "已归还记录数")
    private Long returnedCount;

    @Schema(description = "异常记录数")
    private Long abnormalCount;

    @Schema(description = "注册用户数")
    private Long userCount;

    @Schema(description = "异常率（异常数/已归还数）")
    private Double abnormalRate;
}
