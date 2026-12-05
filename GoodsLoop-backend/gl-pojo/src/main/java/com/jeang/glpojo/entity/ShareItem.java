package com.jeang.glpojo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 共享物品
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("share_item")
public class ShareItem implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    private Long ownerId;

    private Long categoryId;

    private String title;

    private String description;

    private String coverImage;

    /**
     * 成色：1-全新，2-良好，3-一般，4-有使用痕迹
     */
    private Integer conditionLevel;

    private BigDecimal deposit;

    private BigDecimal itemValue;

    private String borrowNote;

    private String pickupLocation;

    /**
     * 状态：0-待审核，1-可借，2-借出中，3-已下架，4-已驳回
     */
    private Integer status;

    private String auditRemark;

    private Integer borrowCount;

    @TableLogic
    private Integer deleted;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
