package com.jeang.glpojo.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

@Data
@Schema(description = "异常登记参数")
public class AbnormalDTO implements Serializable {

    @NotNull(message = "借用记录ID不能为空")
    private Long borrowId;

    @NotNull(message = "请选择异常类型")
    @Min(value = 1, message = "异常类型取值为 1-4")
    @Max(value = 4, message = "异常类型取值为 1-4")
    @Schema(description = "1-损坏，2-丢失，3-逾期，4-其他")
    private Integer type;

    @NotBlank(message = "异常描述不能为空")
    @Size(max = 1000, message = "异常描述不能超过 1000 个字符")
    private String description;

    @Size(max = 1000, message = "图片地址过长")
    @Schema(description = "图片地址，多个以逗号分隔")
    private String images;
}
