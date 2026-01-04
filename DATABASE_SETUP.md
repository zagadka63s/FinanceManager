# 🗄️ PostgreSQL Database Setup для FinanceManager

## Крок 1: Створення бази даних

```sql
-- Створити базу даних
CREATE DATABASE finance_manager;

-- Підключитися до бази
\c finance_manager;
```

---

## Крок 2: Створення таблиць

### 1. Таблиця користувачів (users)

```sql
CREATE TABLE users (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    email VARCHAR(255) UNIQUE NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(20) DEFAULT 'USER' CHECK (role IN ('USER', 'ADMIN')),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Індекс для швидкого пошуку по email
CREATE INDEX idx_users_email ON users(email);
```

---

### 2. Таблиця рахунків (accounts)

```sql
CREATE TABLE accounts (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    name VARCHAR(100) NOT NULL,
    balance DECIMAL(15, 2) DEFAULT 0.00,
    currency VARCHAR(3) DEFAULT 'UAH',
    type VARCHAR(50) DEFAULT 'CASH' CHECK (type IN ('CASH', 'CARD', 'BANK_ACCOUNT')),
    color VARCHAR(7) DEFAULT '#6200EE',
    icon VARCHAR(50) DEFAULT 'account_balance_wallet',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Індекс для швидкого пошуку рахунків користувача
CREATE INDEX idx_accounts_user_id ON accounts(user_id);
```

---

### 3. Таблиця категорій (categories)

```sql
CREATE TABLE categories (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    type VARCHAR(20) NOT NULL CHECK (type IN ('INCOME', 'EXPENSE')),
    icon VARCHAR(50) DEFAULT 'category',
    color VARCHAR(7) DEFAULT '#999999',
    is_system BOOLEAN DEFAULT false,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Індекс для швидкого пошуку по типу
CREATE INDEX idx_categories_type ON categories(type);
```

---

### 4. Таблиця транзакцій (transactions)

```sql
CREATE TABLE transactions (
    id BIGSERIAL PRIMARY KEY,
    account_id BIGINT NOT NULL REFERENCES accounts(id) ON DELETE CASCADE,
    category_id BIGINT NOT NULL REFERENCES categories(id) ON DELETE RESTRICT,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    amount DECIMAL(15, 2) NOT NULL CHECK (amount > 0),
    date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    note TEXT,
    type VARCHAR(20) NOT NULL CHECK (type IN ('INCOME', 'EXPENSE')),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Індекси для швидкого пошуку
CREATE INDEX idx_transactions_user_id ON transactions(user_id);
CREATE INDEX idx_transactions_account_id ON transactions(account_id);
CREATE INDEX idx_transactions_category_id ON transactions(category_id);
CREATE INDEX idx_transactions_date ON transactions(date);
CREATE INDEX idx_transactions_type ON transactions(type);
```

---

### 5. Таблиця бюджетів (budgets)

```sql
CREATE TABLE budgets (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    category_id BIGINT NOT NULL REFERENCES categories(id) ON DELETE CASCADE,
    limit_amount DECIMAL(15, 2) NOT NULL CHECK (limit_amount > 0),
    period VARCHAR(20) DEFAULT 'MONTH' CHECK (period IN ('WEEK', 'MONTH', 'YEAR')),
    start_date TIMESTAMP NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    UNIQUE(user_id, category_id, period)
);

-- Індекс для швидкого пошуку бюджетів користувача
CREATE INDEX idx_budgets_user_id ON budgets(user_id);
```

---

## Крок 3: Додавання початкових категорій

```sql
-- Категорії витрат (EXPENSE)
INSERT INTO categories (name, type, icon, color, is_system) VALUES
('Їжа', 'EXPENSE', 'restaurant', '#FF6B6B', true),
('Транспорт', 'EXPENSE', 'directions_car', '#4ECDC4', true),
('Розваги', 'EXPENSE', 'movie', '#95E1D3', true),
('Здоров''я', 'EXPENSE', 'local_hospital', '#F38181', true),
('Комунальні', 'EXPENSE', 'home', '#AA96DA', true),
('Одяг', 'EXPENSE', 'checkroom', '#FCBAD3', true),
('Освіта', 'EXPENSE', 'school', '#A8D8EA', true),
('Інше', 'EXPENSE', 'more_horiz', '#999999', true);

-- Категорії доходів (INCOME)
INSERT INTO categories (name, type, icon, color, is_system) VALUES
('Зарплата', 'INCOME', 'payments', '#4CAF50', true),
('Підробіток', 'INCOME', 'work', '#8BC34A', true),
('Подарунок', 'INCOME', 'card_giftcard', '#CDDC39', true),
('Інвестиції', 'INCOME', 'trending_up', '#009688', true),
('Інше', 'INCOME', 'more_horiz', '#FFC107', true);
```

---

## Крок 4: Створення тестового користувача (опціонально)

```sql
-- Тестовий користувач (пароль: "password123" - хеш для bcrypt)
-- УВАГА: Цей хеш для демонстрації, в реальному додатку використовуй bcrypt
INSERT INTO users (name, email, password_hash, role) VALUES
('Тестовий Юзер', 'test@example.com', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'ADMIN');

-- Тестовий рахунок
INSERT INTO accounts (user_id, name, balance, currency, type, color, icon) VALUES
(1, 'Готівка', 1000.00, 'UAH', 'CASH', '#6200EE', 'account_balance_wallet'),
(1, 'Картка', 5000.00, 'UAH', 'CARD', '#03DAC6', 'credit_card');

-- Тестові транзакції
INSERT INTO transactions (account_id, category_id, user_id, amount, date, note, type) VALUES
(1, 1, 1, 150.50, CURRENT_TIMESTAMP - INTERVAL '1 day', 'Обід в ресторані', 'EXPENSE'),
(1, 2, 1, 50.00, CURRENT_TIMESTAMP - INTERVAL '2 days', 'Таксі', 'EXPENSE'),
(2, 9, 1, 15000.00, CURRENT_TIMESTAMP - INTERVAL '5 days', 'Зарплата за грудень', 'INCOME');

-- Тестовий бюджет
INSERT INTO budgets (user_id, category_id, limit_amount, period, start_date) VALUES
(1, 1, 3000.00, 'MONTH', DATE_TRUNC('month', CURRENT_TIMESTAMP));
```

---

## Крок 5: Корисні запити для перевірки

### Перевірити всі таблиці
```sql
\dt
```

### Подивитися структуру таблиці
```sql
\d users
\d accounts
\d categories
\d transactions
\d budgets
```

### Подивитися всі категорії
```sql
SELECT * FROM categories ORDER BY type, name;
```

### Подивитися всі транзакції користувача
```sql
SELECT
    t.id,
    t.amount,
    t.date,
    t.note,
    t.type,
    c.name as category,
    a.name as account
FROM transactions t
JOIN categories c ON t.category_id = c.id
JOIN accounts a ON t.account_id = a.id
WHERE t.user_id = 1
ORDER BY t.date DESC;
```

### Підрахувати баланс користувача
```sql
SELECT
    SUM(balance) as total_balance
FROM accounts
WHERE user_id = 1;
```

### Витрати по категоріях за поточний місяць
```sql
SELECT
    c.name,
    SUM(t.amount) as total,
    COUNT(*) as count
FROM transactions t
JOIN categories c ON t.category_id = c.id
WHERE t.user_id = 1
  AND t.type = 'EXPENSE'
  AND t.date >= DATE_TRUNC('month', CURRENT_TIMESTAMP)
GROUP BY c.name
ORDER BY total DESC;
```

---

## Крок 6: Налаштування PostgreSQL для віддаленого доступу (якщо потрібно)

### Редагувати postgresql.conf
```conf
listen_addresses = '*'
```

### Редагувати pg_hba.conf
```conf
# Дозволити підключення з будь-якої IP адреси (для розробки)
host    all             all             0.0.0.0/0            md5
```

### Перезапустити PostgreSQL
```bash
# Windows
net stop postgresql-x64-14
net start postgresql-x64-14

# Linux/Mac
sudo systemctl restart postgresql
```

---

## 📝 Примітки:

1. **Паролі**: В таблиці users пароль зберігається як bcrypt хеш. Для тестування використовується пароль `password123`
2. **Cascade Delete**: При видаленні користувача автоматично видаляються всі його рахунки, транзакції та бюджети
3. **Індекси**: Створені індекси для швидкого пошуку по популярних полях
4. **Валідація**: Використовуються CHECK constraints для валідації даних

---

## ✅ Після створення БД:

1. Перевір чи всі таблиці створені: `\dt`
2. Перевір чи є початкові категорії: `SELECT * FROM categories;`
3. (Опціонально) Створи тестового користувача
4. Готово! Можна підключати Android додаток до БД

---

## 🔌 Наступний крок:

Після створення БД ми створимо:
1. **Ktor REST API** сервер (або простий Node.js/Express якщо зручніше)
2. **Підключимо Android додаток** через Retrofit до API
3. **Синхронізація даних** між локальною БД (Room) та сервером (PostgreSQL)
