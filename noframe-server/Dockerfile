FROM maven:3.10.2-eclipse-temurin-27 AS build
WORKDIR /app
COPY pom.xml .
COPY noframe-common/pom.xml noframe-common/
COPY noframe-media/pom.xml noframe-media/
COPY noframe-core/pom.xml noframe-core/
COPY noframe-content/pom.xml noframe-content/
COPY noframe-community/pom.xml noframe-community/
COPY noframe-agent/pom.xml noframe-agent/
COPY noframe-system/pom.xml noframe-system/
COPY noframe-bootstrap/pom.xml noframe-bootstrap/
RUN mvn -q -B -DskipTests dependency:go-offline
COPY noframe-common/src noframe-common/src
COPY noframe-media/src noframe-media/src
COPY noframe-core/src noframe-core/src
COPY noframe-content/src noframe-content/src
COPY noframe-community/src noframe-community/src
COPY noframe-agent/src noframe-agent/src
COPY noframe-system/src noframe-system/src
COPY noframe-bootstrap/src noframe-bootstrap/src
RUN mvn -q -B -DskipTests package

FROM eclipse-temurin:17-jre
# 数据备份面板需要在容器内调用 mysqldump / mysql
# fonts-noto-cjk：动态分享图（/api/v1/og/article/{slug}.png）用 Java2D 绘制中文，需要 CJK 字体
RUN set -eux; \
    apt-get update; \
    apt-get install -y --no-install-recommends mysql-client fonts-noto-cjk; \
    rm -rf /var/lib/apt/lists/*
WORKDIR /app
ENV TZ=Asia/Shanghai
COPY --from=build /app/noframe-bootstrap/target/noframe-server-*.jar app.jar
EXPOSE 8080 8090
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "app.jar", "--spring.profiles.active=prod"]
