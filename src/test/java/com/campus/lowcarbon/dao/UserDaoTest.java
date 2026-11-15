package com.campus.lowcarbon.dao;

import com.campus.lowcarbon.TestDatabase;
import com.campus.lowcarbon.model.User;
import com.campus.lowcarbon.model.UserRole;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UserDaoTest {

    private UserDao userDao;

    @BeforeEach
    void setUp() throws Exception {
        TestDatabase.setUpFreshDatabase();
        userDao = DaoFactory.getUserDao();
    }

    @AfterEach
    void tearDown() {
        TestDatabase.tearDown();
    }

    private User newUser(String username) {
        return User.create(username, "hash", "salt", "昵称", UserRole.STUDENT);
    }

    @Test
    void insertShouldReturnUserWithGeneratedId() {
        User saved = userDao.insert(newUser("alice"));
        assertNotNull(saved.getId());
        assertTrue(saved.getId() > 0);
    }

    @Test
    void findByIdShouldReturnUser() {
        User saved = userDao.insert(newUser("alice"));
        Optional<User> found = userDao.findById(saved.getId());
        assertTrue(found.isPresent());
        assertEquals("alice", found.get().getUsername());
        assertEquals("昵称", found.get().getNickname());
        assertEquals(UserRole.STUDENT, found.get().getRole());
        assertEquals(100.0, found.get().getCreditScore());
    }

    @Test
    void findByIdNotFoundShouldReturnEmpty() {
        assertFalse(userDao.findById(9999L).isPresent());
    }

    @Test
    void findByUsernameShouldReturnUser() {
        userDao.insert(newUser("alice"));
        assertTrue(userDao.findByUsername("alice").isPresent());
        assertFalse(userDao.findByUsername("nobody").isPresent());
    }

    @Test
    void findAllShouldReturnAllUsers() {
        userDao.insert(newUser("alice"));
        userDao.insert(newUser("bob"));
        List<User> users = userDao.findAll();
        assertEquals(2, users.size());
    }

    @Test
    void existsByUsernameShouldWork() {
        assertFalse(userDao.existsByUsername("alice"));
        userDao.insert(newUser("alice"));
        assertTrue(userDao.existsByUsername("alice"));
    }

    @Test
    void updatePasswordShouldChangeStoredHash() {
        User saved = userDao.insert(newUser("alice"));
        assertTrue(userDao.updatePassword(saved.getId(), "newHash", "newSalt"));
        User reloaded = userDao.findById(saved.getId()).orElseThrow();
        assertEquals("newHash", reloaded.getPasswordHash());
        assertEquals("newSalt", reloaded.getSalt());
    }

    @Test
    void updateNicknameShouldChangeNickname() {
        User saved = userDao.insert(newUser("alice"));
        assertTrue(userDao.updateNickname(saved.getId(), "新昵称"));
        assertEquals("新昵称", userDao.findById(saved.getId()).orElseThrow().getNickname());
    }

    @Test
    void updateCreditScoreShouldChangeScore() {
        User saved = userDao.insert(newUser("alice"));
        assertTrue(userDao.updateCreditScore(saved.getId(), 80.5));
        assertEquals(80.5, userDao.findById(saved.getId()).orElseThrow().getCreditScore());
    }

    @Test
    void deleteByIdShouldRemoveUser() {
        User saved = userDao.insert(newUser("alice"));
        assertTrue(userDao.deleteById(saved.getId()));
        assertFalse(userDao.findById(saved.getId()).isPresent());
    }

    @Test
    void countShouldReflectNumberOfUsers() {
        assertEquals(0, userDao.count());
        userDao.insert(newUser("alice"));
        userDao.insert(newUser("bob"));
        assertEquals(2, userDao.count());
    }
}
