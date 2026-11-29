package com.campus.lowcarbon.service;

import com.campus.lowcarbon.TestDatabase;
import com.campus.lowcarbon.exception.ServiceException;
import com.campus.lowcarbon.model.CirculationRecord;
import com.campus.lowcarbon.model.CirculationStatus;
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

class CirculationServiceTest {

    private UserService userService;
    private ItemService itemService;
    private CirculationService circulationService;

    private long sellerId;
    private long buyerId;

    @BeforeEach
    void setUp() throws Exception {
        TestDatabase.setUpFreshDatabase();
        userService = new UserService();
        itemService = new ItemService();
        circulationService = new CirculationService();
        sellerId = userService.register("alice", "secret123", "卖家").getId();
        buyerId = userService.register("bob", "secret456", "买家").getId();
    }

    @AfterEach
    void tearDown() {
        TestDatabase.tearDown();
    }

    private Item publishItem() {
        return itemService.publishItem(sellerId, "高等数学", ItemCategory.TEXTBOOK, "九成新", 10.0, "教材");
    }

    @Test
    void initiateShouldSucceed() {
        Item item = publishItem();
        CirculationRecord record = circulationService.initiate(buyerId, item.getId());
        assertNotNull(record.getId());
        assertEquals(CirculationStatus.PENDING, record.getStatus());
        assertEquals(sellerId, record.getSellerId());
        assertEquals(buyerId, record.getBuyerId());
    }

    @Test
    void initiateOnOwnItemShouldFail() {
        Item item = publishItem();
        assertThrows(ServiceException.class, () -> circulationService.initiate(sellerId, item.getId()));
    }

    @Test
    void initiateOnNonExistentItemShouldFail() {
        assertThrows(ServiceException.class, () -> circulationService.initiate(buyerId, 9999L));
    }

    @Test
    void initiateOnDelistedItemShouldFail() {
        Item item = publishItem();
        itemService.delistItem(sellerId, item.getId());
        assertThrows(ServiceException.class, () -> circulationService.initiate(buyerId, item.getId()));
    }

    @Test
    void initiateDuplicateShouldFail() {
        Item item = publishItem();
        circulationService.initiate(buyerId, item.getId());
        assertThrows(ServiceException.class, () -> circulationService.initiate(buyerId, item.getId()));
    }

    @Test
    void confirmShouldCompleteRecordAndTradeItem() {
        Item item = publishItem();
        CirculationRecord record = circulationService.initiate(buyerId, item.getId());
        circulationService.confirm(sellerId, record.getId());

        assertEquals(CirculationStatus.COMPLETED,
                circulationService.getRecord(record.getId()).getStatus());
        assertEquals(ItemStatus.TRADED, itemService.getItem(item.getId()).getStatus());
    }

    @Test
    void confirmByBuyerShouldFail() {
        Item item = publishItem();
        CirculationRecord record = circulationService.initiate(buyerId, item.getId());
        assertThrows(ServiceException.class, () -> circulationService.confirm(buyerId, record.getId()));
    }

    @Test
    void confirmAfterCancelShouldFail() {
        Item item = publishItem();
        CirculationRecord record = circulationService.initiate(buyerId, item.getId());
        circulationService.cancel(sellerId, record.getId());
        assertThrows(ServiceException.class, () -> circulationService.confirm(sellerId, record.getId()));
    }

    @Test
    void cancelByBuyerShouldSucceed() {
        Item item = publishItem();
        CirculationRecord record = circulationService.initiate(buyerId, item.getId());
        circulationService.cancel(buyerId, record.getId());
        assertEquals(CirculationStatus.CANCELLED,
                circulationService.getRecord(record.getId()).getStatus());
    }

    @Test
    void cancelBySellerShouldSucceed() {
        Item item = publishItem();
        CirculationRecord record = circulationService.initiate(buyerId, item.getId());
        circulationService.cancel(sellerId, record.getId());
        assertEquals(CirculationStatus.CANCELLED,
                circulationService.getRecord(record.getId()).getStatus());
    }

    @Test
    void cancelByStrangerShouldFail() {
        Item item = publishItem();
        CirculationRecord record = circulationService.initiate(buyerId, item.getId());
        long stranger = userService.register("carol", "secret789", "路人").getId();
        assertThrows(ServiceException.class, () -> circulationService.cancel(stranger, record.getId()));
    }

    @Test
    void listAsBuyerAndSellerShouldReturnRecords() {
        Item item = publishItem();
        circulationService.initiate(buyerId, item.getId());
        List<CirculationRecord> asBuyer = circulationService.listAsBuyer(buyerId);
        List<CirculationRecord> asSeller = circulationService.listAsSeller(sellerId);
        assertEquals(1, asBuyer.size());
        assertEquals(1, asSeller.size());
    }

    @Test
    void confirmCancelsOtherPendingRecords() {
        Item item = publishItem();
        long thirdBuyer = userService.register("dave", "secret000", "第三个买家").getId();
        CirculationRecord first = circulationService.initiate(buyerId, item.getId());
        CirculationRecord second = circulationService.initiate(thirdBuyer, item.getId());

        circulationService.confirm(sellerId, first.getId());

        assertEquals(CirculationStatus.COMPLETED,
                circulationService.getRecord(first.getId()).getStatus());
        assertEquals(CirculationStatus.CANCELLED,
                circulationService.getRecord(second.getId()).getStatus());
        assertTrue(circulationService.listAsBuyer(thirdBuyer).get(0).getStatus() == CirculationStatus.CANCELLED);
    }
}
