package com.campus.lowcarbon.service;

import com.campus.lowcarbon.TestDatabase;
import com.campus.lowcarbon.exception.ServiceException;
import com.campus.lowcarbon.model.User;
import com.campus.lowcarbon.model.UserRole;
import com.campus.lowcarbon.util.PasswordUtils;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UserServiceTest {

    private UserService userService;

    @BeforeEach
    void setUp() throws Exception {
        TestDatabase.setUpFreshDatabase();
        userService = new UserService();
    }

    @AfterEach
    void tearDown() {
        TestDatabase.tearDown();
    }

    @Test
    void registerShouldSucceed() {
        User user = userService.register("alice", "secret123", "小明");
        assertNotNull(user.getId());
        assertEquals("alice", user.getUsername());
        assertEquals(UserRole.STUDENT, user.getRole());
        assertEquals(100.0, user.getCreditScore());
        assertFalse(user.isAdmin());
    }

    @Test
    void registerDuplicateUsernameShouldFail() {
        userService.register("alice", "secret123", "小明");
        assertThrows(ServiceException.class,
                () -> userService.register("alice", "secret456", "小红"));
    }

    @Test
    void registerInvalidUsernameShouldFail() {
        assertThrows(ServiceException.class,
                () -> userService.register("a", "secret123", "小明"));
    }

    @Test
    void registerShortPasswordShouldFail() {
        assertThrows(ServiceException.class,
                () -> userService.register("alice", "123", "小明"));
    }

    @Test
    void registerBlankNicknameShouldFail() {
        assertThrows(ServiceException.class,
                () -> userService.register("alice", "secret123", "  "));
    }

    @Test
    void passwordShouldBeStoredEncrypted() {
        userService.register("alice", "secret123", "小明");
        User stored = userService.findByUsername("alice");
        assertNotEquals("secret123", stored.getPasswordHash());
        assertFalse(stored.getSalt().isEmpty());
        assertTrue(PasswordUtils.verify("secret123", stored.getSalt(), stored.getPasswordHash()));
    }

    @Test
    void loginWithCorrectPasswordShouldSucceed() {
        userService.register("alice", "secret123", "小明");
        User user = userService.login("alice", "secret123");
        assertEquals("alice", user.getUsername());
    }

    @Test
    void loginWithWrongPasswordShouldFail() {
        userService.register("alice", "secret123", "小明");
        assertThrows(ServiceException.class, () -> userService.login("alice", "wrongpass"));
    }

    @Test
    void loginWithNonExistentUserShouldFail() {
        assertThrows(ServiceException.class, () -> userService.login("nobody", "secret123"));
    }

    @Test
    void findByIdNotFoundShouldFail() {
        assertThrows(ServiceException.class, () -> userService.findById(9999L));
    }

    @Test
    void changePasswordShouldWork() {
        User user = userService.register("alice", "secret123", "小明");
        userService.changePassword(user.getId(), "secret123", "newpass456");
        assertThrows(ServiceException.class, () -> userService.login("alice", "secret123"));
        assertNotNull(userService.login("alice", "newpass456"));
    }

    @Test
    void changePasswordWithWrongOldPasswordShouldFail() {
        User user = userService.register("alice", "secret123", "小明");
        assertThrows(ServiceException.class,
                () -> userService.changePassword(user.getId(), "wrongold", "newpass456"));
    }

    @Test
    void updateNicknameShouldWork() {
        User user = userService.register("alice", "secret123", "小明");
        userService.updateNickname(user.getId(), "阿明");
        assertEquals("阿明", userService.findById(user.getId()).getNickname());
    }

    @Test
    void updateCreditScoreShouldWork() {
        User user = userService.register("alice", "secret123", "小明");
        userService.updateCreditScore(user.getId(), 85.0);
        assertEquals(85.0, userService.findById(user.getId()).getCreditScore());
    }

    @Test
    void deleteUserShouldWork() {
        User user = userService.register("alice", "secret123", "小明");
        userService.deleteUser(user.getId());
        assertThrows(ServiceException.class, () -> userService.findById(user.getId()));
    }

    @Test
    void listAllShouldReturnAllUsers() {
        userService.register("alice", "secret123", "小明");
        userService.register("bob", "secret456", "小红");
        List<User> users = userService.listAll();
        assertEquals(2, users.size());
    }
}
