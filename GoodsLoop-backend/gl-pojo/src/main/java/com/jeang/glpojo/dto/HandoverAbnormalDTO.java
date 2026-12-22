package com.jeang.glpojo.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class HandoverAbnormalDTO {
    @NotNull(message = "请选择交接员")
    private Long staffId;

    @NotNull(message = "请选择异常类型")
    @Min(value = 1, message = "异常类型不正确")
    @Max(value = 4, message = "异常类型不正确")
    private Integer type;

    @NotBlank(message = "请填写异常情况")
    @Size(max = 800, message = "异常情况不能超过 800 个字符")
    private String description;
}
