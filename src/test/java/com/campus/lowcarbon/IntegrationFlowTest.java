package com.campus.lowcarbon;

import com.campus.lowcarbon.exception.ServiceException;
import com.campus.lowcarbon.model.CirculationRecord;
import com.campus.lowcarbon.model.CirculationStatus;
import com.campus.lowcarbon.model.Item;
import com.campus.lowcarbon.model.ItemCategory;
import com.campus.lowcarbon.model.ItemStatus;
import com.campus.lowcarbon.model.StatisticsReport;
import com.campus.lowcarbon.model.User;
import com.campus.lowcarbon.model.UserRole;
import com.campus.lowcarbon.service.CirculationService;
import com.campus.lowcarbon.service.EvaluationService;
import com.campus.lowcarbon.service.FavoriteService;
import com.campus.lowcarbon.service.ItemService;
import com.campus.lowcarbon.service.StatisticsService;
import com.campus.lowcarbon.service.UserService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 端到端集成测试：覆盖从注册、发布、检索、收藏、发起意向、成交、评价到统计的完整业务流程。
 */
class IntegrationFlowTest {

    private UserService userService;
    private ItemService itemService;
    private CirculationService circulationService;
    private EvaluationService evaluationService;
    private FavoriteService favoriteService;
    private StatisticsService statisticsService;

    @BeforeEach
    void setUp() throws Exception {
        TestDatabase.setUpFreshDatabase();
        userService = new UserService();
        itemService = new ItemService();
        circulationService = new CirculationService();
        evaluationService = new EvaluationService();
        favoriteService = new FavoriteService();
        statisticsService = new StatisticsService();
    }

    @AfterEach
    void tearDown() {
        TestDatabase.tearDown();
    }

    @Test
    void fullBusinessFlowShouldWorkEndToEnd() {
        // 1. 注册两个学生用户
        User seller = userService.register("seller01", "secret123", "卖家甲");
        User buyer = userService.register("buyer01", "secret456", "买家乙");
        assertNotNull(seller.getId());
        assertNotNull(buyer.getId());

        // 2. 卖家发布物品
        Item book = itemService.publishItem(seller.getId(), "高等数学", ItemCategory.TEXTBOOK,
                "九成新教材", 15.0, "教材,数学");
        Item phone = itemService.publishItem(seller.getId(), "无线耳机", ItemCategory.DIGITAL,
                "八成新", 50.0, "数码");

        // 3. 买家检索到物品并收藏
        assertEquals(1, itemService.search("高等数学", null, null, null).size());
        favoriteService.add(buyer.getId(), book.getId());
        assertTrue(favoriteService.isFavorite(buyer.getId(), book.getId()));
        assertEquals(1, favoriteService.listItems(buyer.getId()).size());

        // 4. 买家发起意向，卖家确认成交
        CirculationRecord record = circulationService.initiate(buyer.getId(), book.getId());
        circulationService.confirm(seller.getId(), record.getId());
        assertEquals(CirculationStatus.COMPLETED, circulationService.getRecord(record.getId()).getStatus());
        assertEquals(ItemStatus.TRADED, itemService.getItem(book.getId()).getStatus());

        // 5. 双方互相评价，信用分更新
        evaluationService.evaluate(buyer.getId(), record.getId(), 5, "交易顺利");
        evaluationService.evaluate(seller.getId(), record.getId(), 4, "买家靠谱");
        assertEquals(100.0, userService.findById(seller.getId()).getCreditScore());
        assertEquals(80.0, userService.findById(buyer.getId()).getCreditScore());

        // 6. 统计报表反映成交流转与减排估算
        StatisticsReport report = statisticsService.generateReport();
        assertEquals(2, report.getItemCount());
        assertEquals(1, report.getCompletedCirculationCount());
        assertEquals(1L, report.getCompletedByCategory().get(ItemCategory.TEXTBOOK));
        assertEquals(ItemCategory.TEXTBOOK.getCarbonFactor(), report.getCarbonReduction());
    }

    @Test
    void adminAccountShouldBeDistinctAndManageable() {
        // 默认管理员种子
        User admin = userService.ensureDefaultAdmin();
        assertTrue(admin.isAdmin());
        assertEquals(UserRole.ADMIN, admin.getRole());

        // 管理员可登录
        User logged = userService.login(UserService.DEFAULT_ADMIN_USERNAME,
                UserService.DEFAULT_ADMIN_PASSWORD);
        assertEquals(admin.getId(), logged.getId());

        // 管理员强制下架违规物品
        User student = userService.register("student1", "secret123", "学生");
        Item item = itemService.publishItem(student.getId(), "违规物品", ItemCategory.OTHER, "x", 1.0, "");
        itemService.adminRemoveItem(item.getId());
        assertEquals(ItemStatus.REMOVED, itemService.getItem(item.getId()).getStatus());

        // 学生不能对自己不拥有的物品调用管理员下架接口（防御校验）
        Item item2 = itemService.publishItem(student.getId(), "正常物品", ItemCategory.OTHER, "x", 1.0, "");
        long otherStudent = userService.register("student2", "secret456", "另一学生").getId();
        assertThrows(ServiceException.class, () -> itemService.delistItem(otherStudent, item2.getId()));
    }

    @Test
    void adminDeleteItemShouldCascadeCleanup() {
        User seller = userService.register("seller02", "secret123", "卖家");
        User buyer = userService.register("buyer02", "secret456", "买家");
        Item item = itemService.publishItem(seller.getId(), "旧教材", ItemCategory.TEXTBOOK, "x", 10.0, "");
        favoriteService.add(buyer.getId(), item.getId());
        CirculationRecord record = circulationService.initiate(buyer.getId(), item.getId());
        circulationService.confirm(seller.getId(), record.getId());

        itemService.adminDeleteItem(item.getId());

        assertThrows(ServiceException.class, () -> itemService.getItem(item.getId()));
        assertTrue(favoriteService.listItems(buyer.getId()).isEmpty());
        assertTrue(circulationService.listAsSeller(seller.getId()).isEmpty());
        assertTrue(circulationService.listAsBuyer(buyer.getId()).isEmpty());
    }
}
