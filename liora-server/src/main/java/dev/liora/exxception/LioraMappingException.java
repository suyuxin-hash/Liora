package dev.liora.exxception;

/**
 * 路由映射异常，一般在找不到控制器的时候抛出这个异常
 */
public class LioraMappingException extends RuntimeException {
    public LioraMappingException(String message) {
        super(message);
    }
}
