package dev.liora.anno;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 标注在类或者方法上，用于设置路径
 */
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.TYPE, ElementType.METHOD})
public @interface ApiMapping {

    /**
     * 请求的路径，格式要求规范：
     * 必须以/为开头，结尾不能有/
     * 如果没有路径，保持为空字符串，不要填写任何内容
     */
    String value() default "";

    /**
     * 请求方法，如果是*，则表示所有方法都匹配
     * 如果是其余，全大写的方式来标识，如GET POST PUT DELETE
     */
    String method() default "*";
}

