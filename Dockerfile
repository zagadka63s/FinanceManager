# Multi-stage build для Ktor FinanceManager Server
# Практикум №5: Інтеграція та розгортання системи

# Stage 1: Builder - сборка приложения
FROM gradle:8.5-jdk17 AS builder

WORKDIR /app

# Копируем Gradle wrapper и конфигурацию
COPY gradle ./gradle
COPY gradlew ./
COPY gradlew.bat ./
COPY settings.gradle.kts ./
COPY build.gradle.kts ./

# Создаем минимальный gradle.properties без Windows-специфичных путей
RUN echo "org.gradle.jvmargs=-Xmx2048m -Dfile.encoding=UTF-8\nandroid.useAndroidX=true\nandroid.enableJetifier=true\nkotlin.code.style=official\nandroid.nonTransitiveRClass=false\nandroid.disableResourceValidation=true" > gradle.properties

# Копируем build.gradle.kts для server модуля
COPY server/build.gradle.kts ./server/

# Копируем исходный код server модуля
COPY server/src ./server/src

# Собираем приложение используя installDist
RUN ./gradlew :server:installDist --no-daemon

# Stage 2: Runtime - запуск приложения
FROM eclipse-temurin:17-jre-alpine

WORKDIR /app

# Создаем пользователя для безопасности
RUN addgroup -S finance && adduser -S finance -G finance

# Копируем собранное приложение из builder stage
COPY --from=builder /app/server/build/install/server /app

# Меняем владельца файлов
RUN chown -R finance:finance /app

# Переключаемся на непривилегированного пользователя
USER finance

# Открываем порт
EXPOSE 8080

# Переменные окружения для БД (можно переопределить при запуске)
ENV DB_HOST=localhost \
    DB_PORT=5432 \
    DB_NAME=finance_manager \
    DB_USER=postgres \
    DB_PASSWORD=postgres

# Запуск сервера
CMD ["/app/bin/server"]
