package com.jeang.glserver.service;

import com.jeang.glcommon.context.BaseContext;
import com.jeang.glcommon.exception.BaseException;
import com.jeang.glpojo.dto.ReviewSubmitDTO;
import com.jeang.glpojo.entity.BorrowRecord;
import com.jeang.glpojo.entity.User;
import com.jeang.glpojo.vo.UserCreditVO;
import com.jeang.glserver.mapper.AbnormalRecordMapper;
import com.jeang.glserver.mapper.BorrowRecordMapper;
import com.jeang.glserver.mapper.BorrowReviewMapper;
import com.jeang.glserver.mapper.UserMapper;
import com.jeang.glserver.service.impl.ReviewServiceImpl;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * 评价与信用档案规则测试
 */
@ExtendWith(MockitoExtension.class)
class ReviewServiceImplTest {

    @Mock
    private BorrowReviewMapper reviewMapper;

    @Mock
    private BorrowRecordMapper borrowRecordMapper;

    @Mock
    private AbnormalRecordMapper abnormalRecordMapper;

    @Mock
    private UserMapper userMapper;

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private ReviewServiceImpl reviewService;

    @AfterEach
    void clearContext() {
        BaseContext.remove();
    }

    @Test
    @DisplayName("正常：信用分按评分、逾期与已判定责任的异常计算")
    void creditScoreCombinesReviewsOverdueAndAbnormal() {
        when(userMapper.selectById(2L)).thenReturn(User.builder()
                .id(2L).username("lisi").realName("李四").build());
        when(reviewMapper.selectCount(any())).thenReturn(2L);
        when(reviewMapper.selectAverageRating(2L)).thenReturn(new BigDecimal("4.5"));
        // 第一次查询逾期数，第二次查询已完成借用数
        when(borrowRecordMapper.selectCount(any())).thenReturn(1L, 3L);
        when(abnormalRecordMapper.selectCount(any())).thenReturn(1L);

        UserCreditVO credit = reviewService.creditOf(2L);

        assertEquals(100, credit.getCreditScore());
        assertEquals(2L, credit.getReviewCount());
        assertEquals(new BigDecimal("4.5"), credit.getAverageRating());
        assertEquals(1L, credit.getOverdueCount());
        assertEquals(1L, credit.getAbnormalCount());
        assertEquals(3L, credit.getCompletedBorrowCount());
    }

    @Test
    @DisplayName("异常：同一条借用不能重复评价")
    void submitRejectsDuplicateReview() {
        BaseContext.setCurrentId(3L);
        when(borrowRecordMapper.selectById(8L)).thenReturn(BorrowRecord.builder()
                .id(8L).ownerId(2L).borrowerId(3L).status(2).build());
        when(reviewMapper.selectCount(any())).thenReturn(1L);

        ReviewSubmitDTO dto = new ReviewSubmitDTO();
        dto.setBorrowId(8L);
        dto.setRating(5);

        BaseException ex = assertThrows(BaseException.class, () -> reviewService.submit(dto));
        assertEquals("已评价过该借用记录", ex.getMessage());
    }

    @Test
    @DisplayName("异常：非借用双方不能评价")
    void submitRejectsNonParticipant() {
        BaseContext.setCurrentId(9L);
        when(borrowRecordMapper.selectById(8L)).thenReturn(BorrowRecord.builder()
                .id(8L).ownerId(2L).borrowerId(3L).status(2).build());

        ReviewSubmitDTO dto = new ReviewSubmitDTO();
        dto.setBorrowId(8L);
        dto.setRating(5);

        BaseException ex = assertThrows(BaseException.class, () -> reviewService.submit(dto));
        assertEquals("仅借用双方可以评价", ex.getMessage());
    }
}
