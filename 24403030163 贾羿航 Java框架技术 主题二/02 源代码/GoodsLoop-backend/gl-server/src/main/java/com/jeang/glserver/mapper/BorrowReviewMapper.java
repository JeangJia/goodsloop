package com.jeang.glserver.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jeang.glpojo.entity.BorrowReview;
import com.jeang.glpojo.vo.ReviewItemVO;
import com.jeang.glpojo.vo.ReviewPendingVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.util.List;

@Mapper
public interface BorrowReviewMapper extends BaseMapper<BorrowReview> {

    IPage<ReviewPendingVO> selectPending(Page<ReviewPendingVO> page, @Param("userId") Long userId);

    BigDecimal selectAverageRating(@Param("userId") Long userId);

    IPage<ReviewItemVO> selectReceived(Page<ReviewItemVO> page, @Param("userId") Long userId);

    List<ReviewItemVO> selectRecentByTarget(@Param("userId") Long userId, @Param("limit") int limit);
}
