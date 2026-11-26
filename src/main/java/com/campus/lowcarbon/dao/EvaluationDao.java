package com.campus.lowcarbon.dao;

import com.campus.lowcarbon.model.Evaluation;

import java.util.List;
import java.util.Optional;

/**
 * 用户评价数据访问接口。
 */
public interface EvaluationDao {

    Evaluation insert(Evaluation evaluation);

    Optional<Evaluation> findById(long id);

    List<Evaluation> findByTarget(long toUser);

    List<Evaluation> findByFrom(long fromUser);

    List<Evaluation> findByRecord(long recordId);

    Optional<Evaluation> findByRecordAndFrom(long recordId, long fromUser);

    boolean existsByRecordAndFrom(long recordId, long fromUser);
}
