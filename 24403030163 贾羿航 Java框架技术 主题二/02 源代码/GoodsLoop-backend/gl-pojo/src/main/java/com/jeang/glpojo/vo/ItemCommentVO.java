package com.jeang.glpojo.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Schema(description = "物品评论")
public class ItemCommentVO implements Serializable {

    private Long id;

    private Long itemId;

    @Schema(description = "所属顶层评论ID，0 表示顶层评论")
    private Long parentId;

    @Schema(description = "评论人ID")
    private Long userId;

    @Schema(description = "评论人姓名")
    private String userName;

    @Schema(description = "评论人头像")
    private String userAvatar;

    @Schema(description = "被回复用户ID")
    private Long replyToUserId;

    @Schema(description = "被回复用户姓名")
    private String replyToUserName;

    private String content;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm")
    private LocalDateTime createTime;

    @Schema(description = "顶层评论下的回复列表")
    private List<ItemCommentVO> replies;
}
