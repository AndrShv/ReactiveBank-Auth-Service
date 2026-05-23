# ReactiveBank Auth Service

Сервис аутентификации и управления пользователями для проекта ReactiveBank.

Проект отвечает за регистрацию, вход, выпуск JWT-токенов, получение данных текущего пользователя, проверку подписки, OAuth2-вход через Google и восстановление пароля через email-код.

## Стек

- Java 21
- Spring Boot 3.2.1
- Spring Security
- Spring Data JPA
- MySQL
- Redis
- RabbitMQ
- Spring Mail
- OAuth2 Client
- JWT через `jjwt`
- MapStruct
- Lombok
- Micrometer + Prometheus
- Resilience4j
- Maven

## Возможности

- Регистрация пользователя по email и паролю.
- Логин пользователя с выдачей JWT.
- JWT-аутентификация через заголовок `Authorization: Bearer <token>`.
- Получение профиля текущего пользователя.
- Получение информации о подписке.
- OAuth2/OIDC-авторизация.
- Запрос и подтверждение сброса пароля.
- Отправка email-кодов.
- Метрики через Spring Actuator и Prometheus.
- Интеграция с RabbitMQ для очередей событий календаря.

## Структура проекта

```text
src/main/java/com/example/auth
├── configs       # Spring Security, Redis, RabbitMQ, Jackson, Feign и другие конфигурации
├── dto           # DTO для REST API
├── entity        # JPA-сущности
├── enums         # Роли и тарифные планы
├── exceptions    # Пользовательские исключения
├── filter        # JWT-фильтр
├── handlers      # Глобальные обработчики ошибок и OAuth2 success handler
├── interfaces    # Интерфейсы бизнес-сценариев
├── mappers       # MapStruct-мапперы
├── metrics       # Сервисы метрик
├── repository    # Spring Data JPA репозитории
├── rest          # REST-контроллеры
├── services      # Реализация бизнес-логики
└── util          # JWT-утилиты
```

## Требования

- JDK 21
- Maven 3.9+
- MySQL
- Redis
- RabbitMQ
- SMTP-доступ для отправки писем


## Запуск

Установить зависимости и собрать проект:

```bash
mvn clean package
```

Запустить сервис:

```bash
mvn spring-boot:run
```

Запустить тесты:

```bash
mvn test
```

Собрать Docker/OCI image через Spring Boot buildpacks:

```bash
mvn spring-boot:build-image
```

## REST API

Базовый путь для auth API:

```text
/api/auth
```

### Регистрация

```http
POST /api/auth/register
Content-Type: application/json
```

```json
{
  "name": "Ivan",
  "surname": "Ivanov",
  "email": "ivan@example.com",
  "password": "password123",
  "role": "USER"
}
```

Ответ:

```json
{
  "id": "uuid",
  "name": "Ivan",
  "surname": "Ivanov",
  "email": "ivan@example.com",
  "role": "USER",
  "token": null
}
```

### Логин

```http
POST /api/auth/login
Content-Type: application/json
```

```json
{
  "email": "ivan@example.com",
  "password": "password123"
}
```

Ответ содержит JWT:

```json
{
  "id": "uuid",
  "name": "Ivan",
  "surname": "Ivanov",
  "email": "ivan@example.com",
  "role": "USER",
  "token": "jwt-token"
}
```

### Текущий пользователь

```http
GET /api/auth/me
Authorization: Bearer <jwt-token>
```

### Информация о подписке

Для авторизованного пользователя:

```http
GET /api/auth/subscription
Authorization: Bearer <jwt-token>
```

По `userId`:

```http
GET /api/auth/subscription?userId=<uuid>
```

### Запрос сброса пароля

```http
POST /api/password/reset/request
Content-Type: application/json
```

```json
{
  "email": "ivan@example.com"
}
```

### Подтверждение сброса пароля

```http
POST /api/password/reset/confirm
Content-Type: application/json
```

```json
{
  "token": "123456",
  "newPassword": "newPassword123"
}
```

### Отправка email-кода

```http
POST /api/email/send-code
Content-Type: application/json
```

```json
{
  "to": "ivan@example.com",
  "code": "123456"
}
```

## Роли и подписки

Поддерживаемые роли:

- `USER`
- `ADMIN`
- `MANAGER`

Поддерживаемые тарифные планы:

- `FREE`
- `PRO`
- `ENTERPRISE`

## Безопасность

Публичные эндпоинты:

- `/api/auth/register`
- `/api/auth/login`
- `/api/auth/subscription/**`
- `/api/auth/oauth2/token`
- `/oauth2/**`
- `/login/oauth2/**`
- `/actuator/**`
- `/swagger-ui/**`
- `/v3/api-docs/**`

Все остальные запросы требуют аутентификации. Эндпоинты `/api/admin/**` требуют роль `ADMIN`.

## RabbitMQ

Сервис создает:

- exchange: `auth.exchange`
- queue: `auth.queue`
- routing key: `auth.#`

## Метрики

В проекте подключены Spring Actuator, Micrometer и Prometheus registry.

После настройки `management.endpoints.web.exposure.include` метрики доступны по адресу:

```text
/actuator/prometheus
```



