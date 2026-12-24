package com.jeang.glserver.controller.user;

import com.jeang.glcommon.result.Result;
import com.jeang.glpojo.entity.ItemCategory;
import com.jeang.glserver.service.CategoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 用户端分类
 */
@RestController
@RequestMapping("/user/category")
@Tag(name = "用户端-物品分类")
public class CategoryController {

    @Autowired
    private CategoryService categoryService;

    @GetMapping("/list")
    @Operation(summary = "查询启用的分类")
    public Result<List<ItemCategory>> list() {
        return Result.success(categoryService.listEnabled());
    }
}
