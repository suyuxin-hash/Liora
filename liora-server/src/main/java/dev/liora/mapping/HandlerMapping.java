package dev.liora.mapping;

import dev.liora.anno.ApiMapping;
import dev.liora.scanner.ObjectScanner;

import javax.servlet.http.HttpServletRequest;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.locks.ReentrantLock;

/**
 * 处理器映射器，用于根据请求的实例创建处理器数据
 */
public class HandlerMapping {

    private final ObjectScanner objectScanner;
    private volatile HandlerMethod[] handlerMethods;
    private final ReentrantLock lock = new ReentrantLock();

    public HandlerMapping(ObjectScanner objectScanner) {
        this.objectScanner = objectScanner;
    }

    /**
     * 根据请求的方法进行实例的映射
     * @param request 请求实例
     * @return 处理器方法
     */
    public HandlerMethod mapping(HttpServletRequest request) {
        if (handlerMethods == null) {
            lock.lock();
            try {
                if (handlerMethods == null) {
                    this.handlerMethods = initHandlerMethod();
                }
            } finally {
                lock.unlock();
            }
        }
        // 匹配处理器方法
        String uri = request.getRequestURI();
        String method = request.getMethod().toUpperCase();
        // 遍历寻找处理器
        for (HandlerMethod handlerMethod : handlerMethods) {
            String methodUri = handlerMethod.path();
            String methodMethod = handlerMethod.method();
            if (methodUri.equals(uri) && (methodMethod.equals("*") || method.equals(methodMethod))) {
                return handlerMethod;
            }
        }
        return null;
    }

    /**
     * 初始化处理器方法
     * @return 处理器方法
     */
    private HandlerMethod[] initHandlerMethod() {
        // 扫描所有的实例
        Set<Object> instances = objectScanner.scanAndCreateInstance();
        // 防止路径冲突的集合
        Set<String> pathSet = new HashSet<>();
        // 存储方法处理器的集合
        Set<HandlerMethod> handlerMethods = new HashSet<>();
        // 根据实例创建具体的处理器方法
        instances.forEach(instance -> {
            // 获取类注解
            ApiMapping classApiMapping = instance.getClass().getAnnotation(ApiMapping.class);
            String classUri = classApiMapping != null? classApiMapping.value() : "";
            String classMethod = classApiMapping != null? classApiMapping.method() : "*";
            // 获取所有的方法
            Method[] methods = instance.getClass().getMethods();
            for (Method method : methods) {
                if (!method.isAnnotationPresent(ApiMapping.class) || !Modifier.isPublic(method.getModifiers())) {
                    continue;
                }
                ApiMapping apiMapping = method.getAnnotation(ApiMapping.class);
                String allUri = classUri + apiMapping.value();
                allUri = allUri.isEmpty()? "/" : allUri;
                if (pathSet.contains(allUri)) {
                    throw new IllegalArgumentException("路径冲突:" + allUri);
                } else {
                    pathSet.add(allUri);
                }
                // 判断当前处理器的方法
                if ("*".equals(classMethod)) {
                    handlerMethods.add(new HandlerMethod(allUri, apiMapping.method(), instance, method));
                } else {
                    handlerMethods.add(new HandlerMethod(allUri, classMethod, instance, method));
                }
            }
        });
        return handlerMethods.toArray(new HandlerMethod[0]);
    }
}
