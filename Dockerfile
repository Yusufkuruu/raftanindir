# 1) Arayüzü derle
FROM node:22-alpine AS arayuz
WORKDIR /k
COPY frontend/package*.json ./
RUN npm ci
COPY frontend/ ./
RUN npm run build

# 2) Arayüzü içine koyup sunucuyu derle
FROM maven:3.9-eclipse-temurin-21 AS sunucu
WORKDIR /k
COPY backend/pom.xml ./
RUN mvn -q -B dependency:go-offline
COPY backend/src ./src
COPY --from=arayuz /k/dist ./src/main/resources/static
RUN mvn -q -B -DskipTests package

# 3) Çalıştır
FROM eclipse-temurin:21-jre
RUN useradd -r raftan && mkdir -p /veri/yuklemeler && chown -R raftan /veri
WORKDIR /uygulama
COPY --from=sunucu /k/target/raftanindir.jar .
USER raftan
ENV FOTOGRAF_DIZINI=/veri/yuklemeler
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "raftanindir.jar"]
