package com.campus.lowcarbon.service;

import com.campus.lowcarbon.TestDatabase;
import com.campus.lowcarbon.exception.ServiceException;
import com.campus.lowcarbon.model.Item;
import com.campus.lowcarbon.model.ItemCategory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FavoriteServiceTest {

    private UserService userService;
    private ItemService itemService;
    private FavoriteService favoriteService;

    private long ownerId;
    private long userId;

    @BeforeEach
    void setUp() throws Exception {
        TestDatabase.setUpFreshDatabase();
        userService = new UserService();
        itemService = new ItemService();
        favoriteService = new FavoriteService();
        ownerId = userService.register("alice", "secret123", "卖家").getId();
        userId = userService.register("bob", "secret456", "买家").getId();
    }

    @AfterEach
    void tearDown() {
        TestDatabase.tearDown();
    }

    private Item publishItem(String name) {
        return itemService.publishItem(ownerId, name, ItemCategory.TEXTBOOK, "九成新", 10.0, "教材");
    }

    @Test
    void addShouldSucceed() {
        Item item = publishItem("高等数学");
        favoriteService.add(userId, item.getId());
        assertTrue(favoriteService.isFavorite(userId, item.getId()));
    }

    @Test
    void addDuplicateShouldFail() {
        Item item = publishItem("高等数学");
        favoriteService.add(userId, item.getId());
        assertThrows(ServiceException.class, () -> favoriteService.add(userId, item.getId()));
    }

    @Test
    void addNonExistentItemShouldFail() {
        assertThrows(ServiceException.class, () -> favoriteService.add(userId, 9999L));
    }

    @Test
    void removeShouldSucceed() {
        Item item = publishItem("高等数学");
        favoriteService.add(userId, item.getId());
        favoriteService.remove(userId, item.getId());
        assertFalse(favoriteService.isFavorite(userId, item.getId()));
    }

    @Test
    void removeNonFavoriteShouldFail() {
        Item item = publishItem("高等数学");
        assertThrows(ServiceException.class, () -> favoriteService.remove(userId, item.getId()));
    }

    @Test
    void listItemsShouldReturnFavorites() {
        Item item1 = publishItem("高等数学");
        Item item2 = publishItem("篮球");
        favoriteService.add(userId, item1.getId());
        favoriteService.add(userId, item2.getId());

        List<Item> items = favoriteService.listItems(userId);
        assertEquals(2, items.size());
    }

    @Test
    void listItemsShouldBeIsolatedPerUser() {
        Item item = publishItem("高等数学");
        favoriteService.add(userId, item.getId());
        assertEquals(0, favoriteService.listItems(ownerId).size());
    }
}
