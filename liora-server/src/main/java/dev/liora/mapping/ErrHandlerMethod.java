package dev.liora.mapping;

import dev.liora.anno.RespMeta;
import dev.liora.exception.LioraException;
import dev.liora.util.ResultUtil;
import reactor.core.publisher.Mono;

import javax.servlet.http.HttpServletResponse;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

/**
 * 异常处理器方法，该类主要用户包装异常处理器的方法、对象、以及调用信息。
 * 对方法中需要依赖的对象进行参数的注入，对返回值类型进行转化。
 */
public class ErrHandlerMethod {

    private final Object instance;
    private final Method handlerMethod;

    public ErrHandlerMethod(Object instance, Method handlerMethod) {
        this.instance = instance;
        this.handlerMethod = handlerMethod;
    }

    /**
     * 调用异常处理器方法
     *
     * @param err       错误
     * @param response 响应对象
     * @return 异常处理器返回的响应
     */
    public Mono<String> invoke(Throwable err, HttpServletResponse response) {
        try {
            Object result = handlerMethod.invoke(instance, err);
            if (result instanceof Mono) {
                Mono<?> mono = (Mono<?>) result;
                return mono.map(resu -> {
                    RespMeta respMeta = handlerMethod.getAnnotation(RespMeta.class);
                    return ResultUtil.handle(respMeta, response, resu);
                });
            } else {
                return Mono.error(new LioraException("must return mono"));
            }
        } catch (InvocationTargetException e) {
            Throwable cause = e.getCause();
            return Mono.error(cause);
        } catch (IllegalAccessException e) {
            return Mono.error(new LioraException("method access error"));
        }
    }
}
