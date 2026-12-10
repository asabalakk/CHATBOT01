FROM eclipse-temurin:21-jdk-alpine
WORKDIR /app
COPY ChatBot.java .
RUN javac ChatBot.java
CMD ["java", "ChatBot"]
