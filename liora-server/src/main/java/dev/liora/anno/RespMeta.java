package dev.liora.anno;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface RespMeta {

    int status() default 200;

    String contentType() default "text/html;charset=utf-8";

    Header[] headers() default {};
}
