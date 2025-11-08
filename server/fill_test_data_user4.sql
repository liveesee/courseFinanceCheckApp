-- Скрипт для заполнения базы данных тестовыми данными
-- Период: январь - ноябрь 2025 года
-- Пользователь: id = 4
-- Использование: mysql -u root -p budget_db < fill_test_data_user4.sql

USE budget_db;

-- Удаление старых данных пользователя 4 (если нужно)
-- ВНИМАНИЕ: Раскомментируйте следующую строку, если хотите удалить существующие данные
-- DELETE FROM transactions WHERE user_id = 4;
-- DELETE FROM budget_limits WHERE budget_id IN (SELECT id FROM budgets WHERE user_id = 4);
-- DELETE FROM budgets WHERE user_id = 4;
-- DELETE FROM budget_goals WHERE user_id = 4;
-- DELETE FROM categories WHERE user_id = 4;
-- DELETE FROM accounts WHERE user_id = 4;

-- ============================================
-- 1. СОЗДАНИЕ СЧЕТОВ С РАЗНЫМИ ВАЛЮТАМИ
-- ============================================

-- Используем INSERT IGNORE, чтобы пропустить существующие счета
INSERT IGNORE INTO accounts (user_id, name, account_type, balance, currency, created_at) VALUES
(4, 'Основной счет BYN', 'CASH', 5000.00, 'BYN', '2024-12-15 10:00:00'),
(4, 'Долларовый счет', 'SAVINGS', 2000.00, 'USD', '2024-12-15 10:00:00'),
(4, 'Евро счет', 'SAVINGS', 1500.00, 'EUR', '2024-12-15 10:00:00'),
(4, 'Рублевый счет', 'CASH', 50000.00, 'RUB', '2024-12-15 10:00:00'),
(4, 'Злотый счет', 'SAVINGS', 3000.00, 'PLN', '2024-12-15 10:00:00'),
(4, 'Юань счет', 'INVESTMENT', 10000.00, 'CNY', '2024-12-15 10:00:00');

-- Получаем ID созданных счетов (предполагаем, что они будут с ID 1-6, но лучше использовать переменные)
-- Для упрощения будем использовать подзапросы

-- ============================================
-- 2. СОЗДАНИЕ КАТЕГОРИЙ
-- ============================================

-- Категории доходов
-- Используем INSERT IGNORE, чтобы пропустить существующие категории
INSERT IGNORE INTO categories (user_id, name, type, description, created_at) VALUES
(4, 'Зарплата', 'INCOME', 'Основная заработная плата', '2024-12-15 10:00:00'),
(4, 'Фриланс', 'INCOME', 'Дополнительный заработок', '2024-12-15 10:00:00'),
(4, 'Полученные подарки', 'INCOME', 'Полученные подарки', '2024-12-15 10:00:00'),
(4, 'Проценты', 'INCOME', 'Проценты по вкладам', '2024-12-15 10:00:00'),
(4, 'Продажа', 'INCOME', 'Продажа личных вещей', '2024-12-15 10:00:00');

-- Категории расходов
-- Используем INSERT IGNORE, чтобы пропустить существующие категории
INSERT IGNORE INTO categories (user_id, name, type, description, created_at) VALUES
(4, 'Продукты', 'EXPENSE', 'Покупка продуктов питания', '2024-12-15 10:00:00'),
(4, 'Транспорт', 'EXPENSE', 'Общественный транспорт, такси', '2024-12-15 10:00:00'),
(4, 'Развлечения', 'EXPENSE', 'Кино, театры, концерты', '2024-12-15 10:00:00'),
(4, 'Одежда', 'EXPENSE', 'Покупка одежды и обуви', '2024-12-15 10:00:00'),
(4, 'Здоровье', 'EXPENSE', 'Медицинские услуги, лекарства', '2024-12-15 10:00:00'),
(4, 'Коммунальные услуги', 'EXPENSE', 'Квартплата, электричество, вода', '2024-12-15 10:00:00'),
(4, 'Рестораны', 'EXPENSE', 'Питание в кафе и ресторанах', '2024-12-15 10:00:00'),
(4, 'Образование', 'EXPENSE', 'Курсы, книги, обучение', '2024-12-15 10:00:00'),
(4, 'Подарки', 'EXPENSE', 'Подарки друзьям и родственникам', '2024-12-15 10:00:00');

-- ============================================
-- 3. СОЗДАНИЕ ТРАНЗАКЦИЙ (ЯНВАРЬ - НОЯБРЬ 2025)
-- ============================================

-- ЯНВАРЬ 2025
INSERT INTO transactions (user_id, account_id, category_id, type, amount, description, transaction_date) VALUES
-- Доходы
(4, (SELECT id FROM accounts WHERE user_id = 4 AND currency = 'BYN' LIMIT 1), 
 (SELECT id FROM categories WHERE user_id = 4 AND name = 'Зарплата' LIMIT 1), 
 'INCOME', 2500.00, 'Зарплата за январь', '2025-01-05 09:00:00'),
(4, (SELECT id FROM accounts WHERE user_id = 4 AND currency = 'USD' LIMIT 1), 
 (SELECT id FROM categories WHERE user_id = 4 AND name = 'Фриланс' LIMIT 1), 
 'INCOME', 500.00, 'Проект для клиента', '2025-01-15 14:00:00'),
-- Расходы
(4, (SELECT id FROM accounts WHERE user_id = 4 AND currency = 'BYN' LIMIT 1), 
 (SELECT id FROM categories WHERE user_id = 4 AND name = 'Продукты' LIMIT 1), 
 'EXPENSE', 350.00, 'Продукты на неделю', '2025-01-02 18:30:00'),
(4, (SELECT id FROM accounts WHERE user_id = 4 AND currency = 'BYN' LIMIT 1), 
 (SELECT id FROM categories WHERE user_id = 4 AND name = 'Транспорт' LIMIT 1), 
 'EXPENSE', 50.00, 'Проездной на месяц', '2025-01-03 08:00:00'),
(4, (SELECT id FROM accounts WHERE user_id = 4 AND currency = 'EUR' LIMIT 1), 
 (SELECT id FROM categories WHERE user_id = 4 AND name = 'Развлечения' LIMIT 1), 
 'EXPENSE', 80.00, 'Кинотеатр', '2025-01-10 20:00:00'),
(4, (SELECT id FROM accounts WHERE user_id = 4 AND currency = 'BYN' LIMIT 1), 
 (SELECT id FROM categories WHERE user_id = 4 AND name = 'Коммунальные услуги' LIMIT 1), 
 'EXPENSE', 450.00, 'Квартплата за январь', '2025-01-25 12:00:00'),
(4, (SELECT id FROM accounts WHERE user_id = 4 AND currency = 'RUB' LIMIT 1), 
 (SELECT id FROM categories WHERE user_id = 4 AND name = 'Рестораны' LIMIT 1), 
 'EXPENSE', 2500.00, 'Ужин в ресторане', '2025-01-18 19:30:00');

-- ФЕВРАЛЬ 2025
INSERT INTO transactions (user_id, account_id, category_id, type, amount, description, transaction_date) VALUES
-- Доходы
(4, (SELECT id FROM accounts WHERE user_id = 4 AND currency = 'BYN' LIMIT 1), 
 (SELECT id FROM categories WHERE user_id = 4 AND name = 'Зарплата' LIMIT 1), 
 'INCOME', 2500.00, 'Зарплата за февраль', '2025-02-05 09:00:00'),
(4, (SELECT id FROM accounts WHERE user_id = 4 AND currency = 'PLN' LIMIT 1), 
 (SELECT id FROM categories WHERE user_id = 4 AND name = 'Полученные подарки' LIMIT 1), 
 'INCOME', 500.00, 'Подарок на день рождения', '2025-02-14 10:00:00'),
-- Расходы
(4, (SELECT id FROM accounts WHERE user_id = 4 AND currency = 'BYN' LIMIT 1), 
 (SELECT id FROM categories WHERE user_id = 4 AND name = 'Продукты' LIMIT 1), 
 'EXPENSE', 320.00, 'Продукты', '2025-02-01 17:00:00'),
(4, (SELECT id FROM accounts WHERE user_id = 4 AND currency = 'USD' LIMIT 1), 
 (SELECT id FROM categories WHERE user_id = 4 AND name = 'Одежда' LIMIT 1), 
 'EXPENSE', 150.00, 'Новая куртка', '2025-02-08 15:30:00'),
(4, (SELECT id FROM accounts WHERE user_id = 4 AND currency = 'BYN' LIMIT 1), 
 (SELECT id FROM categories WHERE user_id = 4 AND name = 'Здоровье' LIMIT 1), 
 'EXPENSE', 200.00, 'Визит к врачу', '2025-02-12 11:00:00'),
(4, (SELECT id FROM accounts WHERE user_id = 4 AND currency = 'BYN' LIMIT 1), 
 (SELECT id FROM categories WHERE user_id = 4 AND name = 'Коммунальные услуги' LIMIT 1), 
 'EXPENSE', 450.00, 'Квартплата за февраль', '2025-02-25 12:00:00'),
(4, (SELECT id FROM accounts WHERE user_id = 4 AND currency = 'EUR' LIMIT 1), 
 (SELECT id FROM categories WHERE user_id = 4 AND name = 'Развлечения' LIMIT 1), 
 'EXPENSE', 120.00, 'Концерт', '2025-02-20 19:00:00');

-- МАРТ 2025
INSERT INTO transactions (user_id, account_id, category_id, type, amount, description, transaction_date) VALUES
-- Доходы
(4, (SELECT id FROM accounts WHERE user_id = 4 AND currency = 'BYN' LIMIT 1), 
 (SELECT id FROM categories WHERE user_id = 4 AND name = 'Зарплата' LIMIT 1), 
 'INCOME', 2500.00, 'Зарплата за март', '2025-03-05 09:00:00'),
(4, (SELECT id FROM accounts WHERE user_id = 4 AND currency = 'USD' LIMIT 1), 
 (SELECT id FROM categories WHERE user_id = 4 AND name = 'Фриланс' LIMIT 1), 
 'INCOME', 800.00, 'Большой проект', '2025-03-20 16:00:00'),
(4, (SELECT id FROM accounts WHERE user_id = 4 AND currency = 'CNY' LIMIT 1), 
 (SELECT id FROM categories WHERE user_id = 4 AND name = 'Проценты' LIMIT 1), 
 'INCOME', 200.00, 'Проценты по вкладу', '2025-03-31 10:00:00'),
-- Расходы
(4, (SELECT id FROM accounts WHERE user_id = 4 AND currency = 'BYN' LIMIT 1), 
 (SELECT id FROM categories WHERE user_id = 4 AND name = 'Продукты' LIMIT 1), 
 'EXPENSE', 380.00, 'Продукты', '2025-03-02 18:00:00'),
(4, (SELECT id FROM accounts WHERE user_id = 4 AND currency = 'RUB' LIMIT 1), 
 (SELECT id FROM categories WHERE user_id = 4 AND name = 'Образование' LIMIT 1), 
 'EXPENSE', 5000.00, 'Онлайн курс', '2025-03-10 14:00:00'),
(4, (SELECT id FROM accounts WHERE user_id = 4 AND currency = 'BYN' LIMIT 1), 
 (SELECT id FROM categories WHERE user_id = 4 AND name = 'Коммунальные услуги' LIMIT 1), 
 'EXPENSE', 450.00, 'Квартплата за март', '2025-03-25 12:00:00'),
(4, (SELECT id FROM accounts WHERE user_id = 4 AND currency = 'PLN' LIMIT 1), 
 (SELECT id FROM categories WHERE user_id = 4 AND name = 'Рестораны' LIMIT 1), 
 'EXPENSE', 180.00, 'Обед в кафе', '2025-03-15 13:30:00');

-- АПРЕЛЬ 2025
INSERT INTO transactions (user_id, account_id, category_id, type, amount, description, transaction_date) VALUES
-- Доходы
(4, (SELECT id FROM accounts WHERE user_id = 4 AND currency = 'BYN' LIMIT 1), 
 (SELECT id FROM categories WHERE user_id = 4 AND name = 'Зарплата' LIMIT 1), 
 'INCOME', 2500.00, 'Зарплата за апрель', '2025-04-05 09:00:00'),
-- Расходы
(4, (SELECT id FROM accounts WHERE user_id = 4 AND currency = 'BYN' LIMIT 1), 
 (SELECT id FROM categories WHERE user_id = 4 AND name = 'Продукты' LIMIT 1), 
 'EXPENSE', 400.00, 'Продукты', '2025-04-01 17:30:00'),
(4, (SELECT id FROM accounts WHERE user_id = 4 AND currency = 'EUR' LIMIT 1), 
 (SELECT id FROM categories WHERE user_id = 4 AND name = 'Одежда' LIMIT 1), 
 'EXPENSE', 200.00, 'Весенняя одежда', '2025-04-12 15:00:00'),
(4, (SELECT id FROM accounts WHERE user_id = 4 AND currency = 'BYN' LIMIT 1), 
 (SELECT id FROM categories WHERE user_id = 4 AND name = 'Транспорт' LIMIT 1), 
 'EXPENSE', 50.00, 'Проездной', '2025-04-03 08:00:00'),
(4, (SELECT id FROM accounts WHERE user_id = 4 AND currency = 'USD' LIMIT 1), 
 (SELECT id FROM categories WHERE user_id = 4 AND name = 'Развлечения' LIMIT 1), 
 'EXPENSE', 100.00, 'Театр', '2025-04-18 19:30:00'),
(4, (SELECT id FROM accounts WHERE user_id = 4 AND currency = 'BYN' LIMIT 1), 
 (SELECT id FROM categories WHERE user_id = 4 AND name = 'Коммунальные услуги' LIMIT 1), 
 'EXPENSE', 450.00, 'Квартплата за апрель', '2025-04-25 12:00:00'),
(4, (SELECT id FROM accounts WHERE user_id = 4 AND currency = 'RUB' LIMIT 1), 
 (SELECT id FROM categories WHERE user_id = 4 AND name = 'Подарки' LIMIT 1), 
 'EXPENSE', 3000.00, 'Подарок на день рождения', '2025-04-22 16:00:00');

-- МАЙ 2025
INSERT INTO transactions (user_id, account_id, category_id, type, amount, description, transaction_date) VALUES
-- Доходы
(4, (SELECT id FROM accounts WHERE user_id = 4 AND currency = 'BYN' LIMIT 1), 
 (SELECT id FROM categories WHERE user_id = 4 AND name = 'Зарплата' LIMIT 1), 
 'INCOME', 2500.00, 'Зарплата за май', '2025-05-05 09:00:00'),
(4, (SELECT id FROM accounts WHERE user_id = 4 AND currency = 'USD' LIMIT 1), 
 (SELECT id FROM categories WHERE user_id = 4 AND name = 'Фриланс' LIMIT 1), 
 'INCOME', 600.00, 'Веб-разработка', '2025-05-15 14:00:00'),
-- Расходы
(4, (SELECT id FROM accounts WHERE user_id = 4 AND currency = 'BYN' LIMIT 1), 
 (SELECT id FROM categories WHERE user_id = 4 AND name = 'Продукты' LIMIT 1), 
 'EXPENSE', 420.00, 'Продукты', '2025-05-02 18:00:00'),
(4, (SELECT id FROM accounts WHERE user_id = 4 AND currency = 'PLN' LIMIT 1), 
 (SELECT id FROM categories WHERE user_id = 4 AND name = 'Рестораны' LIMIT 1), 
 'EXPENSE', 250.00, 'Ужин в ресторане', '2025-05-10 20:00:00'),
(4, (SELECT id FROM accounts WHERE user_id = 4 AND currency = 'BYN' LIMIT 1), 
 (SELECT id FROM categories WHERE user_id = 4 AND name = 'Здоровье' LIMIT 1), 
 'EXPENSE', 150.00, 'Лекарства', '2025-05-08 11:00:00'),
(4, (SELECT id FROM accounts WHERE user_id = 4 AND currency = 'BYN' LIMIT 1), 
 (SELECT id FROM categories WHERE user_id = 4 AND name = 'Коммунальные услуги' LIMIT 1), 
 'EXPENSE', 450.00, 'Квартплата за май', '2025-05-25 12:00:00'),
(4, (SELECT id FROM accounts WHERE user_id = 4 AND currency = 'EUR' LIMIT 1), 
 (SELECT id FROM categories WHERE user_id = 4 AND name = 'Развлечения' LIMIT 1), 
 'EXPENSE', 150.00, 'Фестиваль', '2025-05-20 18:00:00');

-- ИЮНЬ 2025
INSERT INTO transactions (user_id, account_id, category_id, type, amount, description, transaction_date) VALUES
-- Доходы
(4, (SELECT id FROM accounts WHERE user_id = 4 AND currency = 'BYN' LIMIT 1), 
 (SELECT id FROM categories WHERE user_id = 4 AND name = 'Зарплата' LIMIT 1), 
 'INCOME', 2500.00, 'Зарплата за июнь', '2025-06-05 09:00:00'),
(4, (SELECT id FROM accounts WHERE user_id = 4 AND currency = 'CNY' LIMIT 1), 
 (SELECT id FROM categories WHERE user_id = 4 AND name = 'Продажа' LIMIT 1), 
 'INCOME', 800.00, 'Продажа старого ноутбука', '2025-06-12 10:00:00'),
-- Расходы
(4, (SELECT id FROM accounts WHERE user_id = 4 AND currency = 'BYN' LIMIT 1), 
 (SELECT id FROM categories WHERE user_id = 4 AND name = 'Продукты' LIMIT 1), 
 'EXPENSE', 450.00, 'Продукты', '2025-06-01 17:00:00'),
(4, (SELECT id FROM accounts WHERE user_id = 4 AND currency = 'USD' LIMIT 1), 
 (SELECT id FROM categories WHERE user_id = 4 AND name = 'Одежда' LIMIT 1), 
 'EXPENSE', 200.00, 'Летняя одежда', '2025-06-08 14:00:00'),
(4, (SELECT id FROM accounts WHERE user_id = 4 AND currency = 'RUB' LIMIT 1), 
 (SELECT id FROM categories WHERE user_id = 4 AND name = 'Транспорт' LIMIT 1), 
 'EXPENSE', 2000.00, 'Такси', '2025-06-15 22:00:00'),
(4, (SELECT id FROM accounts WHERE user_id = 4 AND currency = 'BYN' LIMIT 1), 
 (SELECT id FROM categories WHERE user_id = 4 AND name = 'Коммунальные услуги' LIMIT 1), 
 'EXPENSE', 450.00, 'Квартплата за июнь', '2025-06-25 12:00:00'),
(4, (SELECT id FROM accounts WHERE user_id = 4 AND currency = 'PLN' LIMIT 1), 
 (SELECT id FROM categories WHERE user_id = 4 AND name = 'Развлечения' LIMIT 1), 
 'EXPENSE', 300.00, 'Концерт на открытом воздухе', '2025-06-22 19:00:00');

-- ИЮЛЬ 2025
INSERT INTO transactions (user_id, account_id, category_id, type, amount, description, transaction_date) VALUES
-- Доходы
(4, (SELECT id FROM accounts WHERE user_id = 4 AND currency = 'BYN' LIMIT 1), 
 (SELECT id FROM categories WHERE user_id = 4 AND name = 'Зарплата' LIMIT 1), 
 'INCOME', 2500.00, 'Зарплата за июль', '2025-07-05 09:00:00'),
(4, (SELECT id FROM accounts WHERE user_id = 4 AND currency = 'EUR' LIMIT 1), 
 (SELECT id FROM categories WHERE user_id = 4 AND name = 'Фриланс' LIMIT 1), 
 'INCOME', 700.00, 'Дизайн проект', '2025-07-18 15:00:00'),
-- Расходы
(4, (SELECT id FROM accounts WHERE user_id = 4 AND currency = 'BYN' LIMIT 1), 
 (SELECT id FROM categories WHERE user_id = 4 AND name = 'Продукты' LIMIT 1), 
 'EXPENSE', 480.00, 'Продукты', '2025-07-02 18:30:00'),
(4, (SELECT id FROM accounts WHERE user_id = 4 AND currency = 'USD' LIMIT 1), 
 (SELECT id FROM categories WHERE user_id = 4 AND name = 'Рестораны' LIMIT 1), 
 'EXPENSE', 120.00, 'Обед', '2025-07-10 13:00:00'),
(4, (SELECT id FROM accounts WHERE user_id = 4 AND currency = 'BYN' LIMIT 1), 
 (SELECT id FROM categories WHERE user_id = 4 AND name = 'Транспорт' LIMIT 1), 
 'EXPENSE', 50.00, 'Проездной', '2025-07-03 08:00:00'),
(4, (SELECT id FROM accounts WHERE user_id = 4 AND currency = 'BYN' LIMIT 1), 
 (SELECT id FROM categories WHERE user_id = 4 AND name = 'Коммунальные услуги' LIMIT 1), 
 'EXPENSE', 450.00, 'Квартплата за июль', '2025-07-25 12:00:00'),
(4, (SELECT id FROM accounts WHERE user_id = 4 AND currency = 'RUB' LIMIT 1), 
 (SELECT id FROM categories WHERE user_id = 4 AND name = 'Развлечения' LIMIT 1), 
 'EXPENSE', 4000.00, 'Кино', '2025-07-20 20:00:00');

-- АВГУСТ 2025
INSERT INTO transactions (user_id, account_id, category_id, type, amount, description, transaction_date) VALUES
-- Доходы
(4, (SELECT id FROM accounts WHERE user_id = 4 AND currency = 'BYN' LIMIT 1), 
 (SELECT id FROM categories WHERE user_id = 4 AND name = 'Зарплата' LIMIT 1), 
 'INCOME', 2500.00, 'Зарплата за август', '2025-08-05 09:00:00'),
(4, (SELECT id FROM accounts WHERE user_id = 4 AND currency = 'PLN' LIMIT 1), 
 (SELECT id FROM categories WHERE user_id = 4 AND name = 'Полученные подарки' LIMIT 1), 
 'INCOME', 600.00, 'Подарок', '2025-08-10 11:00:00'),
-- Расходы
(4, (SELECT id FROM accounts WHERE user_id = 4 AND currency = 'BYN' LIMIT 1), 
 (SELECT id FROM categories WHERE user_id = 4 AND name = 'Продукты' LIMIT 1), 
 'EXPENSE', 460.00, 'Продукты', '2025-08-01 17:00:00'),
(4, (SELECT id FROM accounts WHERE user_id = 4 AND currency = 'EUR' LIMIT 1), 
 (SELECT id FROM categories WHERE user_id = 4 AND name = 'Одежда' LIMIT 1), 
 'EXPENSE', 180.00, 'Обувь', '2025-08-12 15:30:00'),
(4, (SELECT id FROM accounts WHERE user_id = 4 AND currency = 'BYN' LIMIT 1), 
 (SELECT id FROM categories WHERE user_id = 4 AND name = 'Здоровье' LIMIT 1), 
 'EXPENSE', 250.00, 'Стоматолог', '2025-08-15 10:00:00'),
(4, (SELECT id FROM accounts WHERE user_id = 4 AND currency = 'BYN' LIMIT 1), 
 (SELECT id FROM categories WHERE user_id = 4 AND name = 'Коммунальные услуги' LIMIT 1), 
 'EXPENSE', 450.00, 'Квартплата за август', '2025-08-25 12:00:00'),
(4, (SELECT id FROM accounts WHERE user_id = 4 AND currency = 'CNY' LIMIT 1), 
 (SELECT id FROM categories WHERE user_id = 4 AND name = 'Образование' LIMIT 1), 
 'EXPENSE', 1200.00, 'Курсы китайского языка', '2025-08-20 14:00:00');

-- СЕНТЯБРЬ 2025
INSERT INTO transactions (user_id, account_id, category_id, type, amount, description, transaction_date) VALUES
-- Доходы
(4, (SELECT id FROM accounts WHERE user_id = 4 AND currency = 'BYN' LIMIT 1), 
 (SELECT id FROM categories WHERE user_id = 4 AND name = 'Зарплата' LIMIT 1), 
 'INCOME', 2500.00, 'Зарплата за сентябрь', '2025-09-05 09:00:00'),
(4, (SELECT id FROM accounts WHERE user_id = 4 AND currency = 'USD' LIMIT 1), 
 (SELECT id FROM categories WHERE user_id = 4 AND name = 'Фриланс' LIMIT 1), 
 'INCOME', 900.00, 'Мобильное приложение', '2025-09-22 16:00:00'),
-- Расходы
(4, (SELECT id FROM accounts WHERE user_id = 4 AND currency = 'BYN' LIMIT 1), 
 (SELECT id FROM categories WHERE user_id = 4 AND name = 'Продукты' LIMIT 1), 
 'EXPENSE', 440.00, 'Продукты', '2025-09-02 18:00:00'),
(4, (SELECT id FROM accounts WHERE user_id = 4 AND currency = 'RUB' LIMIT 1), 
 (SELECT id FROM categories WHERE user_id = 4 AND name = 'Рестораны' LIMIT 1), 
 'EXPENSE', 3500.00, 'Ужин', '2025-09-08 19:30:00'),
(4, (SELECT id FROM accounts WHERE user_id = 4 AND currency = 'BYN' LIMIT 1), 
 (SELECT id FROM categories WHERE user_id = 4 AND name = 'Транспорт' LIMIT 1), 
 'EXPENSE', 50.00, 'Проездной', '2025-09-03 08:00:00'),
(4, (SELECT id FROM accounts WHERE user_id = 4 AND currency = 'BYN' LIMIT 1), 
 (SELECT id FROM categories WHERE user_id = 4 AND name = 'Коммунальные услуги' LIMIT 1), 
 'EXPENSE', 450.00, 'Квартплата за сентябрь', '2025-09-25 12:00:00'),
(4, (SELECT id FROM accounts WHERE user_id = 4 AND currency = 'PLN' LIMIT 1), 
 (SELECT id FROM categories WHERE user_id = 4 AND name = 'Подарки' LIMIT 1), 
 'EXPENSE', 400.00, 'Подарок другу', '2025-09-18 16:00:00');

-- ОКТЯБРЬ 2025
INSERT INTO transactions (user_id, account_id, category_id, type, amount, description, transaction_date) VALUES
-- Доходы
(4, (SELECT id FROM accounts WHERE user_id = 4 AND currency = 'BYN' LIMIT 1), 
 (SELECT id FROM categories WHERE user_id = 4 AND name = 'Зарплата' LIMIT 1), 
 'INCOME', 2500.00, 'Зарплата за октябрь', '2025-10-05 09:00:00'),
(4, (SELECT id FROM accounts WHERE user_id = 4 AND currency = 'EUR' LIMIT 1), 
 (SELECT id FROM categories WHERE user_id = 4 AND name = 'Проценты' LIMIT 1), 
 'INCOME', 50.00, 'Проценты по вкладу', '2025-10-31 10:00:00'),
-- Расходы
(4, (SELECT id FROM accounts WHERE user_id = 4 AND currency = 'BYN' LIMIT 1), 
 (SELECT id FROM categories WHERE user_id = 4 AND name = 'Продукты' LIMIT 1), 
 'EXPENSE', 470.00, 'Продукты', '2025-10-01 17:30:00'),
(4, (SELECT id FROM accounts WHERE user_id = 4 AND currency = 'USD' LIMIT 1), 
 (SELECT id FROM categories WHERE user_id = 4 AND name = 'Одежда' LIMIT 1), 
 'EXPENSE', 250.00, 'Осенняя одежда', '2025-10-10 14:00:00'),
(4, (SELECT id FROM accounts WHERE user_id = 4 AND currency = 'BYN' LIMIT 1), 
 (SELECT id FROM categories WHERE user_id = 4 AND name = 'Здоровье' LIMIT 1), 
 'EXPENSE', 180.00, 'Аптека', '2025-10-05 11:00:00'),
(4, (SELECT id FROM accounts WHERE user_id = 4 AND currency = 'BYN' LIMIT 1), 
 (SELECT id FROM categories WHERE user_id = 4 AND name = 'Коммунальные услуги' LIMIT 1), 
 'EXPENSE', 450.00, 'Квартплата за октябрь', '2025-10-25 12:00:00'),
(4, (SELECT id FROM accounts WHERE user_id = 4 AND currency = 'CNY' LIMIT 1), 
 (SELECT id FROM categories WHERE user_id = 4 AND name = 'Развлечения' LIMIT 1), 
 'EXPENSE', 500.00, 'Концерт', '2025-10-15 19:00:00');

-- НОЯБРЬ 2025
INSERT INTO transactions (user_id, account_id, category_id, type, amount, description, transaction_date) VALUES
-- Доходы
(4, (SELECT id FROM accounts WHERE user_id = 4 AND currency = 'BYN' LIMIT 1), 
 (SELECT id FROM categories WHERE user_id = 4 AND name = 'Зарплата' LIMIT 1), 
 'INCOME', 2500.00, 'Зарплата за ноябрь', '2025-11-05 09:00:00'),
(4, (SELECT id FROM accounts WHERE user_id = 4 AND currency = 'RUB' LIMIT 1), 
 (SELECT id FROM categories WHERE user_id = 4 AND name = 'Фриланс' LIMIT 1), 
 'INCOME', 15000.00, 'Перевод проекта', '2025-11-18 14:00:00'),
-- Расходы
(4, (SELECT id FROM accounts WHERE user_id = 4 AND currency = 'BYN' LIMIT 1), 
 (SELECT id FROM categories WHERE user_id = 4 AND name = 'Продукты' LIMIT 1), 
 'EXPENSE', 490.00, 'Продукты', '2025-11-02 18:00:00'),
(4, (SELECT id FROM accounts WHERE user_id = 4 AND currency = 'PLN' LIMIT 1), 
 (SELECT id FROM categories WHERE user_id = 4 AND name = 'Рестораны' LIMIT 1), 
 'EXPENSE', 280.00, 'Обед', '2025-11-12 13:30:00'),
(4, (SELECT id FROM accounts WHERE user_id = 4 AND currency = 'BYN' LIMIT 1), 
 (SELECT id FROM categories WHERE user_id = 4 AND name = 'Транспорт' LIMIT 1), 
 'EXPENSE', 50.00, 'Проездной', '2025-11-03 08:00:00'),
(4, (SELECT id FROM accounts WHERE user_id = 4 AND currency = 'BYN' LIMIT 1), 
 (SELECT id FROM categories WHERE user_id = 4 AND name = 'Коммунальные услуги' LIMIT 1), 
 'EXPENSE', 450.00, 'Квартплата за ноябрь', '2025-11-25 12:00:00'),
(4, (SELECT id FROM accounts WHERE user_id = 4 AND currency = 'EUR' LIMIT 1), 
 (SELECT id FROM categories WHERE user_id = 4 AND name = 'Образование' LIMIT 1), 
 'EXPENSE', 300.00, 'Книги', '2025-11-20 15:00:00');

-- ============================================
-- 4. ОБНОВЛЕНИЕ БАЛАНСОВ СЧЕТОВ
-- ============================================

-- Обновляем балансы счетов на основе всех транзакций
-- Примечание: Балансы будут автоматически обновляться приложением при создании транзакций
-- Здесь мы просто пересчитываем их на основе всех транзакций

-- BYN счет (начальный баланс 5000.00)
UPDATE accounts a
SET a.balance = 5000.00 + COALESCE((
    SELECT SUM(
        CASE 
            WHEN type = 'INCOME' THEN amount
            WHEN type = 'EXPENSE' THEN -amount
        END
    )
    FROM transactions
    WHERE account_id = a.id AND user_id = 4
), 0)
WHERE a.user_id = 4 AND a.currency = 'BYN';

-- USD счет (начальный баланс 2000.00)
UPDATE accounts a
SET a.balance = 2000.00 + COALESCE((
    SELECT SUM(
        CASE 
            WHEN type = 'INCOME' THEN amount
            WHEN type = 'EXPENSE' THEN -amount
        END
    )
    FROM transactions
    WHERE account_id = a.id AND user_id = 4
), 0)
WHERE a.user_id = 4 AND a.currency = 'USD';

-- EUR счет (начальный баланс 1500.00)
UPDATE accounts a
SET a.balance = 1500.00 + COALESCE((
    SELECT SUM(
        CASE 
            WHEN type = 'INCOME' THEN amount
            WHEN type = 'EXPENSE' THEN -amount
        END
    )
    FROM transactions
    WHERE account_id = a.id AND user_id = 4
), 0)
WHERE a.user_id = 4 AND a.currency = 'EUR';

-- RUB счет (начальный баланс 50000.00)
UPDATE accounts a
SET a.balance = 50000.00 + COALESCE((
    SELECT SUM(
        CASE 
            WHEN type = 'INCOME' THEN amount
            WHEN type = 'EXPENSE' THEN -amount
        END
    )
    FROM transactions
    WHERE account_id = a.id AND user_id = 4
), 0)
WHERE a.user_id = 4 AND a.currency = 'RUB';

-- PLN счет (начальный баланс 3000.00)
UPDATE accounts a
SET a.balance = 3000.00 + COALESCE((
    SELECT SUM(
        CASE 
            WHEN type = 'INCOME' THEN amount
            WHEN type = 'EXPENSE' THEN -amount
        END
    )
    FROM transactions
    WHERE account_id = a.id AND user_id = 4
), 0)
WHERE a.user_id = 4 AND a.currency = 'PLN';

-- CNY счет (начальный баланс 10000.00)
UPDATE accounts a
SET a.balance = 10000.00 + COALESCE((
    SELECT SUM(
        CASE 
            WHEN type = 'INCOME' THEN amount
            WHEN type = 'EXPENSE' THEN -amount
        END
    )
    FROM transactions
    WHERE account_id = a.id AND user_id = 4
), 0)
WHERE a.user_id = 4 AND a.currency = 'CNY';

-- ============================================
-- 5. ПРОВЕРКА РЕЗУЛЬТАТОВ
-- ============================================

SELECT 'Данные успешно добавлены!' AS message;
SELECT COUNT(*) AS total_transactions FROM transactions WHERE user_id = 4;
SELECT COUNT(*) AS total_accounts FROM accounts WHERE user_id = 4;
SELECT COUNT(*) AS total_categories FROM categories WHERE user_id = 4;

-- Показываем итоговые балансы счетов
SELECT 
    name,
    account_type,
    currency,
    balance,
    created_at
FROM accounts 
WHERE user_id = 4 
ORDER BY currency;

-- Показываем статистику по месяцам
SELECT 
    DATE_FORMAT(transaction_date, '%Y-%m') AS month,
    type,
    COUNT(*) AS transaction_count,
    SUM(amount) AS total_amount
FROM transactions 
WHERE user_id = 4 
GROUP BY DATE_FORMAT(transaction_date, '%Y-%m'), type
ORDER BY month, type;

