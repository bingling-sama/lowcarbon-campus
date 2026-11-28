package com.campus.lowcarbon.dao;

import com.campus.lowcarbon.TestDatabase;
import com.campus.lowcarbon.model.CirculationRecord;
import com.campus.lowcarbon.model.Evaluation;
import com.campus.lowcarbon.model.Item;
import com.campus.lowcarbon.model.ItemCategory;
import com.campus.lowcarbon.model.User;
import com.campus.lowcarbon.model.UserRole;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EvaluationDaoTest {

    private UserDao userDao;
    private ItemDao itemDao;
    private CirculationDao circulationDao;
    private EvaluationDao evaluationDao;
    private long sellerId;
    private long buyerId;
    private long recordId;

    @BeforeEach
    void setUp() throws Exception {
        TestDatabase.setUpFreshDatabase();
        userDao = DaoFactory.getUserDao();
        itemDao = DaoFactory.getItemDao();
        circulationDao = DaoFactory.getCirculationDao();
        evaluationDao = DaoFactory.getEvaluationDao();
        sellerId = userDao.insert(User.create("seller", "h", "s", "卖家", UserRole.STUDENT)).getId();
        buyerId = userDao.insert(User.create("buyer", "h", "s", "买家", UserRole.STUDENT)).getId();
        long itemId = itemDao.insert(Item.create(sellerId, "高等数学", ItemCategory.TEXTBOOK, "x", 10.0, "教材")).getId();
        CirculationRecord record = circulationDao.insert(CirculationRecord.create(itemId, sellerId, buyerId));
        circulationDao.confirmCompleted(record.getId());
        recordId = record.getId();
    }

    @AfterEach
    void tearDown() {
        TestDatabase.tearDown();
    }

    @Test
    void insertShouldReturnEvaluationWithId() {
        Evaluation e = evaluationDao.insert(Evaluation.create(recordId, buyerId, sellerId, 5, "好评"));
        assertNotNull(e.getId());
        assertEquals(5, e.getScore());
    }

    @Test
    void findByIdShouldWork() {
        Evaluation e = evaluationDao.insert(Evaluation.create(recordId, buyerId, sellerId, 5, "好评"));
        assertTrue(evaluationDao.findById(e.getId()).isPresent());
    }

    @Test
    void findByTargetShouldReturnReceived() {
        evaluationDao.insert(Evaluation.create(recordId, buyerId, sellerId, 5, "好评"));
        assertEquals(1, evaluationDao.findByTarget(sellerId).size());
        assertEquals(0, evaluationDao.findByTarget(buyerId).size());
    }

    @Test
    void findByFromShouldReturnGiven() {
        evaluationDao.insert(Evaluation.create(recordId, buyerId, sellerId, 5, "好评"));
        assertEquals(1, evaluationDao.findByFrom(buyerId).size());
    }

    @Test
    void findByRecordShouldReturnAllForRecord() {
        evaluationDao.insert(Evaluation.create(recordId, buyerId, sellerId, 5, "好评"));
        evaluationDao.insert(Evaluation.create(recordId, sellerId, buyerId, 4, "回评"));
        assertEquals(2, evaluationDao.findByRecord(recordId).size());
    }

    @Test
    void existsByRecordAndFromShouldWork() {
        evaluationDao.insert(Evaluation.create(recordId, buyerId, sellerId, 5, "好评"));
        assertTrue(evaluationDao.existsByRecordAndFrom(recordId, buyerId));
        assertFalse(evaluationDao.existsByRecordAndFrom(recordId, sellerId));
    }
}
