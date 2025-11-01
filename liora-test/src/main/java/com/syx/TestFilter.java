package com.syx;

import dev.liora.filter.WebFilter;
import dev.liora.filter.WebFilterChain;
import reactor.core.publisher.Mono;

/**
 * TODO
 */
public class TestFilter implements WebFilter {
    @Override
    public Mono<String> filter(WebFilterChain chain) {
        return chain.doFilter().contextWrite(ctx -> ctx.put("name", "syx"));
    }
}
