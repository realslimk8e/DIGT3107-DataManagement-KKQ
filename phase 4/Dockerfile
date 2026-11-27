FROM eclipse-temurin:21-jdk
WORKDIR /app

# MySQL JDBC driver (downloaded at build time, so no manual jar needed)
ADD https://repo1.maven.org/maven2/com/mysql/mysql-connector-j/8.4.0/mysql-connector-j-8.4.0.jar /app/lib/mysql-connector-j.jar

COPY src ./src
RUN mkdir out && javac -cp "lib/*" -d out src/*.java

CMD ["java", "-cp", "out:lib/*", "Main"]
