package dev.liora.filter;

import dev.liora.exxception.LioraMappingException;
import dev.liora.mapping.HandlerMapping;
import dev.liora.mapping.HandlerMethod;
import reactor.core.publisher.Mono;

/**
 * 处理器的web过滤器
 */
public class HandlerWebFilter implements WebFilter {

    private final HandlerMapping handlerMapping;

    public HandlerWebFilter(HandlerMapping handlerMapping) {
        this.handlerMapping = handlerMapping;
    }

    @Override
    public Mono<String> filter(WebFilterChain chain) {
        HandlerMethod mapping = handlerMapping.mapping(chain.getRequest());
        if (mapping == null) {
            return Mono.error(new LioraMappingException("Can't match processor for url:" + chain.getRequest().getRequestURI()));
        }
        return mapping.invoke(chain.getRequest(), chain.getResponse());
    }
}
