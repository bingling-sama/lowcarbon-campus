package com.campus.lowcarbon.service;

import com.campus.lowcarbon.dao.DaoFactory;
import com.campus.lowcarbon.dao.ItemDao;
import com.campus.lowcarbon.dao.UserDao;
import com.campus.lowcarbon.exception.ServiceException;
import com.campus.lowcarbon.model.Item;
import com.campus.lowcarbon.model.ItemCategory;
import com.campus.lowcarbon.model.ItemStatus;
import com.campus.lowcarbon.util.ValidationUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Objects;

/**
 * 物品业务模块：发布、修改、下架、检索与筛选。
 */
public class ItemService {

    private static final Logger log = LoggerFactory.getLogger(ItemService.class);

    private final ItemDao itemDao;
    private final UserDao userDao;

    public ItemService() {
        this(DaoFactory.getItemDao(), DaoFactory.getUserDao());
    }

    public ItemService(ItemDao itemDao, UserDao userDao) {
        this.itemDao = Objects.requireNonNull(itemDao, "itemDao不能为空");
        this.userDao = Objects.requireNonNull(userDao, "userDao不能为空");
    }

    public Item publishItem(long ownerId, String name, ItemCategory category,
                            String description, double price, String tags) {
        ValidationUtils.validateId(ownerId);
        if (!userDao.findById(ownerId).isPresent()) {
            throw new ServiceException("发布者不存在");
        }
        if (category == null) {
            throw new ServiceException("请选择物品分类");
        }
        String n = ValidationUtils.validateItemName(name);
        double p = ValidationUtils.validatePrice(price);
        String desc = ValidationUtils.validateDescription(description);
        String t = ValidationUtils.normalizeTags(tags);

        Item item = itemDao.insert(Item.create(ownerId, n, category, desc, p, t));
        log.info("发布物品成功 itemId={}, ownerId={}", item.getId(), ownerId);
        return item;
    }

    public Item updateItem(long userId, long itemId, String name, ItemCategory category,
                           String description, double price, String tags) {
        Item existing = requireOwned(userId, itemId);
        if (category == null) {
            throw new ServiceException("请选择物品分类");
        }
        String n = ValidationUtils.validateItemName(name);
        double p = ValidationUtils.validatePrice(price);
        String desc = ValidationUtils.validateDescription(description);
        String t = ValidationUtils.normalizeTags(tags);

        Item updated = existing.withDetails(n, category, desc, p, t);
        itemDao.update(updated);
        log.info("修改物品成功 itemId={}", itemId);
        return updated;
    }

    public void delistItem(long userId, long itemId) {
        requireOwned(userId, itemId);
        itemDao.updateStatus(itemId, ItemStatus.REMOVED);
        log.info("下架物品 itemId={}", itemId);
    }

    /**
     * 管理员强制下架违规物品（无需校验归属）。
     */
    public void adminRemoveItem(long itemId) {
        Item item = getItem(itemId);
        if (item.getStatus() == ItemStatus.REMOVED) {
            throw new ServiceException("该物品已下架");
        }
        itemDao.updateStatus(itemId, ItemStatus.REMOVED);
        log.info("管理员下架违规物品 itemId={}", itemId);
    }

    /**
     * 管理员彻底删除物品（连同收藏、流转记录、评价级联清理）。
     */
    public void adminDeleteItem(long itemId) {
        getItem(itemId);
        itemDao.deleteById(itemId);
        log.info("管理员删除物品 itemId={}", itemId);
    }

    public Item getItem(long itemId) {
        ValidationUtils.validateId(itemId);
        return itemDao.findById(itemId)
                .orElseThrow(() -> new ServiceException("物品不存在"));
    }

    public List<Item> listByOwner(long ownerId) {
        ValidationUtils.validateId(ownerId);
        return itemDao.findByOwner(ownerId);
    }

    public List<Item> listAll() {
        return itemDao.findAll();
    }

    public long countAvailable() {
        return itemDao.findAll().stream()
                .filter(i -> i.getStatus() == ItemStatus.AVAILABLE)
                .count();
    }

    public List<Item> search(String keyword, ItemCategory category, Double minPrice, Double maxPrice) {
        if (minPrice != null) {
            ValidationUtils.validatePrice(minPrice);
        }
        if (maxPrice != null) {
            ValidationUtils.validatePrice(maxPrice);
        }
        if (minPrice != null && maxPrice != null && minPrice > maxPrice) {
            throw new ServiceException("最低价格不能高于最高价格");
        }
        String cat = category == null ? null : category.name();
        return itemDao.search(keyword, cat, minPrice, maxPrice);
    }

    private Item requireOwned(long userId, long itemId) {
        Item item = getItem(itemId);
        if (!item.isOwnedBy(userId)) {
            throw new ServiceException("无权操作该物品");
        }
        return item;
    }
}
