package com.campus.lowcarbon.model;

import com.campus.lowcarbon.util.TimeUtils;

import java.util.Objects;

/**
 * 用户评价实体（抽象数据类型）。
 * 流转完成后，交易双方互相评价，用于维护用户信用分数。
 */
public class Evaluation {

    private final Long id;
    private final Long recordId;
    private final Long fromUser;
    private final Long toUser;
    private final int score;
    private final String comment;
    private final String createdAt;

    public Evaluation(Long id, Long recordId, Long fromUser, Long toUser,
                      int score, String comment, String createdAt) {
        this.id = id;
        this.recordId = recordId;
        this.fromUser = fromUser;
        this.toUser = toUser;
        this.score = score;
        this.comment = comment;
        this.createdAt = createdAt;
    }

    public static Evaluation create(Long recordId, Long fromUser, Long toUser,
                                    int score, String comment) {
        return new Evaluation(null, recordId, fromUser, toUser, score, comment, TimeUtils.now());
    }

    public Long getId() {
        return id;
    }

    public Long getRecordId() {
        return recordId;
    }

    public Long getFromUser() {
        return fromUser;
    }

    public Long getToUser() {
        return toUser;
    }

    public int getScore() {
        return score;
    }

    public String getComment() {
        return comment;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public Evaluation withId(long newId) {
        return new Evaluation(newId, recordId, fromUser, toUser, score, comment, createdAt);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Evaluation)) {
            return false;
        }
        Evaluation that = (Evaluation) o;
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
        return "Evaluation{" +
                "id=" + id +
                ", recordId=" + recordId +
                ", fromUser=" + fromUser +
                ", toUser=" + toUser +
                ", score=" + score +
                '}';
    }
}
