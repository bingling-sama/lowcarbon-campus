package com.campus.lowcarbon.service;

import com.campus.lowcarbon.dao.CirculationDao;
import com.campus.lowcarbon.dao.DaoFactory;
import com.campus.lowcarbon.dao.EvaluationDao;
import com.campus.lowcarbon.dao.UserDao;
import com.campus.lowcarbon.exception.ServiceException;
import com.campus.lowcarbon.model.CirculationRecord;
import com.campus.lowcarbon.model.CirculationStatus;
import com.campus.lowcarbon.model.Evaluation;
import com.campus.lowcarbon.util.ValidationUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Objects;

/**
 * 用户评价业务模块：流转完成后双方互评，维护用户信用分数。
 */
public class EvaluationService {

    private static final Logger log = LoggerFactory.getLogger(EvaluationService.class);

    private static final int MIN_SCORE = 1;
    private static final int MAX_SCORE = 5;

    private final EvaluationDao evaluationDao;
    private final CirculationDao circulationDao;
    private final UserDao userDao;

    public EvaluationService() {
        this(DaoFactory.getEvaluationDao(), DaoFactory.getCirculationDao(), DaoFactory.getUserDao());
    }

    public EvaluationService(EvaluationDao evaluationDao, CirculationDao circulationDao, UserDao userDao) {
        this.evaluationDao = Objects.requireNonNull(evaluationDao, "evaluationDao不能为空");
        this.circulationDao = Objects.requireNonNull(circulationDao, "circulationDao不能为空");
        this.userDao = Objects.requireNonNull(userDao, "userDao不能为空");
    }

    /**
     * 对一笔已成交的流转记录给出评价，并更新被评价者的信用分数。
     */
    public Evaluation evaluate(long fromUserId, long recordId, int score, String comment) {
        ValidationUtils.validateId(fromUserId);
        if (score < MIN_SCORE || score > MAX_SCORE) {
            throw new ServiceException("评分须为1-5之间的整数");
        }

        CirculationRecord record = circulationDao.findById(recordId)
                .orElseThrow(() -> new ServiceException("流转记录不存在"));
        if (record.getStatus() != CirculationStatus.COMPLETED) {
            throw new ServiceException("仅已成交的流转记录可评价");
        }
        if (!record.involves(fromUserId)) {
            throw new ServiceException("您不是该流转记录的参与者，无法评价");
        }
        long toUserId = record.getBuyerId() == fromUserId ? record.getSellerId() : record.getBuyerId();

        if (evaluationDao.existsByRecordAndFrom(recordId, fromUserId)) {
            throw new ServiceException("您已评价过该流转记录");
        }

        String c = comment == null ? "" : comment.trim();
        if (c.length() > 200) {
            throw new ServiceException("评价内容不能超过200个字符");
        }

        Evaluation evaluation = evaluationDao.insert(
                Evaluation.create(recordId, fromUserId, toUserId, score, c));
        refreshCreditScore(toUserId);
        log.info("用户评价成功 recordId={}, from={}, to={}, score={}", recordId, fromUserId, toUserId, score);
        return evaluation;
    }

    /**
     * 重新计算用户信用分数：所有收到评分的平均值映射到 0-100 分。
     */
    public double refreshCreditScore(long userId) {
        List<Evaluation> received = evaluationDao.findByTarget(userId);
        double credit = 100.0;
        if (!received.isEmpty()) {
            double avg = received.stream().mapToInt(Evaluation::getScore).average().orElse(5.0);
            credit = Math.round(avg * 20.0 * 10.0) / 10.0;
        }
        userDao.updateCreditScore(userId, credit);
        return credit;
    }

    public List<Evaluation> listReceived(long userId) {
        ValidationUtils.validateId(userId);
        return evaluationDao.findByTarget(userId);
    }

    public List<Evaluation> listGiven(long userId) {
        ValidationUtils.validateId(userId);
        return evaluationDao.findByFrom(userId);
    }

    public boolean canEvaluate(long userId, long recordId) {
        try {
            ValidationUtils.validateId(userId);
            CirculationRecord record = circulationDao.findById(recordId).orElse(null);
            return record != null
                    && record.getStatus() == CirculationStatus.COMPLETED
                    && record.involves(userId)
                    && !evaluationDao.existsByRecordAndFrom(recordId, userId);
        } catch (ServiceException e) {
            return false;
        }
    }
}
