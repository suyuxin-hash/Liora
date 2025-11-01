package dev.liora.scanner;

import dev.liora.anno.Api;

import java.io.File;
import java.lang.annotation.Annotation;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.net.URISyntaxException;
import java.net.URL;
import java.util.*;

/**
 * 用于对所有的控制器映射进行扫描
 * ，会扫描基础目录以及子目录下所有带@ApiMapping注解的类
 */
public class ApiMappingScanner {

    private final String basePackage;
    private final Set<Object> dependencyInstances;
    private final Class<? extends Annotation> annoClass;

    public ApiMappingScanner(String basePackage, Set<Object> dependencyInstances, Class<? extends Annotation> annoClass) {
        this.basePackage = basePackage;
        // 包装为不可变集合
        this.dependencyInstances = Collections.unmodifiableSet(dependencyInstances);
        this.annoClass = annoClass;
    }

    public ApiMappingScanner(String basePackage, Class<? extends Annotation> annoClass) {
        this(basePackage, Collections.emptySet(), annoClass);
    }

    public ApiMappingScanner(String basePackage, Class<? extends Annotation> annoClass, Object... dependencyInstances) {
        this(basePackage, new HashSet<>(dependencyInstances.length, 1), annoClass);
    }

    /**
     * 扫描所有类并创建对象实例
     * @return 所有对象实例
     */
    public Set<Object> scanAndCreateInstance() {
        Set<Object> instances = new HashSet<>();
        Set<Class<?>> classes = scanClass();
        // 创建对象实例
        for (Class<?> aClass : classes) {
            // 获取构造方法
            Constructor<?>[] constructors = aClass.getConstructors();
            if (constructors.length != 1) {
                throw new RuntimeException("类" + aClass.getName() + "的构造方法数量不为1");
            }
            Constructor<?> constructor = constructors[0];
            // 获取所有的参数
            Class<?>[] parameterTypes = constructor.getParameterTypes();
            Object[] args = new Object[parameterTypes.length];
            // 填充依赖
            for (int i = 0; i < parameterTypes.length; i++) {
                for (Object dependencyInstance : dependencyInstances) {
                    if (parameterTypes[i].isAssignableFrom(dependencyInstance.getClass())) {
                        args[i] = dependencyInstance;
                        break;
                    }
                }
            }
            // 创建对象
            try {
                instances.add(constructor.newInstance(args));
            } catch (InstantiationException | IllegalAccessException | InvocationTargetException e) {
                throw new RuntimeException(e);
            }
        }
        return instances;
    }

    /**
     * 扫描所有类
     * @return 所有类
     */
    private Set<Class<?>> scanClass() {
        String basePackagePath = basePackage.replace('.', '/');
        URL resource = Thread.currentThread().getContextClassLoader().getResource(basePackagePath);
        if (resource == null) {
            throw new RuntimeException("未找到包路径: " + basePackage);
        }
        File basePath = null;
        try {
            basePath = new File(resource.toURI());
        } catch (URISyntaxException e) {
            throw new RuntimeException(e);
        }
        // 创建容器，扫描所有的类
        Set<Class<?>> classes = new HashSet<>();
        // 创建队列用于路径扫描
        Queue<File> queue = new LinkedList<>();
        File[] files = basePath.listFiles();
        if (files == null) {
            return classes;
        }
        for (File f : files) {
            queue.offer(f);
        }
        // 遍历所有的目录
        while (!queue.isEmpty()) {
            File f = queue.poll();
            if (f.isDirectory()) {
                File[] subFiles = f.listFiles();
                if (subFiles != null) {
                    for (File subFile : subFiles) {
                        queue.offer(subFile);
                    }
                }
            } else {
                if (f.getName().endsWith(".class")) {
                    // 获取文件名
                    String fileName = f.getAbsolutePath().substring(basePath.getAbsolutePath().length() + 1);
                    String fullClassName = basePackage + "." + fileName.replace(File.separator, ".");
                    // 去除最后的.class
                    fullClassName = fullClassName.substring(0, fullClassName.length() - 6);
                    // 创建字节码对象
                    try {
                        Class<?> clazz = Class.forName(fullClassName);
                        if (clazz.isAnnotationPresent(annoClass)) {
                            classes.add(clazz);
                        }
                    } catch (ClassNotFoundException e) {
                        throw new RuntimeException(e);
                    }
                }
            }
        }
        return classes;
    }
}
