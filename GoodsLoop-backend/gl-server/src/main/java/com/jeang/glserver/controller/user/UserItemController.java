package com.jeang.glserver.controller.user;

import com.jeang.glcommon.result.PageResult;
import com.jeang.glcommon.result.Result;
import com.jeang.glpojo.dto.ItemDTO;
import com.jeang.glpojo.dto.ItemPageQueryDTO;
import com.jeang.glpojo.vo.ItemDetailVO;
import com.jeang.glpojo.vo.TimeSlotVO;
import com.jeang.glserver.service.ItemService;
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
 * 用户端物品浏览与发布
 */
@RestController
@RequestMapping("/user/item")
@Slf4j
@Tag(name = "用户端-共享物品")
public class UserItemController {

    @Autowired
    private ItemService itemService;

    @GetMapping("/page")
    @Operation(summary = "物品广场分页查询")
    public Result<PageResult> page(ItemPageQueryDTO queryDTO) {
        return Result.success(itemService.pageQuery(queryDTO));
    }

    @GetMapping("/mine")
    @Operation(summary = "我发布的物品")
    public Result<PageResult> mine(ItemPageQueryDTO queryDTO) {
        return Result.success(itemService.pageMine(queryDTO));
    }

    @GetMapping("/{id}")
    @Operation(summary = "物品详情")
    public Result<ItemDetailVO> detail(@PathVariable Long id) {
        return Result.success(itemService.detail(id));
    }

    @GetMapping("/{id}/slots")
    @Operation(summary = "查询物品已被占用的时段")
    public Result<List<TimeSlotVO>> slots(@PathVariable Long id) {
        return Result.success(itemService.occupiedSlots(id));
    }

    @PostMapping
    @Operation(summary = "发布物品")
    public Result<String> save(@RequestBody @Valid ItemDTO itemDTO) {
        itemService.save(itemDTO);
        return Result.success();
    }

    @PutMapping
    @Operation(summary = "编辑物品")
    public Result<String> update(@RequestBody @Valid ItemDTO itemDTO) {
        itemService.update(itemDTO);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "删除物品")
    public Result<String> delete(@PathVariable Long id) {
        itemService.delete(id);
        return Result.success();
    }

    @PutMapping("/{id}/off-shelf")
    @Operation(summary = "下架物品")
    public Result<String> offShelf(@PathVariable Long id) {
        itemService.offShelf(id);
        return Result.success();
    }
}
