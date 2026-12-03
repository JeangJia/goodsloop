package com.jeang.glserver.controller.admin;

import com.jeang.glcommon.result.Result;
import com.jeang.glpojo.dto.CategoryDTO;
import com.jeang.glpojo.entity.ItemCategory;
import com.jeang.glserver.service.CategoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 管理端分类管理
 */
@RestController
@RequestMapping("/admin/category")
@Slf4j
@Tag(name = "管理端-分类管理")
public class AdminCategoryController {

    @Autowired
    private CategoryService categoryService;

    @GetMapping("/list")
    @Operation(summary = "查询全部分类")
    public Result<List<ItemCategory>> list() {
        return Result.success(categoryService.listAll());
    }

    @PostMapping
    @Operation(summary = "新增分类")
    public Result<String> save(@RequestBody @Valid CategoryDTO categoryDTO) {
        categoryService.save(categoryDTO);
        return Result.success();
    }

    @PutMapping
    @Operation(summary = "编辑分类")
    public Result<String> update(@RequestBody @Valid CategoryDTO categoryDTO) {
        categoryService.update(categoryDTO);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "删除分类")
    public Result<String> delete(@PathVariable Long id) {
        categoryService.delete(id);
        return Result.success();
    }
}
