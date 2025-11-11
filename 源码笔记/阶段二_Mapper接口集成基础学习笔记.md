# 阶段二：Mapper接口集成基础学习笔记

## 学习目标
理解Mapper接口的基本集成机制，掌握Mapper接口代理创建的核心原理。

## 1. MapperFactoryBean

### 1.1 类概述
`MapperFactoryBean`是MyBatis-Spring框架中用于创建Mapper接口代理实例的工厂Bean。它实现了Spring的`FactoryBean`接口，使得Mapper接口可以像普通Bean一样被Spring容器管理。

### 1.2 核心功能
- **接口注册**：将Mapper接口注册到MyBatis配置中
- **代理创建**：通过SqlSession.getMapper()创建接口代理
- **依赖注入**：继承SqlSessionDaoSupport获得SqlSession支持

### 1.3 设计模式
- **FactoryBean模式**：控制Mapper接口代理对象的创建过程
- **模板方法模式**：继承SqlSessionDaoSupport，复用其功能

### 1.4 关键属性
- `mapperInterface`：Mapper接口类型
- `addToConfig`：是否将Mapper添加到MyBatis配置中

### 1.5 核心方法
- `checkDaoConfig()`：检查DAO配置，在Bean初始化时调用，确保Mapper接口已注册到MyBatis配置中
- `getObject()`：获取Mapper接口的代理实例，通过SqlSession的getMapper方法创建
- `setMapperInterface()`：设置Mapper接口类

### 1.6 工作流程
1. 通过构造函数或setMapperInterface方法设置Mapper接口类型
2. 在checkDaoConfig方法中验证配置并注册Mapper接口到MyBatis配置中
3. 通过getObject方法创建Mapper接口的代理实例
4. 代理实例通过SqlSession.getMapper()方法创建

### 1.7 与SqlSessionDaoSupport的关系
MapperFactoryBean继承自SqlSessionDaoSupport，复用了其提供的SqlSession支持功能：
- 通过setSqlSessionFactory方法设置SqlSessionFactory创建了SqlSessionTemplate
- 通过getSqlSession方法获取SqlSession
- 通过SqlSession的getMapper方法创建Mapper接口代理

## 2. MapperScannerConfigurer

### 2.1 类概述
`MapperScannerConfigurer`是BeanDefinitionRegistryPostProcessor实现，用于自动扫描指定包下的Mapper接口，并将它们注册为Spring Bean。

### 2.2 核心功能
- **自动扫描**：递归扫描指定包下的Mapper接口
- **Bean注册**：将扫描到的Mapper接口注册为MapperFactoryBean
- **配置支持**：支持通过注解或标记接口过滤Mapper接口

### 2.3 设计模式
- **观察者模式**：实现BeanDefinitionRegistryPostProcessor接口
- **工厂模式**：创建MapperFactoryBean实例

### 2.4 关键属性
- `basePackage`：要扫描的基础包路径
- `annotationClass`：要扫描的注解类型
- `markerInterface`：标记接口
- `sqlSessionFactoryBeanName`：SqlSessionFactory的Bean名称

### 2.5 核心方法
- `postProcessBeanDefinitionRegistry()`：处理Bean定义注册的后置处理器方法，执行实际的Mapper接口扫描和注册
- `processPropertyPlaceHolders()`：处理属性占位符
- `setBasePackage()`：设置要扫描的基础包路径

### 2.6 工作流程
1. 在Spring容器启动时，postProcessBeanDefinitionRegistry方法被调用
2. 如果需要处理属性占位符，则先调用processPropertyPlaceHolders方法
3. 创建ClassPathMapperScanner实例
4. 设置扫描器的各种属性（注解类型、标记接口等）
5. 注册过滤器
6. 执行扫描操作
7. 处理扫描到的Bean定义，将它们转换为MapperFactoryBean

### 2.7 历史演进
- 1.0.1版本：实现BeanFactoryPostProcessor接口
- 1.0.2版本：改为实现BeanDefinitionRegistryPostProcessor接口，解决SPR-8269问题

## 学习总结

阶段二主要学习了Mapper接口集成的基础知识，这两个类是实现Mapper接口自动注入的核心：

1. **MapperFactoryBean**作为工厂Bean，负责创建Mapper接口的代理实例。它继承自SqlSessionDaoSupport，复用了其提供的SqlSession支持功能，通过FactoryBean模式控制Mapper接口代理对象的创建过程。

2. **MapperScannerConfigurer**作为Bean定义注册的后置处理器，负责自动扫描指定包下的Mapper接口，并将它们注册为Spring Bean。它通过ClassPathMapperScanner执行实际的扫描工作。

这两个类构成了Mapper接口集成的基础，理解它们的实现原理对于掌握整个Mapper接口自动注入机制至关重要。在学习过程中，重点关注了它们的设计模式应用、核心功能实现以及与Spring框架的集成方式。