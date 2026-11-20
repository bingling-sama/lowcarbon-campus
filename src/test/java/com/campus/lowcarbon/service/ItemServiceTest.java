package com.campus.lowcarbon.service;

import com.campus.lowcarbon.TestDatabase;
import com.campus.lowcarbon.exception.ServiceException;
import com.campus.lowcarbon.model.Item;
import com.campus.lowcarbon.model.ItemCategory;
import com.campus.lowcarbon.model.ItemStatus;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ItemServiceTest {

    private UserService userService;
    private ItemService itemService;
    private long ownerId;
    private long otherUserId;

    @BeforeEach
    void setUp() throws Exception {
        TestDatabase.setUpFreshDatabase();
        userService = new UserService();
        itemService = new ItemService();
        ownerId = userService.register("alice", "secret123", "小明").getId();
        otherUserId = userService.register("bob", "secret456", "小红").getId();
    }

    @AfterEach
    void tearDown() {
        TestDatabase.tearDown();
    }

    @Test
    void publishItemShouldSucceed() {
        Item item = itemService.publishItem(ownerId, "高等数学", ItemCategory.TEXTBOOK, "九成新", 10.0, "教材,数学");
        assertNotNull(item.getId());
        assertEquals(ItemStatus.AVAILABLE, item.getStatus());
        assertEquals(ownerId, item.getOwnerId());
    }

    @Test
    void publishItemWithBlankNameShouldFail() {
        assertThrows(ServiceException.class,
                () -> itemService.publishItem(ownerId, "  ", ItemCategory.TEXTBOOK, "九成新", 10.0, "教材"));
    }

    @Test
    void publishItemWithNegativePriceShouldFail() {
        assertThrows(ServiceException.class,
                () -> itemService.publishItem(ownerId, "高等数学", ItemCategory.TEXTBOOK, "九成新", -5.0, "教材"));
    }

    @Test
    void publishItemWithNullCategoryShouldFail() {
        assertThrows(ServiceException.class,
                () -> itemService.publishItem(ownerId, "高等数学", null, "九成新", 10.0, "教材"));
    }

    @Test
    void publishItemWithNonExistentOwnerShouldFail() {
        assertThrows(ServiceException.class,
                () -> itemService.publishItem(9999L, "高等数学", ItemCategory.TEXTBOOK, "九成新", 10.0, "教材"));
    }

    @Test
    void updateItemByOwnerShouldSucceed() {
        Item item = itemService.publishItem(ownerId, "高等数学", ItemCategory.TEXTBOOK, "九成新", 10.0, "教材");
        Item updated = itemService.updateItem(ownerId, item.getId(), "高等数学(第二版)",
                ItemCategory.TEXTBOOK, "九成新", 15.0, "教材,数学");
        assertEquals("高等数学(第二版)", updated.getName());
        assertEquals(15.0, updated.getPrice());
        assertEquals("高等数学(第二版)", itemService.getItem(item.getId()).getName());
    }

    @Test
    void updateItemByNonOwnerShouldFail() {
        Item item = itemService.publishItem(ownerId, "高等数学", ItemCategory.TEXTBOOK, "九成新", 10.0, "教材");
        assertThrows(ServiceException.class,
                () -> itemService.updateItem(otherUserId, item.getId(), "高等数学(第二版)",
                        ItemCategory.TEXTBOOK, "九成新", 15.0, "教材"));
    }

    @Test
    void delistOwnedItemShouldSucceed() {
        Item item = itemService.publishItem(ownerId, "高等数学", ItemCategory.TEXTBOOK, "九成新", 10.0, "教材");
        itemService.delistItem(ownerId, item.getId());
        assertEquals(ItemStatus.REMOVED, itemService.getItem(item.getId()).getStatus());
    }

    @Test
    void delistItemByNonOwnerShouldFail() {
        Item item = itemService.publishItem(ownerId, "高等数学", ItemCategory.TEXTBOOK, "九成新", 10.0, "教材");
        assertThrows(ServiceException.class, () -> itemService.delistItem(otherUserId, item.getId()));
    }

    @Test
    void getItemNotFoundShouldFail() {
        assertThrows(ServiceException.class, () -> itemService.getItem(9999L));
    }

    @Test
    void listByOwnerShouldReturnOwnedItems() {
        itemService.publishItem(ownerId, "高等数学", ItemCategory.TEXTBOOK, "九成新", 10.0, "教材");
        itemService.publishItem(ownerId, "篮球", ItemCategory.SPORTS, "八成新", 30.0, "运动");
        itemService.publishItem(otherUserId, "耳机", ItemCategory.DIGITAL, "九成新", 50.0, "数码");
        assertEquals(2, itemService.listByOwner(ownerId).size());
        assertEquals(1, itemService.listByOwner(otherUserId).size());
    }

    @Test
    void searchByKeywordShouldFilter() {
        itemService.publishItem(ownerId, "高等数学", ItemCategory.TEXTBOOK, "九成新", 10.0, "教材");
        itemService.publishItem(ownerId, "篮球", ItemCategory.SPORTS, "八成新", 30.0, "运动");
        List<Item> result = itemService.search("数学", null, null, null);
        assertEquals(1, result.size());
        assertEquals("高等数学", result.get(0).getName());
    }

    @Test
    void searchByCategoryShouldFilter() {
        itemService.publishItem(ownerId, "高等数学", ItemCategory.TEXTBOOK, "九成新", 10.0, "教材");
        itemService.publishItem(ownerId, "篮球", ItemCategory.SPORTS, "八成新", 30.0, "运动");
        List<Item> result = itemService.search(null, ItemCategory.TEXTBOOK, null, null);
        assertEquals(1, result.size());
        assertEquals(ItemCategory.TEXTBOOK, result.get(0).getCategory());
    }

    @Test
    void searchByPriceRangeShouldFilter() {
        itemService.publishItem(ownerId, "高等数学", ItemCategory.TEXTBOOK, "九成新", 10.0, "教材");
        itemService.publishItem(ownerId, "篮球", ItemCategory.SPORTS, "八成新", 30.0, "运动");
        itemService.publishItem(ownerId, "耳机", ItemCategory.DIGITAL, "九成新", 50.0, "数码");
        List<Item> result = itemService.search(null, null, 20.0, 40.0);
        assertEquals(1, result.size());
        assertEquals(30.0, result.get(0).getPrice());
    }

    @Test
    void searchWithInvalidPriceRangeShouldFail() {
        assertThrows(ServiceException.class,
                () -> itemService.search(null, null, 40.0, 20.0));
    }

    @Test
    void searchWithNegativeMinPriceShouldFail() {
        assertThrows(ServiceException.class,
                () -> itemService.search(null, null, -1.0, null));
    }

    @Test
    void searchShouldBeCaseInsensitiveForCategory() {
        itemService.publishItem(ownerId, "高等数学", ItemCategory.TEXTBOOK, "九成新", 10.0, "教材");
        List<Item> result = itemService.search(null, ItemCategory.TEXTBOOK, null, null);
        assertTrue(result.stream().allMatch(i -> i.getCategory() == ItemCategory.TEXTBOOK));
    }
}
