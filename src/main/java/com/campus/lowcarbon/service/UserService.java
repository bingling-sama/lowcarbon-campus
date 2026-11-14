package com.campus.lowcarbon.service;

import com.campus.lowcarbon.dao.DaoFactory;
import com.campus.lowcarbon.dao.UserDao;
import com.campus.lowcarbon.exception.ServiceException;
import com.campus.lowcarbon.model.User;
import com.campus.lowcarbon.model.UserRole;
import com.campus.lowcarbon.util.PasswordUtils;
import com.campus.lowcarbon.util.ValidationUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Objects;

/**
 * 用户业务模块：注册、登录、密码修改、资料维护等。
 * 承担业务规则校验与防御性编程。
 */
public class UserService {

    private static final Logger log = LoggerFactory.getLogger(UserService.class);

    public static final String DEFAULT_ADMIN_USERNAME = "admin";
    public static final String DEFAULT_ADMIN_PASSWORD = "admin123";

    private final UserDao userDao;

    public UserService() {
        this(DaoFactory.getUserDao());
    }

    public UserService(UserDao userDao) {
        this.userDao = Objects.requireNonNull(userDao, "userDao不能为空");
    }

    public User register(String username, String password, String nickname) {
        String u = ValidationUtils.validateUsername(username);
        String p = ValidationUtils.validatePassword(password);
        String n = ValidationUtils.validateNickname(nickname);

        if (userDao.existsByUsername(u)) {
            throw new ServiceException("用户名已存在");
        }

        String salt = PasswordUtils.generateSalt();
        String hash = PasswordUtils.hash(p, salt);
        User user = userDao.insert(User.create(u, hash, salt, n, UserRole.STUDENT));
        log.info("用户注册成功 username={}, id={}", u, user.getId());
        return user;
    }

    public User login(String username, String password) {
        String u = ValidationUtils.requireNotBlank(username, "用户名");
        if (ValidationUtils.isBlank(password)) {
            throw new ServiceException("密码不能为空");
        }

        User user = userDao.findByUsername(u)
                .orElseThrow(() -> new ServiceException("用户名或密码错误"));
        if (!PasswordUtils.verify(password, user.getSalt(), user.getPasswordHash())) {
            throw new ServiceException("用户名或密码错误");
        }
        log.info("用户登录成功 username={}", u);
        return user;
    }

    public User findById(long id) {
        ValidationUtils.validateId(id);
        return userDao.findById(id)
                .orElseThrow(() -> new ServiceException("用户不存在"));
    }

    public User findByUsername(String username) {
        String u = ValidationUtils.requireNotBlank(username, "用户名");
        return userDao.findByUsername(u)
                .orElseThrow(() -> new ServiceException("用户不存在"));
    }

    public List<User> listAll() {
        return userDao.findAll();
    }

    public boolean isAdmin(long userId) {
        return findById(userId).isAdmin();
    }

    public void changePassword(long userId, String oldPassword, String newPassword) {
        User user = findById(userId);
        if (!PasswordUtils.verify(oldPassword, user.getSalt(), user.getPasswordHash())) {
            throw new ServiceException("原密码错误");
        }
        String p = ValidationUtils.validatePassword(newPassword);
        String salt = PasswordUtils.generateSalt();
        String hash = PasswordUtils.hash(p, salt);
        userDao.updatePassword(userId, hash, salt);
        log.info("用户修改密码 userId={}", userId);
    }

    public void updateNickname(long userId, String nickname) {
        findById(userId);
        String n = ValidationUtils.validateNickname(nickname);
        userDao.updateNickname(userId, n);
        log.info("用户修改昵称 userId={}", userId);
    }

    public void updateCreditScore(long userId, double creditScore) {
        findById(userId);
        if (Double.isNaN(creditScore) || creditScore < 0) {
            throw new ServiceException("信用分数非法");
        }
        userDao.updateCreditScore(userId, creditScore);
    }

    public void deleteUser(long userId) {
        ValidationUtils.validateId(userId);
        userDao.deleteById(userId);
        log.info("删除用户 userId={}", userId);
    }

    public void resetPassword(long userId, String newPassword) {
        findById(userId);
        String p = ValidationUtils.validatePassword(newPassword);
        String salt = PasswordUtils.generateSalt();
        String hash = PasswordUtils.hash(p, salt);
        userDao.updatePassword(userId, hash, salt);
        log.info("管理员重置密码 userId={}", userId);
    }

    /**
     * 若系统中不存在管理员，则创建默认管理员账号（用于系统首次启动）。
     */
    public User ensureDefaultAdmin() {
        return userDao.findAll().stream()
                .filter(User::isAdmin)
                .findFirst()
                .orElseGet(() -> {
                    String salt = PasswordUtils.generateSalt();
                    String hash = PasswordUtils.hash(DEFAULT_ADMIN_PASSWORD, salt);
                    User admin = userDao.insert(User.create(
                            DEFAULT_ADMIN_USERNAME, hash, salt, "系统管理员", UserRole.ADMIN));
                    log.info("已创建默认管理员账号 username={}", DEFAULT_ADMIN_USERNAME);
                    return admin;
                });
    }
}
