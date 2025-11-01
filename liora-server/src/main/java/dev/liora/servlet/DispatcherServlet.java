package dev.liora.servlet;

import dev.liora.filter.HandlerWebFilter;
import dev.liora.filter.WebFilter;
import dev.liora.filter.WebFilterChain;
import dev.liora.mapping.HandlerMapping;
import dev.liora.mapping.HandlerMethod;
import reactor.core.publisher.Mono;

import javax.servlet.AsyncContext;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * 请求分发的servlet
 */
public class DispatcherServlet extends HttpServlet {

    private final WebFilter[] webFilters;

    public DispatcherServlet(HandlerMapping handlerMapping, WebFilter[] webFilters) {
        this.webFilters = new WebFilter[webFilters.length + 1];
        System.arraycopy(webFilters, 0, this.webFilters, 0, webFilters.length);
        this.webFilters[this.webFilters.length - 1] = new HandlerWebFilter(handlerMapping);
    }

    @Override
    protected void service(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        // 封装请求链
        WebFilterChain chain = new WebFilterChain(webFilters, req);
        // 开启异步模式
        AsyncContext asyncContext = req.startAsync();
        // 执行过滤器
        chain.doFilter()
                .doFinally(signalType -> asyncContext.complete())
                .subscribe(
                        result -> {
                            resp.setStatus(200);
                            resp.setContentType("text/html");
                            try {
                                if (result instanceof String) {
                                    resp.getWriter().write((String) result);
                                } else {
                                    resp.getWriter().write(result.toString());
                                }
                            } catch (IOException e) {
                                resp.setStatus(500);
                            }
                        },
                        err -> {
                            resp.setStatus(500);
                        }
                );
    }
}
