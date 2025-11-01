package dev.liora.mapping;

import reactor.core.publisher.Mono;

import javax.servlet.http.HttpServletRequest;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

/**
 * 处理器方法
 */
public class HandlerMethod {

    private final String path;
    private final String method;
    private final Object instance;
    private final Method handlerMethod;

    public HandlerMethod(String path, String method, Object instance, Method handlerMethod) {
        this.path = path;
        this.method = method;
        this.instance = instance;
        this.handlerMethod = handlerMethod;
    }

    public String method() {
        return method;
    }

    public String path() {
        return path;
    }

    /**
     * 调用方法
     * @param request 请求对象
     * @return 方法返回值
     */
    public Mono<?> invoke(HttpServletRequest request) {
        try {
            Object result = handlerMethod.invoke(instance, request);
            if (result instanceof Mono) {
                return (Mono<?>) result;
            }
            return Mono.error(new RuntimeException("方法返回值类型错误"));
        } catch (IllegalAccessException | InvocationTargetException e) {
            throw new RuntimeException(e);
        }
    }
}
