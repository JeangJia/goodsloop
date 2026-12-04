package com.jeang.glserver.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.jeang.glpojo.entity.UserNotification;
import org.apache.ibatis.annotations.Mapper;

/**
 * 站内通知数据访问层
 */
@Mapper
public interface UserNotificationMapper extends BaseMapper<UserNotification> {
}
