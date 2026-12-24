package com.jeang.glpojo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 站内通知
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("user_notification")
public class UserNotification implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    private Long userId;

    /**
     * 通知类型，见 NotificationType
     */
    private String type;

    private String title;

    private String content;

    /**
     * 关联业务类型：ITEM / BORROW / ABNORMAL
     */
    private String relatedType;

    private Long relatedId;

    /**
     * 0-未读，1-已读
     */
    private Integer readStatus;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
