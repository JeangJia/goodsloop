package com.jeang.glserver.controller.admin;

import com.jeang.glcommon.result.PageResult;
import com.jeang.glcommon.result.Result;
import com.jeang.glpojo.dto.AuditDTO;
import com.jeang.glpojo.dto.ItemPageQueryDTO;
import com.jeang.glpojo.vo.ItemDetailVO;
import com.jeang.glserver.service.ItemService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端物品审核
 */
@RestController
@RequestMapping("/admin/item")
@Slf4j
@Tag(name = "管理端-物品审核")
public class AdminItemController {

    @Autowired
    private ItemService itemService;

    @GetMapping("/page")
    @Operation(summary = "物品分页查询（全状态）")
    public Result<PageResult> page(ItemPageQueryDTO queryDTO) {
        return Result.success(itemService.pageAll(queryDTO));
    }

    @GetMapping("/{id}")
    @Operation(summary = "物品详情")
    public Result<ItemDetailVO> detail(@PathVariable Long id) {
        return Result.success(itemService.detail(id));
    }

    @PutMapping("/audit")
    @Operation(summary = "审核物品")
    public Result<String> audit(@RequestBody @Valid AuditDTO auditDTO) {
        itemService.audit(auditDTO);
        return Result.success();
    }

    @PutMapping("/{id}/off-shelf")
    @Operation(summary = "管理员下架物品")
    public Result<String> offShelf(@PathVariable Long id) {
        itemService.offShelfByAdmin(id);
        return Result.success();
    }
}
