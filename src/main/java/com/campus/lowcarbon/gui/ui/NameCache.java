package com.campus.lowcarbon.gui.ui;

import com.campus.lowcarbon.model.Item;
import com.campus.lowcarbon.model.User;
import com.campus.lowcarbon.service.ItemService;
import com.campus.lowcarbon.service.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 用户/物品名称缓存：各服务一次 listAll() 批量加载，避免表格逐行查询。
 * 任何服务异常都被吞掉并回退到占位文案，界面永不因缓存失败抛异常。
 */
public final class NameCache {

    private static final Logger LOG = LoggerFactory.getLogger(NameCache.class);

    private final UserService userService;
    private final ItemService itemService;
    private final Map<Long, String> userNames = new HashMap<>();
    private final Map<Long, String> itemNames = new HashMap<>();
    private boolean loaded;

    public NameCache(UserService userService, ItemService itemService) {
        this.userService = userService;
        this.itemService = itemService;
    }

    /** 重新批量加载两个服务的数据。 */
    public synchronized void load() {
        Map<Long, String> users = new HashMap<>();
        Map<Long, String> items = new HashMap<>();
        try {
            if (userService != null) {
                List<User> all = userService.listAll();
                if (all != null) {
                    for (User user : all) {
                        if (user == null || user.getId() == null) {
                            continue;
                        }
                        String name = firstNonBlank(user.getNickname(), user.getUsername());
                        if (name != null) {
                            users.put(user.getId(), name);
                        }
                    }
                }
            }
        } catch (RuntimeException e) {
            LOG.warn("加载用户名称缓存失败: {}", e.getMessage());
        }
        try {
            if (itemService != null) {
                List<Item> all = itemService.listAll();
                if (all != null) {
                    for (Item item : all) {
                        if (item == null || item.getId() == null) {
                            continue;
                        }
                        String name = firstNonBlank(item.getName(), null);
                        if (name != null) {
                            items.put(item.getId(), name);
                        }
                    }
                }
            }
        } catch (RuntimeException e) {
            LOG.warn("加载物品名称缓存失败: {}", e.getMessage());
        }
        userNames.clear();
        userNames.putAll(users);
        itemNames.clear();
        itemNames.putAll(items);
        loaded = true;
    }

    /** 用户昵称（回退用户名），失败时返回 "用户#id"。 */
    public synchronized String userName(Long id) {
        if (id == null || id <= 0) {
            return "-";
        }
        ensureLoaded();
        return userNames.getOrDefault(id, "用户#" + id);
    }

    /** 物品名称，失败时返回 "物品#id"。 */
    public synchronized String itemName(long id) {
        if (id <= 0) {
            return "-";
        }
        ensureLoaded();
        return itemNames.getOrDefault(id, "物品#" + id);
    }

    /** 标记过期，下次取值时重新加载。 */
    public synchronized void invalidate() {
        loaded = false;
    }

    /** 清空缓存并标记过期。 */
    public synchronized void clear() {
        userNames.clear();
        itemNames.clear();
        loaded = false;
    }

    private void ensureLoaded() {
        if (!loaded) {
            load();
        }
    }

    private static String firstNonBlank(String first, String second) {
        if (first != null && !first.isBlank()) {
            return first.trim();
        }
        if (second != null && !second.isBlank()) {
            return second.trim();
        }
        return null;
    }
}
