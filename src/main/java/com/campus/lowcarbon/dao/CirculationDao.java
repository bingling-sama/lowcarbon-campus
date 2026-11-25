package com.campus.lowcarbon.dao;

import com.campus.lowcarbon.model.CirculationRecord;
import com.campus.lowcarbon.model.CirculationStatus;

import java.util.List;
import java.util.Optional;

/**
 * 流转记录数据访问接口。
 */
public interface CirculationDao {

    CirculationRecord insert(CirculationRecord record);

    Optional<CirculationRecord> findById(long id);

    List<CirculationRecord> findByBuyer(long buyerId);

    List<CirculationRecord> findBySeller(long sellerId);

    List<CirculationRecord> findByStatus(CirculationStatus status);

    Optional<CirculationRecord> findPendingByItemAndBuyer(long itemId, long buyerId);

    boolean updateStatus(long id, CirculationStatus status);

    /**
     * 确认成交：事务内将物品置为已成交、当前记录置为已成交，并取消同物品其他待确认记录。
     */
    boolean confirmCompleted(long recordId);

    long countByStatus(CirculationStatus status);

    long count();
}
