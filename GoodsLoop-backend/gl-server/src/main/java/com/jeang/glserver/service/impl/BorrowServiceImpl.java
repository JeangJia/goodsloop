package com.jeang.glserver.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jeang.glcommon.constant.MessageConstant;
import com.jeang.glcommon.constant.NotificationRelatedType;
import com.jeang.glcommon.context.BaseContext;
import com.jeang.glcommon.enumeration.BorrowStatus;
import com.jeang.glcommon.enumeration.ItemStatus;
import com.jeang.glcommon.enumeration.NotificationType;
import com.jeang.glcommon.enumeration.UserRole;
import com.jeang.glcommon.exception.BaseException;
import com.jeang.glcommon.exception.BorrowStateException;
import com.jeang.glcommon.exception.ItemNotAvailableException;
import com.jeang.glcommon.exception.ItemNotFoundException;
import com.jeang.glcommon.exception.ReservationConflictException;
import com.jeang.glcommon.result.PageResult;
import com.jeang.glcommon.utils.PageUtil;
import com.jeang.glpojo.dto.BorrowPageQueryDTO;
import com.jeang.glpojo.dto.ReservationDTO;
import com.jeang.glpojo.entity.BorrowRecord;
import com.jeang.glpojo.entity.ShareItem;
import com.jeang.glpojo.vo.BorrowRecordVO;
import com.jeang.glserver.mapper.BorrowRecordMapper;
import com.jeang.glserver.mapper.ShareItemMapper;
import com.jeang.glserver.service.AdminLogService;
import com.jeang.glserver.service.BorrowService;
import com.jeang.glserver.service.NotificationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

@Service
@Slf4j
public class BorrowServiceImpl implements BorrowService {

    private static final DateTimeFormatter NOTIFICATION_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("MM-dd HH:mm");

    @Autowired
    private BorrowRecordMapper borrowRecordMapper;

    @Autowired
    private ShareItemMapper shareItemMapper;

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private AdminLogService adminLogService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long reserve(ReservationDTO reservationDTO) {
        LocalDateTime now = LocalDateTime.now().withSecond(0).withNano(0);
        LocalDateTime start = reservationDTO.getStartTime();
        LocalDateTime end = reservationDTO.getEndTime();
        if (start == null || end == null || !start.isBefore(end) || start.isBefore(now)) {
            throw new BaseException(MessageConstant.RESERVATION_TIME_INVALID);
        }

        // 先锁定物品行，使同一物品的预约写入串行化，避免并发下时段重叠
        ShareItem item = shareItemMapper.selectByIdForUpdate(reservationDTO.getItemId());
        if (item == null) {
            throw new ItemNotFoundException(MessageConstant.ITEM_NOT_FOUND);
        }
        if (item.getStatus() != ItemStatus.AVAILABLE.getCode()
                && item.getStatus() != ItemStatus.LENT.getCode()) {
            throw new ItemNotAvailableException(MessageConstant.ITEM_NOT_AVAILABLE);
        }
        Long borrowerId = BaseContext.getCurrentId();
        if (item.getOwnerId().equals(borrowerId)) {
            throw new BaseException(MessageConstant.CANNOT_RESERVE_SELF);
        }

        // 逾期未还时暂停新预约，归还后自动恢复
        Long overdueCount = borrowRecordMapper.selectCount(Wrappers.<BorrowRecord>lambdaQuery()
                .eq(BorrowRecord::getBorrowerId, borrowerId)
                .in(BorrowRecord::getStatus,
                        BorrowStatus.BORROWED.getCode(),
                        BorrowStatus.RETURN_REQUESTED.getCode())
                .lt(BorrowRecord::getEndTime, LocalDateTime.now()));
        if (overdueCount != null && overdueCount > 0) {
            throw new BorrowStateException(MessageConstant.OVERDUE_BORROW_RESTRICTED);
        }

        Long conflict = borrowRecordMapper.countConflict(item.getId(), start, end);
        if (conflict != null && conflict > 0) {
            throw new ReservationConflictException(MessageConstant.RESERVATION_CONFLICT);
        }

        LocalDateTime current = LocalDateTime.now();
        BorrowRecord record = BorrowRecord.builder()
                .itemId(item.getId())
                .ownerId(item.getOwnerId())
                .borrowerId(borrowerId)
                .startTime(start)
                .endTime(end)
                .handoverLocation(item.getPickupLocation())
                .status(BorrowStatus.PENDING.getCode())
                .remark(reservationDTO.getRemark())
                .createTime(current)
                .updateTime(current)
                .build();
        borrowRecordMapper.insert(record);
        notificationService.sendAfterCommit(item.getOwnerId(), NotificationType.RESERVATION_CREATED,
                "收到新的借用预约",
                "有同学预约了《" + item.getTitle() + "》，时段 "
                        + start.format(NOTIFICATION_TIME_FORMATTER) + " 至 "
                        + end.format(NOTIFICATION_TIME_FORMATTER) + "，请及时处理。",
                NotificationRelatedType.BORROW, record.getId());
        log.info("用户 {} 预约物品 {}，时段 {} ~ {}", borrowerId, item.getId(), start, end);
        return record.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancel(Long id) {
        BorrowRecord record = borrowRecordMapper.selectById(id);
        if (record == null) {
            throw new BaseException(MessageConstant.RESERVATION_NOT_FOUND);
        }
        Long currentId = BaseContext.getCurrentId();
        boolean admin = UserRole.isAdminOrHandover(BaseContext.getCurrentRole());
        if (!admin && !record.getBorrowerId().equals(currentId)) {
            throw new BaseException("只能取消自己提交的预约");
        }
        BorrowStatus status = BorrowStatus.of(record.getStatus());
        if (status == null || !status.canCancel()) {
            throw new BorrowStateException(MessageConstant.RESERVATION_STATE_INVALID);
        }
        int rows = borrowRecordMapper.update(null, Wrappers.<BorrowRecord>lambdaUpdate()
                .eq(BorrowRecord::getId, id)
                .eq(BorrowRecord::getStatus, BorrowStatus.PENDING.getCode())
                .set(BorrowRecord::getStatus, BorrowStatus.CANCELLED.getCode())
                .set(BorrowRecord::getCancelReason, "用户主动取消")
                .set(BorrowRecord::getUpdateTime, LocalDateTime.now()));
        if (rows == 0) {
            throw new BorrowStateException(MessageConstant.BORROW_STATE_INVALID);
        }
        ShareItem item = shareItemMapper.selectById(record.getItemId());
        String itemTitle = item == null ? "物品" : "《" + item.getTitle() + "》";
        notificationService.sendAfterCommit(record.getOwnerId(), NotificationType.RESERVATION_CANCELLED,
                "预约已取消",
                "借用人取消了" + itemTitle + "的预约，时段已释放。",
                NotificationRelatedType.BORROW, id);
        log.info("用户 {} 取消预约 {}", currentId, id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void lend(Long id) {
        BorrowRecord record = getOwnedRecord(id);
        BorrowStatus status = BorrowStatus.of(record.getStatus());
        if (status == null || !status.canLend()) {
            throw new BorrowStateException(MessageConstant.RESERVATION_STATE_INVALID);
        }
        LocalDateTime now = LocalDateTime.now();
        if (record.getEndTime() != null && record.getEndTime().isBefore(now)) {
            throw new BorrowStateException(MessageConstant.RESERVATION_EXPIRED);
        }

        // 与预约、删除、编辑保持相同的加锁顺序：先锁物品，再写借用记录
        ShareItem item = shareItemMapper.selectByIdForUpdate(record.getItemId());
        if (item == null) {
            throw new ItemNotFoundException(MessageConstant.ITEM_NOT_FOUND);
        }
        if (item.getStatus() != ItemStatus.AVAILABLE.getCode()) {
            throw new BorrowStateException(MessageConstant.ITEM_NOT_AVAILABLE);
        }

        // 1. 借用记录：待借出 -> 借用中，并生成 6 位交接码
        String handoverCode = String.valueOf(ThreadLocalRandom.current().nextInt(100000, 1000000));
        int recordRows = borrowRecordMapper.update(null, Wrappers.<BorrowRecord>lambdaUpdate()
                .eq(BorrowRecord::getId, id)
                .eq(BorrowRecord::getStatus, BorrowStatus.PENDING.getCode())
                .set(BorrowRecord::getStatus, BorrowStatus.BORROWED.getCode())
                .set(BorrowRecord::getHandoverCode, handoverCode)
                .set(BorrowRecord::getUpdateTime, now));
        if (recordRows == 0) {
            throw new BorrowStateException(MessageConstant.BORROW_STATE_INVALID);
        }

        // 2. 物品：可借 -> 借出中，并累计借出次数（同一事务，任一步失败整体回滚）
        int itemRows = shareItemMapper.update(null, Wrappers.<ShareItem>lambdaUpdate()
                .eq(ShareItem::getId, record.getItemId())
                .eq(ShareItem::getStatus, ItemStatus.AVAILABLE.getCode())
                .set(ShareItem::getStatus, ItemStatus.LENT.getCode())
                .setSql("borrow_count = borrow_count + 1")
                .set(ShareItem::getUpdateTime, now));
        if (itemRows == 0) {
            throw new BorrowStateException(MessageConstant.ITEM_NOT_AVAILABLE);
        }
        notificationService.sendAfterCommit(record.getBorrowerId(), NotificationType.BORROW_LENT,
                "物品已借出",
                "物主已确认《" + item.getTitle() + "》借出，交接码 " + handoverCode
                        + "，请按约定时间归还。",
                NotificationRelatedType.BORROW, id);
        if (UserRole.isAdminOrHandover(BaseContext.getCurrentRole())) {
            adminLogService.record("确认借出", "BORROW", id, "《" + item.getTitle() + "》");
        }
        log.info("借用记录 {} 借出成功，物品 {} 状态更新为借出中", id, record.getItemId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void requestReturn(Long id) {
        BorrowRecord record = borrowRecordMapper.selectById(id);
        if (record == null) {
            throw new BaseException(MessageConstant.RESERVATION_NOT_FOUND);
        }
        Long currentId = BaseContext.getCurrentId();
        boolean isBorrower = currentId != null && currentId.equals(record.getBorrowerId());
        boolean isOwner = currentId != null && currentId.equals(record.getOwnerId());
        if (!isBorrower && !isOwner) {
            throw new BaseException("仅借用双方可发起归还确认");
        }
        BorrowStatus status = BorrowStatus.of(record.getStatus());
        if (status == null || !status.canRequestReturn()) {
            throw new BorrowStateException(MessageConstant.RESERVATION_STATE_INVALID);
        }
        int rows = borrowRecordMapper.update(null, Wrappers.<BorrowRecord>lambdaUpdate()
                .eq(BorrowRecord::getId, id)
                .eq(BorrowRecord::getStatus, BorrowStatus.BORROWED.getCode())
                .set(BorrowRecord::getStatus, BorrowStatus.RETURN_REQUESTED.getCode())
                .set(BorrowRecord::getUpdateTime, LocalDateTime.now()));
        if (rows == 0) {
            throw new BorrowStateException(MessageConstant.BORROW_STATE_INVALID);
        }
        ShareItem item = shareItemMapper.selectById(record.getItemId());
        String itemTitle = item == null ? "物品" : "《" + item.getTitle() + "》";
        Long targetUserId = isBorrower ? record.getOwnerId() : record.getBorrowerId();
        notificationService.sendAfterCommit(targetUserId, NotificationType.RETURN_REQUESTED,
                "归还待确认",
                "对方已确认归还" + itemTitle + "，等待管理员最终确认。",
                NotificationRelatedType.BORROW, id);
        log.info("用户 {} 发起借用记录 {} 的归还确认", currentId, id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void returnItem(Long id, String handoverCode) {
        if (!UserRole.isAdminOrHandover(BaseContext.getCurrentRole())) {
            throw new BaseException(MessageConstant.ONLY_ADMIN_CONFIRM_RETURN);
        }
        BorrowRecord record = borrowRecordMapper.selectById(id);
        if (record == null) {
            throw new BaseException(MessageConstant.RESERVATION_NOT_FOUND);
        }
        // 新流程必须核对交接码；历史数据没有交接码时保持兼容
        if (StringUtils.hasText(record.getHandoverCode())
                && !record.getHandoverCode().equals(handoverCode)) {
            throw new BaseException("交接码不正确，请与借用双方核对");
        }
        BorrowStatus status = BorrowStatus.of(record.getStatus());
        if (status == null || !status.canConfirmReturn()) {
            throw new BorrowStateException(MessageConstant.RESERVATION_STATE_INVALID);
        }
        LocalDateTime now = LocalDateTime.now();

        // 与预约、删除、编辑保持相同的加锁顺序：先锁物品，再写借用记录
        ShareItem item = shareItemMapper.selectByIdForUpdate(record.getItemId());
        if (item == null) {
            throw new ItemNotFoundException(MessageConstant.ITEM_NOT_FOUND);
        }
        if (item.getStatus() != ItemStatus.LENT.getCode()) {
            throw new BorrowStateException(MessageConstant.ITEM_NOT_AVAILABLE);
        }

        // 1. 借用记录：借用中 -> 已归还
        int recordRows = borrowRecordMapper.update(null, Wrappers.<BorrowRecord>lambdaUpdate()
                .eq(BorrowRecord::getId, id)
                .eq(BorrowRecord::getStatus, BorrowStatus.RETURN_REQUESTED.getCode())
                .set(BorrowRecord::getStatus, BorrowStatus.RETURNED.getCode())
                .set(BorrowRecord::getActualReturnTime, now)
                .set(BorrowRecord::getUpdateTime, now));
        if (recordRows == 0) {
            throw new BorrowStateException(MessageConstant.BORROW_STATE_INVALID);
        }

        // 2. 物品：借出中 -> 可借
        int itemRows = shareItemMapper.update(null, Wrappers.<ShareItem>lambdaUpdate()
                .eq(ShareItem::getId, record.getItemId())
                .eq(ShareItem::getStatus, ItemStatus.LENT.getCode())
                .set(ShareItem::getStatus, ItemStatus.AVAILABLE.getCode())
                .set(ShareItem::getUpdateTime, now));
        if (itemRows == 0) {
            throw new BorrowStateException(MessageConstant.ITEM_NOT_AVAILABLE);
        }
        notificationService.sendAfterCommit(record.getBorrowerId(), NotificationType.BORROW_RETURNED,
                "物品已归还",
                "《" + item.getTitle() + "》已完成归还，感谢你的使用。",
                NotificationRelatedType.BORROW, id);
        notificationService.sendAfterCommit(record.getOwnerId(), NotificationType.BORROW_RETURNED,
                "归还已确认",
                "《" + item.getTitle() + "》已由管理员确认归还，物品恢复可借。",
                NotificationRelatedType.BORROW, id);
        log.info("管理员 {} 确认借用记录 {} 归还，物品 {} 状态更新为可借",
                BaseContext.getCurrentId(), id, record.getItemId());
        adminLogService.record("确认归还", "BORROW", id, "《" + item.getTitle() + "》");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void reject(Long id, String reason) {
        BorrowRecord record = getOwnedRecord(id);
        BorrowStatus status = BorrowStatus.of(record.getStatus());
        if (status == null || !status.canReject()) {
            throw new BorrowStateException(MessageConstant.RESERVATION_STATE_INVALID);
        }
        if (reason == null || reason.isBlank()) {
            throw new BaseException("驳回时请填写驳回原因");
        }
        if (reason.length() > 255) {
            throw new BaseException("驳回原因不能超过 255 个字符");
        }
        int rows = borrowRecordMapper.update(null, Wrappers.<BorrowRecord>lambdaUpdate()
                .eq(BorrowRecord::getId, id)
                .eq(BorrowRecord::getStatus, BorrowStatus.PENDING.getCode())
                .set(BorrowRecord::getStatus, BorrowStatus.REJECTED.getCode())
                .set(BorrowRecord::getCancelReason, reason)
                .set(BorrowRecord::getUpdateTime, LocalDateTime.now()));
        if (rows == 0) {
            throw new BorrowStateException(MessageConstant.BORROW_STATE_INVALID);
        }
        ShareItem item = shareItemMapper.selectById(record.getItemId());
        String itemTitle = item == null ? "物品" : "《" + item.getTitle() + "》";
        notificationService.sendAfterCommit(record.getBorrowerId(), NotificationType.RESERVATION_REJECTED,
                "预约被驳回",
                "物主驳回了你对" + itemTitle + "的预约：" + reason,
                NotificationRelatedType.BORROW, id);
        log.info("物主 {} 驳回预约 {}", BaseContext.getCurrentId(), id);
    }

    @Override
    public PageResult pageMine(BorrowPageQueryDTO queryDTO) {
        queryDTO.setBorrowerId(BaseContext.getCurrentId());
        // 我的借用默认不展示已归还记录；显式按状态查询或开启历史时保留完整语义
        if (queryDTO.getStatus() == null && !Boolean.TRUE.equals(queryDTO.getIncludeReturned())) {
            queryDTO.setExcludeReturned(true);
        }
        return doPage(queryDTO);
    }

    @Override
    public PageResult pageOwner(BorrowPageQueryDTO queryDTO) {
        queryDTO.setOwnerId(BaseContext.getCurrentId());
        return doPage(queryDTO);
    }

    @Override
    public PageResult pageAll(BorrowPageQueryDTO queryDTO) {
        return doPage(queryDTO);
    }

    @Override
    public List<BorrowRecordVO> listAll(BorrowPageQueryDTO queryDTO) {
        List<BorrowRecordVO> records = borrowRecordMapper.selectRecordList(queryDTO);
        records.forEach(this::fillVO);
        return records;
    }

    @Override
    public BorrowRecordVO detail(Long id) {
        BorrowRecordVO vo = borrowRecordMapper.selectRecordDetail(id);
        if (vo == null) {
            throw new BaseException(MessageConstant.RESERVATION_NOT_FOUND);
        }
        Long currentId = BaseContext.getCurrentId();
        boolean admin = UserRole.isAdminOrHandover(BaseContext.getCurrentRole());
        if (!admin && !vo.getBorrowerId().equals(currentId) && !vo.getOwnerId().equals(currentId)) {
            throw new BaseException(MessageConstant.FORBIDDEN);
        }
        fillVO(vo);
        return vo;
    }

    /**
     * 校验当前用户是否为物主或管理员
     */
    private BorrowRecord getOwnedRecord(Long id) {
        BorrowRecord record = borrowRecordMapper.selectById(id);
        if (record == null) {
            throw new BaseException(MessageConstant.RESERVATION_NOT_FOUND);
        }
        Long currentId = BaseContext.getCurrentId();
        boolean admin = UserRole.isAdminOrHandover(BaseContext.getCurrentRole());
        if (!admin && !record.getOwnerId().equals(currentId)) {
            throw new BaseException("仅物主可执行该操作");
        }
        return record;
    }

    private PageResult doPage(BorrowPageQueryDTO queryDTO) {
        Page<BorrowRecordVO> page = new Page<>(PageUtil.page(queryDTO.getPage()), PageUtil.pageSize(queryDTO.getPageSize()));
        Page<BorrowRecordVO> result = borrowRecordMapper.selectRecordPage(page, queryDTO);
        List<BorrowRecordVO> records = result.getRecords();
        records.forEach(this::fillVO);
        return new PageResult(result.getTotal(), records);
    }

    /**
     * 补充状态描述、逾期标识与可执行操作，供前端按钮动态展示
     */
    protected void fillVO(BorrowRecordVO vo) {
        vo.setStatusDesc(BorrowStatus.descOf(vo.getStatus()));
        LocalDateTime now = LocalDateTime.now();
        boolean overdue = vo.getStatus() != null
                && vo.getStatus() == BorrowStatus.BORROWED.getCode()
                && vo.getEndTime() != null
                && vo.getEndTime().isBefore(now);
        vo.setOverdue(overdue);
        vo.setOverdueDays(overdue ? Math.max(1L, ChronoUnit.DAYS.between(vo.getEndTime(), now)) : 0L);

        Long currentId = BaseContext.getCurrentId();
        boolean admin = UserRole.isAdminOrHandover(BaseContext.getCurrentRole());
        boolean isBorrower = currentId != null && currentId.equals(vo.getBorrowerId());
        boolean isOwner = currentId != null && currentId.equals(vo.getOwnerId());
        Integer status = vo.getStatus();
        boolean expiredPending = status != null
                && status == BorrowStatus.PENDING.getCode()
                && vo.getEndTime() != null
                && vo.getEndTime().isBefore(now);
        boolean reportable = status != null
                && (status == BorrowStatus.BORROWED.getCode()
                || status == BorrowStatus.RETURN_REQUESTED.getCode()
                || status == BorrowStatus.RETURNED.getCode());

        vo.setCanCancel(status != null && status == BorrowStatus.PENDING.getCode() && (isBorrower || admin));
        vo.setCanLend(status != null && status == BorrowStatus.PENDING.getCode() && !expiredPending && (isOwner || admin));
        vo.setCanRequestReturn(status != null
                && status == BorrowStatus.BORROWED.getCode()
                && (isBorrower || isOwner));
        // 最终归还仅管理员可确认，借用双方只负责发起归还确认
        vo.setCanReturn(status != null && status == BorrowStatus.RETURN_REQUESTED.getCode() && admin);
        // 归还申请与已归还状态均允许补登异常，与后端登记规则保持一致
        vo.setCanReportAbnormal(reportable && (isBorrower || isOwner));
    }
}
