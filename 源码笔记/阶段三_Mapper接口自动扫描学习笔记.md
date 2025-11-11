# 阶段三：Mapper接口自动扫描学习笔记

## 一、概述

本阶段主要学习MyBatis-Spring框架中的Mapper接口自动扫描机制，这是框架的重要组成部分。通过使用`@MapperScan`注解或XML配置方式，可以自动扫描指定包路径下的Mapper接口，并将其注册为Spring容器中的Bean，大大简化了Mapper接口的配置工作。

涉及的主要组件包括：
1. `@MapperScan`注解 - Java配置方式的Mapper扫描注解
2. `@MapperScans`注解 - `@MapperScan`注解的容器注解，支持重复注解
3. `MapperScannerRegistrar` - MapperScan注解的注册器，负责解析注解并注册Bean定义
4. `MapperScannerConfigurer` - Mapper 接口批量扫描注册的核心组件
5. `ClassPathMapperScanner` - 自定义类路径扫描器，具体执行扫描逻辑
6. `MapperScannerBeanDefinitionParser` - XML配置方式的Mapper扫描解析器

## 二、@MapperScan注解详解

### 1. 注解定义与基本属性

`@MapperScan`是一个用于注册MyBatis Mapper接口的注解，它通过`MapperScannerRegistrar`实现了与`MapperScannerConfigurer`相同的功能。

核心属性包括：

- `value()/basePackages()`：指定要扫描的基础包路径，可指定多个包
- `basePackageClasses()`：类型安全的替代方案，通过指定类来确定扫描包
- `annotationClass()`：指定扫描的注解类型，只注册包含特定注解的接口
- `markerInterface()`：指定父接口，只注册实现了特定接口的Mapper
- `sqlSessionTemplateRef()`：指定使用的SqlSessionTemplate bean名称
- `sqlSessionFactoryRef()`：指定使用的SqlSessionFactory bean名称
- `factoryBean()`：指定自定义的MapperFactoryBean类
- `lazyInitialization()`：是否启用懒加载初始化
- `defaultScope()`：指定默认作用域
- `processPropertyPlaceHolders()`：是否执行属性占位符处理
- `excludeFilters()`：指定排除过滤器

### 2. 注解特点

- 使用`@Import(MapperScannerRegistrar.class)`导入注册器
- 使用`@Repeatable(MapperScans.class)`支持重复注解
- 从2.0.4版本开始，如果没有指定包路径，则从声明该注解的类所在包开始扫描

### 3. 使用示例

```java
@Configuration
@MapperScan("org.mybatis.spring.sample.mapper")
public class AppConfig {
  // 配置其他Bean
}
```

## 三、@MapperScans注解详解

### 1. 注解定义与作用

`@MapperScans`是`@MapperScan`注解的容器注解，聚合了多个`@MapperScan`注解。它可以与Java 8的重复注解特性配合使用，允许在同一类上多次声明`@MapperScan`注解。

### 2. 特点

- 使用`@Import(MapperScannerRegistrar.RepeatingRegistrar.class)`导入重复注册器
- 包含一个`@MapperScan[] value()`数组属性

## 四、MapperScannerConfigurer详解

### 1. 类定义与作用

`MapperScannerConfigurer` 是 MyBatis-Spring 框架中用于批量扫描和注册 Mapper 接口的核心组件。它实现了 `BeanDefinitionRegistryPostProcessor` 接口，能够在 Spring 容器初始化阶段动态注册 Mapper 接口的 Bean 定义。

### 2. 核心功能

- **批量扫描**：自动扫描指定包路径下的 Mapper 接口。
- **动态注册**：将扫描到的 Mapper 接口注册为 Spring 容器中的 Bean。
- **灵活配置**：支持通过属性配置扫描规则和注册行为。

### 3. 核心属性

- **basePackage**：指定要扫描的基础包路径，支持多个包路径（逗号分隔）。
- **annotationClass**：指定扫描的注解类型，仅注册包含特定注解的接口。
- **markerInterface**：指定标记接口，仅注册实现了特定接口的 Mapper。
- **sqlSessionTemplateRef**：指定使用的 `SqlSessionTemplate` Bean 名称。
- **sqlSessionFactoryRef**：指定使用的 `SqlSessionFactory` Bean 名称。
- **nameGenerator**：自定义 Bean 名称生成器。
- **lazyInitialization**：是否启用懒加载初始化。
- **processPropertyPlaceHolders**：是否处理属性占位符。

### 4. 工作原理

1. **初始化阶段**：
   - 在 Spring 容器启动时，`MapperScannerConfigurer` 作为 `BeanDefinitionRegistryPostProcessor` 被调用。
   - 根据配置的 `basePackage` 和其他属性，初始化扫描规则。

2. **扫描阶段**：
   - 使用 `ClassPathMapperScanner` 扫描指定包路径下的接口。
   - 根据 `annotationClass` 和 `markerInterface` 过滤符合条件的接口。

3. **注册阶段**：
   - 为每个扫描到的 Mapper 接口创建 `MapperFactoryBean` 的 Bean 定义。
   - 设置 `MapperFactoryBean` 的构造函数参数和属性（如 `sqlSessionFactory` 或 `sqlSessionTemplate`）。
   - 将 Bean 定义注册到 Spring 容器中。

### 5. 使用示例

```java
@Configuration
public class MyBatisConfig {

    @Bean
    public MapperScannerConfigurer mapperScannerConfigurer() {
        MapperScannerConfigurer configurer = new MapperScannerConfigurer();
        configurer.setBasePackage("com.example.mapper");
        configurer.setSqlSessionFactoryBeanName("sqlSessionFactory");
        return configurer;
    }
}
```

### 6. 注意事项

- **包路径配置**：如果未指定 `basePackage`，则默认扫描 `MapperScannerConfigurer` 类所在包及其子包。
- **重复扫描**：避免重复扫描相同的包路径，否则会导致 Bean 重复注册。
- **懒加载**：启用 `lazyInitialization` 可以延迟 Mapper 接口的初始化，但可能影响首次调用的性能。

## 五、MapperScannerRegistrar详解

### 1. 类定义与作用

`MapperScannerRegistrar`是一个`ImportBeanDefinitionRegistrar`实现，用于通过注解配置MyBatis Mapper扫描。它允许通过@Component配置注册Bean，而实现`BeanDefinitionRegistryPostProcessor`则适用于XML配置。

### 2. 核心方法

#### registerBeanDefinitions方法

该方法是核心入口，负责解析`@MapperScan`注解并将相关信息注册为Bean定义：

1. 获取`@MapperScan`注解属性
2. 构建`MapperScannerConfigurer`的Bean定义
3. 设置各种属性值（如annotationClass、markerInterface等）
4. 处理基础包路径
5. 处理排除过滤器
6. 注册Bean定义到Spring容器

#### 属性处理逻辑

- 处理annotationClass、markerInterface等类型属性
- 处理nameGenerator、mapperFactoryBeanClass等类实例化属性
- 处理sqlSessionTemplateRef、sqlSessionFactoryRef等字符串引用属性
- 处理basePackages和basePackageClasses，如果未指定则使用默认包
- 处理excludeFilters，支持多种过滤类型（REGEX、ASPECTJ、ANNOTATION、ASSIGNABLE_TYPE、CUSTOM）

#### 内部类RepeatingRegistrar

专门处理`@MapperScans`注解，遍历其中的所有`@MapperScan`注解并逐一注册。

## 五、ClassPathMapperScanner详解

### 1. 类定义与继承关系

`ClassPathMapperScanner`继承自Spring的`ClassPathBeanDefinitionScanner`，专门用于注册Mapper接口。

### 2. 核心属性

- `addToConfig`：是否添加到MyBatis配置中
- `lazyInitialization`：是否启用懒加载初始化
- `sqlSessionFactory`：SqlSessionFactory实例
- `sqlSessionTemplate`：SqlSessionTemplate实例
- `annotationClass`：指定注解类过滤条件
- `markerInterface`：指定标记接口过滤条件
- `mapperFactoryBeanClass`：MapperFactoryBean类，默认为MapperFactoryBean.class

### 3. 核心方法

#### registerFilters方法

配置扫描过滤器：
1. 如果指定了annotationClass，则添加注解类型过滤器
2. 如果指定了markerInterface，则添加可赋值类型过滤器
3. 默认情况下接受所有接口
4. 排除package-info.java文件
5. 添加通过excludeFilters指定的排除过滤器

#### doScan方法

执行扫描操作：
1. 调用父类的doScan方法获取Bean定义
2. 如果没有找到Mapper接口，输出警告日志
3. 对找到的Bean定义进行后处理

#### processBeanDefinitions方法

处理Bean定义：
1. 为每个Mapper接口创建MapperFactoryBean
2. 设置构造函数参数为Mapper接口类型
3. 设置属性值（addToConfig、sqlSessionFactory、sqlSessionTemplate等）
4. 处理作用域和懒加载设置

#### isCandidateComponent方法

重写候选组件判断逻辑，只接受独立的接口类型。

## 六、MapperScannerBeanDefinitionParser详解

### 1. 类定义与作用

`MapperScannerBeanDefinitionParser`是处理XML配置中`<mybatis:scan>`元素的解析器，对应于注解方式的`@MapperScan`。

### 2. 支持的XML属性

- `base-package`：基础包路径
- `annotation`：注解类全限定名
- `marker-interface`：标记接口全限定名
- `template-ref`：SqlSessionTemplate引用
- `factory-ref`：SqlSessionFactory引用
- `mapper-factory-bean-class`：MapperFactoryBean类
- `lazy-initialization`：懒加载初始化
- `default-scope`：默认作用域
- `process-property-placeholders`：是否处理属性占位符
- `exclude-filter`：排除过滤器

### 3. 核心方法

#### parseInternal方法

解析XML元素：
1. 创建MapperScannerConfigurer的Bean定义
2. 解析各种属性并设置到Bean定义中
3. 处理注解类、标记接口等类型属性
4. 处理排除过滤器
5. 返回构建好的Bean定义

## 七、整体工作流程

### 1. 注解驱动流程

```
1. 在配置类上添加@MapperScan注解
2. Spring启动时通过@Import导入MapperScannerRegistrar
3. MapperScannerRegistrar解析@MapperScan注解属性
4. 注册MapperScannerConfigurer Bean定义
5. MapperScannerConfigurer在Bean工厂后处理阶段被调用
6. 创建ClassPathMapperScanner并执行扫描
7. 扫描指定包下的Mapper接口
8. 为每个Mapper接口创建MapperFactoryBean定义
9. 将MapperFactoryBean注册到Spring容器
```

### 2. XML配置流程

```
1. 在XML配置文件中添加<mybatis:scan>元素
2. Spring解析XML时调用MapperScannerBeanDefinitionParser
3. MapperScannerBeanDefinitionParser解析元素属性
4. 注册MapperScannerConfigurer Bean定义
5. 后续流程与注解驱动一致
```

## 八、设计模式与关键知识点

### 1. 设计模式应用

- **工厂模式**：MapperFactoryBean作为工厂创建Mapper代理对象
- **策略模式**：不同的扫描策略（注解、标记接口等）
- **适配器模式**：ClassPathMapperScanner适配Spring的扫描机制
- **建造者模式**：BeanDefinitionBuilder构建Bean定义

### 2. 关键技术点

- **Spring扩展机制**：ImportBeanDefinitionRegistrar、BeanDefinitionRegistry
- **类路径扫描**：利用Spring的ClassPathBeanDefinitionScanner
- **类型过滤**：AnnotationTypeFilter、AssignableTypeFilter等
- **Bean定义注册**：动态向Spring容器注册Bean定义
- **属性占位符处理**：支持配置中的占位符解析

### 3. 性能考虑

- 支持懒加载初始化，减少启动时开销
- 提供排除过滤器，避免扫描无关类
- 原生镜像支持，提高运行时性能

## 九、注意事项与最佳实践

### 1. 包扫描范围控制

合理设置basePackages，避免扫描范围过大影响启动速度。

### 2. 过滤器使用

使用annotationClass或markerInterface精确控制需要扫描的接口。

### 3. 多数据源支持

通过sqlSessionFactoryRef和sqlSessionTemplateRef指定不同数据源。

### 4. 自定义MapperFactoryBean

可以通过factoryBean属性指定自定义的MapperFactoryBean实现特殊需求。

## 十、总结

本阶段学习了MyBatis-Spring框架中的Mapper接口自动扫描机制，这一机制极大地简化了Mapper接口的配置工作。通过注解或XML配置方式，可以灵活地指定扫描路径、过滤条件等参数，框架会在启动时自动扫描符合条件的Mapper接口并注册为Spring Bean。

核心在于理解MapperScannerRegistrar如何解析注解信息并最终通过ClassPathMapperScanner完成实际的扫描工作，以及MapperFactoryBean如何为每个Mapper接口创建代理对象。这些组件协同工作，实现了MyBatis与Spring的无缝集成。