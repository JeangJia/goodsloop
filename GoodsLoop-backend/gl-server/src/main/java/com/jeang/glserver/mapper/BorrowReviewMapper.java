package com.jeang.glserver.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jeang.glpojo.entity.BorrowReview;
import com.jeang.glpojo.vo.ReviewPendingVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;

@Mapper
public interface BorrowReviewMapper extends BaseMapper<BorrowReview> {

    IPage<ReviewPendingVO> selectPending(Page<ReviewPendingVO> page, @Param("userId") Long userId);

    BigDecimal selectAverageRating(@Param("userId") Long userId);
}
