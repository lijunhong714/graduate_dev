FROM bellsoft/liberica-openjdk-alpine:17
RUN apk add --no-cache tzdata && \
    cp /usr/share/zoneinfo/Asia/Shanghai /etc/localtime && \
    echo "Asia/Shanghai" > /etc/timezone
WORKDIR /app

# 精确匹配你的文件名
COPY web-1.0-SNAPSHOT.jar app.jar

# 创建日志目录并设置权限
RUN mkdir -p /app/logs && chmod 755 /app/logs

# 声明日志卷，方便宿主机挂载
VOLUME ["/app/logs"]

EXPOSE 8080

ENTRYPOINT ["java", \
    "-Dfile.encoding=UTF-8", \
    "-Xms512m", \
    "-Xmx2g", \
    "-XX:+UseG1GC", \
    "-jar", \
    "app.jar", \
    "--spring.profiles.active=prod"]
