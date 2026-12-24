package com.jeang.glserver.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jeang.glcommon.constant.MessageConstant;
import com.jeang.glcommon.constant.NotificationRelatedType;
import com.jeang.glcommon.context.BaseContext;
import com.jeang.glcommon.enumeration.BorrowStatus;
import com.jeang.glcommon.enumeration.HandleStatus;
import com.jeang.glcommon.enumeration.NotificationType;
import com.jeang.glcommon.exception.AccountNotFoundException;
import com.jeang.glcommon.exception.BaseException;
import com.jeang.glcommon.result.PageResult;
import com.jeang.glcommon.utils.PageUtil;
import com.jeang.glpojo.dto.ReviewSubmitDTO;
import com.jeang.glpojo.entity.AbnormalRecord;
import com.jeang.glpojo.entity.BorrowRecord;
import com.jeang.glpojo.entity.BorrowReview;
import com.jeang.glpojo.entity.User;
import com.jeang.glpojo.vo.ReviewItemVO;
import com.jeang.glpojo.vo.ReviewPendingVO;
import com.jeang.glpojo.vo.UserCreditVO;
import com.jeang.glserver.mapper.AbnormalRecordMapper;
import com.jeang.glserver.mapper.BorrowRecordMapper;
import com.jeang.glserver.mapper.BorrowReviewMapper;
import com.jeang.glserver.mapper.UserMapper;
import com.jeang.glserver.service.NotificationService;
import com.jeang.glserver.service.ReviewService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

@Service
@Slf4j
public class ReviewServiceImpl implements ReviewService {

    @Autowired
    private BorrowReviewMapper reviewMapper;

    @Autowired
    private BorrowRecordMapper borrowRecordMapper;

    @Autowired
    private AbnormalRecordMapper abnormalRecordMapper;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private NotificationService notificationService;

    @Override
    public PageResult pending(Integer page, Integer pageSize) {
        Long userId = BaseContext.getCurrentId();
        Page<ReviewPendingVO> p = new Page<>(PageUtil.page(page), PageUtil.pageSize(pageSize));
        var result = reviewMapper.selectPending(p, userId);
        return new PageResult(result.getTotal(), result.getRecords());
    }

    @Override
    public PageResult received(Integer page, Integer pageSize) {
        Long userId = BaseContext.getCurrentId();
        Page<ReviewItemVO> p = new Page<>(PageUtil.page(page), PageUtil.pageSize(pageSize));
        var result = reviewMapper.selectReceived(p, userId);
        return new PageResult(result.getTotal(), result.getRecords());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void submit(ReviewSubmitDTO submitDTO) {
        Long reviewerId = BaseContext.getCurrentId();
        BorrowRecord record = borrowRecordMapper.selectById(submitDTO.getBorrowId());
        if (record == null) {
            throw new BaseException(MessageConstant.RESERVATION_NOT_FOUND);
        }
        BorrowStatus status = BorrowStatus.of(record.getStatus());
        if (status != BorrowStatus.RETURNED) {
            throw new BaseException("仅已归还的借用记录可以评价");
        }
        boolean isBorrower = reviewerId.equals(record.getBorrowerId());
        boolean isOwner = reviewerId.equals(record.getOwnerId());
        if (!isBorrower && !isOwner) {
            throw new BaseException("仅借用双方可以评价");
        }
        Long targetUserId = isBorrower ? record.getOwnerId() : record.getBorrowerId();
        Long existed = reviewMapper.selectCount(Wrappers.<BorrowReview>lambdaQuery()
                .eq(BorrowReview::getBorrowId, submitDTO.getBorrowId())
                .eq(BorrowReview::getReviewerId, reviewerId));
        if (existed != null && existed > 0) {
            throw new BaseException("已评价过该借用记录");
        }

        reviewMapper.insert(BorrowReview.builder()
                .borrowId(submitDTO.getBorrowId())
                .reviewerId(reviewerId)
                .targetUserId(targetUserId)
                .rating(submitDTO.getRating())
                .content(StringUtils.hasText(submitDTO.getContent()) ? submitDTO.getContent().trim() : null)
                .createTime(LocalDateTime.now())
                .build());

        notificationService.sendAfterCommit(targetUserId, NotificationType.SYSTEM,
                "收到新的借用评价",
                "你在一次借用中收到了新的评价，可前往个人信用档案查看。",
                NotificationRelatedType.BORROW, submitDTO.getBorrowId());
        log.info("用户 {} 评价借用记录 {}", reviewerId, submitDTO.getBorrowId());
    }

    @Override
    public UserCreditVO currentCredit() {
        return creditOf(BaseContext.getCurrentId());
    }

    @Override
    public UserCreditVO creditOf(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new AccountNotFoundException(MessageConstant.ACCOUNT_NOT_FOUND);
        }
        Long reviewCount = reviewMapper.selectCount(Wrappers.<BorrowReview>lambdaQuery()
                .eq(BorrowReview::getTargetUserId, userId));
        BigDecimal averageRating = reviewMapper.selectAverageRating(userId);
        if (averageRating == null) {
            averageRating = BigDecimal.ZERO;
        }
        Long overdueCount = borrowRecordMapper.selectCount(Wrappers.<BorrowRecord>lambdaQuery()
                .eq(BorrowRecord::getBorrowerId, userId)
                .in(BorrowRecord::getStatus,
                        BorrowStatus.BORROWED.getCode(),
                        BorrowStatus.RETURN_REQUESTED.getCode())
                .lt(BorrowRecord::getEndTime, LocalDateTime.now()));
        // 只统计管理员已处理且责任判定为该用户的异常，避免把举报人误扣分
        Long abnormalCount = abnormalRecordMapper.selectCount(Wrappers.<AbnormalRecord>lambdaQuery()
                .eq(AbnormalRecord::getResponsibleUserId, userId)
                .eq(AbnormalRecord::getHandleStatus, HandleStatus.HANDLED.getCode()));
        Long completedBorrowCount = borrowRecordMapper.selectCount(Wrappers.<BorrowRecord>lambdaQuery()
                .eq(BorrowRecord::getBorrowerId, userId)
                .eq(BorrowRecord::getStatus, BorrowStatus.RETURNED.getCode()));

        int score = 100;
        if (reviewCount != null && reviewCount > 0) {
            score += averageRating.subtract(BigDecimal.valueOf(3))
                    .multiply(BigDecimal.TEN)
                    .setScale(0, RoundingMode.HALF_UP)
                    .intValue();
        }
        score -= (overdueCount == null ? 0 : overdueCount.intValue()) * 10;
        score -= (abnormalCount == null ? 0 : abnormalCount.intValue()) * 5;
        score = Math.max(0, Math.min(150, score));

        UserCreditVO vo = new UserCreditVO();
        vo.setUserId(userId);
        vo.setUsername(user.getUsername());
        vo.setRealName(user.getRealName());
        vo.setAvatar(user.getAvatar());
        vo.setCreditScore(score);
        vo.setReviewCount(reviewCount == null ? 0L : reviewCount);
        vo.setAverageRating(averageRating.setScale(1, RoundingMode.HALF_UP));
        vo.setOverdueCount(overdueCount == null ? 0L : overdueCount);
        vo.setAbnormalCount(abnormalCount == null ? 0L : abnormalCount);
        vo.setCompletedBorrowCount(completedBorrowCount == null ? 0L : completedBorrowCount);
        return vo;
    }
}
