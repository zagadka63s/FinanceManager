# FinanceManager

Android додаток для управління фінансами з власним бекендом.

## Стек

**Android**
- Kotlin + Jetpack Compose
- Room Database
- Retrofit
- Hilt
- MVVM

**Server**
- Ktor
- PostgreSQL
- Exposed ORM
- JWT auth
- BCrypt

## Функції

- Реєстрація/авторизація
- Рахунки (готівка, картка, банк)
- Транзакції (доходи/витрати)
- Категорії витрат
- Бюджети по категоріях
- Статистика з графіками
- Темна/світла тема

## Запуск

### 1. База даних
```bash
createdb finance_manager
```
Виконати SQL з `DATABASE_SETUP.md`

### 2. Сервер
```bash
.\gradlew.bat :server:run
```
Запуститься на `http://localhost:8080`

### 3. Android додаток
Відкрити проект в Android Studio → Run

Для емулятора сервер доступний на `http://10.0.2.2:8080`

## API Endpoints

**Auth**
```
POST /auth/register
POST /auth/login
GET  /auth/me
```

**Accounts**
```
GET    /accounts
POST   /accounts
PUT    /accounts/{id}
DELETE /accounts/{id}
```

**Transactions**
```
GET    /transactions
POST   /transactions
PUT    /transactions/{id}
DELETE /transactions/{id}
```

**Categories**
```
GET /categories
```

**Budgets**
```
GET    /budgets
POST   /budgets
PUT    /budgets/{id}
DELETE /budgets/{id}
```

Всі ендпоінти крім `/auth/*` потребують JWT токен в header.

## Структура проекту

```
app/
├── data/       - Room БД, репозиторії, API
├── domain/     - моделі
├── ui/         - екрани, компоненти, ViewModels
└── di/         - Hilt модулі

server/
├── database/   - таблиці Exposed
├── models/     - DTO
├── repository/ - робота з БД
├── routes/     - API
└── plugins/    - JWT, CORS, Serialization
```

## Git команди

Додати зміни:
```bash
git add .
```

Створити коміт:
```bash
git commit -m "опис змін"
```

Запушити:
```bash
git push origin master
```

## Тестовий акаунт

Email: `test@example.com`
Password: `password123`
