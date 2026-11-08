package com.campus.lowcarbon.model;

import com.campus.lowcarbon.util.TimeUtils;

import java.util.Objects;

/**
 * 供需流转记录实体（抽象数据类型）。
 * 记录买家与卖家围绕某一物品的意向沟通与成交/交换结果。
 */
public class CirculationRecord {

    private final Long id;
    private final Long itemId;
    private final Long sellerId;
    private final Long buyerId;
    private final CirculationStatus status;
    private final String createdAt;

    public CirculationRecord(Long id, Long itemId, Long sellerId, Long buyerId,
                             CirculationStatus status, String createdAt) {
        this.id = id;
        this.itemId = itemId;
        this.sellerId = sellerId;
        this.buyerId = buyerId;
        this.status = status;
        this.createdAt = createdAt;
    }

    public static CirculationRecord create(Long itemId, Long sellerId, Long buyerId) {
        return new CirculationRecord(null, itemId, sellerId, buyerId,
                CirculationStatus.PENDING, TimeUtils.now());
    }

    public Long getId() {
        return id;
    }

    public Long getItemId() {
        return itemId;
    }

    public Long getSellerId() {
        return sellerId;
    }

    public Long getBuyerId() {
        return buyerId;
    }

    public CirculationStatus getStatus() {
        return status;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public boolean isPending() {
        return status == CirculationStatus.PENDING;
    }

    public boolean involves(long userId) {
        return (sellerId != null && sellerId == userId) || (buyerId != null && buyerId == userId);
    }

    public CirculationRecord withId(long newId) {
        return new CirculationRecord(newId, itemId, sellerId, buyerId, status, createdAt);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof CirculationRecord)) {
            return false;
        }
        CirculationRecord that = (CirculationRecord) o;
        if (id != null && that.id != null) {
            return id.equals(that.id);
        }
        return false;
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }

    @Override
    public String toString() {
        return "CirculationRecord{" +
                "id=" + id +
                ", itemId=" + itemId +
                ", sellerId=" + sellerId +
                ", buyerId=" + buyerId +
                ", status=" + status +
                '}';
    }
}
