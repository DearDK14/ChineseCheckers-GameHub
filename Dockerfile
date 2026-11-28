# syntax=docker/dockerfile:1

FROM eclipse-temurin:25-jdk AS builder
WORKDIR /build

COPY server/ server/
COPY network/ network/
COPY model/ model/

RUN mkdir -p /build/out && \
    javac -d /build/out \
      server/*.java \
      server/authentication/*.java \
      server/lobby/*.java \
      server/rooms/*.java \
      server/games/*.java \
      server/games/chinesecheckers/*.java \
      server/stats/*.java \
      network/*.java \
      model/*.java && \
    printf "Main-Class: server.GameServer\n" > /build/manifest.txt && \
    jar cfm /build/gamehub-server.jar /build/manifest.txt -C /build/out server -C /build/out network -C /build/out model

FROM eclipse-temurin:25-jre
WORKDIR /app

COPY --from=builder /build/gamehub-server.jar /app/gamehub-server.jar
RUN mkdir -p /app/data

ENV GAMEHUB_PORT=6000
ENV GAMEHUB_DATA_DIR=/app/data

VOLUME ["/app/data"]
EXPOSE 6000

CMD ["java", "-jar", "/app/gamehub-server.jar"]
