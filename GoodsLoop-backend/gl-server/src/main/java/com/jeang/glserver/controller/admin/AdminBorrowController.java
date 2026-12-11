package com.jeang.glserver.controller.admin;

import com.jeang.glcommon.result.PageResult;
import com.jeang.glcommon.result.Result;
import com.jeang.glpojo.dto.BorrowPageQueryDTO;
import com.jeang.glpojo.vo.BorrowRecordVO;
import com.jeang.glserver.service.BorrowService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端借用记录查询
 */
@RestController
@RequestMapping("/admin/borrow")
@Slf4j
@Tag(name = "管理端-借用记录")
public class AdminBorrowController {

    @Autowired
    private BorrowService borrowService;

    @GetMapping("/page")
    @Operation(summary = "借用记录分页查询")
    public Result<PageResult> page(BorrowPageQueryDTO queryDTO) {
        return Result.success(borrowService.pageAll(queryDTO));
    }

    @GetMapping("/{id}")
    @Operation(summary = "借用记录详情")
    public Result<BorrowRecordVO> detail(@PathVariable Long id) {
        return Result.success(borrowService.detail(id));
    }

    @PutMapping("/{id}/lend")
    @Operation(summary = "管理端确认借出")
    public Result<String> lend(@PathVariable Long id) {
        borrowService.lend(id);
        return Result.success();
    }

    @PutMapping("/{id}/return")
    @Operation(summary = "管理端确认归还（需核对交接码）")
    public Result<String> returnItem(@PathVariable Long id,
                                     @RequestParam(required = false) String handoverCode) {
        borrowService.returnItem(id, handoverCode);
        return Result.success();
    }
}
