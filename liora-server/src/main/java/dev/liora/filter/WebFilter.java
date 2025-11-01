package dev.liora.filter;

import org.reactivestreams.Publisher;
import reactor.core.publisher.Mono;

/**
 * web过滤器
 */
public interface WebFilter {

    /**
     * 过滤器方法
     * @param chain 过滤器链
     * @return 过滤结果
     */
    Mono<String> filter(WebFilterChain chain);
}
