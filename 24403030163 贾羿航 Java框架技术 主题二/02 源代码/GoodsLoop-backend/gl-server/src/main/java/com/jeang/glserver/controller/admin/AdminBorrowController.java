package com.jeang.glserver.controller.admin;

import com.jeang.glcommon.result.PageResult;
import com.jeang.glcommon.result.Result;
import com.jeang.glpojo.dto.BorrowPageQueryDTO;
import com.jeang.glpojo.vo.BorrowRecordVO;
import com.jeang.glserver.service.BorrowService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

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

    private static final DateTimeFormatter CSV_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @GetMapping("/export")
    @Operation(summary = "按当前筛选条件导出借用记录 CSV")
    public void export(BorrowPageQueryDTO queryDTO, HttpServletResponse response) throws IOException {
        List<BorrowRecordVO> records = borrowService.listAll(queryDTO);
        response.setContentType("text/csv;charset=UTF-8");
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        String filename = "borrow_records_"
                + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmm")) + ".csv";
        response.setHeader("Content-Disposition", "attachment; filename=\"" + filename + "\"");
        try (PrintWriter writer = response.getWriter()) {
            // 写入 UTF-8 BOM，保证 Excel 直接打开不乱码
            writer.write('\uFEFF');
            writer.println("记录ID,物品,物主,借用人,预约开始,预约结束,实际归还,状态,是否逾期,逾期天数,交接码,取还地点,提交时间,备注,取消/驳回原因");
            for (BorrowRecordVO vo : records) {
                writer.println(String.join(",",
                        String.valueOf(vo.getId()),
                        csv(vo.getItemTitle()),
                        csv(vo.getOwnerName()),
                        csv(vo.getBorrowerName()),
                        csvTime(vo.getStartTime()),
                        csvTime(vo.getEndTime()),
                        csvTime(vo.getActualReturnTime()),
                        vo.getStatusDesc() == null ? "" : vo.getStatusDesc(),
                        Boolean.TRUE.equals(vo.getOverdue()) ? "是" : "否",
                        String.valueOf(vo.getOverdueDays() == null ? 0 : vo.getOverdueDays()),
                        csv(vo.getHandoverCode()),
                        csv(vo.getHandoverLocation()),
                        csvTime(vo.getCreateTime()),
                        csv(vo.getRemark()),
                        csv(vo.getCancelReason())));
            }
        }
        log.info("借用记录导出完成，共 {} 条", records.size());
    }

    private String csvTime(LocalDateTime time) {
        return time == null ? "" : time.format(CSV_TIME);
    }

    /** CSV 字段转义：加双引号包裹，内部双引号翻倍 */
    private String csv(String value) {
        if (value == null || value.isEmpty()) {
            return "";
        }
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }
}
