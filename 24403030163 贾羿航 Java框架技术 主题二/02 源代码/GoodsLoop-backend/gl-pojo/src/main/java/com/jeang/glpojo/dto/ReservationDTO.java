package com.jeang.glpojo.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

@Data
@Schema(description = "借用预约参数")
public class ReservationDTO implements Serializable {

    @NotNull(message = "物品ID不能为空")
    private Long itemId;

    @NotNull(message = "请选择预约开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm")
    private LocalDateTime startTime;

    @NotNull(message = "请选择预约结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm")
    private LocalDateTime endTime;

    @Size(max = 500, message = "备注不能超过 500 个字符")
    private String remark;
}
