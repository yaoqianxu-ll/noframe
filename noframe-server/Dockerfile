FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -q -DskipTests dependency:go-offline
COPY src ./src
RUN mvn -q -DskipTests package

FROM eclipse-temurin:17-jre
# 数据备份面板需要在容器内调用 mysqldump / mysql
RUN set -eux; \
    apt-get update; \
    apt-get install -y --no-install-recommends mysql-client-8.0; \
    rm -rf /var/lib/apt/lists/*
WORKDIR /app
ENV TZ=Asia/Shanghai
COPY --from=build /app/target/noframe-server-*.jar app.jar
EXPOSE 8080 8090
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "app.jar", "--spring.profiles.active=prod"]
