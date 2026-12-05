package com.jeang.glserver.controller.user;

import com.jeang.glcommon.result.PageResult;
import com.jeang.glcommon.result.Result;
import com.jeang.glpojo.dto.BorrowPageQueryDTO;
import com.jeang.glpojo.dto.ReservationDTO;
import com.jeang.glpojo.vo.BorrowRecordVO;
import com.jeang.glserver.service.BorrowService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用户端借用预约
 */
@RestController
@RequestMapping("/user/borrow")
@Slf4j
@Tag(name = "用户端-借用预约")
public class BorrowController {

    @Autowired
    private BorrowService borrowService;

    @PostMapping("/reserve")
    @Operation(summary = "提交借用预约")
    public Result<Long> reserve(@RequestBody @Valid ReservationDTO reservationDTO) {
        return Result.success(borrowService.reserve(reservationDTO));
    }

    @PutMapping("/{id}/cancel")
    @Operation(summary = "取消预约")
    public Result<String> cancel(@PathVariable Long id) {
        borrowService.cancel(id);
        return Result.success();
    }

    @PutMapping("/{id}/lend")
    @Operation(summary = "确认借出")
    public Result<String> lend(@PathVariable Long id) {
        borrowService.lend(id);
        return Result.success();
    }

    @PutMapping("/{id}/return")
    @Operation(summary = "借用双方确认归还，等待管理员最终确认")
    public Result<String> requestReturn(@PathVariable Long id) {
        borrowService.requestReturn(id);
        return Result.success();
    }

    @PutMapping("/{id}/reject")
    @Operation(summary = "驳回预约")
    public Result<String> reject(@PathVariable Long id,
                                 @RequestParam(required = false) String reason) {
        borrowService.reject(id, reason);
        return Result.success();
    }

    @GetMapping("/my")
    @Operation(summary = "我的借用记录")
    public Result<PageResult> my(BorrowPageQueryDTO queryDTO) {
        return Result.success(borrowService.pageMine(queryDTO));
    }

    @GetMapping("/owner")
    @Operation(summary = "我出借的记录")
    public Result<PageResult> owner(BorrowPageQueryDTO queryDTO) {
        return Result.success(borrowService.pageOwner(queryDTO));
    }

    @GetMapping("/{id}")
    @Operation(summary = "借用记录详情")
    public Result<BorrowRecordVO> detail(@PathVariable Long id) {
        return Result.success(borrowService.detail(id));
    }
}
