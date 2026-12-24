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
@Schema(description = "月度趋势项")
public class TrendVO implements Serializable {

    @Schema(description = "月份，格式 yyyy-MM")
    private String month;

    @Schema(description = "借出数量")
    private Long borrowCount;

    @Schema(description = "归还数量")
    private Long returnCount;
}
