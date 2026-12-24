package com.jeang.glpojo.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ReviewPendingVO {

    private Long borrowId;

    private Long itemId;

    private String itemTitle;

    private String itemCover;

    private Long targetUserId;

    private String targetUserName;

    private LocalDateTime actualReturnTime;
}
