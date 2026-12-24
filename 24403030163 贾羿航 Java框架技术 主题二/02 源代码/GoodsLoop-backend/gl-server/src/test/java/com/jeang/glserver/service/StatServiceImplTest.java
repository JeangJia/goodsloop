package com.jeang.glserver.service;

import com.jeang.glpojo.vo.StatOverviewVO;
import com.jeang.glpojo.vo.TopItemVO;
import com.jeang.glpojo.vo.TrendVO;
import com.jeang.glserver.mapper.StatMapper;
import com.jeang.glserver.service.impl.StatServiceImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 统计服务单元测试
 */
@ExtendWith(MockitoExtension.class)
class StatServiceImplTest {

    @Mock
    private StatMapper statMapper;

    @InjectMocks
    private StatServiceImpl statService;

    @Test
    @DisplayName("正常：异常率按已归还记录计算并保留一位小数")
    void overviewCalculatesAbnormalRate() {
        StatOverviewVO overview = new StatOverviewVO();
        overview.setReturnedCount(4L);
        overview.setAbnormalCount(1L);
        when(statMapper.selectOverview()).thenReturn(overview);

        assertEquals(25.0, statService.overview().getAbnormalRate());
    }

    @Test
    @DisplayName("边界：多条异常记录导致占比超过 100% 时按 100% 展示")
    void overviewCapsAbnormalRate() {
        StatOverviewVO overview = new StatOverviewVO();
        overview.setReturnedCount(2L);
        overview.setAbnormalCount(5L);
        when(statMapper.selectOverview()).thenReturn(overview);

        assertEquals(100.0, statService.overview().getAbnormalRate());
    }

    @Test
    @DisplayName("边界：没有已归还记录时异常率为 0")
    void overviewZeroReturned() {
        StatOverviewVO overview = new StatOverviewVO();
        overview.setReturnedCount(0L);
        overview.setAbnormalCount(3L);
        when(statMapper.selectOverview()).thenReturn(overview);

        assertEquals(0.0, statService.overview().getAbnormalRate());
    }

    @Test
    @DisplayName("边界：趋势查询补全最近六个月，缺失月份为 0")
    void trendFillsMissingMonths() {
        when(statMapper.selectBorrowTrend(any(LocalDateTime.class))).thenReturn(new ArrayList<>());
        when(statMapper.selectReturnTrend(any(LocalDateTime.class))).thenReturn(new ArrayList<>());

        List<TrendVO> trend = statService.trend();

        assertEquals(6, trend.size());
        assertEquals(0L, trend.get(0).getBorrowCount());
        assertEquals(0L, trend.get(5).getReturnCount());
    }

    @Test
    @DisplayName("边界：TOP 数量被限制在 1-20 之间")
    void topItemsClampsLimit() {
        when(statMapper.selectTopItems(20)).thenReturn(List.of(new TopItemVO()));

        List<TopItemVO> result = statService.topItems(100);

        assertEquals(1, result.size());
        verify(statMapper).selectTopItems(20);
    }
}
