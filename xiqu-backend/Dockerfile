# 构建阶段：Maven + JDK 17
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build

# 优先拷贝 pom.xml 以利用依赖缓存层
COPY pom.xml .
RUN mvn dependency:go-offline -B

COPY src ./src
RUN mvn package -DskipTests -B

# 运行阶段：仅 JRE，镜像更小
FROM eclipse-temurin:17-jre
WORKDIR /app

# 创建非 root 用户运行，提升安全性
RUN groupadd -r xiqu && useradd -r -g xiqu xiqu
COPY --from=build /build/target/xiqu-platform-*.jar app.jar
RUN chown -R xiqu:xiqu /app
USER xiqu

EXPOSE 8081

ENV JAVA_OPTS="-Xms512m -Xmx1024m"
ENV SPRING_PROFILES_ACTIVE=prod

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
