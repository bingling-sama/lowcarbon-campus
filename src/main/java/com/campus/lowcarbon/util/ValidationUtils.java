package com.campus.lowcarbon.util;

import com.campus.lowcarbon.exception.ServiceException;

/**
 * 输入合法性校验工具，防御性编程。
 * 非法输入统一抛出 {@link ServiceException}。
 */
public final class ValidationUtils {

    private ValidationUtils() {
    }

    public static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

    public static String requireNotBlank(String value, String fieldName) {
        if (isBlank(value)) {
            throw new ServiceException(fieldName + "不能为空");
        }
        return value.trim();
    }

    public static String validateUsername(String username) {
        String u = requireNotBlank(username, "用户名");
        if (!u.matches("^[a-zA-Z0-9_]{3,20}$")) {
            throw new ServiceException("用户名须为3-20位字母、数字或下划线");
        }
        return u;
    }

    public static String validatePassword(String password) {
        if (password == null || password.length() < 6 || password.length() > 32) {
            throw new ServiceException("密码长度须为6-32位");
        }
        return password;
    }

    public static String validateNickname(String nickname) {
        String n = requireNotBlank(nickname, "昵称");
        if (n.length() > 30) {
            throw new ServiceException("昵称长度不能超过30个字符");
        }
        return n;
    }

    public static double validatePrice(double price) {
        if (Double.isNaN(price) || Double.isInfinite(price) || price < 0) {
            throw new ServiceException("价格必须为不小于0的数字");
        }
        return price;
    }

    public static String validateItemName(String name) {
        String n = requireNotBlank(name, "物品名称");
        if (n.length() > 50) {
            throw new ServiceException("物品名称长度不能超过50个字符");
        }
        return n;
    }

    public static String validateDescription(String description) {
        if (description == null) {
            return "";
        }
        if (description.length() > 500) {
            throw new ServiceException("物品描述长度不能超过500个字符");
        }
        return description.trim();
    }

    public static String normalizeTags(String tags) {
        return tags == null ? "" : tags.trim();
    }

    public static long validateId(long id) {
        if (id <= 0) {
            throw new ServiceException("非法的ID");
        }
        return id;
    }
}
