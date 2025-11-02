package dev.liora.servlet;

import dev.liora.filter.HandlerWebFilter;
import dev.liora.filter.WebFilter;
import dev.liora.filter.WebFilterChain;
import dev.liora.mapping.ErrHandlerMapping;
import dev.liora.mapping.ErrHandlerMethod;
import dev.liora.mapping.HandlerMapping;
import reactor.core.publisher.Mono;

import javax.servlet.AsyncContext;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;

/**
 * 请求分发的servlet
 */
public class DispatcherServlet extends HttpServlet {

    private final WebFilter[] webFilters;
    private final ErrHandlerMapping errHandlerMapping;

    public DispatcherServlet(HandlerMapping handlerMapping, WebFilter[] webFilters, ErrHandlerMapping errHandlerMapping) {
        this.webFilters = new WebFilter[webFilters.length + 1];
        this.errHandlerMapping = errHandlerMapping;
        System.arraycopy(webFilters, 0, this.webFilters, 0, webFilters.length);
        this.webFilters[this.webFilters.length - 1] = new HandlerWebFilter(handlerMapping);
    }

    @Override
    protected void service(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        // 封装请求链
        WebFilterChain chain = new WebFilterChain(webFilters, req, resp);
        // 开启异步模式
        AsyncContext asyncContext = req.startAsync();
        // 执行过滤器
        chain.doFilter()
                .onErrorResume(err -> {
                    // 匹配异常处理器
                    ErrHandlerMethod errHandlerMethod = errHandlerMapping.mapping(err);
                    // 如果没有匹配到对应的异常处理器，抛回原始的异常
                    if (errHandlerMethod == null) {
                        return Mono.error(err);
                    }
                    // 调用异常处理器处理异常
                    return errHandlerMethod.invoke(err, resp);
                })
                .doFinally(signalType -> asyncContext.complete())
                .subscribe(
                        result -> {

                            try {
                                PrintWriter writer = resp.getWriter();
                                writer.write(result);
                                writer.flush();
                            } catch (IOException e) {
                                throw new RuntimeException(e);
                            }

                        },
                        err -> {
                            resp.setStatus(500);
                        }
                );
    }
}
