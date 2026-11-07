package com.campus.lowcarbon.model;

import com.campus.lowcarbon.util.TimeUtils;

import java.util.Objects;

/**
 * 闲置物品实体（抽象数据类型）。
 */
public class Item {

    private final Long id;
    private final Long ownerId;
    private final String name;
    private final ItemCategory category;
    private final String description;
    private final double price;
    private final ItemStatus status;
    private final String tags;
    private final String createdAt;
    private final String updatedAt;

    public Item(Long id, Long ownerId, String name, ItemCategory category, String description,
                double price, ItemStatus status, String tags, String createdAt, String updatedAt) {
        this.id = id;
        this.ownerId = ownerId;
        this.name = name;
        this.category = category;
        this.description = description;
        this.price = price;
        this.status = status;
        this.tags = tags;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public static Item create(Long ownerId, String name, ItemCategory category,
                              String description, double price, String tags) {
        String now = TimeUtils.now();
        return new Item(null, ownerId, name, category, description, price,
                ItemStatus.AVAILABLE, tags, now, now);
    }

    public Long getId() {
        return id;
    }

    public Long getOwnerId() {
        return ownerId;
    }

    public String getName() {
        return name;
    }

    public ItemCategory getCategory() {
        return category;
    }

    public String getDescription() {
        return description;
    }

    public double getPrice() {
        return price;
    }

    public ItemStatus getStatus() {
        return status;
    }

    public String getTags() {
        return tags;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public String getUpdatedAt() {
        return updatedAt;
    }

    public boolean isOwnedBy(long userId) {
        return ownerId != null && ownerId == userId;
    }

    public Item withId(long newId) {
        return new Item(newId, ownerId, name, category, description, price, status, tags, createdAt, updatedAt);
    }

    public Item withDetails(String newName, ItemCategory newCategory, String newDescription,
                            double newPrice, String newTags) {
        return new Item(id, ownerId, newName, newCategory, newDescription, newPrice,
                status, newTags, createdAt, TimeUtils.now());
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Item)) {
            return false;
        }
        Item item = (Item) o;
        if (id != null && item.id != null) {
            return id.equals(item.id);
        }
        return false;
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }

    @Override
    public String toString() {
        return "Item{" +
                "id=" + id +
                ", ownerId=" + ownerId +
                ", name='" + name + '\'' +
                ", category=" + category +
                ", price=" + price +
                ", status=" + status +
                '}';
    }
}
