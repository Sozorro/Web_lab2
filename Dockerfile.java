FROM eclipse-temurin:17-jdk
WORKDIR /app

COPY java/ ./java/
COPY jar/ ./jar/

RUN mkdir java_class && javac -cp "jar/*" java/FastCGIServer.java -d java_class

EXPOSE 9000
CMD ["java", "-DFCGI_PORT=9000", "-cp", "java_class:jar/*", "FastCGIServer"]