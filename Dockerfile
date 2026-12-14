FROM eclipse-temurin:21-jdk-alpine
RUN apk add --no-cache fontconfig ttf-dejavu
WORKDIR /app
COPY *.java ./
RUN javac *.java
CMD ["java", "ChatBot"]
