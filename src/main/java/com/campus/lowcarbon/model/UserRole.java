package com.campus.lowcarbon.model;

/**
 * 用户角色。
 */
public enum UserRole {

    STUDENT("普通用户"),
    ADMIN("管理员");

    private final String label;

    UserRole(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public static UserRole from(String name) {
        if (name == null) {
            return STUDENT;
        }
        try {
            return valueOf(name.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return STUDENT;
        }
    }
}
