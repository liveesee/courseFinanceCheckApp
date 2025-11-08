-- SQL скрипт для заполнения таблиц БД тестовыми данными за август, сентябрь, октябрь 2025 года
-- Пользователь с id = 1
-- Использование: mysql -u root -p budget_db < add_test_data_aug_sep_oct_2025.sql

USE budget_db;

-- Проверка существования пользователя с id = 1
SET @user_exists = (SELECT COUNT(*) FROM users WHERE id = 1);

SELECT IF(@user_exists = 0, 
    CONCAT('ВНИМАНИЕ: Пользователь с id = 1 не найден! Создайте пользователя перед выполнением скрипта.'),
    CONCAT('Пользователь с id = 1 найден. Начинаем добавление тестовых данных...')
) AS message;

-- ============================================
-- 1. Создание счетов (если их еще нет)
-- ============================================
INSERT INTO accounts (user_id, name, account_type, balance, currency) VALUES
(1, 'Основная карта', 'CARD', 75000.00, 'RUB'),
(1, 'Наличные', 'CASH', 20000.00, 'RUB'),
(1, 'Сберегательный счет', 'SAVINGS', 300000.00, 'RUB'),
(1, 'Кредитная карта', 'CREDIT', -8000.00, 'RUB'),
(1, 'Долларовый счет', 'SAVINGS', 1500.00, 'USD')
ON DUPLICATE KEY UPDATE 
    name = VALUES(name),
    account_type = VALUES(account_type),
    balance = VALUES(balance),
    currency = VALUES(currency);

-- ============================================
-- 2. Создание категорий (если их еще нет)
-- ============================================
-- Категории доходов
INSERT INTO categories (user_id, name, type, description) VALUES
(1, 'Зарплата', 'INCOME', 'Основная заработная плата'),
(1, 'Премия', 'INCOME', 'Премиальные выплаты'),
(1, 'Подработка', 'INCOME', 'Дополнительный заработок'),
(1, 'Фриланс', 'INCOME', 'Работа на фрилансе'),
(1, 'Дивиденды', 'INCOME', 'Доходы от инвестиций')
ON DUPLICATE KEY UPDATE 
    type = VALUES(type),
    description = VALUES(description);

-- Категории расходов
INSERT INTO categories (user_id, name, type, description) VALUES
(1, 'Продукты', 'EXPENSE', 'Покупка продуктов питания'),
(1, 'Транспорт', 'EXPENSE', 'Расходы на транспорт'),
(1, 'Развлечения', 'EXPENSE', 'Кино, театры, рестораны'),
(1, 'Одежда', 'EXPENSE', 'Покупка одежды и обуви'),
(1, 'Здоровье', 'EXPENSE', 'Медицинские услуги и лекарства'),
(1, 'Коммунальные услуги', 'EXPENSE', 'Электричество, вода, газ, интернет'),
(1, 'Образование', 'EXPENSE', 'Курсы, книги, обучение'),
(1, 'Техника', 'EXPENSE', 'Покупка электроники и техники'),
(1, 'Путешествия', 'EXPENSE', 'Поездки и отпуск'),
(1, 'Спорт', 'EXPENSE', 'Спортивное оборудование и абонементы'),
(1, 'Дом', 'EXPENSE', 'Мебель, ремонт, бытовая техника'),
(1, 'Прочее', 'EXPENSE', 'Прочие расходы')
ON DUPLICATE KEY UPDATE 
    type = VALUES(type),
    description = VALUES(description);

-- ============================================
-- 3. Получение ID счетов и категорий
-- ============================================
-- Получаем ID счетов
SET @account_card = (SELECT id FROM accounts WHERE user_id = 1 AND account_type = 'CARD' LIMIT 1);
SET @account_cash = (SELECT id FROM accounts WHERE user_id = 1 AND account_type = 'CASH' LIMIT 1);
SET @account_savings = (SELECT id FROM accounts WHERE user_id = 1 AND account_type = 'SAVINGS' LIMIT 1);
SET @account_credit = (SELECT id FROM accounts WHERE user_id = 1 AND account_type = 'CREDIT' LIMIT 1);
SET @account_usd = (SELECT id FROM accounts WHERE user_id = 1 AND name = 'Долларовый счет' LIMIT 1);

-- Получаем ID категорий доходов
SET @category_income_salary = (SELECT id FROM categories WHERE user_id = 1 AND name = 'Зарплата' AND type = 'INCOME' LIMIT 1);
SET @category_income_bonus = (SELECT id FROM categories WHERE user_id = 1 AND name = 'Премия' AND type = 'INCOME' LIMIT 1);
SET @category_income_freelance = (SELECT id FROM categories WHERE user_id = 1 AND name = 'Фриланс' AND type = 'INCOME' LIMIT 1);
SET @category_income_dividends = (SELECT id FROM categories WHERE user_id = 1 AND name = 'Дивиденды' AND type = 'INCOME' LIMIT 1);

-- Получаем ID категорий расходов
SET @category_expense_food = (SELECT id FROM categories WHERE user_id = 1 AND name = 'Продукты' AND type = 'EXPENSE' LIMIT 1);
SET @category_expense_transport = (SELECT id FROM categories WHERE user_id = 1 AND name = 'Транспорт' AND type = 'EXPENSE' LIMIT 1);
SET @category_expense_entertainment = (SELECT id FROM categories WHERE user_id = 1 AND name = 'Развлечения' AND type = 'EXPENSE' LIMIT 1);
SET @category_expense_clothes = (SELECT id FROM categories WHERE user_id = 1 AND name = 'Одежда' AND type = 'EXPENSE' LIMIT 1);
SET @category_expense_health = (SELECT id FROM categories WHERE user_id = 1 AND name = 'Здоровье' AND type = 'EXPENSE' LIMIT 1);
SET @category_expense_utilities = (SELECT id FROM categories WHERE user_id = 1 AND name = 'Коммунальные услуги' AND type = 'EXPENSE' LIMIT 1);
SET @category_expense_education = (SELECT id FROM categories WHERE user_id = 1 AND name = 'Образование' AND type = 'EXPENSE' LIMIT 1);
SET @category_expense_tech = (SELECT id FROM categories WHERE user_id = 1 AND name = 'Техника' AND type = 'EXPENSE' LIMIT 1);
SET @category_expense_travel = (SELECT id FROM categories WHERE user_id = 1 AND name = 'Путешествия' AND type = 'EXPENSE' LIMIT 1);
SET @category_expense_sport = (SELECT id FROM categories WHERE user_id = 1 AND name = 'Спорт' AND type = 'EXPENSE' LIMIT 1);
SET @category_expense_home = (SELECT id FROM categories WHERE user_id = 1 AND name = 'Дом' AND type = 'EXPENSE' LIMIT 1);

-- ============================================
-- 4. Транзакции за август 2025
-- ============================================
INSERT INTO transactions (user_id, account_id, category_id, type, amount, description, transaction_date) VALUES
-- Доходы за август
(1, @account_card, @category_income_salary, 'INCOME', 120000.00, 'Зарплата за август 2025', '2025-08-05 09:00:00'),
(1, @account_card, @category_income_freelance, 'INCOME', 28000.00, 'Проект на фрилансе', '2025-08-12 15:00:00'),

-- Расходы за август
(1, @account_card, @category_expense_food, 'EXPENSE', 18000.00, 'Покупка продуктов на неделю', '2025-08-02 18:30:00'),
(1, @account_card, @category_expense_food, 'EXPENSE', 17000.00, 'Покупка продуктов', '2025-08-09 17:00:00'),
(1, @account_card, @category_expense_food, 'EXPENSE', 19000.00, 'Покупка продуктов', '2025-08-16 18:00:00'),
(1, @account_card, @category_expense_food, 'EXPENSE', 16000.00, 'Покупка продуктов', '2025-08-23 17:30:00'),

(1, @account_card, @category_expense_transport, 'EXPENSE', 3500.00, 'Заправка автомобиля', '2025-08-03 12:00:00'),
(1, @account_card, @category_expense_transport, 'EXPENSE', 3200.00, 'Заправка автомобиля', '2025-08-10 11:30:00'),
(1, @account_card, @category_expense_transport, 'EXPENSE', 3400.00, 'Заправка автомобиля', '2025-08-17 12:00:00'),
(1, @account_card, @category_expense_transport, 'EXPENSE', 3000.00, 'Проездной на месяц', '2025-08-22 10:00:00'),

(1, @account_card, @category_expense_utilities, 'EXPENSE', 5500.00, 'Оплата коммунальных услуг', '2025-08-05 09:00:00'),
(1, @account_card, @category_expense_utilities, 'EXPENSE', 1200.00, 'Оплата интернета', '2025-08-10 09:00:00'),

(1, @account_card, @category_expense_tech, 'EXPENSE', 15000.00, 'Покупка смартфона', '2025-08-15 14:00:00'),

(1, @account_card, @category_expense_entertainment, 'EXPENSE', 4500.00, 'Вечеринка с друзьями', '2025-08-18 21:00:00'),
(1, @account_card, @category_expense_entertainment, 'EXPENSE', 5500.00, 'Концерт', '2025-08-25 19:00:00'),

(1, @account_card, @category_expense_sport, 'EXPENSE', 8000.00, 'Абонемент в спортзал', '2025-08-20 10:00:00')
ON DUPLICATE KEY UPDATE 
    type = VALUES(type),
    amount = VALUES(amount),
    description = VALUES(description),
    transaction_date = VALUES(transaction_date);

-- ============================================
-- 5. Транзакции за сентябрь 2025
-- ============================================
INSERT INTO transactions (user_id, account_id, category_id, type, amount, description, transaction_date) VALUES
-- Доходы за сентябрь
(1, @account_card, @category_income_salary, 'INCOME', 120000.00, 'Зарплата за сентябрь 2025', '2025-09-05 09:00:00'),
(1, @account_card, @category_income_bonus, 'INCOME', 20000.00, 'Премия за отличную работу', '2025-09-15 10:00:00'),
(1, @account_card, @category_income_freelance, 'INCOME', 30000.00, 'Проект на фрилансе', '2025-09-12 16:00:00'),

-- Расходы за сентябрь
(1, @account_card, @category_expense_food, 'EXPENSE', 17000.00, 'Покупка продуктов', '2025-09-06 17:00:00'),
(1, @account_card, @category_expense_food, 'EXPENSE', 18000.00, 'Покупка продуктов', '2025-09-13 18:00:00'),
(1, @account_card, @category_expense_food, 'EXPENSE', 19000.00, 'Покупка продуктов', '2025-09-20 17:30:00'),
(1, @account_card, @category_expense_food, 'EXPENSE', 16000.00, 'Покупка продуктов', '2025-09-27 18:00:00'),

(1, @account_card, @category_expense_transport, 'EXPENSE', 3500.00, 'Заправка автомобиля', '2025-09-04 12:00:00'),
(1, @account_card, @category_expense_transport, 'EXPENSE', 3300.00, 'Заправка автомобиля', '2025-09-11 11:30:00'),
(1, @account_card, @category_expense_transport, 'EXPENSE', 3200.00, 'Заправка автомобиля', '2025-09-18 12:00:00'),
(1, @account_card, @category_expense_transport, 'EXPENSE', 2800.00, 'Проездной на месяц', '2025-09-25 10:00:00'),

(1, @account_card, @category_expense_utilities, 'EXPENSE', 5500.00, 'Оплата коммунальных услуг', '2025-09-05 09:00:00'),
(1, @account_card, @category_expense_utilities, 'EXPENSE', 1200.00, 'Оплата интернета', '2025-09-10 09:00:00'),

(1, @account_card, @category_expense_education, 'EXPENSE', 8000.00, 'Онлайн курс по дизайну', '2025-09-08 19:00:00'),
(1, @account_card, @category_expense_education, 'EXPENSE', 2500.00, 'Покупка книг', '2025-09-15 18:00:00'),

(1, @account_card, @category_expense_entertainment, 'EXPENSE', 6000.00, 'Поход в театр', '2025-09-12 19:30:00'),
(1, @account_card, @category_expense_entertainment, 'EXPENSE', 5000.00, 'Ресторан с друзьями', '2025-09-19 20:00:00'),

(1, @account_card, @category_expense_clothes, 'EXPENSE', 10000.00, 'Покупка осенней одежды', '2025-09-14 16:00:00'),

(1, @account_card, @category_expense_home, 'EXPENSE', 12000.00, 'Покупка мебели', '2025-09-22 15:00:00')
ON DUPLICATE KEY UPDATE 
    type = VALUES(type),
    amount = VALUES(amount),
    description = VALUES(description),
    transaction_date = VALUES(transaction_date);

-- ============================================
-- 6. Транзакции за октябрь 2025
-- ============================================
INSERT INTO transactions (user_id, account_id, category_id, type, amount, description, transaction_date) VALUES
-- Доходы за октябрь
(1, @account_card, @category_income_salary, 'INCOME', 120000.00, 'Зарплата за октябрь 2025', '2025-10-05 09:00:00'),
(1, @account_card, @category_income_freelance, 'INCOME', 25000.00, 'Проект на фрилансе', '2025-10-10 15:00:00'),
(1, @account_usd, @category_income_dividends, 'INCOME', 150.00, 'Дивиденды по акциям', '2025-10-20 14:00:00'),

-- Расходы за октябрь
(1, @account_card, @category_expense_food, 'EXPENSE', 19000.00, 'Покупка продуктов', '2025-10-04 17:00:00'),
(1, @account_card, @category_expense_food, 'EXPENSE', 18000.00, 'Покупка продуктов', '2025-10-11 18:00:00'),
(1, @account_card, @category_expense_food, 'EXPENSE', 20000.00, 'Покупка продуктов', '2025-10-18 17:30:00'),
(1, @account_card, @category_expense_food, 'EXPENSE', 17000.00, 'Покупка продуктов', '2025-10-25 18:00:00'),

(1, @account_card, @category_expense_transport, 'EXPENSE', 3500.00, 'Заправка автомобиля', '2025-10-05 12:00:00'),
(1, @account_card, @category_expense_transport, 'EXPENSE', 3400.00, 'Заправка автомобиля', '2025-10-12 11:30:00'),
(1, @account_card, @category_expense_transport, 'EXPENSE', 3600.00, 'Заправка автомобиля', '2025-10-19 12:00:00'),
(1, @account_card, @category_expense_transport, 'EXPENSE', 3000.00, 'Проездной на месяц', '2025-10-26 10:00:00'),

(1, @account_card, @category_expense_utilities, 'EXPENSE', 5500.00, 'Оплата коммунальных услуг', '2025-10-05 09:00:00'),
(1, @account_card, @category_expense_utilities, 'EXPENSE', 1200.00, 'Оплата интернета', '2025-10-10 09:00:00'),

(1, @account_card, @category_expense_health, 'EXPENSE', 4000.00, 'Визит к врачу', '2025-10-08 11:00:00'),
(1, @account_card, @category_expense_health, 'EXPENSE', 2500.00, 'Покупка лекарств', '2025-10-15 10:00:00'),

(1, @account_card, @category_expense_clothes, 'EXPENSE', 15000.00, 'Покупка осенней одежды', '2025-10-14 16:00:00'),
(1, @account_card, @category_expense_clothes, 'EXPENSE', 8000.00, 'Покупка обуви', '2025-10-21 15:00:00'),

(1, @account_card, @category_expense_entertainment, 'EXPENSE', 5500.00, 'Поход в кино', '2025-10-12 20:00:00'),
(1, @account_card, @category_expense_entertainment, 'EXPENSE', 4500.00, 'Вечеринка с друзьями', '2025-10-19 21:00:00'),

(1, @account_card, @category_expense_education, 'EXPENSE', 6000.00, 'Онлайн курс по программированию', '2025-10-16 19:00:00'),

(1, @account_card, @category_expense_tech, 'EXPENSE', 25000.00, 'Покупка планшета', '2025-10-28 14:00:00')
ON DUPLICATE KEY UPDATE 
    type = VALUES(type),
    amount = VALUES(amount),
    description = VALUES(description),
    transaction_date = VALUES(transaction_date);

-- ============================================
-- 7. Бюджеты за август, сентябрь, октябрь 2025
-- ============================================
SET @category_expense_food_id = (SELECT id FROM categories WHERE user_id = 1 AND name = 'Продукты' AND type = 'EXPENSE' LIMIT 1);
SET @category_expense_transport_id = (SELECT id FROM categories WHERE user_id = 1 AND name = 'Транспорт' AND type = 'EXPENSE' LIMIT 1);
SET @category_expense_utilities_id = (SELECT id FROM categories WHERE user_id = 1 AND name = 'Коммунальные услуги' AND type = 'EXPENSE' LIMIT 1);

INSERT INTO budgets (user_id, name, start_date, end_date, total_amount, currency, category_id) VALUES
(1, 'Бюджет на август 2025', '2025-08-01', '2025-08-31', 60000.00, 'RUB', @category_expense_food_id),
(1, 'Бюджет на сентябрь 2025', '2025-09-01', '2025-09-30', 65000.00, 'RUB', @category_expense_food_id),
(1, 'Бюджет на октябрь 2025', '2025-10-01', '2025-10-31', 70000.00, 'RUB', @category_expense_food_id),
(1, 'Бюджет на транспорт (август)', '2025-08-01', '2025-08-31', 12000.00, 'RUB', @category_expense_transport_id),
(1, 'Бюджет на транспорт (сентябрь)', '2025-09-01', '2025-09-30', 13000.00, 'RUB', @category_expense_transport_id),
(1, 'Бюджет на транспорт (октябрь)', '2025-10-01', '2025-10-31', 14000.00, 'RUB', @category_expense_transport_id)
ON DUPLICATE KEY UPDATE 
    name = VALUES(name),
    start_date = VALUES(start_date),
    end_date = VALUES(end_date),
    total_amount = VALUES(total_amount),
    currency = VALUES(currency),
    category_id = VALUES(category_id);

-- ============================================
-- 8. Лимиты бюджетов
-- ============================================
SET @budget_august = (SELECT id FROM budgets WHERE user_id = 1 AND name = 'Бюджет на август 2025' LIMIT 1);
SET @budget_september = (SELECT id FROM budgets WHERE user_id = 1 AND name = 'Бюджет на сентябрь 2025' LIMIT 1);
SET @budget_october = (SELECT id FROM budgets WHERE user_id = 1 AND name = 'Бюджет на октябрь 2025' LIMIT 1);

SET @category_expense_health_id = (SELECT id FROM categories WHERE user_id = 1 AND name = 'Здоровье' AND type = 'EXPENSE' LIMIT 1);

INSERT INTO budget_limits (budget_id, category_id, limit_amount) VALUES
-- Лимиты для бюджета на август
(@budget_august, @category_expense_food_id, 25000.00),
(@budget_august, @category_expense_transport_id, 5000.00),
(@budget_august, @category_expense_utilities_id, 7000.00),

-- Лимиты для бюджета на сентябрь
(@budget_september, @category_expense_food_id, 27000.00),
(@budget_september, @category_expense_transport_id, 5500.00),
(@budget_september, @category_expense_utilities_id, 7000.00),

-- Лимиты для бюджета на октябрь
(@budget_october, @category_expense_food_id, 28000.00),
(@budget_october, @category_expense_transport_id, 6000.00),
(@budget_october, @category_expense_utilities_id, 7000.00),
(@budget_october, @category_expense_health_id, 10000.00)
ON DUPLICATE KEY UPDATE 
    limit_amount = VALUES(limit_amount);

-- ============================================
-- 9. Цели бюджета
-- ============================================
INSERT INTO budget_goals (user_id, name, description, target_amount, current_amount, target_date, status, category) VALUES
(1, 'Накопить на отпуск', 'Накопить 300000 рублей на отпуск в Европе', 300000.00, 150000.00, '2026-07-01', 'ACTIVE', 'Путешествия'),
(1, 'Купить новый телефон', 'Накопить на новый смартфон', 100000.00, 50000.00, '2026-02-01', 'ACTIVE', 'Техника'),
(1, 'Резервный фонд', 'Создать резервный фонд на 6 месяцев расходов', 800000.00, 300000.00, '2026-12-31', 'ACTIVE', 'Сбережения')
ON DUPLICATE KEY UPDATE 
    name = VALUES(name),
    description = VALUES(description),
    target_amount = VALUES(target_amount),
    current_amount = VALUES(current_amount),
    target_date = VALUES(target_date),
    status = VALUES(status),
    category = VALUES(category);

-- ============================================
-- Вывод статистики по добавленным данным
-- ============================================
SELECT 'Тестовые данные за август, сентябрь, октябрь 2025 года успешно добавлены!' AS message;

SELECT 
    DATE_FORMAT(transaction_date, '%Y-%m') AS month,
    COUNT(*) AS transactions_count,
    SUM(CASE WHEN type = 'INCOME' THEN amount ELSE 0 END) AS total_income,
    SUM(CASE WHEN type = 'EXPENSE' THEN amount ELSE 0 END) AS total_expense
FROM transactions 
WHERE user_id = 1 
    AND YEAR(transaction_date) = 2025
    AND MONTH(transaction_date) IN (8, 9, 10)
GROUP BY DATE_FORMAT(transaction_date, '%Y-%m')
ORDER BY month;

SELECT 
    (SELECT COUNT(*) FROM transactions WHERE user_id = 1 AND YEAR(transaction_date) = 2025 AND MONTH(transaction_date) IN (8, 9, 10)) AS total_transactions,
    (SELECT COUNT(*) FROM transactions WHERE user_id = 1 AND YEAR(transaction_date) = 2025 AND MONTH(transaction_date) IN (8, 9, 10) AND type = 'INCOME') AS income_transactions,
    (SELECT COUNT(*) FROM transactions WHERE user_id = 1 AND YEAR(transaction_date) = 2025 AND MONTH(transaction_date) IN (8, 9, 10) AND type = 'EXPENSE') AS expense_transactions,
    (SELECT SUM(amount) FROM transactions WHERE user_id = 1 AND YEAR(transaction_date) = 2025 AND MONTH(transaction_date) IN (8, 9, 10) AND type = 'INCOME') AS total_income,
    (SELECT SUM(amount) FROM transactions WHERE user_id = 1 AND YEAR(transaction_date) = 2025 AND MONTH(transaction_date) IN (8, 9, 10) AND type = 'EXPENSE') AS total_expense;

SELECT 
    (SELECT COUNT(*) FROM accounts WHERE user_id = 1) AS accounts_count,
    (SELECT COUNT(*) FROM categories WHERE user_id = 1) AS categories_count,
    (SELECT COUNT(*) FROM budgets WHERE user_id = 1 AND YEAR(start_date) = 2025 AND MONTH(start_date) IN (8, 9, 10)) AS budgets_count,
    (SELECT COUNT(*) FROM budget_limits WHERE budget_id IN (SELECT id FROM budgets WHERE user_id = 1 AND YEAR(start_date) = 2025 AND MONTH(start_date) IN (8, 9, 10))) AS budget_limits_count,
    (SELECT COUNT(*) FROM budget_goals WHERE user_id = 1) AS budget_goals_count;

