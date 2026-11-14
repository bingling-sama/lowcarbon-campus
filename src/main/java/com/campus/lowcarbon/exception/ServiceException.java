package com.campus.lowcarbon.exception;

/**
 * 业务逻辑异常，携带面向用户的可读信息。
 */
public class ServiceException extends RuntimeException {

    public ServiceException(String message) {
        super(message);
    }

    public ServiceException(String message, Throwable cause) {
        super(message, cause);
    }
}
