package com.jeang.glpojo.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ReviewSubmitDTO {

    @NotNull(message = "借用记录不能为空")
    @Schema(description = "借用记录ID")
    private Long borrowId;

    @NotNull(message = "评分不能为空")
    @Min(value = 1, message = "评分最低 1 分")
    @Max(value = 5, message = "评分最高 5 分")
    @Schema(description = "评分：1-5")
    private Integer rating;

    @Size(max = 500, message = "评价内容不能超过 500 个字符")
    @Schema(description = "评价内容")
    private String content;
}
