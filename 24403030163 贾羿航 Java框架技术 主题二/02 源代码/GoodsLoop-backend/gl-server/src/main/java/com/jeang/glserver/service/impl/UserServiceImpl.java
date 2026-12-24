package com.jeang.glserver.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jeang.glcommon.constant.JwtClaimsConstant;
import com.jeang.glcommon.constant.MessageConstant;
import com.jeang.glcommon.constant.NotificationRelatedType;
import com.jeang.glcommon.context.BaseContext;
import com.jeang.glcommon.enumeration.ItemStatus;
import com.jeang.glcommon.enumeration.UserRole;
import com.jeang.glcommon.exception.AccountLockedException;
import com.jeang.glcommon.exception.AccountNotFoundException;
import com.jeang.glcommon.exception.BaseException;
import com.jeang.glcommon.exception.PasswordErrorException;
import com.jeang.glcommon.properties.JwtProperties;
import com.jeang.glcommon.result.PageResult;
import com.jeang.glcommon.utils.DigestUtil;
import com.jeang.glcommon.utils.JwtUtil;
import com.jeang.glcommon.utils.PageUtil;
import com.jeang.glpojo.dto.ChangePasswordDTO;
import com.jeang.glpojo.dto.DeleteAccountDTO;
import com.jeang.glpojo.dto.LoginDTO;
import com.jeang.glpojo.dto.RegisterDTO;
import com.jeang.glpojo.dto.UserPageQueryDTO;
import com.jeang.glpojo.dto.UserProfileDTO;
import com.jeang.glpojo.entity.AbnormalRecord;
import com.jeang.glpojo.entity.BorrowRecord;
import com.jeang.glpojo.entity.BorrowReview;
import com.jeang.glpojo.entity.ItemFavorite;
import com.jeang.glpojo.entity.ShareItem;
import com.jeang.glpojo.entity.User;
import com.jeang.glpojo.entity.UserNotification;
import com.jeang.glpojo.vo.LoginVO;
import com.jeang.glpojo.vo.UserCreditVO;
import com.jeang.glpojo.vo.UserPublicProfileVO;
import com.jeang.glpojo.vo.UserVO;
import com.jeang.glserver.mapper.AbnormalRecordMapper;
import com.jeang.glserver.mapper.BorrowRecordMapper;
import com.jeang.glserver.mapper.BorrowReviewMapper;
import com.jeang.glserver.mapper.ItemFavoriteMapper;
import com.jeang.glserver.mapper.ShareItemMapper;
import com.jeang.glserver.mapper.UserMapper;
import com.jeang.glserver.mapper.UserNotificationMapper;
import com.jeang.glserver.service.AdminLogService;
import com.jeang.glserver.service.ReviewService;
import com.jeang.glserver.service.UserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@Slf4j
public class UserServiceImpl implements UserService {

    private static final String DEFAULT_PASSWORD = "123456";

    private static final int STATUS_ENABLE = 1;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private JwtProperties jwtProperties;

    @Autowired
    private ShareItemMapper shareItemMapper;

    @Autowired
    private BorrowRecordMapper borrowRecordMapper;

    @Autowired
    private AbnormalRecordMapper abnormalRecordMapper;

    @Autowired
    private ItemFavoriteMapper itemFavoriteMapper;

    @Autowired
    private UserNotificationMapper userNotificationMapper;

    @Autowired
    private BorrowReviewMapper borrowReviewMapper;

    @Autowired
    private AdminLogService adminLogService;

    @Autowired
    private ReviewService reviewService;

    @Override
    public LoginVO login(LoginDTO loginDTO) {
        User user = authenticate(loginDTO);
        if (UserRole.isAdminOrHandover(user.getRole())) {
            throw new BaseException("管理员和交接员请使用管理端登录");
        }
        log.info("学生 {} 登录用户端", user.getUsername());
        return buildLoginVO(user);
    }

    @Override
    public LoginVO adminLogin(LoginDTO loginDTO) {
        User user = authenticate(loginDTO);
        String requestedRole = loginDTO.getRole();
        if (!StringUtils.hasText(requestedRole)) {
            requestedRole = UserRole.isHandover(user.getRole())
                    ? UserRole.HANDOVER.getCode() : UserRole.ADMIN.getCode();
        }
        if (UserRole.isAdmin(requestedRole)) {
            if (!UserRole.isAdmin(user.getRole())) {
                throw new BaseException("该账号不是管理员，无法以管理员身份登录");
            }
            log.info("管理员 {} 登录管理端", user.getUsername());
        } else if (UserRole.isHandover(requestedRole)) {
            if (!UserRole.isHandover(user.getRole())) {
                throw new BaseException("该账号不是交接员，无法以交接员身份登录");
            }
            log.info("交接员 {} 登录管理端", user.getUsername());
        } else {
            throw new BaseException("登录身份不正确");
        }
        return buildLoginVO(user);
    }

    /**
     * 校验账号、密码与状态
     */
    private User authenticate(LoginDTO loginDTO) {
        User user = userMapper.selectOne(Wrappers.<User>lambdaQuery()
                .eq(User::getUsername, loginDTO.getUsername()));
        if (user == null) {
            throw new AccountNotFoundException(MessageConstant.ACCOUNT_NOT_FOUND);
        }
        if (!DigestUtil.md5(loginDTO.getPassword()).equals(user.getPassword())) {
            throw new PasswordErrorException(MessageConstant.PASSWORD_ERROR);
        }
        if (user.getStatus() == null || user.getStatus() != STATUS_ENABLE) {
            throw new AccountLockedException(MessageConstant.ACCOUNT_LOCKED);
        }
        return user;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void register(RegisterDTO registerDTO) {
        if (!registerDTO.getPassword().equals(registerDTO.getConfirmPassword())) {
            throw new BaseException(MessageConstant.PASSWORD_NOT_MATCH);
        }
        Long count = userMapper.selectCount(Wrappers.<User>lambdaQuery()
                .eq(User::getUsername, registerDTO.getUsername()));
        if (count != null && count > 0) {
            throw new BaseException(MessageConstant.USERNAME_EXISTS);
        }
        String studentNo = registerDTO.getStudentNo().trim();
        Long studentNoCount = userMapper.selectCount(Wrappers.<User>lambdaQuery()
                .eq(User::getStudentNo, studentNo));
        if (studentNoCount != null && studentNoCount > 0) {
            throw new BaseException(MessageConstant.STUDENT_NO_EXISTS);
        }
        String idCard = registerDTO.getIdCard().toUpperCase();
        Long idCardCount = userMapper.selectCount(Wrappers.<User>lambdaQuery()
                .eq(User::getIdCard, idCard));
        if (idCardCount != null && idCardCount > 0) {
            throw new BaseException(MessageConstant.ID_CARD_EXISTS);
        }

        LocalDateTime now = LocalDateTime.now();
        User user = User.builder()
                .username(registerDTO.getUsername())
                .password(DigestUtil.md5(registerDTO.getPassword()))
                .realName(registerDTO.getRealName())
                .nickname(registerDTO.getRealName())
                .studentNo(studentNo)
                .idCard(idCard)
                .phone(registerDTO.getPhone())
                .email(StringUtils.hasText(registerDTO.getEmail()) ? registerDTO.getEmail().trim() : null)
                .role(UserRole.STUDENT.getCode())
                .status(STATUS_ENABLE)
                .createTime(now)
                .updateTime(now)
                .build();
        userMapper.insert(user);
        log.info("学生注册成功：{}", user.getUsername());
    }

    @Override
    public UserVO getCurrentUser() {
        Long userId = BaseContext.getCurrentId();
        if (userId == null) {
            throw new AccountNotFoundException(MessageConstant.UNAUTHORIZED);
        }
        return getById(userId);
    }

    @Override
    public PageResult pageQuery(UserPageQueryDTO queryDTO) {
        LambdaQueryWrapper<User> wrapper = Wrappers.lambdaQuery();
        String keyword = queryDTO.getKeyword();
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(User::getUsername, keyword)
                    .or().like(User::getRealName, keyword)
                    .or().like(User::getNickname, keyword)
                    .or().like(User::getStudentNo, keyword));
        }
        if (StringUtils.hasText(queryDTO.getRole())) {
            wrapper.eq(User::getRole, queryDTO.getRole());
        }
        if (queryDTO.getStatus() != null) {
            wrapper.eq(User::getStatus, queryDTO.getStatus());
        }
        wrapper.orderByDesc(User::getCreateTime);

        Page<User> page = new Page<>(PageUtil.page(queryDTO.getPage()), PageUtil.pageSize(queryDTO.getPageSize()));
        Page<User> result = userMapper.selectPage(page, wrapper);
        List<UserVO> records = result.getRecords().stream().map(this::toVO).toList();
        return new PageResult(result.getTotal(), records);
    }

    @Override
    public UserVO getById(Long id) {
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new AccountNotFoundException(MessageConstant.ACCOUNT_NOT_FOUND);
        }
        return toVO(user);
    }

    @Override
    public UserPublicProfileVO getPublicProfile(Long id) {
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new AccountNotFoundException(MessageConstant.ACCOUNT_NOT_FOUND);
        }
        UserCreditVO credit = reviewService.creditOf(id);
        UserPublicProfileVO vo = new UserPublicProfileVO();
        vo.setId(user.getId());
        vo.setNickname(user.getNickname());
        vo.setRealName(user.getRealName());
        vo.setAvatar(user.getAvatar());
        vo.setCreditScore(credit.getCreditScore());
        vo.setReviewCount(credit.getReviewCount());
        vo.setAverageRating(credit.getAverageRating());
        vo.setCompletedBorrowCount(credit.getCompletedBorrowCount());
        vo.setRecentReviews(borrowReviewMapper.selectRecentByTarget(id, 5));
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateStatus(Long id, Integer status) {
        if (status == null || (status != 0 && status != 1)) {
            throw new BaseException(MessageConstant.PARAM_ERROR);
        }
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new AccountNotFoundException(MessageConstant.ACCOUNT_NOT_FOUND);
        }
        if (id.equals(BaseContext.getCurrentId()) && status == 0) {
            throw new BaseException("不能禁用当前登录账号");
        }
        User update = User.builder()
                .id(id)
                .status(status)
                .updateTime(LocalDateTime.now())
                .build();
        // 禁用账号时提升令牌版本，确保已签发的令牌立即失效
        if (status == 0) {
            update.setTokenVersion(currentTokenVersion(user) + 1);
        }
        userMapper.updateById(update);
        adminLogService.record(status == 1 ? "启用用户" : "禁用用户", "USER", id, user.getUsername());
        log.info("管理员 {} 将用户 {} 状态修改为 {}", BaseContext.getCurrentId(), id, status);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void resetPassword(Long id) {
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new AccountNotFoundException(MessageConstant.ACCOUNT_NOT_FOUND);
        }
        User update = User.builder()
                .id(id)
                .password(DigestUtil.md5(DEFAULT_PASSWORD))
                .tokenVersion(currentTokenVersion(user) + 1)
                .updateTime(LocalDateTime.now())
                .build();
        userMapper.updateById(update);
        adminLogService.record("重置密码", "USER", id, user.getUsername());
        log.info("管理员 {} 重置了用户 {} 的密码", BaseContext.getCurrentId(), id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public UserVO updateProfile(UserProfileDTO profileDTO) {
        Long userId = BaseContext.getCurrentId();
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new AccountNotFoundException(MessageConstant.ACCOUNT_NOT_FOUND);
        }
        // 真实姓名和手机号属于注册身份信息，不允许在个人资料中修改
        String nickname = StringUtils.hasText(profileDTO.getNickname())
                ? profileDTO.getNickname().trim() : user.getRealName();
        String email = StringUtils.hasText(profileDTO.getEmail()) ? profileDTO.getEmail().trim() : null;
        // 使用显式 set 让邮箱可以被清空，updateById 默认会忽略 null 字段
        userMapper.update(null, Wrappers.<User>lambdaUpdate()
                .eq(User::getId, userId)
                .set(User::getNickname, nickname)
                .set(User::getEmail, email)
                .set(User::getAvatar, profileDTO.getAvatar())
                .set(User::getUpdateTime, LocalDateTime.now()));
        return getById(userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void changePassword(ChangePasswordDTO passwordDTO) {
        Long userId = BaseContext.getCurrentId();
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new AccountNotFoundException(MessageConstant.ACCOUNT_NOT_FOUND);
        }
        if (!DigestUtil.md5(passwordDTO.getOldPassword()).equals(user.getPassword())) {
            throw new PasswordErrorException("原密码不正确");
        }
        User update = User.builder()
                .id(userId)
                .password(DigestUtil.md5(passwordDTO.getNewPassword()))
                .tokenVersion(currentTokenVersion(user) + 1)
                .updateTime(LocalDateTime.now())
                .build();
        userMapper.updateById(update);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteAccount(DeleteAccountDTO accountDTO) {
        Long userId = BaseContext.getCurrentId();
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new AccountNotFoundException(MessageConstant.ACCOUNT_NOT_FOUND);
        }
        if (!DigestUtil.md5(accountDTO.getPassword()).equals(user.getPassword())) {
            throw new PasswordErrorException(MessageConstant.PASSWORD_ERROR);
        }
        if (UserRole.isAdminOrHandover(user.getRole())) {
            throw new BaseException("管理员和交接员账号不能注销");
        }

        log.info("用户 {} 注销账号，开始清理关联数据", user.getUsername());

        // 借用人注销时，其正在借用的物品恢复为可借，避免物品永久停留在借出中
        shareItemMapper.update(null, Wrappers.<ShareItem>lambdaUpdate()
                .set(ShareItem::getStatus, ItemStatus.AVAILABLE.getCode())
                .inSql(ShareItem::getId,
                        "SELECT item_id FROM borrow_record WHERE borrower_id = " + userId + " AND status = 1")
                .ne(ShareItem::getOwnerId, userId));

        // 删除本人通知，并清理其他用户针对其物品/借用记录产生的通知
        userNotificationMapper.delete(Wrappers.<UserNotification>lambdaQuery()
                .eq(UserNotification::getUserId, userId)
                .or(w -> w.eq(UserNotification::getRelatedType, NotificationRelatedType.ITEM)
                        .inSql(UserNotification::getRelatedId,
                                "SELECT id FROM share_item WHERE owner_id = " + userId))
                .or(w -> w.eq(UserNotification::getRelatedType, NotificationRelatedType.BORROW)
                        .inSql(UserNotification::getRelatedId,
                                "SELECT id FROM borrow_record WHERE owner_id = " + userId
                                        + " OR borrower_id = " + userId))
                .or(w -> w.eq(UserNotification::getRelatedType, NotificationRelatedType.ABNORMAL)
                        .inSql(UserNotification::getRelatedId,
                                "SELECT id FROM abnormal_record WHERE user_id = " + userId
                                        + " OR borrow_id IN (SELECT id FROM borrow_record WHERE owner_id = " + userId
                                        + " OR borrower_id = " + userId + ")"
                                        + " OR item_id IN (SELECT id FROM share_item WHERE owner_id = " + userId + ")")));

        // 异常记录依赖借用记录和物品，先清理
        abnormalRecordMapper.delete(Wrappers.<AbnormalRecord>lambdaQuery()
                .eq(AbnormalRecord::getUserId, userId)
                .or()
                .inSql(AbnormalRecord::getBorrowId,
                        "SELECT id FROM borrow_record WHERE owner_id = " + userId
                                + " OR borrower_id = " + userId)
                .or()
                .inSql(AbnormalRecord::getItemId,
                        "SELECT id FROM share_item WHERE owner_id = " + userId));

        // 收藏依赖用户与物品，需在物品之前清理
        itemFavoriteMapper.delete(Wrappers.<ItemFavorite>lambdaQuery()
                .eq(ItemFavorite::getUserId, userId)
                .or()
                .inSql(ItemFavorite::getItemId,
                        "SELECT id FROM share_item WHERE owner_id = " + userId));

        // 评价依赖借用记录与用户，需在借用记录之前清理
        borrowReviewMapper.delete(Wrappers.<BorrowReview>lambdaQuery()
                .eq(BorrowReview::getReviewerId, userId)
                .or()
                .eq(BorrowReview::getTargetUserId, userId)
                .or()
                .inSql(BorrowReview::getBorrowId,
                        "SELECT id FROM borrow_record WHERE owner_id = " + userId
                                + " OR borrower_id = " + userId));

        // 借用记录依赖用户与物品，需在物品和用户之前清理
        borrowRecordMapper.delete(Wrappers.<BorrowRecord>lambdaQuery()
                .eq(BorrowRecord::getOwnerId, userId)
                .or()
                .eq(BorrowRecord::getBorrowerId, userId));

        // 物品使用逻辑删除，注销时必须物理删除，否则外键仍指向该用户
        shareItemMapper.deleteByOwnerIdPhysically(userId);
        userMapper.deleteById(userId);

        log.info("用户 {} 注销完成，账号及关联数据已删除", user.getUsername());
    }

    private int currentTokenVersion(User user) {
        return user.getTokenVersion() == null ? 0 : user.getTokenVersion();
    }

    private LoginVO buildLoginVO(User user) {
        Map<String, Object> claims = new HashMap<>();
        claims.put(JwtClaimsConstant.USER_ID, user.getId());
        claims.put(JwtClaimsConstant.USERNAME, user.getUsername());
        claims.put(JwtClaimsConstant.ROLE, user.getRole());
        claims.put(JwtClaimsConstant.TOKEN_VERSION, currentTokenVersion(user));
        String token = JwtUtil.createJWT(jwtProperties.getSecretKey(), jwtProperties.getTtl(), claims);

        return LoginVO.builder()
                .id(user.getId())
                .username(user.getUsername())
                .realName(user.getRealName())
                .nickname(user.getNickname())
                .role(user.getRole())
                .avatar(user.getAvatar())
                .token(token)
                .build();
    }

    private UserVO toVO(User user) {
        UserVO vo = new UserVO();
        BeanUtils.copyProperties(user, vo);
        UserRole role = UserRole.of(user.getRole());
        vo.setRoleDesc(role == null ? "未知" : role.getDesc());
        return vo;
    }
}
