# 构建阶段
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
COPY settings.xml .
# 先下载依赖，利用 Docker 缓存层（用阿里云镜像，国内直连 Maven Central 经常超时）
RUN mvn -s settings.xml -q dependency:go-offline -DskipTests
COPY src ./src
RUN mvn -s settings.xml -q package -DskipTests

# 运行阶段（只留 JRE，镜像更小）
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
