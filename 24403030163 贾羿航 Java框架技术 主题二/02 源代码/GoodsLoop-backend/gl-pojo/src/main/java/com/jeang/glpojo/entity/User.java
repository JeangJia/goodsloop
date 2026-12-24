package com.jeang.glpojo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 用户
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("sys_user")
public class User implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    private String username;

    private String password;

    private String realName;

    private String nickname;

    private String studentNo;

    private String idCard;

    private String phone;

    private String email;

    private String avatar;

    /**
     * STUDENT / ADMIN
     */
    private String role;

    /**
     * 1-正常，0-禁用
     */
    private Integer status;

    /**
     * 令牌版本：重置密码或禁用账号时递增，使历史令牌失效
     */
    private Integer tokenVersion;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
