package com.campus.lowcarbon.dao;

import com.campus.lowcarbon.model.User;

import java.util.List;
import java.util.Optional;

/**
 * 用户数据访问接口。
 */
public interface UserDao {

    User insert(User user);

    Optional<User> findById(long id);

    Optional<User> findByUsername(String username);

    List<User> findAll();

    boolean updatePassword(long id, String passwordHash, String salt);

    boolean updateNickname(long id, String nickname);

    boolean updateCreditScore(long id, double creditScore);

    boolean deleteById(long id);

    boolean existsByUsername(String username);

    long count();
}
