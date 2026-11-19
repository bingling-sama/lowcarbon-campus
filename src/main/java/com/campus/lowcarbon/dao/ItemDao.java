package com.campus.lowcarbon.dao;

import com.campus.lowcarbon.model.Item;
import com.campus.lowcarbon.model.ItemStatus;

import java.util.List;
import java.util.Optional;

/**
 * 物品数据访问接口。
 */
public interface ItemDao {

    Item insert(Item item);

    Optional<Item> findById(long id);

    List<Item> findAll();

    List<Item> findByOwner(long ownerId);

    List<Item> search(String keyword, String category, Double minPrice, Double maxPrice);

    boolean update(Item item);

    boolean updateStatus(long id, ItemStatus status);

    boolean deleteById(long id);

    long count();
}
