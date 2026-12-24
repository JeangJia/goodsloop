package com.jeang.glserver.mapper;

import com.jeang.glpojo.vo.StatOverviewVO;
import com.jeang.glpojo.vo.TopItemVO;
import com.jeang.glpojo.vo.TrendVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 统计聚合查询
 */
@Mapper
public interface StatMapper {

    /**
     * 概览指标（单条 SQL 子查询聚合）
     */
    StatOverviewVO selectOverview();

    /**
     * 按月统计借出量
     */
    List<TrendVO> selectBorrowTrend(@Param("startTime") LocalDateTime startTime);

    /**
     * 按月统计归还量
     */
    List<TrendVO> selectReturnTrend(@Param("startTime") LocalDateTime startTime);

    /**
     * 热门物品 TOP N
     */
    List<TopItemVO> selectTopItems(@Param("limit") int limit);
}
