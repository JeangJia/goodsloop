package com.jeang.glpojo.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

@Data
@Schema(description = "物品审核参数")
public class AuditDTO implements Serializable {

    @NotNull(message = "物品ID不能为空")
    private Long id;

    @NotNull(message = "请选择审核结果")
    @Schema(description = "true-通过，false-驳回")
    private Boolean approved;

    @Size(max = 255, message = "审核意见不能超过 255 个字符")
    @Schema(description = "审核意见，驳回时必填")
    private String auditRemark;
}
