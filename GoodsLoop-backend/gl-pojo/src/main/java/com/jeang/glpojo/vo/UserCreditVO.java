package com.jeang.glpojo.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class UserCreditVO {

    private Long userId;

    private String username;

    private String realName;

    private String avatar;

    private Integer creditScore;

    private Long reviewCount;

    private BigDecimal averageRating;

    private Long overdueCount;

    private Long abnormalCount;

    private Long completedBorrowCount;
}
