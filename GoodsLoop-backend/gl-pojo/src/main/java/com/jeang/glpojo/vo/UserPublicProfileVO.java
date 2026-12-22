package com.jeang.glpojo.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 用户公开主页信息（不包含账号、学号、身份证、手机号等隐私字段）
 */
@Data
public class UserPublicProfileVO implements Serializable {

    private Long id;

    private String nickname;

    private String realName;

    private String avatar;

    private Integer creditScore;

    private Long reviewCount;

    private BigDecimal averageRating;

    private Long completedBorrowCount;

    private List<ReviewItemVO> recentReviews;
}
