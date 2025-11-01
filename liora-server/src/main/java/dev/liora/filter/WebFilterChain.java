package dev.liora.filter;

import org.reactivestreams.Publisher;
import reactor.core.publisher.Mono;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * web 过滤器链，非线程安全，一个流使用一个实例
 */
public class WebFilterChain {

    private final WebFilter[] filters;
    private final HttpServletRequest request;
    private final HttpServletResponse response;
    private int index = 0;

    public WebFilterChain(WebFilter[] filters, HttpServletRequest request, HttpServletResponse response) {
        this.filters = filters;
        this.request = request;
        this.response = response;
    }

    public Mono<String> doFilter() {
        if (index < filters.length) {
            return filters[index++].filter(this);
        }
        return Mono.empty();
    }

    /**
     * 获取请求实例
     * @return 请求实例
     */
    public HttpServletRequest getRequest() {
        return request;
    }

    /**
     * 获取响应实例
     * @return 响应实例
     */
    public HttpServletResponse getResponse() {
        return response;
    }
}
