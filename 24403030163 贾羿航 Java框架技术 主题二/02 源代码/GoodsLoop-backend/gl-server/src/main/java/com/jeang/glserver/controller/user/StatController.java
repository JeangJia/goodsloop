package com.jeang.glserver.controller.user;

import com.jeang.glcommon.result.Result;
import com.jeang.glpojo.vo.StatOverviewVO;
import com.jeang.glpojo.vo.TopItemVO;
import com.jeang.glpojo.vo.TrendVO;
import com.jeang.glserver.service.StatService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 用户端统计
 */
@RestController
@RequestMapping("/user/stat")
@Tag(name = "用户端-统计")
public class StatController {

    @Autowired
    private StatService statService;

    @GetMapping("/overview")
    @Operation(summary = "统计概览")
    public Result<StatOverviewVO> overview() {
        return Result.success(statService.overview());
    }

    @GetMapping("/trend")
    @Operation(summary = "近六个月借用趋势")
    public Result<List<TrendVO>> trend() {
        return Result.success(statService.trend());
    }

    @GetMapping("/top")
    @Operation(summary = "热门物品 TOP N")
    public Result<List<TopItemVO>> top(@RequestParam(defaultValue = "5") int limit) {
        return Result.success(statService.topItems(limit));
    }
}
