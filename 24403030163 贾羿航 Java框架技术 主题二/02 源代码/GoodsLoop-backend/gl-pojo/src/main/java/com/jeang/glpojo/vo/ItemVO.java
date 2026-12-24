package com.jeang.glpojo.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "物品列表项")
public class ItemVO implements Serializable {

    private Long id;

    private Long ownerId;

    private String ownerName;

    private Long categoryId;

    private String categoryName;

    private String title;

    private String coverImage;

    private String pickupLocation;

    private Integer conditionLevel;

    private String conditionDesc;

    private BigDecimal deposit;

    private BigDecimal itemValue;

    private Integer status;

    private String statusDesc;

    private Integer borrowCount;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm")
    private LocalDateTime createTime;
}
