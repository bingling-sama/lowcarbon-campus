package com.campus.lowcarbon.service;

import com.campus.lowcarbon.TestDatabase;
import com.campus.lowcarbon.model.CirculationRecord;
import com.campus.lowcarbon.model.Item;
import com.campus.lowcarbon.model.ItemCategory;
import com.campus.lowcarbon.model.StatisticsReport;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StatisticsServiceTest {

    private UserService userService;
    private ItemService itemService;
    private CirculationService circulationService;
    private StatisticsService statisticsService;

    private long sellerId;
    private long buyerId;

    @BeforeEach
    void setUp() throws Exception {
        TestDatabase.setUpFreshDatabase();
        userService = new UserService();
        itemService = new ItemService();
        circulationService = new CirculationService();
        statisticsService = new StatisticsService();
        sellerId = userService.register("alice", "secret123", "卖家").getId();
        buyerId = userService.register("bob", "secret456", "买家").getId();
    }

    @AfterEach
    void tearDown() {
        TestDatabase.tearDown();
    }

    @Test
    void emptyReportShouldShowUserAndItemCounts() {
        StatisticsReport report = statisticsService.generateReport();
        assertEquals(2, report.getUserCount());
        assertEquals(0, report.getItemCount());
        assertEquals(0, report.getCompletedCirculationCount());
        assertEquals(0.0, report.getCarbonReduction());
    }

    @Test
    void reportShouldReflectItemsAndCompletedTrades() {
        Item item = itemService.publishItem(sellerId, "高等数学", ItemCategory.TEXTBOOK, "九成新", 10.0, "教材");
        itemService.publishItem(sellerId, "篮球", ItemCategory.SPORTS, "八成新", 30.0, "运动");

        CirculationRecord record = circulationService.initiate(buyerId, item.getId());
        circulationService.confirm(sellerId, record.getId());

        StatisticsReport report = statisticsService.generateReport();
        assertEquals(2, report.getItemCount());
        assertEquals(1, report.getAvailableItemCount());
        assertEquals(1, report.getCompletedCirculationCount());
        assertEquals(1L, report.getCompletedByCategory().get(ItemCategory.TEXTBOOK));
        assertEquals(ItemCategory.TEXTBOOK.getCarbonFactor(), report.getCarbonReduction());
    }

    @Test
    void carbonReductionShouldAccumulateAcrossCategories() {
        Item book = itemService.publishItem(sellerId, "高等数学", ItemCategory.TEXTBOOK, "九成新", 10.0, "教材");
        Item digital = itemService.publishItem(sellerId, "耳机", ItemCategory.DIGITAL, "九成新", 50.0, "数码");

        CirculationRecord r1 = circulationService.initiate(buyerId, book.getId());
        circulationService.confirm(sellerId, r1.getId());
        CirculationRecord r2 = circulationService.initiate(buyerId, digital.getId());
        circulationService.confirm(sellerId, r2.getId());

        StatisticsReport report = statisticsService.generateReport();
        double expected = ItemCategory.TEXTBOOK.getCarbonFactor() + ItemCategory.DIGITAL.getCarbonFactor();
        assertEquals(Math.round(expected * 10.0) / 10.0, report.getCarbonReduction());
        assertEquals(2, report.getCompletedCirculationCount());
    }

    @Test
    void reportShouldCountOnlyCompletedCirculations() {
        Item item = itemService.publishItem(sellerId, "高等数学", ItemCategory.TEXTBOOK, "九成新", 10.0, "教材");
        circulationService.initiate(buyerId, item.getId());

        StatisticsReport report = statisticsService.generateReport();
        assertEquals(0, report.getCompletedCirculationCount());
        assertEquals(1, report.getCirculationCount());
    }
}
