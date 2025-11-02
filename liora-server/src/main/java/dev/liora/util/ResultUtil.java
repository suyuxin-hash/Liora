package dev.liora.util;

import com.alibaba.fastjson2.JSON;
import dev.liora.anno.Header;
import dev.liora.anno.RespMeta;

import javax.servlet.http.HttpServletResponse;
import java.util.HashMap;
import java.util.Map;

/**
 * 对响应的结果进行处理的工具类
 */
public class ResultUtil {

    /**
     * 处理结果
     *
     * @param respMeta 注解
     * @param response 响应对象
     * @param result   处理结果
     * @return 处理结果
     */
    public static String handle(RespMeta respMeta, HttpServletResponse response, Object result) {
        // 响应的元信息
        Integer status = null;
        String contentType = null;
        Map<String, String> headers = null;
        // 加载响应的元信息
        if (respMeta != null) {
            status = respMeta.status();
            contentType = respMeta.contentType();
            contentType = contentType.isEmpty() ? null : contentType;
            Header[] headerMetas = respMeta.headers();
            if (headerMetas.length != 0) {
                headers = new HashMap<>();
                for (Header headerMeta : headerMetas) {
                    headers.put(headerMeta.key(), headerMeta.value());
                }
            }
        }
        // 对响应设置状态码
        status = status == null ? 200 : status;
        response.setStatus(status);
        // 将返回结果转化为字符串格式，并确定响应类型
        if (result instanceof String) {
            contentType = contentType == null ? "text/html;charset=utf-8" : contentType;
            response.setContentType(contentType);
            return (String) result;
        }
        // 判断是否是基础类型的包装类
        if (isWrappedPrimitive(result.getClass())) {
            contentType = contentType == null ? "text/plain;charset=utf-8" : contentType;
            response.setContentType(contentType);
            return result.toString();
        }
        // 其它类型进行json转换
        contentType = contentType == null ? "application/json;charset=utf-8" : contentType;
        response.setContentType(contentType);
        return JSON.toJSONString(result);
    }

    /**
     * 判断是否是基础类型
     *
     * @param type 类型
     * @return 是否是基础类型
     */
    private static boolean isWrappedPrimitive(Class<?> type) {
        return type == Integer.class ||
                type == Long.class ||
                type == Double.class ||
                type == Float.class ||
                type == Boolean.class ||
                type == Character.class ||
                type == Byte.class ||
                type == Short.class;
    }
}
