package com.campus.lowcarbon.dao;

import com.campus.lowcarbon.TestDatabase;
import com.campus.lowcarbon.model.CirculationRecord;
import com.campus.lowcarbon.model.CirculationStatus;
import com.campus.lowcarbon.model.Item;
import com.campus.lowcarbon.model.ItemCategory;
import com.campus.lowcarbon.model.ItemStatus;
import com.campus.lowcarbon.model.User;
import com.campus.lowcarbon.model.UserRole;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CirculationDaoTest {

    private UserDao userDao;
    private ItemDao itemDao;
    private CirculationDao circulationDao;
    private long sellerId;
    private long buyerId;
    private long itemId;

    @BeforeEach
    void setUp() throws Exception {
        TestDatabase.setUpFreshDatabase();
        userDao = DaoFactory.getUserDao();
        itemDao = DaoFactory.getItemDao();
        circulationDao = DaoFactory.getCirculationDao();
        sellerId = userDao.insert(User.create("seller", "h", "s", "卖家", UserRole.STUDENT)).getId();
        buyerId = userDao.insert(User.create("buyer", "h", "s", "买家", UserRole.STUDENT)).getId();
        itemId = itemDao.insert(Item.create(sellerId, "高等数学", ItemCategory.TEXTBOOK, "x", 10.0, "教材")).getId();
    }

    @AfterEach
    void tearDown() {
        TestDatabase.tearDown();
    }

    @Test
    void insertShouldReturnRecordWithId() {
        CirculationRecord r = circulationDao.insert(CirculationRecord.create(itemId, sellerId, buyerId));
        assertNotNull(r.getId());
        assertTrue(r.getId() > 0);
        assertEquals(CirculationStatus.PENDING, r.getStatus());
    }

    @Test
    void findByIdShouldReturnRecord() {
        CirculationRecord r = circulationDao.insert(CirculationRecord.create(itemId, sellerId, buyerId));
        Optional<CirculationRecord> found = circulationDao.findById(r.getId());
        assertTrue(found.isPresent());
        assertEquals(itemId, found.get().getItemId());
    }

    @Test
    void findByBuyerShouldFilter() {
        circulationDao.insert(CirculationRecord.create(itemId, sellerId, buyerId));
        assertEquals(1, circulationDao.findByBuyer(buyerId).size());
        assertEquals(0, circulationDao.findByBuyer(sellerId).size());
    }

    @Test
    void findBySellerShouldFilter() {
        circulationDao.insert(CirculationRecord.create(itemId, sellerId, buyerId));
        assertEquals(1, circulationDao.findBySeller(sellerId).size());
    }

    @Test
    void findPendingByItemAndBuyerShouldWork() {
        circulationDao.insert(CirculationRecord.create(itemId, sellerId, buyerId));
        assertTrue(circulationDao.findPendingByItemAndBuyer(itemId, buyerId).isPresent());
        assertFalse(circulationDao.findPendingByItemAndBuyer(itemId, sellerId).isPresent());
    }

    @Test
    void updateStatusShouldWork() {
        CirculationRecord r = circulationDao.insert(CirculationRecord.create(itemId, sellerId, buyerId));
        assertTrue(circulationDao.updateStatus(r.getId(), CirculationStatus.CANCELLED));
        assertEquals(CirculationStatus.CANCELLED, circulationDao.findById(r.getId()).orElseThrow().getStatus());
    }

    @Test
    void confirmCompletedShouldTradeItemAndCancelOthers() {
        CirculationRecord first = circulationDao.insert(CirculationRecord.create(itemId, sellerId, buyerId));
        long third = userDao.insert(User.create("third", "h", "s", "第三方", UserRole.STUDENT)).getId();
        CirculationRecord second = circulationDao.insert(CirculationRecord.create(itemId, sellerId, third));

        assertTrue(circulationDao.confirmCompleted(first.getId()));

        assertEquals(CirculationStatus.COMPLETED, circulationDao.findById(first.getId()).orElseThrow().getStatus());
        assertEquals(CirculationStatus.CANCELLED, circulationDao.findById(second.getId()).orElseThrow().getStatus());
        assertEquals(ItemStatus.TRADED, itemDao.findById(itemId).orElseThrow().getStatus());
    }

    @Test
    void countShouldWork() {
        assertEquals(0, circulationDao.count());
        circulationDao.insert(CirculationRecord.create(itemId, sellerId, buyerId));
        assertEquals(1, circulationDao.count());
        assertEquals(1, circulationDao.countByStatus(CirculationStatus.PENDING));
    }

    @Test
    void findByStatusShouldFilter() {
        circulationDao.insert(CirculationRecord.create(itemId, sellerId, buyerId));
        assertEquals(1, circulationDao.findByStatus(CirculationStatus.PENDING).size());
        assertEquals(0, circulationDao.findByStatus(CirculationStatus.COMPLETED).size());
    }
}
