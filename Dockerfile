FROM eclipse-temurin:21-jdk
WORKDIR /app
COPY src ./src
COPY WebContent ./WebContent
RUN javac --add-modules jdk.httpserver -d out $(find src -name "*.java")
EXPOSE 10000
CMD ["java", "--add-modules", "jdk.httpserver", "-cp", "out", "monlimar.SimpleLostAndFound"]
