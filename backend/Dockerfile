
FROM eclipse-temurin:21-jdk

WORKDIR /app

COPY lib/mysql-connector-j-26.10.0.jar /app/lib/mysql-connector.jar
COPY src/ /app/src/

RUN mkdir -p out && \
    javac --add-modules jdk.httpserver \
    -cp /app/lib/mysql-connector.jar \
    -d out /app/src/*.java

EXPOSE 1099 1100 8081

CMD ["java", "--add-modules", "jdk.httpserver", \
     "-cp", "out:lib/mysql-connector.jar", \
     "CollisionAlertServer"]
