package com.jeang.glpojo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("borrow_review")
public class BorrowReview {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long borrowId;

    private Long reviewerId;

    private Long targetUserId;

    private Integer rating;

    private String content;

    private LocalDateTime createTime;
}
