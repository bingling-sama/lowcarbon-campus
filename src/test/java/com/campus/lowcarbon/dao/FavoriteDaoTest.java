package com.campus.lowcarbon.dao;

import com.campus.lowcarbon.TestDatabase;
import com.campus.lowcarbon.model.Item;
import com.campus.lowcarbon.model.ItemCategory;
import com.campus.lowcarbon.model.User;
import com.campus.lowcarbon.model.UserRole;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FavoriteDaoTest {

    private UserDao userDao;
    private ItemDao itemDao;
    private FavoriteDao favoriteDao;
    private long userId;
    private long itemId;

    @BeforeEach
    void setUp() throws Exception {
        TestDatabase.setUpFreshDatabase();
        userDao = DaoFactory.getUserDao();
        itemDao = DaoFactory.getItemDao();
        favoriteDao = DaoFactory.getFavoriteDao();
        long owner = userDao.insert(User.create("owner", "h", "s", "卖家", UserRole.STUDENT)).getId();
        userId = userDao.insert(User.create("buyer", "h", "s", "买家", UserRole.STUDENT)).getId();
        itemId = itemDao.insert(Item.create(owner, "高等数学", ItemCategory.TEXTBOOK, "x", 10.0, "教材")).getId();
    }

    @AfterEach
    void tearDown() {
        TestDatabase.tearDown();
    }

    @Test
    void addAndExistsShouldWork() {
        assertTrue(favoriteDao.add(userId, itemId, "2026-01-01T00:00:00"));
        assertTrue(favoriteDao.exists(userId, itemId));
    }

    @Test
    void addDuplicateShouldBeIgnored() {
        favoriteDao.add(userId, itemId, "2026-01-01T00:00:00");
        assertFalse(favoriteDao.add(userId, itemId, "2026-01-01T00:00:00"));
    }

    @Test
    void removeShouldWork() {
        favoriteDao.add(userId, itemId, "2026-01-01T00:00:00");
        assertTrue(favoriteDao.remove(userId, itemId));
        assertFalse(favoriteDao.exists(userId, itemId));
    }

    @Test
    void listItemIdsShouldReturnOrderedIds() {
        favoriteDao.add(userId, itemId, "2026-01-01T00:00:00");
        List<Long> ids = favoriteDao.listItemIds(userId);
        assertEquals(1, ids.size());
        assertEquals(itemId, ids.get(0));
    }
}
