package com.jeang.glserver.controller.user;

import com.jeang.glcommon.result.PageResult;
import com.jeang.glcommon.result.Result;
import com.jeang.glpojo.dto.FavoritePageQueryDTO;
import com.jeang.glserver.service.FavoriteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用户端物品收藏
 */
@RestController
@RequestMapping("/user/favorite")
@Slf4j
@Tag(name = "用户端-物品收藏")
public class FavoriteController {

    @Autowired
    private FavoriteService favoriteService;

    @PostMapping("/{itemId}")
    @Operation(summary = "收藏物品")
    public Result<Boolean> add(@PathVariable Long itemId) {
        return Result.success(favoriteService.add(itemId));
    }

    @DeleteMapping("/{itemId}")
    @Operation(summary = "取消收藏")
    public Result<Boolean> remove(@PathVariable Long itemId) {
        return Result.success(favoriteService.remove(itemId));
    }

    @GetMapping("/page")
    @Operation(summary = "我的收藏分页")
    public Result<PageResult> page(FavoritePageQueryDTO queryDTO) {
        return Result.success(favoriteService.pageMine(queryDTO));
    }
}
