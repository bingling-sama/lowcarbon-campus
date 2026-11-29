package com.campus.lowcarbon.service;

import com.campus.lowcarbon.TestDatabase;
import com.campus.lowcarbon.exception.ServiceException;
import com.campus.lowcarbon.model.CirculationRecord;
import com.campus.lowcarbon.model.Evaluation;
import com.campus.lowcarbon.model.Item;
import com.campus.lowcarbon.model.ItemCategory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EvaluationServiceTest {

    private UserService userService;
    private ItemService itemService;
    private CirculationService circulationService;
    private EvaluationService evaluationService;

    private long sellerId;
    private long buyerId;

    @BeforeEach
    void setUp() throws Exception {
        TestDatabase.setUpFreshDatabase();
        userService = new UserService();
        itemService = new ItemService();
        circulationService = new CirculationService();
        evaluationService = new EvaluationService();
        sellerId = userService.register("alice", "secret123", "卖家").getId();
        buyerId = userService.register("bob", "secret456", "买家").getId();
    }

    @AfterEach
    void tearDown() {
        TestDatabase.tearDown();
    }

    private long completeTrade() {
        Item item = itemService.publishItem(sellerId, "高等数学", ItemCategory.TEXTBOOK, "九成新", 10.0, "教材");
        CirculationRecord record = circulationService.initiate(buyerId, item.getId());
        circulationService.confirm(sellerId, record.getId());
        return record.getId();
    }

    @Test
    void evaluateShouldSucceed() {
        long recordId = completeTrade();
        Evaluation evaluation = evaluationService.evaluate(buyerId, recordId, 5, "卖家很靠谱");
        assertNotNull(evaluation.getId());
        assertEquals(5, evaluation.getScore());
        assertEquals(buyerId, evaluation.getFromUser());
        assertEquals(sellerId, evaluation.getToUser());
    }

    @Test
    void evaluateInvalidScoreShouldFail() {
        long recordId = completeTrade();
        assertThrows(ServiceException.class, () -> evaluationService.evaluate(buyerId, recordId, 0, "x"));
        assertThrows(ServiceException.class, () -> evaluationService.evaluate(buyerId, recordId, 6, "x"));
    }

    @Test
    void evaluateNonCompletedShouldFail() {
        Item item = itemService.publishItem(sellerId, "高等数学", ItemCategory.TEXTBOOK, "九成新", 10.0, "教材");
        CirculationRecord record = circulationService.initiate(buyerId, item.getId());
        assertThrows(ServiceException.class,
                () -> evaluationService.evaluate(buyerId, record.getId(), 5, "x"));
    }

    @Test
    void evaluateByNonParticipantShouldFail() {
        long recordId = completeTrade();
        long stranger = userService.register("carol", "secret789", "路人").getId();
        assertThrows(ServiceException.class,
                () -> evaluationService.evaluate(stranger, recordId, 5, "x"));
    }

    @Test
    void evaluateDuplicateShouldFail() {
        long recordId = completeTrade();
        evaluationService.evaluate(buyerId, recordId, 5, "第一次");
        assertThrows(ServiceException.class,
                () -> evaluationService.evaluate(buyerId, recordId, 4, "第二次"));
    }

    @Test
    void bothPartiesCanEvaluate() {
        long recordId = completeTrade();
        evaluationService.evaluate(buyerId, recordId, 5, "卖家好评");
        evaluationService.evaluate(sellerId, recordId, 4, "买家好评");
        assertEquals(1, evaluationService.listGiven(buyerId).size());
        assertEquals(1, evaluationService.listGiven(sellerId).size());
    }

    @Test
    void creditScoreShouldUpdateAfterEvaluation() {
        long recordId = completeTrade();
        evaluationService.evaluate(buyerId, recordId, 4, "还不错");
        assertEquals(80.0, userService.findById(sellerId).getCreditScore());
    }

    @Test
    void creditScoreShouldAverageMultipleEvaluations() {
        long recordId = completeTrade();
        evaluationService.evaluate(buyerId, recordId, 5, "第一单");
        // 卖家再发一单，继续被评价
        Item item2 = itemService.publishItem(sellerId, "篮球", ItemCategory.SPORTS, "八成新", 30.0, "运动");
        CirculationRecord record2 = circulationService.initiate(buyerId, item2.getId());
        circulationService.confirm(sellerId, record2.getId());
        evaluationService.evaluate(buyerId, record2.getId(), 3, "第二单一般");

        // 平均分 (5+3)/2 * 20 = 80
        assertEquals(80.0, userService.findById(sellerId).getCreditScore());
    }

    @Test
    void listReceivedShouldReturnEvaluations() {
        long recordId = completeTrade();
        evaluationService.evaluate(buyerId, recordId, 5, "好");
        List<Evaluation> received = evaluationService.listReceived(sellerId);
        assertEquals(1, received.size());
        assertEquals(5, received.get(0).getScore());
    }

    @Test
    void canEvaluateShouldReflectState() {
        long recordId = completeTrade();
        assertTrue(evaluationService.canEvaluate(buyerId, recordId));
        evaluationService.evaluate(buyerId, recordId, 5, "好");
        assertTrue(!evaluationService.canEvaluate(buyerId, recordId));
    }
}
