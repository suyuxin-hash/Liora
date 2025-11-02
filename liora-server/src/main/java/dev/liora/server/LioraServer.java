package dev.liora.server;

import dev.liora.anno.Api;
import dev.liora.anno.ErrApi;
import dev.liora.exception.LioraInitException;
import dev.liora.filter.WebFilter;
import dev.liora.mapping.ErrHandlerMapping;
import dev.liora.mapping.HandlerMapping;
import dev.liora.scanner.ObjectScanner;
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
    private final String apiBasePackage;
    private final String errBasePackage;
    private final Set<Object> dependencyInstances = new HashSet<>();

    public LioraServer(String basePackage) {
        this(basePackage, basePackage);
    }

    public LioraServer(String apiBasePackage, String errBasePackage) {
        this.apiBasePackage = apiBasePackage;
        this.errBasePackage = errBasePackage;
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
        ObjectScanner scanner = new ObjectScanner(apiBasePackage, dependencyInstances, Api.class);
        // 创建映射器
        HandlerMapping handlerMapping = new HandlerMapping(scanner);
        // 创建异常处理扫描器
        ObjectScanner errScanner = new ObjectScanner(errBasePackage, dependencyInstances, ErrApi.class);
        // 创建异常处理映射器
        ErrHandlerMapping errHandlerMapping = new ErrHandlerMapping(errScanner);
        // 创建分发器
        DispatcherServlet dispatcherServlet = new DispatcherServlet(handlerMapping, filters.toArray(new WebFilter[0]), errHandlerMapping);
        // 注册servlet
        Tomcat.addServlet(context, "dispatcherServlet", dispatcherServlet).setAsyncSupported(true);
        context.addServletMappingDecoded("/*", "dispatcherServlet");
        // 获取连接对象
        tomcat.getConnector().setPort(port);
        // 启动服务器
        try {
            tomcat.start();
        } catch (LifecycleException e) {
            throw new LioraInitException(e);
        }
        System.out.println("服务器启动成功，端口：" + port);
        // 等待服务器
        tomcat.getServer().await();
    }
}
