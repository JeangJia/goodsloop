package com.jeang.glserver.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jeang.glcommon.constant.MessageConstant;
import com.jeang.glcommon.constant.NotificationRelatedType;
import com.jeang.glcommon.context.BaseContext;
import com.jeang.glcommon.enumeration.AbnormalType;
import com.jeang.glcommon.enumeration.BorrowStatus;
import com.jeang.glcommon.enumeration.HandleStatus;
import com.jeang.glcommon.enumeration.NotificationType;
import com.jeang.glcommon.enumeration.UserRole;
import com.jeang.glcommon.exception.BaseException;
import com.jeang.glcommon.result.PageResult;
import com.jeang.glcommon.utils.PageUtil;
import com.jeang.glpojo.dto.AbnormalDTO;
import com.jeang.glpojo.dto.AbnormalHandleDTO;
import com.jeang.glpojo.dto.AbnormalPageQueryDTO;
import com.jeang.glpojo.entity.AbnormalRecord;
import com.jeang.glpojo.entity.BorrowRecord;
import com.jeang.glpojo.vo.AbnormalVO;
import com.jeang.glserver.mapper.AbnormalRecordMapper;
import com.jeang.glserver.mapper.BorrowRecordMapper;
import com.jeang.glserver.service.AbnormalService;
import com.jeang.glserver.service.AdminLogService;
import com.jeang.glserver.service.NotificationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@Slf4j
public class AbnormalServiceImpl implements AbnormalService {

    @Autowired
    private AbnormalRecordMapper abnormalRecordMapper;

    @Autowired
    private BorrowRecordMapper borrowRecordMapper;

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private AdminLogService adminLogService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void report(AbnormalDTO abnormalDTO) {
        BorrowRecord record = borrowRecordMapper.selectById(abnormalDTO.getBorrowId());
        if (record == null) {
            throw new BaseException(MessageConstant.RESERVATION_NOT_FOUND);
        }
        BorrowStatus status = BorrowStatus.of(record.getStatus());
        if (status != BorrowStatus.BORROWED
                && status != BorrowStatus.RETURN_REQUESTED
                && status != BorrowStatus.RETURNED) {
            throw new BaseException(MessageConstant.ABNORMAL_BORROW_REQUIRED);
        }
        Long currentId = BaseContext.getCurrentId();
        if (!record.getBorrowerId().equals(currentId) && !record.getOwnerId().equals(currentId)) {
            throw new BaseException(MessageConstant.ABNORMAL_NO_PERMISSION);
        }

        LocalDateTime now = LocalDateTime.now();
        AbnormalRecord abnormal = AbnormalRecord.builder()
                .borrowId(record.getId())
                .itemId(record.getItemId())
                .userId(currentId)
                .type(abnormalDTO.getType())
                .description(abnormalDTO.getDescription())
                .images(abnormalDTO.getImages())
                .handleStatus(HandleStatus.PENDING.getCode())
                .createTime(now)
                .updateTime(now)
                .build();
        abnormalRecordMapper.insert(abnormal);
        Long targetUserId = currentId.equals(record.getBorrowerId())
                ? record.getOwnerId() : record.getBorrowerId();
        notificationService.sendAfterCommit(targetUserId, NotificationType.ABNORMAL_REPORTED,
                "借用异常已登记",
                "借用记录出现" + AbnormalType.descOf(abnormalDTO.getType()) + "异常："
                        + abnormalDTO.getDescription(),
                NotificationRelatedType.ABNORMAL, abnormal.getId());
        log.info("用户 {} 登记借用记录 {} 的异常：{}", currentId, record.getId(),
                AbnormalType.descOf(abnormalDTO.getType()));
    }

    @Override
    public PageResult pageMine(AbnormalPageQueryDTO queryDTO) {
        queryDTO.setUserId(BaseContext.getCurrentId());
        return doPage(queryDTO);
    }

    @Override
    public PageResult pageAll(AbnormalPageQueryDTO queryDTO) {
        return doPage(queryDTO);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void handle(AbnormalHandleDTO handleDTO) {
        AbnormalRecord abnormal = abnormalRecordMapper.selectById(handleDTO.getId());
        if (abnormal == null) {
            throw new BaseException(MessageConstant.ABNORMAL_NOT_FOUND);
        }
        if (abnormal.getHandleStatus() != null && abnormal.getHandleStatus() == HandleStatus.HANDLED.getCode()) {
            throw new BaseException("该异常记录已处理");
        }
        Long responsibleUserId = handleDTO.getResponsibleUserId();
        if (responsibleUserId != null) {
            BorrowRecord borrow = borrowRecordMapper.selectById(abnormal.getBorrowId());
            if (borrow == null
                    || (!responsibleUserId.equals(borrow.getBorrowerId())
                    && !responsibleUserId.equals(borrow.getOwnerId()))) {
                throw new BaseException("责任方必须为借用双方之一");
            }
        }
        int rows = abnormalRecordMapper.update(null, Wrappers.<AbnormalRecord>lambdaUpdate()
                .eq(AbnormalRecord::getId, handleDTO.getId())
                .eq(AbnormalRecord::getHandleStatus, HandleStatus.PENDING.getCode())
                .set(AbnormalRecord::getHandleStatus, HandleStatus.HANDLED.getCode())
                .set(AbnormalRecord::getResponsibleUserId, responsibleUserId)
                .set(AbnormalRecord::getHandleRemark, handleDTO.getHandleRemark())
                .set(AbnormalRecord::getUpdateTime, LocalDateTime.now()));
        if (rows == 0) {
            throw new BaseException("该异常记录已处理");
        }
        notificationService.sendAfterCommit(abnormal.getUserId(), NotificationType.ABNORMAL_HANDLED,
                "异常已处理",
                "你登记的异常已处理：" + handleDTO.getHandleRemark(),
                NotificationRelatedType.ABNORMAL, abnormal.getId());
        adminLogService.record("处理异常", "ABNORMAL", handleDTO.getId(),
                AbnormalType.descOf(abnormal.getType()) + "：" + handleDTO.getHandleRemark());
        log.info("管理员 {} 处理异常记录 {}", BaseContext.getCurrentId(), handleDTO.getId());
    }

    private PageResult doPage(AbnormalPageQueryDTO queryDTO) {
        Page<AbnormalVO> page = new Page<>(PageUtil.page(queryDTO.getPage()), PageUtil.pageSize(queryDTO.getPageSize()));
        Page<AbnormalVO> result = abnormalRecordMapper.selectAbnormalPage(page, queryDTO);
        List<AbnormalVO> records = result.getRecords();
        records.forEach(this::fillVO);
        return new PageResult(result.getTotal(), records);
    }

    private void fillVO(AbnormalVO vo) {
        vo.setTypeDesc(AbnormalType.descOf(vo.getType()));
        vo.setHandleStatusDesc(HandleStatus.descOf(vo.getHandleStatus()));
    }
}
