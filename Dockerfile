# syntax=docker/dockerfile:1

# =============================================================
# Etapa 1 - build: compila o projeto com Maven e JDK 21
# =============================================================
FROM maven:3.9-eclipse-temurin-21 AS build

WORKDIR /build

# Copia primeiro apenas o pom.xml para aproveitar o cache de dependencias:
# enquanto o pom nao mudar, esta camada nao e reconstruida.
COPY pom.xml .
RUN mvn -B -q dependency:go-offline

# Copia o codigo-fonte e gera o jar executavel. Os testes nao fazem parte da
# imagem: eles rodam com `./mvnw test` (H2 em memoria).
COPY src ./src
RUN mvn -B -q clean package -Dmaven.test.skip=true

# =============================================================
# Etapa 2 - runtime: imagem enxuta apenas com o JRE 21
# =============================================================
FROM eclipse-temurin:21-jre-alpine

# curl e usado pelo healthcheck do docker compose.
RUN apk add --no-cache curl \
	&& addgroup -S eventif \
	&& adduser -S -G eventif eventif

WORKDIR /app

COPY --from=build --chown=eventif:eventif /build/target/eventif-*.jar /app/app.jar

# A aplicacao nao roda como root.
USER eventif

EXPOSE 8080

# Permite ajustar a JVM sem reconstruir a imagem (ex.: JAVA_OPTS=-Xmx256m).
# O exec garante que o Java receba os sinais de parada do Docker.
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
