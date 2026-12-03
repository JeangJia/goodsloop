package com.jeang.glserver.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jeang.glcommon.constant.JwtClaimsConstant;
import com.jeang.glcommon.constant.MessageConstant;
import com.jeang.glcommon.context.BaseContext;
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
import com.jeang.glpojo.dto.LoginDTO;
import com.jeang.glpojo.dto.RegisterDTO;
import com.jeang.glpojo.dto.UserPageQueryDTO;
import com.jeang.glpojo.dto.UserProfileDTO;
import com.jeang.glpojo.entity.User;
import com.jeang.glpojo.vo.LoginVO;
import com.jeang.glpojo.vo.UserVO;
import com.jeang.glserver.mapper.UserMapper;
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

    @Override
    public LoginVO login(LoginDTO loginDTO) {
        User user = authenticate(loginDTO);
        if (UserRole.isAdmin(user.getRole())) {
            throw new BaseException("管理员请使用管理端登录");
        }
        log.info("学生 {} 登录用户端", user.getUsername());
        return buildLoginVO(user);
    }

    @Override
    public LoginVO adminLogin(LoginDTO loginDTO) {
        User user = authenticate(loginDTO);
        if (!UserRole.isAdmin(user.getRole())) {
            throw new BaseException("该账号不是管理员，无法登录管理端");
        }
        log.info("管理员 {} 登录管理端", user.getUsername());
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
    public LoginVO register(RegisterDTO registerDTO) {
        Long count = userMapper.selectCount(Wrappers.<User>lambdaQuery()
                .eq(User::getUsername, registerDTO.getUsername()));
        if (count != null && count > 0) {
            throw new BaseException(MessageConstant.USERNAME_EXISTS);
        }

        LocalDateTime now = LocalDateTime.now();
        User user = User.builder()
                .username(registerDTO.getUsername())
                .password(DigestUtil.md5(registerDTO.getPassword()))
                .realName(registerDTO.getRealName())
                .studentNo(registerDTO.getStudentNo())
                .phone(registerDTO.getPhone())
                .role(UserRole.STUDENT.getCode())
                .status(STATUS_ENABLE)
                .createTime(now)
                .updateTime(now)
                .build();
        userMapper.insert(user);
        log.info("学生注册成功：{}", user.getUsername());
        return buildLoginVO(user);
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
        User update = User.builder()
                .id(userId)
                .realName(profileDTO.getRealName())
                .phone(profileDTO.getPhone())
                .avatar(profileDTO.getAvatar())
                .updateTime(LocalDateTime.now())
                .build();
        userMapper.updateById(update);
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
