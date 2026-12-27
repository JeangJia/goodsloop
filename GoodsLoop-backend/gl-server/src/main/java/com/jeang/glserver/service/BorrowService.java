package com.jeang.glserver.service;

import com.jeang.glcommon.result.PageResult;
import com.jeang.glpojo.dto.BorrowPageQueryDTO;
import com.jeang.glpojo.dto.ReservationDTO;
import com.jeang.glpojo.vo.BorrowRecordVO;

import java.util.List;

/**
 * 借用（预约、借出、归还）服务
 */
public interface BorrowService {

    /**
     * 提交借用预约
     *
     * @return 新建的借用记录ID
     */
    Long reserve(ReservationDTO reservationDTO);

    /**
     * 取消预约（仅待借出状态，取消后释放时段占用）
     */
    void cancel(Long id);

    /**
     * 确认借出（待借出 -> 借用中，同事务更新物品状态）
     */
    void lend(Long id);

    /**
     * 借用双方发起归还确认（借用中 -> 待确认归还）
     */
    void requestReturn(Long id);

    /**
     * 管理员最终确认归还（待确认归还 -> 已归还，同事务更新物品状态）
     *
     * @param handoverCode 交接码，记录存在交接码时必须匹配
     */
    void returnItem(Long id, String handoverCode);

    /**
     * 物主驳回预约（待借出 -> 已驳回）
     */
    void reject(Long id, String reason);

    /**
     * 我的借用记录
     */
    PageResult pageMine(BorrowPageQueryDTO queryDTO);

    /**
     * 我出借的预约记录
     */
    PageResult pageOwner(BorrowPageQueryDTO queryDTO);

    /**
     * 管理端全量记录
     */
    PageResult pageAll(BorrowPageQueryDTO queryDTO);

    /**
     * 管理端全量记录列表（不分页，供 CSV 导出使用）
     */
    List<BorrowRecordVO> listAll(BorrowPageQueryDTO queryDTO);

    /**
     * 记录详情（仅借用双方或管理员可查看）
     */
    BorrowRecordVO detail(Long id);
}
