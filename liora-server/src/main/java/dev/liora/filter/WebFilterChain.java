package dev.liora.filter;

import org.reactivestreams.Publisher;
import reactor.core.publisher.Mono;

import javax.servlet.http.HttpServletRequest;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * web 过滤器链，非线程安全，一个流使用一个实例
 */
public class WebFilterChain {

    private final WebFilter[] filters;
    private final HttpServletRequest request;
    private int index = 0;

    public WebFilterChain(WebFilter[] filters, HttpServletRequest request) {
        this.filters = filters;
        this.request = request;
    }

    public Mono<?> doFilter() {
        if (index < filters.length) {
            return filters[index++].filter(this);
        }
        return Mono.just(true);
    }

    /**
     * 获取请求实例
     * @return 请求实例
     */
    public HttpServletRequest getRequest() {
        return request;
    }
}
