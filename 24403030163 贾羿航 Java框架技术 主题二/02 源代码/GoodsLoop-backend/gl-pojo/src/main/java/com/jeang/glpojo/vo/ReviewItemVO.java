package com.jeang.glpojo.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ReviewItemVO {

    private Long id;

    private Long borrowId;

    private Long itemId;

    private String itemTitle;

    private Long reviewerId;

    private String reviewerName;

    private String reviewerAvatar;

    private Integer rating;

    private String content;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm")
    private LocalDateTime createTime;
}
