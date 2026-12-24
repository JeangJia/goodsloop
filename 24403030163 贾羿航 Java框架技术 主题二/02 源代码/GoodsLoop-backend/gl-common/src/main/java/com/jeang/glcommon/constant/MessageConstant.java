package com.jeang.glcommon.constant;

/**
 * 提示信息常量
 */
public class MessageConstant {

    public static final String LOGIN_FAILED = "登录失败，请检查账号与密码";
    public static final String ACCOUNT_NOT_FOUND = "账号不存在";
    public static final String PASSWORD_ERROR = "密码错误";
    public static final String ACCOUNT_LOCKED = "账号已被禁用，请联系管理员";
    public static final String USERNAME_EXISTS = "用户名已存在";
    public static final String STUDENT_NO_EXISTS = "该学号已注册";
    public static final String ID_CARD_EXISTS = "该身份证号已注册";
    public static final String PASSWORD_NOT_MATCH = "两次输入的密码不一致";
    public static final String UNKNOWN_ERROR = "系统繁忙，请稍后重试";
    public static final String DATA_REFERENCED = "数据已被其他记录引用，无法删除或修改";
    public static final String FORBIDDEN = "无权限访问该资源";
    public static final String UNAUTHORIZED = "未登录或登录已过期";

    public static final String ITEM_NOT_FOUND = "物品不存在";
    public static final String ITEM_NOT_AVAILABLE = "物品当前不可预约";
    public static final String ITEM_AUDIT_NOT_PENDING = "该物品不在待审核状态";
    public static final String ITEM_DELETE_FORBIDDEN = "该物品存在有效预约或借用记录，无法删除";
    public static final String ITEM_NO_PERMISSION = "无权操作该物品";

    public static final String RESERVATION_TIME_INVALID = "预约时间不合法，结束时间必须晚于开始时间且不能早于当前时间";
    public static final String RESERVATION_CONFLICT = "该物品在所选时段已被预约，请选择其他时间";
    public static final String RESERVATION_NOT_FOUND = "预约记录不存在";
    public static final String RESERVATION_STATE_INVALID = "当前预约状态不允许该操作";
    public static final String RESERVATION_EXPIRED = "预约时段已过期，无法确认借出";
    public static final String OVERDUE_BORROW_RESTRICTED = "存在逾期未归还的借用，请先归还后再预约";
    public static final String CANNOT_RESERVE_SELF = "不能预约自己发布的物品";

    public static final String BORROW_STATE_INVALID = "借用状态已变更，请刷新后重试";
    public static final String ONLY_ADMIN_CONFIRM_RETURN = "仅管理员或交接员可确认归还";
    public static final String ABNORMAL_NOT_FOUND = "异常记录不存在";
    public static final String NOTIFICATION_NOT_FOUND = "通知不存在";
    public static final String COMMENT_NOT_FOUND = "回复的评论不存在或不属于该物品";
    public static final String ABNORMAL_BORROW_REQUIRED = "仅借用中或已归还的记录可登记异常";
    public static final String ABNORMAL_NO_PERMISSION = "仅借用双方可登记该异常";

    public static final String UPLOAD_FILE_EMPTY = "上传文件不能为空";
    public static final String UPLOAD_FILE_TYPE_INVALID = "仅支持 jpg、jpeg、png、webp 格式的图片";
    public static final String UPLOAD_FILE_TOO_LARGE = "图片大小不能超过 5MB";
    public static final String UPLOAD_FAILED = "文件上传失败";

    public static final String PARAM_ERROR = "请求参数不合法";
}
