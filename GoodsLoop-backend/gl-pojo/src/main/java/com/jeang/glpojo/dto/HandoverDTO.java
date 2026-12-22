package com.jeang.glpojo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class HandoverDTO {
    @NotNull(message = "请选择交接员")
    private Long staffId;

    @NotBlank(message = "请填写物品检查情况")
    @Size(max = 500, message = "检查情况不能超过 500 个字符")
    private String conditionNote;

    @Size(max = 6, message = "交接码长度不能超过 6 位")
    private String handoverCode;
}
