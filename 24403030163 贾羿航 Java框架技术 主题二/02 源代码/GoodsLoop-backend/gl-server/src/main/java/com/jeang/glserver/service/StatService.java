package com.jeang.glserver.service;

import com.jeang.glpojo.vo.StatOverviewVO;
import com.jeang.glpojo.vo.TopItemVO;
import com.jeang.glpojo.vo.TrendVO;

import java.util.List;

/**
 * 统计服务
 */
public interface StatService {

    StatOverviewVO overview();

    List<TrendVO> trend();

    List<TopItemVO> topItems(int limit);
}
