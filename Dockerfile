# ── Stage 1: Build ──────────────────────────────────────────────
FROM maven:3-eclipse-temurin-21 AS builder
WORKDIR /app

# Zależności Maven (warstwa cache – odświeżana tylko przy zmianie pom.xml)
COPY pom.xml ./
RUN mvn -B -q dependency:go-offline

# Kompilacja i pakowanie (lombok.config jest potrzebny podczas kompilacji)
COPY lombok.config ./
COPY src/ src/
RUN mvn -B -q package -DskipTests

# ── Stage 2: Runtime ────────────────────────────────────────────
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

# Nieprzywilejowany użytkownik
RUN addgroup -S spring && adduser -S spring -G spring
USER spring:spring

COPY --from=builder /app/target/igor-*.jar app.jar

# Wymagane zmienne środowiskowe (podaj przy uruchomieniu, np. --env-file .env):
#   DISCORD_BOT_TOKEN, DISCORD_ALLOWED_USER_IDS, OPENROUTER_API_KEY, HA_URL, HA_TOKEN, MUSIC_ASSISTANT_URL
# Opcjonalne:
#   MUSIC_ASSISTANT_TOKEN, IGOR_OPENAI_API_TOKEN

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
