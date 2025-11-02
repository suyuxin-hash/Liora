package dev.liora.anno;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 该注解用于标注异常处理器中的方法，
 * 当系统抛出异常时，会根据参数中设置的内容匹配异常，
 * 如果匹配到对应的异常，就会调用处理的方法进行处理。
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface ErrMapping {

    /**
     * 匹配的异常类
     */
    Class<? extends Throwable> value();
}
