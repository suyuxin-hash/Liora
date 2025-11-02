package dev.liora.mapping;

import com.alibaba.fastjson2.JSON;
import dev.liora.anno.Body;
import dev.liora.anno.Param;
import dev.liora.anno.RespMeta;
import dev.liora.exception.LioraException;
import dev.liora.util.ResultUtil;
import reactor.core.publisher.Mono;

import javax.servlet.http.Cookie;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.BufferedReader;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.util.Map;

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
     * 调用处理器方法
     * @param request 请求对象
     * @param response 响应对象
     * @return 处理结果
     */
    public Mono<String> invoke(HttpServletRequest request, HttpServletResponse response) {
        try {
            Object[] args = bindParams(request);
            Object result = handlerMethod.invoke(instance, args);
            if (result instanceof Mono) {
                RespMeta respMeta = handlerMethod.getAnnotation(RespMeta.class);
                Mono<?> mono = (Mono<?>) result;
                return mono.map(resu -> ResultUtil.handle(respMeta, response, resu));
            }
            return Mono.error(new LioraException("方法返回值类型错误"));
        } catch (IllegalAccessException | InvocationTargetException e) {
            throw new RuntimeException(e);
        }
    }


    /**
     * 绑定参数
     * @param request 请求对象
     * @return 参数对象
     */
    private Object[] bindParams(HttpServletRequest request) {
        // 获取方法的所有参数
        Parameter[] parameters = handlerMethod.getParameters();
        Object[] args = new Object[parameters.length];
        for (int i = 0; i < parameters.length; i++) {
            Parameter parameter = parameters[i];
            args[i] = parseParam(parameter, request);
        }
        return args;
    }

    /**
     * 解析参数
     * @param parameter 参数
     * @param request 请求对象
     * @return 参数对象
     */
    private Object parseParam(Parameter parameter, HttpServletRequest request) {
        Class<?> parameterType = parameter.getType();
        if (parameterType.isAssignableFrom(HttpServletRequest.class)) {
            return request;
        }
        if (parameterType.isAssignableFrom(HttpSession.class)) {
            return request.getSession();
        }
        if (parameterType.isAssignableFrom(Cookie[].class)) {
            return request.getCookies();
        }
        // 判断单个参数
        if (parameter.isAnnotationPresent(Param.class)) {
            Param param = parameter.getAnnotation(Param.class);
            String paramValue = request.getParameter(param.value());
            if (String.class == parameterType) {
                return paramValue;
            }
            if (Integer.class == parameterType) {
                return Integer.parseInt(paramValue);
            }
            if (Long.class == parameterType) {
                return Long.parseLong(paramValue);
            }
            if (Double.class == parameterType) {
                return Double.parseDouble(paramValue);
            }
            if (Float.class == parameterType) {
                return Float.parseFloat(paramValue);
            }
            if (Boolean.class == parameterType) {
                return Boolean.parseBoolean(paramValue);
            }
        }
        // 判断是否是请求体参数
        if (parameter.isAnnotationPresent(Body.class)) {
            // 判断请求的格式
            if (request.getContentType().startsWith("application/json")) {
                StringBuilder json = new StringBuilder();
                try (BufferedReader reader = request.getReader()) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        json.append(line);
                    }
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
                return JSON.parseObject(json.toString(), parameterType);
            } else {
                return null;
            }
        } else {
            // 获取所有的参数
            Map<String, String[]> parameterMap = request.getParameterMap();
            // 转化为对象
            return JSON.parseObject(JSON.toJSONString(parameterMap), parameterType);
        }
    }
}
