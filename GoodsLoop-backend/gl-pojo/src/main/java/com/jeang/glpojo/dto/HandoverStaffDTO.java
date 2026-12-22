package com.jeang.glpojo.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class HandoverStaffDTO {
    @NotBlank(message = "请填写交接员姓名")
    @Size(max = 50, message = "姓名不能超过 50 个字符")
    private String name;

    @NotBlank(message = "请填写服务站")
    @Size(max = 100, message = "服务站不能超过 100 个字符")
    private String station;

    @NotNull(message = "请选择状态")
    @Min(value = 0, message = "状态不正确")
    @Max(value = 1, message = "状态不正确")
    private Integer status;
}
