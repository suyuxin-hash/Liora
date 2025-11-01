package dev.liora.servlet;

import dev.liora.filter.HandlerWebFilter;
import dev.liora.filter.WebFilter;
import dev.liora.filter.WebFilterChain;
import dev.liora.mapping.HandlerMapping;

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

    public DispatcherServlet(HandlerMapping handlerMapping, WebFilter[] webFilters) {
        this.webFilters = new WebFilter[webFilters.length + 1];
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
