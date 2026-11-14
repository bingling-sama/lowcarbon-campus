package com.campus.lowcarbon.exception;

/**
 * 数据访问异常，封装底层 SQLException。
 */
public class DataAccessException extends RuntimeException {

    public DataAccessException(String message) {
        super(message);
    }

    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
