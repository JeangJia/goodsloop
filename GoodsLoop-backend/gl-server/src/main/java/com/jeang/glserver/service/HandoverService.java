package com.jeang.glserver.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jeang.glcommon.constant.NotificationRelatedType;
import com.jeang.glcommon.context.BaseContext;
import com.jeang.glcommon.enumeration.AbnormalType;
import com.jeang.glcommon.enumeration.BorrowStatus;
import com.jeang.glcommon.enumeration.HandleStatus;
import com.jeang.glcommon.enumeration.NotificationType;
import com.jeang.glcommon.exception.BaseException;
import com.jeang.glcommon.result.PageResult;
import com.jeang.glcommon.utils.PageUtil;
import com.jeang.glpojo.dto.HandoverDTO;
import com.jeang.glpojo.dto.HandoverAbnormalDTO;
import com.jeang.glpojo.dto.HandoverStaffDTO;
import com.jeang.glpojo.entity.HandoverRecord;
import com.jeang.glpojo.entity.HandoverStaff;
import com.jeang.glpojo.entity.AbnormalRecord;
import com.jeang.glpojo.vo.BorrowRecordVO;
import com.jeang.glpojo.vo.HandoverStaffStatVO;
import com.jeang.glserver.mapper.HandoverRecordMapper;
import com.jeang.glserver.mapper.HandoverStaffMapper;
import com.jeang.glserver.mapper.AbnormalRecordMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class HandoverService {
    private final HandoverStaffMapper staffMapper;
    private final HandoverRecordMapper recordMapper;
    private final BorrowService borrowService;
    private final AdminLogService adminLogService;
    private final AbnormalRecordMapper abnormalMapper;
    private final NotificationService notificationService;

    public HandoverService(HandoverStaffMapper staffMapper, HandoverRecordMapper recordMapper,
                           BorrowService borrowService, AdminLogService adminLogService,
                           AbnormalRecordMapper abnormalMapper, NotificationService notificationService) {
        this.staffMapper = staffMapper;
        this.recordMapper = recordMapper;
        this.borrowService = borrowService;
        this.adminLogService = adminLogService;
        this.abnormalMapper = abnormalMapper;
        this.notificationService = notificationService;
    }

    public List<HandoverStaff> listStaff() {
        return staffMapper.selectList(Wrappers.<HandoverStaff>lambdaQuery()
                .orderByDesc(HandoverStaff::getStatus).orderByAsc(HandoverStaff::getId));
    }

    @Transactional(rollbackFor = Exception.class)
    public void saveStaff(Long id, HandoverStaffDTO dto) {
        LocalDateTime now = LocalDateTime.now();
        HandoverStaff staff;
        if (id == null) {
            staff = HandoverStaff.builder().createTime(now).build();
        } else {
            staff = staffMapper.selectForUpdate(id);
            if (staff == null) {
                throw new BaseException("交接员档案不存在");
            }
        }
        staff.setName(dto.getName().trim());
        staff.setStation(dto.getStation().trim());
        staff.setStatus(dto.getStatus());
        staff.setUpdateTime(now);
        if (id == null) {
            staffMapper.insert(staff);
        } else {
            staffMapper.updateById(staff);
        }
        adminLogService.record(id == null ? "新增交接员" : "编辑交接员", "HANDOVER_STAFF", staff.getId(), staff.getName());
    }

    /** 借还状态变更与交接记录在同一事务中提交。 */
    @Transactional(rollbackFor = Exception.class)
    public void confirm(Long borrowId, String action, HandoverDTO dto) {
        if (!"LEND".equals(action) && !"RETURN".equals(action)) {
            throw new BaseException("交接类型不正确");
        }
        HandoverStaff staff = activeStaff(dto.getStaffId());
        BorrowRecordVO borrow = borrowService.detail(borrowId);
        if ("LEND".equals(action)) {
            borrowService.lend(borrowId);
        } else {
            borrowService.returnItem(borrowId, dto.getHandoverCode());
        }
        recordMapper.insert(HandoverRecord.builder()
                .borrowId(borrowId)
                .staffId(staff.getId())
                .staffName(staff.getName())
                .station(staff.getStation())
                .itemTitle(borrow.getItemTitle() == null ? "物品" : borrow.getItemTitle())
                .action(action)
                .conditionNote(dto.getConditionNote().trim())
                .createTime(LocalDateTime.now())
                .build());
    }

    /** 由管理员登记交接员发现的异常，进入现有异常处理流程。 */
    @Transactional(rollbackFor = Exception.class)
    public void reportAbnormal(Long borrowId, HandoverAbnormalDTO dto) {
        HandoverStaff staff = activeStaff(dto.getStaffId());
        BorrowRecordVO borrow = borrowService.detail(borrowId);
        BorrowStatus status = BorrowStatus.of(borrow.getStatus());
        if (status != BorrowStatus.BORROWED && status != BorrowStatus.RETURN_REQUESTED
                && status != BorrowStatus.RETURNED) {
            throw new BaseException("借出后才可登记交接异常");
        }
        LocalDateTime now = LocalDateTime.now();
        String description = "交接员 " + staff.getName() + "（" + staff.getStation() + "）\n" + dto.getDescription().trim();
        AbnormalRecord abnormal = AbnormalRecord.builder()
                .borrowId(borrowId).itemId(borrow.getItemId()).userId(BaseContext.getCurrentId())
                .staffId(staff.getId())
                .type(dto.getType()).description(description).handleStatus(HandleStatus.PENDING.getCode())
                .createTime(now).updateTime(now).build();
        abnormalMapper.insert(abnormal);
        String message = "交接员登记了" + AbnormalType.descOf(dto.getType()) + "异常，请查看借用记录。";
        notificationService.sendAfterCommit(borrow.getOwnerId(), NotificationType.ABNORMAL_REPORTED,
                "借用异常已登记", message, NotificationRelatedType.ABNORMAL, abnormal.getId());
        notificationService.sendAfterCommit(borrow.getBorrowerId(), NotificationType.ABNORMAL_REPORTED,
                "借用异常已登记", message, NotificationRelatedType.ABNORMAL, abnormal.getId());
        adminLogService.record("登记交接异常", "ABNORMAL", abnormal.getId(), description);
    }

    private HandoverStaff activeStaff(Long id) {
        HandoverStaff staff = staffMapper.selectForUpdate(id);
        if (staff == null || !Integer.valueOf(1).equals(staff.getStatus())) {
            throw new BaseException("交接员不存在或已停用");
        }
        return staff;
    }

    public PageResult history(Integer page, Integer pageSize) {
        Page<HandoverRecord> result = recordMapper.selectPage(
                new Page<>(PageUtil.page(page), PageUtil.pageSize(pageSize)),
                Wrappers.<HandoverRecord>lambdaQuery().orderByDesc(HandoverRecord::getId));
        return new PageResult(result.getTotal(), result.getRecords());
    }

    /**
     * 交接员绩效统计：登记借出/归还次数、异常登记次数与异常上报率。
     * 交接数据量较小，一次性加载后在内存中按交接员分组聚合。
     */
    public List<HandoverStaffStatVO> stats() {
        List<HandoverStaff> staffs = listStaff();
        List<HandoverRecord> records = recordMapper.selectList(null);
        List<AbnormalRecord> abnormals = abnormalMapper.selectList(Wrappers.<AbnormalRecord>lambdaQuery()
                .isNotNull(AbnormalRecord::getStaffId));

        return staffs.stream().map(person -> {
            long lend = records.stream()
                    .filter(r -> person.getId().equals(r.getStaffId()) && "LEND".equals(r.getAction()))
                    .count();
            long ret = records.stream()
                    .filter(r -> person.getId().equals(r.getStaffId()) && "RETURN".equals(r.getAction()))
                    .count();
            long abnormal = abnormals.stream()
                    .filter(a -> person.getId().equals(a.getStaffId()))
                    .count();
            long handoverCount = lend + ret;
            double rate = handoverCount == 0 ? 0D
                    : Math.round((double) abnormal / handoverCount * 100) / 100D;
            return HandoverStaffStatVO.builder()
                    .staffId(person.getId())
                    .name(person.getName())
                    .station(person.getStation())
                    .status(person.getStatus())
                    .lendCount(lend)
                    .returnCount(ret)
                    .abnormalCount(abnormal)
                    .abnormalRate(rate)
                    .build();
        }).toList();
    }
}
