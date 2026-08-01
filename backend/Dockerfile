# 后端Dockerfile
#FROM azul/zulu-openjdk:25 AS builder
#
## 设置工作目录
#WORKDIR /app
#
## 复制Maven包装器和配置文件
#COPY mvnw .
#COPY .mvn .mvn
#COPY pom.xml .
#
## 复制源代码
#COPY src ./src
#
## 构建应用程序
#RUN chmod +x mvnw && ./mvnw clean package -DskipTests

# 运行阶段
FROM azul/zulu-openjdk:25

# 设置时区
ENV TZ=Asia/Shanghai
RUN ln -snf /usr/share/zoneinfo/$TZ /etc/localtime && echo $TZ > /etc/timezone

# 创建非root用户
RUN groupadd -r spring && useradd -r -g spring spring
USER spring:spring

# 设置工作目录
WORKDIR /app

# 从构建阶段复制jar文件
#COPY --from=builder /app/target/*.jar app.jar
COPY target/*.jar app.jar

# 创建必要的目录
RUN mkdir -p logs uploads

# 暴露端口
EXPOSE 8080

# 设置JVM参数
ENV JAVA_OPTS="-Xmx512m -Xms256m -XX:+UseG1GC -XX:+HeapDumpOnOutOfMemoryError -XX:HeapDumpPath=/app/logs -Djava.security.egd=file:/dev/./urandom"

# 启动应用程序
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar /app/app.jar"]

# 健康检查
HEALTHCHECK --interval=30s --timeout=3s --start-period=5s --retries=3 \
  CMD curl -f http://localhost:8080/api/actuator/health || exit 1