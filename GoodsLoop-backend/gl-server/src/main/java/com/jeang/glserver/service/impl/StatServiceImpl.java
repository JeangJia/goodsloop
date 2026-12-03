package com.jeang.glserver.service.impl;

import com.jeang.glpojo.vo.StatOverviewVO;
import com.jeang.glpojo.vo.TopItemVO;
import com.jeang.glpojo.vo.TrendVO;
import com.jeang.glserver.mapper.StatMapper;
import com.jeang.glserver.service.StatService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@Slf4j
public class StatServiceImpl implements StatService {

    private static final DateTimeFormatter MONTH_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM");

    private static final int TREND_MONTHS = 6;

    @Autowired
    private StatMapper statMapper;

    @Override
    public StatOverviewVO overview() {
        StatOverviewVO overview = statMapper.selectOverview();
        if (overview == null) {
            overview = new StatOverviewVO();
        }
        long returned = overview.getReturnedCount() == null ? 0L : overview.getReturnedCount();
        long abnormal = overview.getAbnormalCount() == null ? 0L : overview.getAbnormalCount();
        double rate = 0.0;
        if (returned > 0) {
            // 一条借用记录可能存在多条异常，占比展示上限按 100% 处理
            rate = Math.min(100.0, BigDecimal.valueOf(abnormal * 100.0 / returned)
                    .setScale(1, RoundingMode.HALF_UP)
                    .doubleValue());
        }
        overview.setAbnormalRate(rate);
        return overview;
    }

    @Override
    public List<TrendVO> trend() {
        YearMonth start = YearMonth.now().minusMonths(TREND_MONTHS - 1L);
        LocalDateTime startTime = start.atDay(1).atStartOfDay();

        Map<String, TrendVO> months = new LinkedHashMap<>();
        for (int i = 0; i < TREND_MONTHS; i++) {
            String label = start.plusMonths(i).format(MONTH_FORMATTER);
            months.put(label, TrendVO.builder().month(label).borrowCount(0L).returnCount(0L).build());
        }

        statMapper.selectBorrowTrend(startTime).forEach(item -> {
            TrendVO target = months.get(item.getMonth());
            if (target != null) {
                target.setBorrowCount(item.getBorrowCount() == null ? 0L : item.getBorrowCount());
            }
        });
        statMapper.selectReturnTrend(startTime).forEach(item -> {
            TrendVO target = months.get(item.getMonth());
            if (target != null) {
                target.setReturnCount(item.getReturnCount() == null ? 0L : item.getReturnCount());
            }
        });
        return new ArrayList<>(months.values());
    }

    @Override
    public List<TopItemVO> topItems(int limit) {
        int safeLimit = limit <= 0 ? 5 : Math.min(limit, 20);
        return statMapper.selectTopItems(safeLimit);
    }
}
