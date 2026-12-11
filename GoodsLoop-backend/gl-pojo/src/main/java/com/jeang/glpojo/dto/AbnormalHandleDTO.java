package com.jeang.glpojo.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

@Data
@Schema(description = "异常处理参数")
public class AbnormalHandleDTO implements Serializable {

    @NotNull(message = "异常记录ID不能为空")
    private Long id;

    @NotBlank(message = "处理说明不能为空")
    @Size(max = 500, message = "处理说明不能超过 500 个字符")
    private String handleRemark;

    @Schema(description = "责任方用户ID，为空表示不判定责任")
    private Long responsibleUserId;
}
