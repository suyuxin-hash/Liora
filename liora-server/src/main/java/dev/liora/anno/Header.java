package dev.liora.anno;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 该注解用于在 {@link RespMeta} 注解中设置响应头的信息
 */
@Retention(RetentionPolicy.RUNTIME)
@Target({})
public @interface Header {

    /**
     * 响应头的key
     */
    String key();

    /**
     * 响应头的value
     */
    String value();
}
