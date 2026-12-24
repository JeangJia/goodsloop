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
 * 物品评论（含回复）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("item_comment")
public class ItemComment implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    private Long itemId;

    /**
     * 所属顶层评论ID，0 表示自身为顶层评论；回复统一挂到顶层评论下
     */
    private Long parentId;

    private Long userId;

    /**
     * 被回复用户ID，仅回复时填写
     */
    private Long replyToUserId;

    private String content;

    private LocalDateTime createTime;
}
