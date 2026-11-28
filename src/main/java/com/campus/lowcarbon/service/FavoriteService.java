package com.campus.lowcarbon.service;

import com.campus.lowcarbon.dao.DaoFactory;
import com.campus.lowcarbon.dao.FavoriteDao;
import com.campus.lowcarbon.dao.ItemDao;
import com.campus.lowcarbon.exception.ServiceException;
import com.campus.lowcarbon.model.Item;
import com.campus.lowcarbon.util.TimeUtils;
import com.campus.lowcarbon.util.ValidationUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 收藏业务模块：收藏 / 取消收藏 / 查看收藏列表。
 */
public class FavoriteService {

    private static final Logger log = LoggerFactory.getLogger(FavoriteService.class);

    private final FavoriteDao favoriteDao;
    private final ItemDao itemDao;

    public FavoriteService() {
        this(DaoFactory.getFavoriteDao(), DaoFactory.getItemDao());
    }

    public FavoriteService(FavoriteDao favoriteDao, ItemDao itemDao) {
        this.favoriteDao = Objects.requireNonNull(favoriteDao, "favoriteDao不能为空");
        this.itemDao = Objects.requireNonNull(itemDao, "itemDao不能为空");
    }

    public void add(long userId, long itemId) {
        ValidationUtils.validateId(userId);
        itemDao.findById(itemId).orElseThrow(() -> new ServiceException("物品不存在"));
        if (!favoriteDao.add(userId, itemId, TimeUtils.now())) {
            throw new ServiceException("已收藏该物品");
        }
        log.info("收藏物品 userId={}, itemId={}", userId, itemId);
    }

    public void remove(long userId, long itemId) {
        ValidationUtils.validateId(userId);
        if (!favoriteDao.remove(userId, itemId)) {
            throw new ServiceException("未收藏该物品");
        }
        log.info("取消收藏 userId={}, itemId={}", userId, itemId);
    }

    public boolean isFavorite(long userId, long itemId) {
        return favoriteDao.exists(userId, itemId);
    }

    public List<Item> listItems(long userId) {
        ValidationUtils.validateId(userId);
        List<Long> ids = favoriteDao.listItemIds(userId);
        List<Item> items = new ArrayList<>();
        for (Long id : ids) {
            itemDao.findById(id).ifPresent(items::add);
        }
        return items;
    }
}
