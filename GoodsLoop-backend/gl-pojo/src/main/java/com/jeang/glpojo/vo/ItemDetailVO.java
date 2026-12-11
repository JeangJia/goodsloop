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
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "物品详情")
public class ItemDetailVO implements Serializable {

    private Long id;

    private Long ownerId;

    private String ownerName;

    private String ownerAvatar;

    private String ownerPhone;

    @Schema(description = "物主信用分")
    private Integer ownerCreditScore;

    @Schema(description = "物主收到的评价数")
    private Long ownerReviewCount;

    @Schema(description = "物主平均评分")
    private BigDecimal ownerAverageRating;

    @Schema(description = "物主最近评价")
    private List<ReviewItemVO> ownerRecentReviews;

    private Long categoryId;

    private String categoryName;

    private String title;

    private String description;

    private String coverImage;

    private Integer conditionLevel;

    private String conditionDesc;

    private BigDecimal deposit;

    private BigDecimal itemValue;

    private String borrowNote;

    private String pickupLocation;

    private Integer status;

    private String statusDesc;

    private String auditRemark;

    private Integer borrowCount;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm")
    private LocalDateTime createTime;

    @Schema(description = "已被占用的有效时段")
    private List<TimeSlotVO> occupiedSlots;

    @Schema(description = "收藏人数")
    private Long favoriteCount;

    @Schema(description = "当前用户是否已收藏")
    private Boolean favorited;
}
