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
import com.jeang.glcommon.exception.DeletionNotAllowedException;
import com.jeang.glcommon.exception.ItemNotAvailableException;
import com.jeang.glcommon.exception.ItemNotFoundException;
import com.jeang.glcommon.result.PageResult;
import com.jeang.glcommon.utils.PageUtil;
import com.jeang.glpojo.dto.AuditDTO;
import com.jeang.glpojo.dto.ItemDTO;
import com.jeang.glpojo.dto.ItemPageQueryDTO;
import com.jeang.glpojo.entity.ItemCategory;
import com.jeang.glpojo.entity.ItemFavorite;
import com.jeang.glpojo.entity.ShareItem;
import com.jeang.glpojo.vo.ItemDetailVO;
import com.jeang.glpojo.vo.ItemVO;
import com.jeang.glpojo.vo.TimeSlotVO;
import com.jeang.glpojo.vo.UserCreditVO;
import com.jeang.glserver.mapper.BorrowRecordMapper;
import com.jeang.glserver.mapper.BorrowReviewMapper;
import com.jeang.glserver.mapper.ItemCategoryMapper;
import com.jeang.glserver.mapper.ItemFavoriteMapper;
import com.jeang.glserver.mapper.ShareItemMapper;
import com.jeang.glserver.service.AdminLogService;
import com.jeang.glserver.service.ItemService;
import com.jeang.glserver.service.NotificationService;
import com.jeang.glserver.service.ReviewService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
@Slf4j
public class ItemServiceImpl implements ItemService {

    private static final Map<Integer, String> CONDITION_DESC = Map.of(
            1, "全新",
            2, "良好",
            3, "一般",
            4, "有使用痕迹");

    @Autowired
    private ShareItemMapper shareItemMapper;

    @Autowired
    private ItemCategoryMapper categoryMapper;

    @Autowired
    private BorrowRecordMapper borrowRecordMapper;

    @Autowired
    private ItemFavoriteMapper favoriteMapper;

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private AdminLogService adminLogService;

    @Autowired
    private ReviewService reviewService;

    @Autowired
    private BorrowReviewMapper borrowReviewMapper;

    @Override
    public PageResult pageQuery(ItemPageQueryDTO queryDTO) {
        // 公开广场默认展示可借 + 借出中；非法的状态值按“全部可见状态”处理
        Integer status = queryDTO.getStatus();
        if (status != null
                && status != ItemStatus.AVAILABLE.getCode()
                && status != ItemStatus.LENT.getCode()) {
            queryDTO.setStatus(null);
        }
        queryDTO.setPublicView(true);
        return doPage(queryDTO);
    }

    @Override
    public PageResult pageMine(ItemPageQueryDTO queryDTO) {
        queryDTO.setOwnerId(BaseContext.getCurrentId());
        queryDTO.setPublicView(false);
        return doPage(queryDTO);
    }

    @Override
    public PageResult pageAll(ItemPageQueryDTO queryDTO) {
        queryDTO.setPublicView(false);
        return doPage(queryDTO);
    }

    @Override
    public ItemDetailVO detail(Long id) {
        ItemDetailVO detail = shareItemMapper.selectItemDetail(id);
        if (detail == null) {
            throw new ItemNotFoundException(MessageConstant.ITEM_NOT_FOUND);
        }
        Long currentId = BaseContext.getCurrentId();
        boolean admin = UserRole.isAdminOrHandover(BaseContext.getCurrentRole());
        boolean owner = currentId != null && currentId.equals(detail.getOwnerId());
        boolean visible = detail.getStatus() == ItemStatus.AVAILABLE.getCode()
                || detail.getStatus() == ItemStatus.LENT.getCode();
        if (!admin && !owner && !visible) {
            throw new ItemNotAvailableException(MessageConstant.ITEM_NOT_AVAILABLE);
        }
        fillDetailDesc(detail);
        // 预约前可查看物主信用与最近评价，帮助判断交易对象
        UserCreditVO credit = reviewService.creditOf(detail.getOwnerId());
        detail.setOwnerCreditScore(credit.getCreditScore());
        detail.setOwnerReviewCount(credit.getReviewCount());
        detail.setOwnerAverageRating(credit.getAverageRating());
        detail.setOwnerRecentReviews(borrowReviewMapper.selectRecentByTarget(detail.getOwnerId(), 3));
        // 非物主、非管理员仅展示脱敏手机号，避免联系方式泄露
        if (!admin && !owner) {
            detail.setOwnerPhone(maskPhone(detail.getOwnerPhone()));
        }
        detail.setOccupiedSlots(occupiedSlots(id));
        if (detail.getFavoriteCount() == null) {
            detail.setFavoriteCount(0L);
        }
        Long favoriteCount = currentId == null ? 0L : favoriteMapper.selectCount(Wrappers.<ItemFavorite>lambdaQuery()
                .eq(ItemFavorite::getUserId, currentId)
                .eq(ItemFavorite::getItemId, id));
        detail.setFavorited(favoriteCount != null && favoriteCount > 0);
        return detail;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void save(ItemDTO itemDTO) {
        checkCategory(itemDTO.getCategoryId());
        LocalDateTime now = LocalDateTime.now();
        ShareItem item = ShareItem.builder()
                .ownerId(BaseContext.getCurrentId())
                .categoryId(itemDTO.getCategoryId())
                .title(itemDTO.getTitle())
                .description(itemDTO.getDescription())
                .coverImage(itemDTO.getCoverImage())
                .conditionLevel(itemDTO.getConditionLevel())
                .deposit(itemDTO.getDeposit() == null ? BigDecimal.ZERO : itemDTO.getDeposit())
                .itemValue(itemDTO.getItemValue() == null ? BigDecimal.ZERO : itemDTO.getItemValue())
                .borrowNote(itemDTO.getBorrowNote())
                .pickupLocation(itemDTO.getPickupLocation())
                .status(ItemStatus.PENDING.getCode())
                .borrowCount(0)
                .deleted(0)
                .createTime(now)
                .updateTime(now)
                .build();
        shareItemMapper.insert(item);
        log.info("用户 {} 发布物品：{}", item.getOwnerId(), item.getTitle());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(ItemDTO itemDTO) {
        if (itemDTO.getId() == null) {
            throw new BaseException("物品ID不能为空");
        }
        ShareItem existing = getOwnedItemForUpdate(itemDTO.getId());
        if (existing.getStatus() == ItemStatus.LENT.getCode()) {
            throw new BaseException("物品借出中，暂不可编辑");
        }
        if (hasActiveReservation(existing.getId())) {
            throw new BaseException("物品存在有效预约，暂不可编辑");
        }
        checkCategory(itemDTO.getCategoryId());

        LocalDateTime now = LocalDateTime.now();
        shareItemMapper.update(null, Wrappers.<ShareItem>lambdaUpdate()
                .eq(ShareItem::getId, existing.getId())
                .set(ShareItem::getCategoryId, itemDTO.getCategoryId())
                .set(ShareItem::getTitle, itemDTO.getTitle())
                .set(ShareItem::getDescription, itemDTO.getDescription())
                .set(ShareItem::getCoverImage, itemDTO.getCoverImage())
                .set(ShareItem::getConditionLevel, itemDTO.getConditionLevel())
                .set(ShareItem::getDeposit, itemDTO.getDeposit() == null ? BigDecimal.ZERO : itemDTO.getDeposit())
                .set(ShareItem::getItemValue, itemDTO.getItemValue() == null ? BigDecimal.ZERO : itemDTO.getItemValue())
                .set(ShareItem::getBorrowNote, itemDTO.getBorrowNote())
                .set(ShareItem::getPickupLocation, itemDTO.getPickupLocation())
                .set(ShareItem::getStatus, ItemStatus.PENDING.getCode())
                .set(ShareItem::getAuditRemark, null)
                .set(ShareItem::getUpdateTime, now));
        log.info("用户 {} 编辑物品 {}", BaseContext.getCurrentId(), existing.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        ShareItem item = getOwnedItemForUpdate(id);
        if (item.getStatus() == ItemStatus.LENT.getCode() || hasActiveReservation(id)) {
            throw new DeletionNotAllowedException(MessageConstant.ITEM_DELETE_FORBIDDEN);
        }
        shareItemMapper.deleteById(id);
        log.info("用户 {} 删除物品 {}", BaseContext.getCurrentId(), id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void offShelf(Long id) {
        ShareItem item = getOwnedItemForUpdate(id);
        if (item.getStatus() == ItemStatus.LENT.getCode()) {
            throw new BaseException("物品借出中，暂不可下架");
        }
        if (hasActiveReservation(id)) {
            throw new BaseException("物品存在有效预约，暂不可下架");
        }
        int rows = shareItemMapper.update(null, Wrappers.<ShareItem>lambdaUpdate()
                .eq(ShareItem::getId, id)
                .in(ShareItem::getStatus, ItemStatus.PENDING.getCode(), ItemStatus.AVAILABLE.getCode(), ItemStatus.REJECTED.getCode())
                .set(ShareItem::getStatus, ItemStatus.OFF_SHELF.getCode())
                .set(ShareItem::getUpdateTime, LocalDateTime.now()));
        if (rows == 0) {
            throw new BaseException("当前状态不允许下架");
        }
        log.info("用户 {} 下架物品 {}", BaseContext.getCurrentId(), id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void offShelfByAdmin(Long id) {
        ShareItem item = shareItemMapper.selectByIdForUpdate(id);
        if (item == null) {
            throw new ItemNotFoundException(MessageConstant.ITEM_NOT_FOUND);
        }
        if (item.getStatus() == ItemStatus.LENT.getCode()) {
            throw new BaseException("物品借出中，暂不可下架");
        }
        if (hasActiveReservation(id)) {
            throw new BaseException("物品存在有效预约，暂不可下架");
        }
        int rows = shareItemMapper.update(null, Wrappers.<ShareItem>lambdaUpdate()
                .eq(ShareItem::getId, id)
                .in(ShareItem::getStatus,
                        ItemStatus.PENDING.getCode(),
                        ItemStatus.AVAILABLE.getCode(),
                        ItemStatus.REJECTED.getCode())
                .set(ShareItem::getStatus, ItemStatus.OFF_SHELF.getCode())
                .set(ShareItem::getUpdateTime, LocalDateTime.now()));
        if (rows == 0) {
            throw new BaseException("当前状态不允许下架");
        }
        notificationService.sendAfterCommit(item.getOwnerId(), NotificationType.SYSTEM,
                "物品已被管理员下架",
                "《" + item.getTitle() + "》已被管理员下架，如有疑问请联系管理员。",
                NotificationRelatedType.ITEM, id);
        log.info("管理员 {} 下架物品 {}", BaseContext.getCurrentId(), id);
        adminLogService.record("下架物品", "ITEM", id, "《" + item.getTitle() + "》");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void audit(AuditDTO auditDTO) {
        ShareItem item = shareItemMapper.selectById(auditDTO.getId());
        if (item == null) {
            throw new ItemNotFoundException(MessageConstant.ITEM_NOT_FOUND);
        }
        if (item.getStatus() != ItemStatus.PENDING.getCode()) {
            throw new BaseException(MessageConstant.ITEM_AUDIT_NOT_PENDING);
        }
        if (!Boolean.TRUE.equals(auditDTO.getApproved()) && !StringUtils.hasText(auditDTO.getAuditRemark())) {
            throw new BaseException("驳回时请填写驳回理由");
        }
        Integer targetStatus = Boolean.TRUE.equals(auditDTO.getApproved())
                ? ItemStatus.AVAILABLE.getCode()
                : ItemStatus.REJECTED.getCode();
        int rows = shareItemMapper.update(null, Wrappers.<ShareItem>lambdaUpdate()
                .eq(ShareItem::getId, item.getId())
                .eq(ShareItem::getStatus, ItemStatus.PENDING.getCode())
                .set(ShareItem::getStatus, targetStatus)
                .set(ShareItem::getAuditRemark, auditDTO.getAuditRemark())
                .set(ShareItem::getUpdateTime, LocalDateTime.now()));
        if (rows == 0) {
            throw new BaseException(MessageConstant.ITEM_AUDIT_NOT_PENDING);
        }
        if (Boolean.TRUE.equals(auditDTO.getApproved())) {
            notificationService.sendAfterCommit(item.getOwnerId(), NotificationType.ITEM_AUDIT,
                    "物品审核通过",
                    "你发布的《" + item.getTitle() + "》已通过审核，现已上架。",
                    NotificationRelatedType.ITEM, item.getId());
        } else {
            notificationService.sendAfterCommit(item.getOwnerId(), NotificationType.ITEM_AUDIT,
                    "物品审核未通过",
                    "你发布的《" + item.getTitle() + "》未通过审核：" + auditDTO.getAuditRemark(),
                    NotificationRelatedType.ITEM, item.getId());
        }
        log.info("管理员 {} 审核物品 {} 结果：{}", BaseContext.getCurrentId(), item.getId(), targetStatus);
        adminLogService.record(Boolean.TRUE.equals(auditDTO.getApproved()) ? "审核通过" : "审核驳回",
                "ITEM", item.getId(), "《" + item.getTitle() + "》");
    }

    @Override
    public List<TimeSlotVO> occupiedSlots(Long itemId) {
        ShareItem item = shareItemMapper.selectById(itemId);
        if (item == null) {
            throw new ItemNotFoundException(MessageConstant.ITEM_NOT_FOUND);
        }
        Long currentId = BaseContext.getCurrentId();
        boolean admin = UserRole.isAdminOrHandover(BaseContext.getCurrentRole());
        boolean owner = currentId != null && currentId.equals(item.getOwnerId());
        boolean visible = item.getStatus() == ItemStatus.AVAILABLE.getCode()
                || item.getStatus() == ItemStatus.LENT.getCode();
        if (!admin && !owner && !visible) {
            throw new ItemNotAvailableException(MessageConstant.ITEM_NOT_AVAILABLE);
        }
        List<TimeSlotVO> slots = borrowRecordMapper.selectOccupiedSlots(itemId);
        slots.forEach(slot -> slot.setStatusDesc(BorrowStatus.descOf(slot.getStatus())));
        return slots;
    }

    private PageResult doPage(ItemPageQueryDTO queryDTO) {
        Page<ItemVO> page = new Page<>(PageUtil.page(queryDTO.getPage()), PageUtil.pageSize(queryDTO.getPageSize()));
        Page<ItemVO> result = shareItemMapper.selectItemPage(page, queryDTO);
        result.getRecords().forEach(this::fillItemDesc);
        return new PageResult(result.getTotal(), result.getRecords());
    }

    /**
     * 锁定物品行并校验物主，确保后续“检查有效预约 -> 修改/删除”与预约写入串行
     */
    private ShareItem getOwnedItemForUpdate(Long id) {
        ShareItem item = shareItemMapper.selectByIdForUpdate(id);
        if (item == null) {
            throw new ItemNotFoundException(MessageConstant.ITEM_NOT_FOUND);
        }
        if (!item.getOwnerId().equals(BaseContext.getCurrentId())) {
            throw new BaseException(MessageConstant.ITEM_NO_PERMISSION);
        }
        return item;
    }

    private void checkCategory(Long categoryId) {
        ItemCategory category = categoryMapper.selectById(categoryId);
        if (category == null || category.getStatus() == null || category.getStatus() != 1) {
            throw new BaseException("物品分类不存在或已停用");
        }
    }

    private boolean hasActiveReservation(Long itemId) {
        Long count = borrowRecordMapper.countActiveByItem(itemId);
        return count != null && count > 0;
    }

    private void fillItemDesc(ItemVO vo) {
        vo.setConditionDesc(CONDITION_DESC.getOrDefault(vo.getConditionLevel(), "未知"));
        vo.setStatusDesc(ItemStatus.descOf(vo.getStatus()));
    }

    private void fillDetailDesc(ItemDetailVO vo) {
        vo.setConditionDesc(CONDITION_DESC.getOrDefault(vo.getConditionLevel(), "未知"));
        vo.setStatusDesc(ItemStatus.descOf(vo.getStatus()));
    }

    private String maskPhone(String phone) {
        if (!StringUtils.hasText(phone) || phone.length() < 7) {
            return phone;
        }
        return phone.substring(0, 3) + "****" + phone.substring(phone.length() - 4);
    }
}
