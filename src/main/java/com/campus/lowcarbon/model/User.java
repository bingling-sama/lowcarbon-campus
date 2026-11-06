package com.campus.lowcarbon.model;

import com.campus.lowcarbon.util.TimeUtils;

import java.util.Objects;

/**
 * 用户实体（抽象数据类型）。
 * 密码仅以加密哈希形式存储，不保存明文。
 */
public class User {

    private final Long id;
    private final String username;
    private final String passwordHash;
    private final String salt;
    private final String nickname;
    private final UserRole role;
    private final double creditScore;
    private final String createdAt;

    public User(Long id, String username, String passwordHash, String salt,
                String nickname, UserRole role, double creditScore, String createdAt) {
        this.id = id;
        this.username = username;
        this.passwordHash = passwordHash;
        this.salt = salt;
        this.nickname = nickname;
        this.role = role;
        this.creditScore = creditScore;
        this.createdAt = createdAt;
    }

    public static User create(String username, String passwordHash, String salt,
                              String nickname, UserRole role) {
        return new User(null, username, passwordHash, salt, nickname, role, 100.0, TimeUtils.now());
    }

    public Long getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public String getSalt() {
        return salt;
    }

    public String getNickname() {
        return nickname;
    }

    public UserRole getRole() {
        return role;
    }

    public double getCreditScore() {
        return creditScore;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public boolean isAdmin() {
        return role == UserRole.ADMIN;
    }

    public User withId(long newId) {
        return new User(newId, username, passwordHash, salt, nickname, role, creditScore, createdAt);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof User)) {
            return false;
        }
        User user = (User) o;
        if (id != null && user.id != null) {
            return id.equals(user.id);
        }
        return username.equals(user.username);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(username);
    }

    @Override
    public String toString() {
        return "User{" +
                "id=" + id +
                ", username='" + username + '\'' +
                ", nickname='" + nickname + '\'' +
                ", role=" + role +
                ", creditScore=" + creditScore +
                '}';
    }
}
