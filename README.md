# Liora 框架详解

## 简介
Liora 是一个轻量级 Java Web 框架，专为教学和学习设计，基于 **Tomcat 容器** 和 **Reactor 响应式编程** 实现。框架核心功能包括请求处理、路由映射、参数绑定等 Web 基础功能，适合用于理解 Web 框架原理。

>  注意：Liora 仅用于学习和研究，不推荐用于生产环境，因为缺少生产级的稳定性、安全性和性能优化保障。

### 核心组件组成
- **注解驱动开发：** 通过 @Api、@ApiMapping 等注解实现路由配置，简化开发流程
- **响应式编程支持：** 基于 Reactor 库实现异步非阻塞处理，方法返回值需为 Mono 类型
- **请求处理链：** 通过 WebFilter 接口实现过滤器机制，支持请求前置 / 后置处理
- **参数绑定：** 支持路径参数、请求体（JSON）、Servlet 原生对象等多种参数绑定方式
- **依赖注入：** 提供简单的构造方法注入功能，支持控制器依赖外部服务实例

### 技术栈构成
Apache Tomcat（嵌入式）、Reactor、Alibaba Fastjson2、Servlet规范



## 学习价值与知识点

通过研究 Liora 框架可掌握以下核心知识点：
### Web 框架底层原理
- 请求分发流程：从 Tomcat 接收请求到 Servlet 处理的完整链路
- 路由映射实现：URL 与方法的匹配逻辑及注解解析过程
- 过滤器链设计：责任链模式在请求处理中的应用
### Java 反射与注解应用
- 运行时注解解析（@ApiMapping、@Param 等注解的处理）
- 反射调用方法（HandlerMethod 中的方法调用逻辑）
- 类路径扫描（ApiMappingScanner 的包扫描实现）
### 响应式编程基础
- Reactor 库的 Mono 类型使用
- 异步处理流程设计
- 非阻塞 IO 模型入门



## 适合学习的人群

1. Java 初学者：了解 Web 框架的基本工作原理，建立对 MVC 模式的认知
2. 在校学生：作为课程设计参考，理解框架设计的核心思想
3. 初级后端开发：希望深入了解主流框架（如 Spring MVC）底层原理的开发者
4. 框架爱好者：想动手实现简易框架，提升代码设计能力的技术爱好者
5. 培训机构学员：作为学习主流框架前的铺垫，降低直接学习复杂框架的难度



## 学习建议

### 阅读源码路径

1. 从 `LioraServer` 启动类入手，理解服务器初始化流程
2. 跟踪 `DispatcherServlet`，看请求如何接收和分发
3. 分析 `HandlerMapping` 的路由匹配逻辑
4. 研究 `HandlerMethod` 的参数绑定和方法调用过程

### 实践练习

- 尝试添加新的注解（如 `@PathVariable`）
- 扩展参数绑定类型（支持日期类型等）
- 实现简单异常处理机制
- 增加请求日志打印功能

### 对比学习

- 与 Spring MVC 对比核心组件设计
- 分析响应式处理与传统同步处理的区别
- 思考如何将框架扩展为生产级



## 核心注解
### @Api
- 作用：标识类可以被框架扫描
- 适用范围：类

示例：
```java
@Api
public class UserController {
    // ...
}
```

### @ApiMapping
- 作用：标注在类或方法上，用于设置请求路径和请求方法
- 适用范围：类、方法
- 属性： 
  - value()：请求路径（必须以 / 开头，结尾不能有 /，默认为空字符串）
  - method()：请求方法（表示所有方法，其余为大写，如 GET、POST 等，默认为）

示例：
```java
@Api
@ApiMapping(value = "/user", method = "GET")
public class UserController {
    @ApiMapping(value = "/info", method = "GET")
    public Mono<String> getUserInfo() {
        // ...
    }
}
```

### @Param
- 作用：用于绑定请求参数
- 适用范围：方法参数
- 属性：
  - value()：参数名 

示例：
```java
@ApiMapping(value = "/detail", method = "GET")
public Mono<String> getUserDetail(@Param("id") Long userId) {
    // ...
}
```

### @Body
- 作用：用于绑定请求体参数（适用于 JSON 格式）
- 适用范围：方法参数

示例：
```java
@ApiMapping(value = "/create", method = "POST")
public Mono<User> createUser(@Body User user) {
    // ...
}
```

### @RespMeta
- 作用：设置响应元信息
- 适用范围：方法
- 属性:
  - status()：响应状态码（默认为 200）
  - contentType()：响应内容类型（默认为 "text/html;charset=utf-8"）

示例:
```java
@RespMeta(status = 201, contentType = "application/json;charset=utf-8")
@ApiMapping(value = "/save", method = "POST")
public Mono<User> saveUser() {
    // ...
}
```

## 启动服务器
### 基本启动
```java
public class Application {
    public static void main(String[] args) {
        // 指定基础包路径
        new LioraServer("dev.liora.demo")
            .start(8080); // 启动服务器，端口8080
    }
}
```

### 自定义配置
```java
public class Application {
    public static void main(String[] args) {
        new LioraServer("dev.liora.demo")
            .addFilter(new LogFilter()) // 添加过滤器
            .addDependency(new UserService()) // 添加依赖实例
            .start(8080);
    }
}
```

## 过滤器
### 自定义过滤器
实现WebFilter接口：
```java
public class LogFilter implements WebFilter {
    @Override
    public Mono<String> filter(WebFilterChain chain) {
        // 前置处理
        System.out.println("请求路径：" + chain.getRequest().getRequestURI());
        
        // 继续执行过滤器链
        return chain.doFilter()
            .doFinally(signal -> {
                // 后置处理
                System.out.println("请求处理完成");
            });
    }
}
```
### 注册过滤器
通过LioraServer的addFilter方法注册过滤器：
```java
new LioraServer("dev.liora.demo")
    .addFilter(new LogFilter())
    .addFilter(new AuthFilter())
    .start(8080);
```

## 参数绑定
框架支持多种参数绑定方式：
1. 基础类型参数：通过@Param注解绑定
```java
public Mono<String> getUser(@Param("id") Long id, @Param("name") String name) {
    // ...
}
```
2. 对象参数：自动绑定请求参数到对象属性
```java
public Mono<String> queryUser(UserQuery query) {
    // ...
}
```
3. 请求体参数：通过@Body注解绑定 JSON 请求体
```java
public Mono<String> createUser(@Body User user) {
    // ...
}
```
4. Servlet 原生对象：直接注入HttpServletRequest、HttpSession、Cookie[]等对象
```java
public Mono<String> getSession(HttpSession session) {
    // ...
}
```

## 响应处理
1. 默认响应：
   - 返回字符串：默认Content-Type为text/html;charset=utf-8
   - 返回对象：默认Content-Type为application/json;charset=utf-8，自动序列化为 JSON
2. 自定义响应：通过@RespMeta注解自定义响应状态码和内容类型

## 依赖注入
框架支持简单的依赖注入，通过LioraServer的addDependency方法添加依赖实例，框架会在创建控制器实例时自动注入构造方法参数：
```java
// 服务类
public class UserService {
    // ...
}

// 控制器
@Api
public class UserController {
    private final UserService userService;
    
    // 构造方法注入
    public UserController(UserService userService) {
        this.userService = userService;
    }
}

// 启动类
public class Application {
    public static void main(String[] args) {
        new LioraServer("dev.liora.demo")
            .addDependency(new UserService()) // 注册依赖
            .start(8080);
    }
}
```

## 路径映射规则
1. 类上的@ApiMapping和方法上的@ApiMapping的value会进行拼接
2. 路径必须以/开头，结尾不能有/
3. 空路径默认映射到/
4. 路径冲突会抛出IllegalArgumentException
示例:
```java
@Api
@ApiMapping(value = "/user")
public class UserController {
    @ApiMapping(value = "/info") // 完整路径：/user/info
    public Mono<String> info() { ... }
    
    @ApiMapping(value = "") // 完整路径：/user
    public Mono<String> index() { ... }
}
```