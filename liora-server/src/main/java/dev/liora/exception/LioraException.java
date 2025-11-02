package dev.liora.exception;

/**
 * 不支持的异常
 */
public class LioraException extends RuntimeException {
    public LioraException(String message) {
        super(message);
    }
}
