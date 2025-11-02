package dev.liora.exception;

import java.net.URISyntaxException;

/**
 * 自定义异常类，标识初始化过程出现的异常
 */
public class LioraInitException extends RuntimeException {
    public LioraInitException(String message) {
        super(message);
    }

    public LioraInitException(Throwable e) {
        super(e);
    }
}
