package com.jeang.glserver.service;

import com.jeang.glcommon.result.PageResult;
import com.jeang.glpojo.dto.ChangePasswordDTO;
import com.jeang.glpojo.dto.DeleteAccountDTO;
import com.jeang.glpojo.dto.LoginDTO;
import com.jeang.glpojo.dto.RegisterDTO;
import com.jeang.glpojo.dto.UserPageQueryDTO;
import com.jeang.glpojo.dto.UserProfileDTO;
import com.jeang.glpojo.vo.LoginVO;
import com.jeang.glpojo.vo.UserPublicProfileVO;
import com.jeang.glpojo.vo.UserVO;

/**
 * 用户服务
 */
public interface UserService {

    /**
     * 登录并签发 JWT
     */
    LoginVO login(LoginDTO loginDTO);

    /**
     * 管理端登录，仅允许 ADMIN / HANDOVER 角色，并校验所选登录身份
     */
    LoginVO adminLogin(LoginDTO loginDTO);

    /**
     * 学生注册，注册成功后由用户重新登录
     */
    void register(RegisterDTO registerDTO);

    /**
     * 查询当前登录用户
     */
    UserVO getCurrentUser();

    /**
     * 用户分页多条件查询
     */
    PageResult pageQuery(UserPageQueryDTO queryDTO);

    /**
     * 根据ID查询用户
     */
    UserVO getById(Long id);

    /**
     * 查询用户公开主页（供他人查看基本信息、信用与最近评价）
     */
    UserPublicProfileVO getPublicProfile(Long id);

    /**
     * 启用/禁用用户
     */
    void updateStatus(Long id, Integer status);

    /**
     * 重置密码为 123456
     */
    void resetPassword(Long id);

    /**
     * 修改个人资料
     */
    UserVO updateProfile(UserProfileDTO profileDTO);

    /**
     * 修改登录密码
     */
    void changePassword(ChangePasswordDTO passwordDTO);

    /**
     * 注销当前账号并删除关联业务数据
     */
    void deleteAccount(DeleteAccountDTO accountDTO);
}
