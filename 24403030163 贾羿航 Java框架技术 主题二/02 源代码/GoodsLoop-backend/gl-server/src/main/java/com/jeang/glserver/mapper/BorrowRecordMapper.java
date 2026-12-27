package com.jeang.glserver.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jeang.glpojo.dto.BorrowPageQueryDTO;
import com.jeang.glpojo.entity.BorrowRecord;
import com.jeang.glpojo.vo.BorrowRecordVO;
import com.jeang.glpojo.vo.TimeSlotVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 借用记录数据访问层
 */
@Mapper
public interface BorrowRecordMapper extends BaseMapper<BorrowRecord> {

    /**
     * 借用记录分页多条件查询（动态 SQL）
     */
    Page<BorrowRecordVO> selectRecordPage(Page<BorrowRecordVO> page, @Param("query") BorrowPageQueryDTO query);

    /**
     * 借用记录多条件查询不分页（供导出使用）
     */
    List<BorrowRecordVO> selectRecordList(@Param("query") BorrowPageQueryDTO query);

    /**
     * 借用记录详情
     */
    BorrowRecordVO selectRecordDetail(@Param("id") Long id);

    /**
     * 统计物品的有效占用数量（待借出 + 借用中）
     */
    Long countActiveByItem(@Param("itemId") Long itemId);

    /**
     * 查询物品未来仍有效的占用时段
     */
    List<TimeSlotVO> selectOccupiedSlots(@Param("itemId") Long itemId);

    /**
     * 统计与目标时段重叠的有效预约数量（半开区间判重）
     */
    Long countConflict(@Param("itemId") Long itemId,
                       @Param("startTime") LocalDateTime startTime,
                       @Param("endTime") LocalDateTime endTime);
}
