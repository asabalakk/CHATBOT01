FROM eclipse-temurin:21-jdk-alpine
WORKDIR /app
COPY *.java .
RUN javac *.java
CMD ["java", "ChatBot"]
