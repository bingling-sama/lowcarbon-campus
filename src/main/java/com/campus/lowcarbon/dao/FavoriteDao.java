package com.campus.lowcarbon.dao;

import java.util.List;

/**
 * 收藏数据访问接口。
 */
public interface FavoriteDao {

    boolean add(long userId, long itemId, String createdAt);

    boolean remove(long userId, long itemId);

    boolean exists(long userId, long itemId);

    List<Long> listItemIds(long userId);
}
