FROM eclipse-temurin:21-jdk
WORKDIR /app
COPY src ./src
COPY WebContent ./WebContent
RUN javac -d out $(find src -name "*.java")
CMD ["java", "-cp", "out", "monlimar.SimpleLostAndFound"]
