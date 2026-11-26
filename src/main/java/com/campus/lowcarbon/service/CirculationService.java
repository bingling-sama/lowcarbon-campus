package com.campus.lowcarbon.service;

import com.campus.lowcarbon.dao.CirculationDao;
import com.campus.lowcarbon.dao.DaoFactory;
import com.campus.lowcarbon.dao.ItemDao;
import com.campus.lowcarbon.exception.ServiceException;
import com.campus.lowcarbon.model.CirculationRecord;
import com.campus.lowcarbon.model.CirculationStatus;
import com.campus.lowcarbon.model.Item;
import com.campus.lowcarbon.model.ItemStatus;
import com.campus.lowcarbon.util.ValidationUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Objects;

/**
 * 供需沟通与流转记录业务模块：发起意向、卖家确认成交、取消。
 */
public class CirculationService {

    private static final Logger log = LoggerFactory.getLogger(CirculationService.class);

    private final CirculationDao circulationDao;
    private final ItemDao itemDao;

    public CirculationService() {
        this(DaoFactory.getCirculationDao(), DaoFactory.getItemDao());
    }

    public CirculationService(CirculationDao circulationDao, ItemDao itemDao) {
        this.circulationDao = Objects.requireNonNull(circulationDao, "circulationDao不能为空");
        this.itemDao = Objects.requireNonNull(itemDao, "itemDao不能为空");
    }

    /**
     * 买家对某物品发起意向沟通，生成待确认流转记录。
     */
    public CirculationRecord initiate(long buyerId, long itemId) {
        ValidationUtils.validateId(buyerId);
        ValidationUtils.validateId(itemId);

        Item item = itemDao.findById(itemId)
                .orElseThrow(() -> new ServiceException("物品不存在"));
        if (item.getOwnerId() != null && item.getOwnerId() == buyerId) {
            throw new ServiceException("不能对自己的物品发起意向");
        }
        if (item.getStatus() != ItemStatus.AVAILABLE) {
            throw new ServiceException("该物品当前不可流转");
        }
        if (circulationDao.findPendingByItemAndBuyer(itemId, buyerId).isPresent()) {
            throw new ServiceException("您已对该物品发起意向，请等待卖家处理");
        }

        CirculationRecord record = circulationDao.insert(
                CirculationRecord.create(itemId, item.getOwnerId(), buyerId));
        log.info("发起流转意向 recordId={}, itemId={}, buyerId={}", record.getId(), itemId, buyerId);
        return record;
    }

    /**
     * 卖家确认成交：物品置为已成交，当前记录完成，其余待确认记录取消。
     */
    public void confirm(long sellerId, long recordId) {
        CirculationRecord record = requirePending(recordId);
        requireInvolved(sellerId, record, true);
        if (!circulationDao.confirmCompleted(recordId)) {
            throw new ServiceException("确认成交失败，该记录已处理");
        }
        log.info("确认成交 recordId={}, sellerId={}", recordId, sellerId);
    }

    /**
     * 买家或卖家取消待确认的流转记录。
     */
    public void cancel(long userId, long recordId) {
        CirculationRecord record = requirePending(recordId);
        requireInvolved(userId, record, false);
        circulationDao.updateStatus(recordId, CirculationStatus.CANCELLED);
        log.info("取消流转记录 recordId={}, userId={}", recordId, userId);
    }

    public CirculationRecord getRecord(long recordId) {
        ValidationUtils.validateId(recordId);
        return circulationDao.findById(recordId)
                .orElseThrow(() -> new ServiceException("流转记录不存在"));
    }

    public List<CirculationRecord> listAsBuyer(long buyerId) {
        ValidationUtils.validateId(buyerId);
        return circulationDao.findByBuyer(buyerId);
    }

    public List<CirculationRecord> listAsSeller(long sellerId) {
        ValidationUtils.validateId(sellerId);
        return circulationDao.findBySeller(sellerId);
    }

    private CirculationRecord requirePending(long recordId) {
        CirculationRecord record = getRecord(recordId);
        if (!record.isPending()) {
            throw new ServiceException("该流转记录已处理");
        }
        return record;
    }

    private static void requireInvolved(long userId, CirculationRecord record, boolean asSeller) {
        boolean match = asSeller
                ? record.getSellerId() != null && record.getSellerId() == userId
                : record.involves(userId);
        if (!match) {
            throw new ServiceException("无权操作该流转记录");
        }
    }
}
