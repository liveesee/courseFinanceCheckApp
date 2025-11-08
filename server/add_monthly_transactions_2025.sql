-- SQL скрипт для добавления тестовых транзакций в каждый месяц 2025 года до текущего
-- Пользователь с id = 1
-- Использование: mysql -u root -p budget_db < add_monthly_transactions_2025.sql

USE budget_db;

-- Проверка существования пользователя с id = 1
SET @user_exists = (SELECT COUNT(*) FROM users WHERE id = 1);

SELECT IF(@user_exists = 0, 
    CONCAT('ВНИМАНИЕ: Пользователь с id = 1 не найден! Создайте пользователя перед выполнением скрипта.'),
    CONCAT('Пользователь с id = 1 найден. Начинаем добавление транзакций...')
) AS message;

-- Получаем ID счетов пользователя
SET @account_card = (SELECT id FROM accounts WHERE user_id = 1 AND account_type = 'CARD' LIMIT 1);
SET @account_cash = (SELECT id FROM accounts WHERE user_id = 1 AND account_type = 'CASH' LIMIT 1);
SET @account_savings = (SELECT id FROM accounts WHERE user_id = 1 AND account_type = 'SAVINGS' LIMIT 1);
SET @account_credit = (SELECT id FROM accounts WHERE user_id = 1 AND account_type = 'CREDIT' LIMIT 1);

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

-- Если категории не найдены, создаем их
-- Это резервный вариант, если категории еще не созданы

-- ============================================
-- Транзакции за январь 2025
-- ============================================
INSERT INTO transactions (user_id, account_id, category_id, type, amount, description, transaction_date) VALUES
(1, @account_card, @category_income_salary, 'INCOME', 120000.00, 'Зарплата за январь 2025', '2025-01-05 09:00:00'),
(1, @account_card, @category_expense_food, 'EXPENSE', 18000.00, 'Покупка продуктов на неделю', '2025-01-07 18:30:00'),
(1, @account_card, @category_expense_transport, 'EXPENSE', 3500.00, 'Заправка автомобиля', '2025-01-08 12:00:00'),
(1, @account_card, @category_expense_utilities, 'EXPENSE', 5500.00, 'Оплата коммунальных услуг', '2025-01-10 09:00:00'),
(1, @account_card, @category_expense_entertainment, 'EXPENSE', 6000.00, 'Поход в кино и ресторан', '2025-01-12 20:00:00')
ON DUPLICATE KEY UPDATE transaction_date = VALUES(transaction_date);

-- ============================================
-- Транзакции за февраль 2025
-- ============================================
INSERT INTO transactions (user_id, account_id, category_id, type, amount, description, transaction_date) VALUES
(1, @account_card, @category_income_salary, 'INCOME', 120000.00, 'Зарплата за февраль 2025', '2025-02-05 09:00:00'),
(1, @account_card, @category_expense_food, 'EXPENSE', 17000.00, 'Покупка продуктов', '2025-02-09 17:00:00'),
(1, @account_card, @category_expense_clothes, 'EXPENSE', 12000.00, 'Покупка зимней куртки', '2025-02-14 16:00:00'),
(1, @account_card, @category_expense_transport, 'EXPENSE', 3200.00, 'Заправка автомобиля', '2025-02-15 11:30:00'),
(1, @account_card, @category_expense_health, 'EXPENSE', 3000.00, 'Визит к стоматологу', '2025-02-18 11:00:00')
ON DUPLICATE KEY UPDATE transaction_date = VALUES(transaction_date);

-- ============================================
-- Транзакции за март 2025
-- ============================================
INSERT INTO transactions (user_id, account_id, category_id, type, amount, description, transaction_date) VALUES
(1, @account_card, @category_income_salary, 'INCOME', 120000.00, 'Зарплата за март 2025', '2025-03-05 09:00:00'),
(1, @account_card, @category_income_bonus, 'INCOME', 20000.00, 'Премия за отличную работу', '2025-03-15 10:00:00'),
(1, @account_card, @category_expense_food, 'EXPENSE', 19000.00, 'Покупка продуктов', '2025-03-08 18:00:00'),
(1, @account_card, @category_expense_education, 'EXPENSE', 5000.00, 'Онлайн курс по программированию', '2025-03-11 19:00:00'),
(1, @account_card, @category_expense_tech, 'EXPENSE', 35000.00, 'Покупка нового ноутбука', '2025-03-20 13:00:00')
ON DUPLICATE KEY UPDATE transaction_date = VALUES(transaction_date);

-- ============================================
-- Транзакции за апрель 2025
-- ============================================
INSERT INTO transactions (user_id, account_id, category_id, type, amount, description, transaction_date) VALUES
(1, @account_card, @category_income_salary, 'INCOME', 120000.00, 'Зарплата за апрель 2025', '2025-04-05 09:00:00'),
(1, @account_card, @category_expense_food, 'EXPENSE', 16000.00, 'Покупка продуктов', '2025-04-06 17:30:00'),
(1, @account_card, @category_expense_transport, 'EXPENSE', 3000.00, 'Заправка автомобиля', '2025-04-10 11:30:00'),
(1, @account_card, @category_expense_utilities, 'EXPENSE', 5500.00, 'Оплата коммунальных услуг', '2025-04-12 09:00:00'),
(1, @account_card, @category_expense_entertainment, 'EXPENSE', 4500.00, 'Вечеринка с друзьями', '2025-04-18 21:00:00')
ON DUPLICATE KEY UPDATE transaction_date = VALUES(transaction_date);

-- ============================================
-- Транзакции за май 2025
-- ============================================
INSERT INTO transactions (user_id, account_id, category_id, type, amount, description, transaction_date) VALUES
(1, @account_card, @category_income_salary, 'INCOME', 120000.00, 'Зарплата за май 2025', '2025-05-05 09:00:00'),
(1, @account_card, @category_income_freelance, 'INCOME', 25000.00, 'Проект на фрилансе', '2025-05-10 15:00:00'),
(1, @account_card, @category_expense_food, 'EXPENSE', 18000.00, 'Покупка продуктов', '2025-05-07 18:00:00'),
(1, @account_card, @category_expense_travel, 'EXPENSE', 50000.00, 'Поездка на выходные', '2025-05-15 08:00:00'),
(1, @account_card, @category_expense_health, 'EXPENSE', 2500.00, 'Покупка лекарств', '2025-05-22 10:00:00')
ON DUPLICATE KEY UPDATE transaction_date = VALUES(transaction_date);

-- ============================================
-- Транзакции за июнь 2025
-- ============================================
INSERT INTO transactions (user_id, account_id, category_id, type, amount, description, transaction_date) VALUES
(1, @account_card, @category_income_salary, 'INCOME', 120000.00, 'Зарплата за июнь 2025', '2025-06-05 09:00:00'),
(1, @account_card, @category_expense_food, 'EXPENSE', 17000.00, 'Покупка продуктов', '2025-06-08 17:00:00'),
(1, @account_card, @category_expense_transport, 'EXPENSE', 3500.00, 'Заправка автомобиля', '2025-06-12 12:00:00'),
(1, @account_card, @category_expense_education, 'EXPENSE', 2000.00, 'Покупка книг', '2025-06-15 18:00:00'),
(1, @account_card, @category_expense_entertainment, 'EXPENSE', 5500.00, 'Концерт', '2025-06-20 19:00:00')
ON DUPLICATE KEY UPDATE transaction_date = VALUES(transaction_date);

-- ============================================
-- Транзакции за июль 2025
-- ============================================
INSERT INTO transactions (user_id, account_id, category_id, type, amount, description, transaction_date) VALUES
(1, @account_card, @category_income_salary, 'INCOME', 120000.00, 'Зарплата за июль 2025', '2025-07-05 09:00:00'),
(1, @account_card, @category_income_bonus, 'INCOME', 20000.00, 'Премия за отличную работу', '2025-07-15 10:00:00'),
(1, @account_card, @category_expense_food, 'EXPENSE', 19000.00, 'Покупка продуктов', '2025-07-09 18:00:00'),
(1, @account_card, @category_expense_travel, 'EXPENSE', 80000.00, 'Отпуск на море', '2025-07-20 06:00:00'),
(1, @account_card, @category_expense_clothes, 'EXPENSE', 8000.00, 'Покупка летней одежды', '2025-07-25 15:00:00')
ON DUPLICATE KEY UPDATE transaction_date = VALUES(transaction_date);

-- ============================================
-- Транзакции за август 2025
-- ============================================
INSERT INTO transactions (user_id, account_id, category_id, type, amount, description, transaction_date) VALUES
(1, @account_card, @category_income_salary, 'INCOME', 120000.00, 'Зарплата за август 2025', '2025-08-05 09:00:00'),
(1, @account_card, @category_expense_food, 'EXPENSE', 18000.00, 'Покупка продуктов', '2025-08-10 17:30:00'),
(1, @account_card, @category_expense_transport, 'EXPENSE', 3200.00, 'Заправка автомобиля', '2025-08-14 11:00:00'),
(1, @account_card, @category_expense_utilities, 'EXPENSE', 5500.00, 'Оплата коммунальных услуг', '2025-08-15 09:00:00'),
(1, @account_card, @category_expense_tech, 'EXPENSE', 15000.00, 'Покупка смартфона', '2025-08-22 14:00:00')
ON DUPLICATE KEY UPDATE transaction_date = VALUES(transaction_date);

-- ============================================
-- Транзакции за сентябрь 2025
-- ============================================
INSERT INTO transactions (user_id, account_id, category_id, type, amount, description, transaction_date) VALUES
(1, @account_card, @category_income_salary, 'INCOME', 120000.00, 'Зарплата за сентябрь 2025', '2025-09-05 09:00:00'),
(1, @account_card, @category_income_freelance, 'INCOME', 30000.00, 'Проект на фрилансе', '2025-09-12 16:00:00'),
(1, @account_card, @category_expense_food, 'EXPENSE', 17000.00, 'Покупка продуктов', '2025-09-08 18:00:00'),
(1, @account_card, @category_expense_education, 'EXPENSE', 8000.00, 'Онлайн курс по дизайну', '2025-09-15 19:00:00'),
(1, @account_card, @category_expense_entertainment, 'EXPENSE', 6000.00, 'Поход в театр', '2025-09-20 19:30:00')
ON DUPLICATE KEY UPDATE transaction_date = VALUES(transaction_date);

-- ============================================
-- Транзакции за октябрь 2025
-- ============================================
INSERT INTO transactions (user_id, account_id, category_id, type, amount, description, transaction_date) VALUES
(1, @account_card, @category_income_salary, 'INCOME', 120000.00, 'Зарплата за октябрь 2025', '2025-10-05 09:00:00'),
(1, @account_card, @category_expense_food, 'EXPENSE', 19000.00, 'Покупка продуктов', '2025-10-09 17:00:00'),
(1, @account_card, @category_expense_transport, 'EXPENSE', 3500.00, 'Заправка автомобиля', '2025-10-13 12:00:00'),
(1, @account_card, @category_expense_health, 'EXPENSE', 4000.00, 'Визит к врачу', '2025-10-16 11:00:00'),
(1, @account_card, @category_expense_clothes, 'EXPENSE', 15000.00, 'Покупка осенней одежды', '2025-10-22 16:00:00')
ON DUPLICATE KEY UPDATE transaction_date = VALUES(transaction_date);

-- ============================================
-- Транзакции за ноябрь 2025 (текущий месяц)
-- ============================================
INSERT INTO transactions (user_id, account_id, category_id, type, amount, description, transaction_date) VALUES
(1, @account_card, @category_income_salary, 'INCOME', 120000.00, 'Зарплата за ноябрь 2025', '2025-11-01 09:00:00'),
(1, @account_card, @category_income_bonus, 'INCOME', 20000.00, 'Премия за отличную работу', '2025-11-15 10:00:00'),
(1, @account_card, @category_income_freelance, 'INCOME', 25000.00, 'Проект на фрилансе', '2025-11-10 15:00:00'),
(1, @account_card, @category_expense_food, 'EXPENSE', 18000.00, 'Покупка продуктов на неделю', '2025-11-02 18:30:00'),
(1, @account_card, @category_expense_transport, 'EXPENSE', 3500.00, 'Заправка автомобиля', '2025-11-03 12:00:00'),
(1, @account_card, @category_expense_utilities, 'EXPENSE', 5500.00, 'Оплата коммунальных услуг', '2025-11-05 09:00:00'),
(1, @account_card, @category_expense_entertainment, 'EXPENSE', 6000.00, 'Поход в кино и ресторан', '2025-11-05 20:00:00'),
(1, @account_card, @category_expense_clothes, 'EXPENSE', 12000.00, 'Покупка зимней куртки', '2025-11-07 16:00:00'),
(1, @account_card, @category_expense_health, 'EXPENSE', 3000.00, 'Визит к стоматологу', '2025-11-08 11:00:00'),
(1, @account_card, @category_expense_education, 'EXPENSE', 5000.00, 'Онлайн курс по программированию', '2025-11-11 19:00:00'),
(1, @account_card, @category_expense_tech, 'EXPENSE', 35000.00, 'Покупка нового ноутбука', '2025-11-13 13:00:00')
ON DUPLICATE KEY UPDATE transaction_date = VALUES(transaction_date);

-- ============================================
-- Вывод статистики по добавленным данным
-- ============================================
SELECT 'Тестовые транзакции за 2025 год успешно добавлены!' AS message;

SELECT 
    DATE_FORMAT(transaction_date, '%Y-%m') AS month,
    COUNT(*) AS transactions_count,
    SUM(CASE WHEN type = 'INCOME' THEN amount ELSE 0 END) AS total_income,
    SUM(CASE WHEN type = 'EXPENSE' THEN amount ELSE 0 END) AS total_expense
FROM transactions 
WHERE user_id = 1 
    AND YEAR(transaction_date) = 2025
GROUP BY DATE_FORMAT(transaction_date, '%Y-%m')
ORDER BY month;

SELECT 
    (SELECT COUNT(*) FROM transactions WHERE user_id = 1 AND YEAR(transaction_date) = 2025) AS total_transactions_2025,
    (SELECT COUNT(*) FROM transactions WHERE user_id = 1 AND YEAR(transaction_date) = 2025 AND type = 'INCOME') AS income_transactions,
    (SELECT COUNT(*) FROM transactions WHERE user_id = 1 AND YEAR(transaction_date) = 2025 AND type = 'EXPENSE') AS expense_transactions,
    (SELECT SUM(amount) FROM transactions WHERE user_id = 1 AND YEAR(transaction_date) = 2025 AND type = 'INCOME') AS total_income_2025,
    (SELECT SUM(amount) FROM transactions WHERE user_id = 1 AND YEAR(transaction_date) = 2025 AND type = 'EXPENSE') AS total_expense_2025;

