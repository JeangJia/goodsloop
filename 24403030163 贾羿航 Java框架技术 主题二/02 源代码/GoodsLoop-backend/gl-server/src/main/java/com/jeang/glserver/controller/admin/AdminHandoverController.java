package com.jeang.glserver.controller.admin;

import com.jeang.glcommon.result.PageResult;
import com.jeang.glcommon.result.Result;
import com.jeang.glpojo.dto.HandoverDTO;
import com.jeang.glpojo.dto.HandoverAbnormalDTO;
import com.jeang.glpojo.dto.HandoverStaffDTO;
import com.jeang.glpojo.entity.HandoverStaff;
import com.jeang.glpojo.vo.HandoverStaffStatVO;
import com.jeang.glserver.service.HandoverService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/admin/handover")
public class AdminHandoverController {
    private final HandoverService service;

    public AdminHandoverController(HandoverService service) {
        this.service = service;
    }

    @GetMapping("/staff")
    public Result<List<HandoverStaff>> listStaff() {
        return Result.success(service.listStaff());
    }

    @PostMapping("/staff")
    public Result<String> createStaff(@Valid @RequestBody HandoverStaffDTO dto) {
        service.saveStaff(null, dto);
        return Result.success();
    }

    @PutMapping("/staff/{id}")
    public Result<String> updateStaff(@PathVariable Long id, @Valid @RequestBody HandoverStaffDTO dto) {
        service.saveStaff(id, dto);
        return Result.success();
    }

    @PostMapping("/{borrowId}/{action}")
    public Result<String> confirm(@PathVariable Long borrowId, @PathVariable String action,
                                   @Valid @RequestBody HandoverDTO dto) {
        service.confirm(borrowId, action, dto);
        return Result.success();
    }

    @PostMapping("/borrow/{borrowId}/abnormal")
    public Result<String> reportAbnormal(@PathVariable Long borrowId, @Valid @RequestBody HandoverAbnormalDTO dto) {
        service.reportAbnormal(borrowId, dto);
        return Result.success();
    }

    @GetMapping("/history")
    public Result<PageResult> history(@RequestParam(defaultValue = "1") Integer page,
                                       @RequestParam(defaultValue = "10") Integer pageSize) {
        return Result.success(service.history(page, pageSize));
    }

    @GetMapping("/stats")
    public Result<List<HandoverStaffStatVO>> stats() {
        return Result.success(service.stats());
    }
}
