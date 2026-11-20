package com.campus.lowcarbon.dao;

import com.campus.lowcarbon.TestDatabase;
import com.campus.lowcarbon.model.Item;
import com.campus.lowcarbon.model.ItemCategory;
import com.campus.lowcarbon.model.ItemStatus;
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

class ItemDaoTest {

    private ItemDao itemDao;
    private UserDao userDao;
    private long owner1;
    private long owner2;

    @BeforeEach
    void setUp() throws Exception {
        TestDatabase.setUpFreshDatabase();
        itemDao = DaoFactory.getItemDao();
        userDao = DaoFactory.getUserDao();
        owner1 = userDao.insert(User.create("owner1", "h", "s", "卖家1", UserRole.STUDENT)).getId();
        owner2 = userDao.insert(User.create("owner2", "h", "s", "卖家2", UserRole.STUDENT)).getId();
    }

    @AfterEach
    void tearDown() {
        TestDatabase.tearDown();
    }

    private Item newItem(long ownerId, String name, ItemCategory category, double price) {
        return Item.create(ownerId, name, category, "描述", price, "tag1,tag2");
    }

    @Test
    void insertShouldReturnItemWithGeneratedId() {
        Item saved = itemDao.insert(newItem(owner1, "高等数学", ItemCategory.TEXTBOOK, 10.0));
        assertNotNull(saved.getId());
        assertTrue(saved.getId() > 0);
        assertEquals(ItemStatus.AVAILABLE, saved.getStatus());
    }

    @Test
    void findByIdShouldReturnItem() {
        Item saved = itemDao.insert(newItem(owner1, "高等数学", ItemCategory.TEXTBOOK, 10.0));
        Optional<Item> found = itemDao.findById(saved.getId());
        assertTrue(found.isPresent());
        assertEquals("高等数学", found.get().getName());
        assertEquals(ItemCategory.TEXTBOOK, found.get().getCategory());
        assertEquals(10.0, found.get().getPrice());
    }

    @Test
    void findByIdNotFoundShouldReturnEmpty() {
        assertFalse(itemDao.findById(9999L).isPresent());
    }

    @Test
    void findByOwnerShouldFilterByOwner() {
        itemDao.insert(newItem(owner1, "高等数学", ItemCategory.TEXTBOOK, 10.0));
        itemDao.insert(newItem(owner1, "篮球", ItemCategory.SPORTS, 30.0));
        itemDao.insert(newItem(owner2, "耳机", ItemCategory.DIGITAL, 50.0));
        assertEquals(2, itemDao.findByOwner(owner1).size());
        assertEquals(1, itemDao.findByOwner(owner2).size());
    }

    @Test
    void searchByKeywordShouldMatchNameDescriptionAndTags() {
        itemDao.insert(newItem(owner1, "高等数学", ItemCategory.TEXTBOOK, 10.0));
        itemDao.insert(newItem(owner1, "篮球", ItemCategory.SPORTS, 30.0));
        List<Item> result = itemDao.search("数学", null, null, null);
        assertEquals(1, result.size());
        assertEquals("高等数学", result.get(0).getName());
    }

    @Test
    void searchByCategoryShouldFilter() {
        itemDao.insert(newItem(owner1, "高等数学", ItemCategory.TEXTBOOK, 10.0));
        itemDao.insert(newItem(owner1, "篮球", ItemCategory.SPORTS, 30.0));
        List<Item> result = itemDao.search(null, "TEXTBOOK", null, null);
        assertEquals(1, result.size());
        assertEquals(ItemCategory.TEXTBOOK, result.get(0).getCategory());
    }

    @Test
    void searchByPriceRangeShouldFilter() {
        itemDao.insert(newItem(owner1, "高等数学", ItemCategory.TEXTBOOK, 10.0));
        itemDao.insert(newItem(owner1, "篮球", ItemCategory.SPORTS, 30.0));
        itemDao.insert(newItem(owner1, "耳机", ItemCategory.DIGITAL, 50.0));
        List<Item> result = itemDao.search(null, null, 20.0, 40.0);
        assertEquals(1, result.size());
        assertEquals(30.0, result.get(0).getPrice());
    }

    @Test
    void updateShouldChangeItemFields() {
        Item saved = itemDao.insert(newItem(owner1, "高等数学", ItemCategory.TEXTBOOK, 10.0));
        Item updated = saved.withDetails("高等数学(第二版)", ItemCategory.TEXTBOOK, "九成新", 15.0, "教材");
        assertTrue(itemDao.update(updated));
        Item reloaded = itemDao.findById(saved.getId()).orElseThrow();
        assertEquals("高等数学(第二版)", reloaded.getName());
        assertEquals(15.0, reloaded.getPrice());
        assertEquals("九成新", reloaded.getDescription());
    }

    @Test
    void updateStatusShouldChangeStatus() {
        Item saved = itemDao.insert(newItem(owner1, "高等数学", ItemCategory.TEXTBOOK, 10.0));
        assertTrue(itemDao.updateStatus(saved.getId(), ItemStatus.REMOVED));
        assertEquals(ItemStatus.REMOVED, itemDao.findById(saved.getId()).orElseThrow().getStatus());
    }

    @Test
    void deleteByIdShouldRemoveItem() {
        Item saved = itemDao.insert(newItem(owner1, "高等数学", ItemCategory.TEXTBOOK, 10.0));
        assertTrue(itemDao.deleteById(saved.getId()));
        assertFalse(itemDao.findById(saved.getId()).isPresent());
    }

    @Test
    void countShouldReflectNumberOfItems() {
        assertEquals(0, itemDao.count());
        itemDao.insert(newItem(owner1, "高等数学", ItemCategory.TEXTBOOK, 10.0));
        itemDao.insert(newItem(owner1, "篮球", ItemCategory.SPORTS, 30.0));
        assertEquals(2, itemDao.count());
    }
}
