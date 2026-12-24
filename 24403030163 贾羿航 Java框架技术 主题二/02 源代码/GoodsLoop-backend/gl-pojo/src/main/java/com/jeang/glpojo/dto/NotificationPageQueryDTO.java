package com.jeang.glpojo.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;

import java.io.Serializable;

@Data
@Schema(description = "站内通知分页查询参数")
public class NotificationPageQueryDTO implements Serializable {

    private Integer page = 1;

    private Integer pageSize = 10;

    @Schema(description = "通知类型，不传表示全部")
    private String type;

    @Min(value = 0, message = "阅读状态取值为 0 或 1")
    @Max(value = 1, message = "阅读状态取值为 0 或 1")
    @Schema(description = "0-未读，1-已读，不传表示全部")
    private Integer readStatus;
}
