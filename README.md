# Liora 框架深度解析：从设计到实现的全方位剖析

## 框架概述

Liora 是一款专为 Java Web 框架学习设计的轻量级教学框架，其核心目标是通过简化的实现展示 Web 框架的底层工作原理。与生产级框架（如 Spring MVC）相比，Liora 剥离了复杂的企业级特性，保留了 Web 开发的核心流程，使学习者能够清晰理解从请求接收、路由匹配到响应处理的完整链路。

框架基于嵌入式 Tomcat 容器运行，采用 Reactor 实现响应式编程模型，整合 Fastjson2 处理 JSON 序列化，完全遵循 Servlet 规范，为学习主流框架奠定基础。

## 核心架构设计

### 核心流程解析

1. **启动流程**：
   - 通过 `LioraServer` 初始化嵌入式 Tomcat
   - 扫描指定包路径下的控制器和异常处理器
   - 注册 `DispatcherServlet` 处理所有请求
   - 初始化过滤器链和依赖注入容器

2. **请求处理流程**：
   - Tomcat 接收请求并转发至 `DispatcherServlet`
   - 开启异步处理模式（支持响应式编程）
   - 构建过滤器链并依次执行
   - 通过 `HandlerMapping` 匹配对应的控制器方法
   - 执行参数绑定并调用目标方法
   - 处理返回结果并转换为响应格式
   - 异常发生时通过 `ErrHandlerMapping` 匹配异常处理器

## 核心组件详解

### 1. 注解系统

Liora 采用注解驱动开发模式，核心注解及其实现逻辑如下：

#### @Api
- **作用**：标记类为控制器，使其能被框架扫描
- **实现原理**：在 `ObjectScanner` 中通过 `clazz.isAnnotationPresent(Api.class)` 判断
- **扫描流程**：
  ```java
  // ObjectScanner 中的扫描逻辑
  if (clazz.isAnnotationPresent(annoClass)) {  // annoClass 为 Api.class
      classes.add(clazz);
  }
  ```

#### @ApiMapping
- **作用**：定义请求路径和 HTTP 方法映射
- **路径拼接规则**：类级别注解与方法级别注解的 value 进行字符串拼接
  ```java
  // HandlerMapping 中的路径拼接
  String classUri = classApiMapping != null? classApiMapping.value() : "";
  String allUri = classUri + apiMapping.value();
  allUri = allUri.isEmpty()? "/" : allUri;
  ```
- **请求方法匹配**：支持精确匹配（GET/POST 等）和通配符（*）匹配
  ```java
  // HandlerMapping 中的方法匹配逻辑
  if (methodUri.equals(uri) && (methodMethod.equals("*") || method.equals(methodMethod))) {
      return handlerMethod;
  }
  ```

#### 参数绑定注解
- **@Param**：绑定请求参数（Query String 或 Form Data）
  ```java
  // HandlerMethod 中的参数绑定
  Param param = parameter.getAnnotation(Param.class);
  String paramValue = request.getParameter(param.value());
  ```

- **@Body**：绑定 JSON 请求体
  ```java
  // 读取请求体并反序列化
  if (parameter.isAnnotationPresent(Body.class)) {
      StringBuilder json = new StringBuilder();
      try (BufferedReader reader = request.getReader()) {
          String line;
          while ((line = reader.readLine()) != null) {
              json.append(line);
          }
      }
      return JSON.parseObject(json.toString(), parameterType);
  }
  ```

#### 响应与异常注解
- **@RespMeta**：控制响应元信息（状态码、Content-Type 等）
  ```java
  // ResultUtil 中的响应处理
  response.setStatus(status);
  response.setContentType(contentType);
  ```

- **@ErrApi 与 @ErrMapping**：定义异常处理器
  ```java
  // ErrHandlerMapping 中的异常匹配
  Class<? extends Throwable> target = err.getClass();
  while (target != null) {
      if (handlers.containsKey(target)) {
          return handlers.get(target);
      }
      target = (Class<? extends Throwable>) target.getSuperclass();
  }
  ```

### 2. 扫描器（ObjectScanner）

负责扫描指定包下的类并实例化，是框架的"组件发现"核心。

#### 核心功能
- 递归扫描指定包路径下的所有类文件
- 根据注解筛选需要管理的组件（控制器、异常处理器）
- 自动实例化组件并注入构造方法依赖

#### 实现细节
```java
// 包路径转换为文件路径
String basePackagePath = basePackage.replace('.', '/');
URL resource = Thread.currentThread().getContextClassLoader().getResource(basePackagePath);

// 递归扫描类文件
Queue<File> queue = new LinkedList<>();
for (File f : files) queue.offer(f);
while (!queue.isEmpty()) {
    File f = queue.poll();
    if (f.isDirectory()) {
        for (File subFile : f.listFiles()) queue.offer(subFile);
    } else if (f.getName().endsWith(".class")) {
        // 解析类名并加载类
    }
}

// 实例化时注入依赖
Constructor<?> constructor = constructors[0];
Class<?>[] parameterTypes = constructor.getParameterTypes();
Object[] args = new Object[parameterTypes.length];
for (int i = 0; i < parameterTypes.length; i++) {
    for (Object dependency : dependencyInstances) {
        if (parameterTypes[i].isAssignableFrom(dependency.getClass())) {
            args[i] = dependency;
            break;
        }
    }
}
```

### 3. 路由映射（HandlerMapping）

实现 URL 与控制器方法的映射关系，是框架的"交通指挥中心"。

#### 核心功能
- 初始化时建立所有 URL 与方法的映射关系
- 请求时根据 URL 和 HTTP 方法匹配对应的处理器方法
- 检测路径冲突并抛出异常

#### 实现细节
```java
// 初始化映射关系
Set<HandlerMethod> handlerMethods = new HashSet<>();
instances.forEach(instance -> {
    // 处理类级别 @ApiMapping
    // 处理方法级别 @ApiMapping
    // 拼接路径并创建 HandlerMethod
});

// 路径冲突检测
Set<String> pathSet = new HashSet<>();
if (pathSet.contains(allUri)) {
    throw new IllegalArgumentException("路径冲突:" + allUri);
} else {
    pathSet.add(allUri);
}
```

### 4. 过滤器链（WebFilterChain）

基于责任链模式实现请求的前置/后置处理，支持灵活扩展。

#### 执行流程
```java
// WebFilterChain 中的链式调用
public Mono<String> doFilter() {
    if (index < filters.length) {
        return filters[index++].filter(this);
    }
    return Mono.empty();
}

// 过滤器示例（LogFilter）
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
```

#### 过滤器链组成
- 用户自定义过滤器：通过 `LioraServer.addFilter()` 添加
- 内置处理器过滤器：`HandlerWebFilter` 负责最终的请求处理

### 5. 参数绑定（HandlerMethod）

实现多种类型的参数解析与绑定，是框架的"数据转换器"。

#### 支持的参数类型
1. Servlet 原生对象：`HttpServletRequest`、`HttpSession`、`Cookie[]` 等
   ```java
   if (parameterType.isAssignableFrom(HttpServletRequest.class)) {
       return request;
   }
   if (parameterType.isAssignableFrom(HttpSession.class)) {
       return request.getSession();
   }
   ```

2. 基础类型及其包装类：通过 `@Param` 绑定
   ```java
   if (Integer.class == parameterType) {
       return Integer.parseInt(paramValue);
   }
   if (Long.class == parameterType) {
       return Long.parseLong(paramValue);
   }
   // 其他基础类型...
   ```

3. 自定义对象：自动映射请求参数到对象属性
   ```java
   Map<String, String[]> parameterMap = request.getParameterMap();
   return JSON.parseObject(JSON.toJSONString(parameterMap), parameterType);
   ```

4. JSON 请求体：通过 `@Body` 注解绑定
   ```java
   return JSON.parseObject(json.toString(), parameterType);
   ```

### 6. 响应式处理

基于 Reactor 的 Mono 实现异步非阻塞处理，是框架的"异步引擎"。

#### 核心实现
- 所有控制器方法必须返回 `Mono` 类型
- 使用 Tomcat 的异步 Servlet 支持
  ```java
  // DispatcherServlet 中的异步处理
  AsyncContext asyncContext = req.startAsync();
  chain.doFilter()
      .doFinally(signalType -> asyncContext.complete())
      .subscribe(...);
  ```

- 异常处理的响应式支持
  ```java
  // 异常处理链
  .onErrorResume(err -> {
      ErrHandlerMethod errHandlerMethod = errHandlerMapping.mapping(err);
      if (errHandlerMethod == null) {
          return Mono.error(err);
      }
      return errHandlerMethod.invoke(err, resp);
  })
  ```

### 7. 异常处理机制

通过异常处理器实现统一的异常处理策略，是框架的"安全网"。

#### 工作流程
1. 异常发生时，通过 `onErrorResume` 捕获异常
2. `ErrHandlerMapping` 匹配最合适的异常处理器
3. 调用异常处理器方法并返回处理结果
4. 异常处理器方法必须返回 `Mono` 类型

```java
// ErrHandlerMethod 中的异常处理调用
public Mono<String> invoke(Throwable err, HttpServletResponse response) {
    Object result = handlerMethod.invoke(instance, err);
    if (result instanceof Mono) {
        Mono<?> mono = (Mono<?>) result;
        return mono.map(resu -> {
            RespMeta respMeta = handlerMethod.getAnnotation(RespMeta.class);
            return ResultUtil.handle(respMeta, response, resu);
        });
    } else {
        return Mono.error(new LioraException("must return mono"));
    }
}
```

### 8. 依赖注入

提供简单的构造方法注入功能，支持控制器依赖外部服务。

#### 实现原理
- 通过 `LioraServer.addDependency()` 注册依赖实例
- 扫描器在实例化控制器时自动匹配并注入依赖
  ```java
  // ObjectScanner 中的依赖注入
  for (int i = 0; i < parameterTypes.length; i++) {
      for (Object dependencyInstance : dependencyInstances) {
          if (parameterTypes[i].isAssignableFrom(dependencyInstance.getClass())) {
              args[i] = dependencyInstance;
              break;
          }
      }
  }
  ```

## 技术栈深度解析

### 1. 嵌入式 Tomcat

Liora 使用嵌入式 Tomcat 作为 Web 容器，避免了传统的 WAR 包部署方式，简化了开发和运行流程。

```java
// LioraServer 中的 Tomcat 初始化
this.tomcat = new Tomcat();
this.context = tomcat.addContext("", null);
Tomcat.addServlet(context, "dispatcherServlet", dispatcherServlet)
    .setAsyncSupported(true);
context.addServletMappingDecoded("/*", "dispatcherServlet");
tomcat.getConnector().setPort(port);
tomcat.start();
```

关键配置：
- `setAsyncSupported(true)`：启用异步支持，配合响应式编程
- `addServletMappingDecoded("/*", ...)`：映射所有请求到 DispatcherServlet

### 2. Reactor 响应式编程

Reactor 提供了 Mono 类型支持异步处理，Liora 利用其实现非阻塞请求处理。

核心应用场景：
- 过滤器链的异步执行
- 控制器方法的异步返回
- 异常处理的链式调用
- 最终响应的订阅处理

```java
// 典型的响应式处理链
chain.doFilter()
    .onErrorResume(err -> { ... })  // 异常处理
    .doFinally(signalType -> { ... })  // 最终操作
    .subscribe(  // 订阅结果
        result -> { ... },  // 正常处理
        err -> { ... }  // 错误处理
    );
```

### 3. Fastjson2 JSON 处理

Fastjson2 负责请求体解析和响应结果序列化：

```java
// 请求体解析
JSON.parseObject(json.toString(), parameterType);

// 响应结果序列化
JSON.toJSONString(result);
```

## 启动与配置详解

### 基本启动流程

```java
public static void main(String[] args) {
    new LioraServer("dev.liora.demo")  // 指定基础包路径
        .start(8080);  // 启动服务器
}
```

内部流程：
1. 初始化 Tomcat 和上下文
2. 创建组件扫描器（`ObjectScanner`）
3. 初始化路由映射器（`HandlerMapping`）
4. 初始化异常处理器映射器（`ErrHandlerMapping`）
5. 注册 `DispatcherServlet` 并映射所有请求
6. 启动 Tomcat 服务器并监听指定端口

### 高级配置选项

1. **添加过滤器**：
   ```java
   new LioraServer("dev.liora.demo")
       .addFilter(new LogFilter())
       .addFilter(new AuthFilter())
   ```

2. **注册依赖**：
   ```java
   new LioraServer("dev.liora.demo")
       .addDependency(new UserService())
       .addDependency(new OrderRepository())
   ```

3. **分离 API 和异常处理器包路径**：
   ```java
   new LioraServer("dev.liora.controller", "dev.liora.exception")
       .start(8080);
   ```

## 实践案例：构建完整接口

### 1. 定义实体类

```java
public class User {
    private Long id;
    private String name;
    private Integer age;
    
    // getter 和 setter 省略
}
```

### 2. 实现服务层

```java
public class UserService {
    private Map<Long, User> userMap = new ConcurrentHashMap<>();
    private Long nextId = 1L;
    
    public Mono<User> getUserById(Long id) {
        return Mono.justOrEmpty(userMap.get(id));
    }
    
    public Mono<User> createUser(User user) {
        user.setId(nextId++);
        userMap.put(user.getId(), user);
        return Mono.just(user);
    }
}
```

### 3. 实现控制器

```java
@Api
@ApiMapping(value = "/users")
public class UserController {
    private final UserService userService;
    
    // 依赖注入
    public UserController(UserService userService) {
        this.userService = userService;
    }
    
    
    @ApiMapping(value = "", method = "POST")
    @RespMeta(status = 201, contentType = "application/json;charset=utf-8")
    public Mono<User> createUser(@Body User user) {
        return userService.createUser(user);
    }
}
```

### 4. 实现异常处理器

```java
@ErrApi
public class UserExceptionHandler {
    @ErrMapping(UserNotFoundException.class)
    @RespMeta(status = 404, contentType = "application/json;charset=utf-8")
    public Mono<Map<String, Object>> handleUserNotFound(UserNotFoundException e) {
        Map<String, Object> result = new HashMap<>();
        result.put("code", 404);
        result.put("message", e.getMessage());
        return Mono.just(result);
    }
}
```

### 5. 启动类

```java
public class Application {
    public static void main(String[] args) {
        new LioraServer("dev.liora.demo")
            .addDependency(new UserService())
            .addFilter(new LogFilter())
            .start(8080);
    }
}
```

## 框架扩展与学习练习

### 推荐扩展功能

1. **实现路径参数（@PathVariable）**：
   - 设计 `@PathVariable` 注解
   - 修改路由匹配逻辑支持路径变量（如 `/users/{id}`）
   - 在 `HandlerMethod` 中添加路径参数解析

2. **添加请求日志功能**：
   - 实现日志过滤器记录请求详情
   - 包括请求路径、方法、参数、处理时间等信息

3. **支持日期类型参数绑定**：
   - 在 `HandlerMethod` 的参数解析中添加日期类型处理
   - 支持自定义日期格式

4. **实现拦截器机制**：
   - 设计 `Interceptor` 接口
   - 在请求处理前后添加拦截逻辑
   - 支持拦截器排序

### 与 Spring MVC 对比学习

| 组件     | Liora               | Spring MVC                            |
| -------- | ------------------- | ------------------------------------- |
| 核心入口 | `DispatcherServlet` | `DispatcherServlet`                   |
| 路由映射 | `HandlerMapping`    | `RequestMappingHandlerMapping`        |
| 参数绑定 | 基础实现            | 支持多种类型转换器                    |
| 响应处理 | `ResultUtil`        | `HandlerAdapter` + `MessageConverter` |
| 依赖注入 | 简单构造方法注入    | 完整的 IoC 容器                       |
| 异步支持 | Reactor Mono        | 支持多种异步类型                      |
| 扩展机制 | 过滤器              | 拦截器、AOP 等                        |

通过对比可以更好地理解主流框架的设计思想和实现细节，为深入学习 Spring 家族框架打下基础。

## 总结

Liora 框架通过精简而完整的实现，展示了 Web 框架的核心工作原理。其设计注重教学性，保留了必要的功能组件，同时去除了生产级框架的复杂特性，使学习者能够聚焦于核心流程和设计思想。

通过学习 Liora，开发者可以深入理解：
- 注解与反射在框架设计中的应用
- 路由匹配的实现原理
- 过滤器链与责任链模式
- 响应式编程在 Web 开发中的应用
- 依赖注入的基本实现

这些知识对于理解任何现代 Java Web 框架都具有重要意义，是从"会用框架"到"理解框架"的关键一步。