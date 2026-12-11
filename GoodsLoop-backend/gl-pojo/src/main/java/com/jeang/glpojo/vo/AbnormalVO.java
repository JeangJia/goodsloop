package com.jeang.glpojo.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "异常记录")
public class AbnormalVO implements Serializable {

    private Long id;

    private Long borrowId;

    private Long itemId;

    private String itemTitle;

    private String coverImage;

    private Long userId;

    private String reporterName;

    private Long borrowerId;

    private String borrowerName;

    private Long ownerId;

    private String ownerName;

    private Long responsibleUserId;

    private String responsibleUserName;

    private Integer type;

    private String typeDesc;

    private String description;

    private String images;

    private Integer handleStatus;

    private String handleStatusDesc;

    private String handleRemark;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm")
    private LocalDateTime createTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm")
    private LocalDateTime updateTime;
}
