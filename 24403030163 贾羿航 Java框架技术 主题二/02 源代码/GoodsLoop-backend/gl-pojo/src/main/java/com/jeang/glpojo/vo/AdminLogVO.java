package com.jeang.glpojo.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AdminLogVO {

    private Long id;

    private Long adminId;

    private String adminName;

    private String action;

    private String targetType;

    private Long targetId;

    private String detail;

    private LocalDateTime createTime;
}
