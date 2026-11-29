package com.campus.lowcarbon.service;

import com.campus.lowcarbon.dao.CirculationDao;
import com.campus.lowcarbon.dao.DaoFactory;
import com.campus.lowcarbon.dao.ItemDao;
import com.campus.lowcarbon.dao.UserDao;
import com.campus.lowcarbon.model.CirculationRecord;
import com.campus.lowcarbon.model.CirculationStatus;
import com.campus.lowcarbon.model.Item;
import com.campus.lowcarbon.model.ItemCategory;
import com.campus.lowcarbon.model.ItemStatus;
import com.campus.lowcarbon.model.StatisticsReport;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * 数据统计业务模块：统计各类物品流转数量与低碳减排估算。
 */
public class StatisticsService {

    private static final Logger log = LoggerFactory.getLogger(StatisticsService.class);

    private final UserDao userDao;
    private final ItemDao itemDao;
    private final CirculationDao circulationDao;

    public StatisticsService() {
        this(DaoFactory.getUserDao(), DaoFactory.getItemDao(), DaoFactory.getCirculationDao());
    }

    public StatisticsService(UserDao userDao, ItemDao itemDao, CirculationDao circulationDao) {
        this.userDao = Objects.requireNonNull(userDao, "userDao不能为空");
        this.itemDao = Objects.requireNonNull(itemDao, "itemDao不能为空");
        this.circulationDao = Objects.requireNonNull(circulationDao, "circulationDao不能为空");
    }

    public StatisticsReport generateReport() {
        long userCount = userDao.count();
        long itemCount = itemDao.count();
        long availableItemCount = itemDao.findAll().stream()
                .filter(i -> i.getStatus() == ItemStatus.AVAILABLE)
                .count();
        long circulationCount = circulationDao.count();

        Map<ItemCategory, Long> completedByCategory = new EnumMap<>(ItemCategory.class);
        double carbonReduction = 0.0;
        for (CirculationRecord record : circulationDao.findByStatus(CirculationStatus.COMPLETED)) {
            Item item = itemDao.findById(record.getItemId()).orElse(null);
            if (item == null) {
                continue;
            }
            ItemCategory category = item.getCategory();
            completedByCategory.merge(category, 1L, Long::sum);
            carbonReduction += category.getCarbonFactor();
        }
        carbonReduction = Math.round(carbonReduction * 10.0) / 10.0;

        Map<ItemCategory, Long> ordered = new LinkedHashMap<>();
        for (ItemCategory category : ItemCategory.values()) {
            ordered.put(category, completedByCategory.getOrDefault(category, 0L));
        }

        StatisticsReport report = new StatisticsReport(
                userCount, itemCount, availableItemCount, circulationCount,
                circulationDao.countByStatus(CirculationStatus.COMPLETED),
                ordered, carbonReduction);
        log.info("生成统计报表 users={}, items={}, completed={}, carbon={}kg",
                userCount, itemCount, report.getCompletedCirculationCount(), carbonReduction);
        return report;
    }
}
