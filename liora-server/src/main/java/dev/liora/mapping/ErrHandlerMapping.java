package dev.liora.mapping;

import dev.liora.anno.ErrApi;
import dev.liora.anno.ErrMapping;
import dev.liora.exception.LioraInitException;
import dev.liora.scanner.ObjectScanner;

import javax.servlet.http.HttpServletResponse;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.locks.ReentrantLock;

/**
 * 异常处理器映射器，当触发异常时，会调用该映射器的方法进行异常匹配。
 */
public class ErrHandlerMapping {

    private final ObjectScanner objectScanner;
    private volatile Map<Class<? extends Throwable>, ErrHandlerMethod> handlers;
    private final ReentrantLock lock = new ReentrantLock();

    public ErrHandlerMapping(ObjectScanner objectScanner) {
        this.objectScanner = objectScanner;
    }

    /**
     * 匹配异常处理器
     *
     * @param err       错误
     * @return 匹配到的异常处理器
     */
    public ErrHandlerMethod mapping(Throwable err) {
        if (handlers == null) {
            lock.lock();
            try {
                if (handlers == null) {
                    this.handlers = initErrHandler();
                }
            } finally {
                lock.unlock();
            }
        }
        // 根据错误匹配对应的错误处理器
        Class<? extends Throwable> target = err.getClass();
        while (target != null) {
            if (handlers.containsKey(target)) {
                return handlers.get(target);
            }
            // 如果当前异常没有对应的处理器，寻找父类的异常处理器
            // 如果当前异常已经是顶级异常，停止迭代
            if (target == Throwable.class) {
                target = null;
            }
            // 向上查询父类
            target = (Class<? extends Throwable>) target.getSuperclass();
        }
        return null;
    }

    private Map<Class<? extends Throwable>, ErrHandlerMethod> initErrHandler() {
        Map<Class<? extends Throwable>, ErrHandlerMethod> handlers = new HashMap<>();
        // 扫描所有的异常处理器示例
        Set<Object> instances = objectScanner.scanAndCreateInstance();
        instances.forEach(instance -> {
            // 防止错误扫描
            if (!instance.getClass().isAnnotationPresent(ErrApi.class)) {
                return;
            }
            // 获取当前对象所有的方法
            Method[] methods = instance.getClass().getMethods();
            for (Method method : methods) {
                // 跳过不存在映射的方法和私有方法
                if (!method.isAnnotationPresent(ErrMapping.class) || !Modifier.isPublic(method.getModifiers())) {
                    continue;
                }
                // 获取注解上的映射信息
                ErrMapping mapping = method.getAnnotation(ErrMapping.class);
                Class<? extends Throwable> errClass = mapping.value();
                if (handlers.containsKey(errClass)) {
                    throw new LioraInitException("Duplicate error handler for " + errClass.getName());
                }
                // 创建处异常处理器
                ErrHandlerMethod handler = new ErrHandlerMethod(instance, method);
                // 存储到集合中
                handlers.put(errClass, handler);
            }
        });
        // 将集合转化为不可变集合
        return Collections.unmodifiableMap(handlers);
    }
}
