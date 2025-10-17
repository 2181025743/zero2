# FastDFS 依赖说明

## 背景

FastDFS 是一个分布式文件存储系统。本项目原本依赖了一个自定义的 `fastdfs-spring-boot-starter`，该依赖不在公共 Maven 仓库中。

为了确保项目能够正常编译和运行，我们临时禁用了与 FastDFS 相关的代码。

## 被禁用的文件

以下文件已被重命名为 `.bak` 后缀，编译器不会处理它们：

### 1. 公共组件模块（psi-common）

- `src/main/java/com/zeroone/star/project/components/fastdfs/FastDfsClientComponent.java.bak`
- `src/main/java/com/zeroone/star/project/components/fastdfs/FastDfsFileInfo.java.bak`

### 2. 示例模块（psi-sample）

- `src/main/java/com/zeroone/star/sample/controller/FileController.java.bak`
- `src/test/java/com/zeroone/star/sample/ExcelTest.java.bak`

### 3. 依赖配置（psi-common/pom.xml）

```xml
<!-- 以下依赖已被注释 -->
<!--
<dependency>
    <groupId>com.zeroone.star</groupId>
    <artifactId>fastdfs-spring-boot-starter</artifactId>
</dependency>
-->
```

## 如何启用 FastDFS 功能

如果您需要使用 FastDFS 功能，请按以下步骤操作：

### 步骤 1：安装 FastDFS Starter

有两个选择：

**选项 A：使用公共版本**

```xml
<dependency>
    <groupId>io.github.bluemiaomiao</groupId>
    <artifactId>fastdfs-spring-boot-starter</artifactId>
    <version>最新版本</version>
</dependency>
```

**选项 B：使用自定义版本**

1. 获取 `fastdfs-spring-boot-starter` 的源码或 jar 包
2. 安装到本地 Maven 仓库：

```bash
mvn install:install-file \
  -Dfile=fastdfs-spring-boot-starter-1.0.0-SNAPSHOT.jar \
  -DgroupId=com.zeroone.star \
  -DartifactId=fastdfs-spring-boot-starter \
  -Dversion=1.0.0-SNAPSHOT \
  -Dpackaging=jar
```

### 步骤 2：恢复被禁用的文件

将所有 `.bak` 文件重命名回 `.java`：

```bash
# 恢复组件文件
cd psi-common/src/main/java/com/zeroone/star/project/components/fastdfs
mv FastDfsClientComponent.java.bak FastDfsClientComponent.java
mv FastDfsFileInfo.java.bak FastDfsFileInfo.java

# 恢复控制器文件
cd psi-sample/src/main/java/com/zeroone/star/sample/controller
mv FileController.java.bak FileController.java

# 恢复测试文件
cd psi-sample/src/test/java/com/zeroone/star/sample
mv ExcelTest.java.bak ExcelTest.java
```

### 步骤 3：取消注释依赖

编辑 `psi-common/pom.xml`，取消注释 FastDFS 依赖：

```xml
<dependency>
    <groupId>com.zeroone.star</groupId>
    <artifactId>fastdfs-spring-boot-starter</artifactId>
</dependency>
```

### 步骤 4：配置 FastDFS

在 Nacos 或 application.yaml 中配置 FastDFS 连接信息：

```yaml
fastdfs:
  charset: UTF-8
  connect-timeout: 5
  network-timeout: 30
  http-secret-key: FastDFS1234567890
  http-anti-steal-token: true
  connection-pool-max-idle: 20
  connection-pool-max-total: 20
  connection-pool-min-idle: 2
  nginx-servers: 你的FastDFS服务器:8888
  tracker-servers: 你的FastDFS服务器:22122
```

### 步骤 5：重新编译

```bash
mvn clean install
```

## 注意事项

1. 如果不需要使用文件上传下载功能，可以保持当前状态
2. 系统的其他功能不受影响，可以正常使用
3. 如果使用其他文件存储方案（如阿里云 OSS、MinIO 等），可以参考被禁用的代码实现类似的功能

## 联系方式

如有问题，请联系项目维护团队。
