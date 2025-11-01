package dev.liora.server;

import dev.liora.anno.Api;
import dev.liora.filter.WebFilter;
import dev.liora.mapping.HandlerMapping;
import dev.liora.scanner.ApiMappingScanner;
import dev.liora.servlet.DispatcherServlet;
import org.apache.catalina.Context;
import org.apache.catalina.LifecycleException;
import org.apache.catalina.startup.Tomcat;

import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Set;

/**
 * 服务启动的主入口
 */
public class LioraServer {


    private final Tomcat tomcat;
    private final Context context;
    private final List<WebFilter> filters = new LinkedList<>();
    private final String basePackage;
    private final Set<Object> dependencyInstances = new HashSet<>();

    public LioraServer(String basePackage) {
        this.basePackage = basePackage;
        this.tomcat = new Tomcat();
        this.context = tomcat.addContext("", null);
    }

    public LioraServer addFilter(WebFilter filter) {
        this.filters.add(filter);
        return this;
    }

    public LioraServer addDependency(Object dependency) {
        this.dependencyInstances.add(dependency);
        return this;
    }

    public void start(int port) {
        // 创建扫描器
        ApiMappingScanner scanner = new ApiMappingScanner(basePackage, dependencyInstances, Api.class);
        // 创建映射器
        HandlerMapping handlerMapping = new HandlerMapping(scanner);
        // 创建分发器
        DispatcherServlet dispatcherServlet = new DispatcherServlet(handlerMapping, filters.toArray(new WebFilter[0]));
        // 注册servlet
        Tomcat.addServlet(context, "dispatcherServlet", dispatcherServlet).setAsyncSupported(true);
        context.addServletMappingDecoded("/*", "dispatcherServlet");
        // 获取连接对象
        tomcat.getConnector().setPort(port);
        // 启动服务器
        try {
            tomcat.start();
        } catch (LifecycleException e) {
            throw new RuntimeException(e);
        }
        System.out.println("服务器启动成功，端口：" + port);
        // 等待服务器
        tomcat.getServer().await();
    }
}
