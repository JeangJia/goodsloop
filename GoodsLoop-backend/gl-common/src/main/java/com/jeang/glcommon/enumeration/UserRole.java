package com.jeang.glcommon.enumeration;

/**
 * 用户角色
 */
public enum UserRole {

    STUDENT("STUDENT", "学生"),
    ADMIN("ADMIN", "管理员");

    private final String code;

    private final String desc;

    UserRole(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public String getCode() {
        return code;
    }

    public String getDesc() {
        return desc;
    }

    public static UserRole of(String code) {
        for (UserRole role : values()) {
            if (role.code.equalsIgnoreCase(code)) {
                return role;
            }
        }
        return null;
    }

    public static boolean isAdmin(String code) {
        return ADMIN.code.equalsIgnoreCase(code);
    }
}
