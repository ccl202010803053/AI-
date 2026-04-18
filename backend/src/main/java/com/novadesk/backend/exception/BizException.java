package com.novadesk.backend.exception;

public class BizException extends RuntimeException {

    private final Integer code;

    public BizException(String message) {
        this(4000, message);
    }

    public BizException(Integer code, String message) {
        super(message);
        this.code = code;
    }

    public Integer getCode() {
        return code;
    }
}
