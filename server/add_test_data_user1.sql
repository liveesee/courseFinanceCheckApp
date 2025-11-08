-- SQL скрипт для добавления тестовых данных для пользователя с id = 1
-- Использование: mysql -u root -p budget_db < add_test_data_user1.sql
-- или выполнить через MySQL Workbench / phpMyAdmin
--
-- ВНИМАНИЕ: Убедитесь, что пользователь с id = 1 существует в базе данных!
-- Если пользователя нет, создайте его сначала или используйте существующего пользователя.

USE budget_db;

-- Проверка существования пользователя с id = 1
SET @user_exists = (SELECT COUNT(*) FROM users WHERE id = 1);

-- Если пользователь не существует, выводим предупреждение
SELECT IF(@user_exists = 0, 
    CONCAT('ВНИМАНИЕ: Пользователь с id = 1 не найден! Создайте пользователя перед выполнением скрипта.'),
    CONCAT('Пользователь с id = 1 найден. Начинаем добавление тестовых данных...')
) AS message;

-- ============================================
-- 1. Таблица accounts (Счета)
-- ============================================
INSERT INTO accounts (user_id, name, account_type, balance, currency) VALUES
(1, 'Основная карта', 'CARD', 75000.00, 'RUB'),
(1, 'Наличные', 'CASH', 20000.00, 'RUB'),
(1, 'Сберегательный счет', 'SAVINGS', 300000.00, 'RUB'),
(1, 'Кредитная карта', 'CREDIT', -8000.00, 'RUB'),
(1, 'Долларовый счет', 'SAVINGS', 1500.00, 'USD'),
(1, 'Евро счет', 'SAVINGS', 800.00, 'EUR'),
(1, 'Инвестиционный счет', 'INVESTMENT', 100000.00, 'RUB')
ON DUPLICATE KEY UPDATE 
    name = VALUES(name),
    account_type = VALUES(account_type),
    balance = VALUES(balance),
    currency = VALUES(currency);

-- ============================================
-- 2. Таблица categories (Категории)
-- ============================================
INSERT INTO categories (user_id, name, type, description) VALUES
-- Категории доходов
(1, 'Зарплата', 'INCOME', 'Основная заработная плата'),
(1, 'Премия', 'INCOME', 'Премиальные выплаты'),
(1, 'Подработка', 'INCOME', 'Дополнительный заработок'),
(1, 'Фриланс', 'INCOME', 'Работа на фрилансе'),
(1, 'Дивиденды', 'INCOME', 'Доходы от инвестиций'),
(1, 'Подарки', 'INCOME', 'Полученные подарки в денежной форме'),

-- Категории расходов
(1, 'Продукты', 'EXPENSE', 'Покупка продуктов питания'),
(1, 'Транспорт', 'EXPENSE', 'Расходы на транспорт'),
(1, 'Развлечения', 'EXPENSE', 'Кино, театры, рестораны'),
(1, 'Одежда', 'EXPENSE', 'Покупка одежды и обуви'),
(1, 'Здоровье', 'EXPENSE', 'Медицинские услуги и лекарства'),
(1, 'Коммунальные услуги', 'EXPENSE', 'Электричество, вода, газ, интернет'),
(1, 'Образование', 'EXPENSE', 'Курсы, книги, обучение'),
(1, 'Красота', 'EXPENSE', 'Косметика, салоны красоты'),
(1, 'Путешествия', 'EXPENSE', 'Поездки и отпуск'),
(1, 'Техника', 'EXPENSE', 'Покупка электроники и техники'),
(1, 'Спорт', 'EXPENSE', 'Спортивное оборудование и абонементы'),
(1, 'Дом', 'EXPENSE', 'Мебель, ремонт, бытовая техника'),
(1, 'Подарки', 'EXPENSE', 'Подарки для друзей и близких'),
(1, 'Прочее', 'EXPENSE', 'Прочие расходы')
ON DUPLICATE KEY UPDATE 
    type = VALUES(type),
    description = VALUES(description);

-- ============================================
-- 3. Таблица transactions (Транзакции)
-- ============================================
-- Получаем ID категорий для использования в транзакциях
SET @category_income_salary = (SELECT id FROM categories WHERE user_id = 1 AND name = 'Зарплата' LIMIT 1);
SET @category_income_bonus = (SELECT id FROM categories WHERE user_id = 1 AND name = 'Премия' LIMIT 1);
SET @category_income_freelance = (SELECT id FROM categories WHERE user_id = 1 AND name = 'Фриланс' LIMIT 1);
SET @category_income_dividends = (SELECT id FROM categories WHERE user_id = 1 AND name = 'Дивиденды' LIMIT 1);

SET @category_expense_food = (SELECT id FROM categories WHERE user_id = 1 AND name = 'Продукты' LIMIT 1);
SET @category_expense_transport = (SELECT id FROM categories WHERE user_id = 1 AND name = 'Транспорт' LIMIT 1);
SET @category_expense_entertainment = (SELECT id FROM categories WHERE user_id = 1 AND name = 'Развлечения' LIMIT 1);
SET @category_expense_clothes = (SELECT id FROM categories WHERE user_id = 1 AND name = 'Одежда' LIMIT 1);
SET @category_expense_health = (SELECT id FROM categories WHERE user_id = 1 AND name = 'Здоровье' LIMIT 1);
SET @category_expense_utilities = (SELECT id FROM categories WHERE user_id = 1 AND name = 'Коммунальные услуги' LIMIT 1);
SET @category_expense_education = (SELECT id FROM categories WHERE user_id = 1 AND name = 'Образование' LIMIT 1);
SET @category_expense_tech = (SELECT id FROM categories WHERE user_id = 1 AND name = 'Техника' LIMIT 1);
SET @category_expense_travel = (SELECT id FROM categories WHERE user_id = 1 AND name = 'Путешествия' LIMIT 1);

-- Получаем ID счетов
SET @account_card = (SELECT id FROM accounts WHERE user_id = 1 AND name = 'Основная карта' LIMIT 1);
SET @account_cash = (SELECT id FROM accounts WHERE user_id = 1 AND name = 'Наличные' LIMIT 1);
SET @account_savings = (SELECT id FROM accounts WHERE user_id = 1 AND name = 'Сберегательный счет' LIMIT 1);
SET @account_credit = (SELECT id FROM accounts WHERE user_id = 1 AND name = 'Кредитная карта' LIMIT 1);
SET @account_usd = (SELECT id FROM accounts WHERE user_id = 1 AND name = 'Долларовый счет' LIMIT 1);

-- Транзакции доходов (ноябрь 2025)
INSERT INTO transactions (user_id, account_id, category_id, type, amount, description, transaction_date) VALUES
(1, @account_card, @category_income_salary, 'INCOME', 120000.00, 'Зарплата за ноябрь 2025', '2025-11-01 09:00:00'),
(1, @account_card, @category_income_bonus, 'INCOME', 20000.00, 'Премия за отличную работу', '2025-11-15 10:00:00'),
(1, @account_card, @category_income_freelance, 'INCOME', 25000.00, 'Проект на фрилансе', '2025-11-10 15:00:00'),
(1, @account_usd, @category_income_dividends, 'INCOME', 100.00, 'Дивиденды по акциям', '2025-11-20 14:00:00'),

-- Транзакции расходов (ноябрь 2025)
(1, @account_card, @category_expense_food, 'EXPENSE', 18000.00, 'Покупка продуктов на неделю', '2025-11-02 18:30:00'),
(1, @account_card, @category_expense_food, 'EXPENSE', 15000.00, 'Покупка продуктов', '2025-11-09 17:00:00'),
(1, @account_card, @category_expense_food, 'EXPENSE', 17000.00, 'Покупка продуктов', '2025-11-16 18:00:00'),
(1, @account_card, @category_expense_food, 'EXPENSE', 16000.00, 'Покупка продуктов', '2025-11-23 17:30:00'),

(1, @account_card, @category_expense_transport, 'EXPENSE', 3500.00, 'Заправка автомобиля', '2025-11-03 12:00:00'),
(1, @account_card, @category_expense_transport, 'EXPENSE', 3000.00, 'Заправка автомобиля', '2025-11-10 11:30:00'),
(1, @account_card, @category_expense_transport, 'EXPENSE', 3200.00, 'Заправка автомобиля', '2025-11-17 12:00:00'),
(1, @account_card, @category_expense_transport, 'EXPENSE', 2800.00, 'Проездной на месяц', '2025-11-22 10:00:00'),

(1, @account_card, @category_expense_entertainment, 'EXPENSE', 6000.00, 'Поход в кино и ресторан', '2025-11-05 20:00:00'),
(1, @account_card, @category_expense_entertainment, 'EXPENSE', 4500.00, 'Вечеринка с друзьями', '2025-11-12 21:00:00'),
(1, @account_card, @category_expense_entertainment, 'EXPENSE', 5500.00, 'Концерт', '2025-11-19 19:00:00'),

(1, @account_card, @category_expense_clothes, 'EXPENSE', 12000.00, 'Покупка зимней куртки', '2025-11-07 16:00:00'),
(1, @account_card, @category_expense_clothes, 'EXPENSE', 5000.00, 'Покупка обуви', '2025-11-14 15:00:00'),

(1, @account_card, @category_expense_health, 'EXPENSE', 3000.00, 'Визит к стоматологу', '2025-11-08 11:00:00'),
(1, @account_card, @category_expense_health, 'EXPENSE', 2500.00, 'Покупка лекарств', '2025-11-15 10:00:00'),

(1, @account_card, @category_expense_utilities, 'EXPENSE', 5500.00, 'Оплата коммунальных услуг', '2025-11-05 09:00:00'),
(1, @account_card, @category_expense_utilities, 'EXPENSE', 1200.00, 'Оплата интернета', '2025-11-10 09:00:00'),

(1, @account_card, @category_expense_education, 'EXPENSE', 5000.00, 'Онлайн курс по программированию', '2025-11-11 19:00:00'),
(1, @account_card, @category_expense_education, 'EXPENSE', 2000.00, 'Покупка книг', '2025-11-18 18:00:00'),

(1, @account_card, @category_expense_tech, 'EXPENSE', 35000.00, 'Покупка нового ноутбука', '2025-11-13 13:00:00'),

(1, @account_cash, @category_expense_food, 'EXPENSE', 3000.00, 'Покупка продуктов наличными', '2025-11-20 17:00:00'),
(1, @account_card, @category_expense_transport, 'EXPENSE', 2500.00, 'Такси в аэропорт', '2025-11-25 08:00:00')
ON DUPLICATE KEY UPDATE 
    type = VALUES(type),
    amount = VALUES(amount),
    description = VALUES(description),
    transaction_date = VALUES(transaction_date);

-- ============================================
-- 4. Таблица budgets (Бюджеты)
-- ============================================
SET @category_expense_food_id = (SELECT id FROM categories WHERE user_id = 1 AND name = 'Продукты' LIMIT 1);
SET @category_expense_entertainment_id = (SELECT id FROM categories WHERE user_id = 1 AND name = 'Развлечения' LIMIT 1);
SET @category_expense_transport_id = (SELECT id FROM categories WHERE user_id = 1 AND name = 'Транспорт' LIMIT 1);
SET @category_expense_utilities_id = (SELECT id FROM categories WHERE user_id = 1 AND name = 'Коммунальные услуги' LIMIT 1);

INSERT INTO budgets (user_id, name, start_date, end_date, total_amount, currency, category_id) VALUES
(1, 'Бюджет на ноябрь 2025', '2025-11-01', '2025-11-30', 60000.00, 'RUB', @category_expense_food_id),
(1, 'Бюджет на декабрь 2025', '2025-12-01', '2025-12-31', 65000.00, 'RUB', @category_expense_food_id),
(1, 'Бюджет на развлечения (ноябрь)', '2025-11-01', '2025-11-30', 15000.00, 'RUB', @category_expense_entertainment_id),
(1, 'Бюджет на транспорт (ноябрь)', '2025-11-01', '2025-11-30', 12000.00, 'RUB', @category_expense_transport_id),
(1, 'Бюджет на квартал Q4 2025', '2025-10-01', '2025-12-31', 200000.00, 'RUB', @category_expense_food_id)
ON DUPLICATE KEY UPDATE 
    name = VALUES(name),
    start_date = VALUES(start_date),
    end_date = VALUES(end_date),
    total_amount = VALUES(total_amount),
    currency = VALUES(currency),
    category_id = VALUES(category_id);

-- ============================================
-- 5. Таблица budget_limits (Лимиты бюджета по категориям)
-- ============================================
-- Получаем ID бюджетов
SET @budget_november = (SELECT id FROM budgets WHERE user_id = 1 AND name = 'Бюджет на ноябрь 2025' LIMIT 1);
SET @budget_december = (SELECT id FROM budgets WHERE user_id = 1 AND name = 'Бюджет на декабрь 2025' LIMIT 1);
SET @budget_q4 = (SELECT id FROM budgets WHERE user_id = 1 AND name = 'Бюджет на квартал Q4 2025' LIMIT 1);

SET @category_expense_food_budget = (SELECT id FROM categories WHERE user_id = 1 AND name = 'Продукты' LIMIT 1);
SET @category_expense_transport_budget = (SELECT id FROM categories WHERE user_id = 1 AND name = 'Транспорт' LIMIT 1);
SET @category_expense_utilities_budget = (SELECT id FROM categories WHERE user_id = 1 AND name = 'Коммунальные услуги' LIMIT 1);
SET @category_expense_health_budget = (SELECT id FROM categories WHERE user_id = 1 AND name = 'Здоровье' LIMIT 1);

INSERT INTO budget_limits (budget_id, category_id, limit_amount) VALUES
-- Лимиты для бюджета на ноябрь
(@budget_november, @category_expense_food_budget, 25000.00),
(@budget_november, @category_expense_transport_budget, 5000.00),
(@budget_november, @category_expense_utilities_budget, 7000.00),

-- Лимиты для бюджета на декабрь
(@budget_december, @category_expense_food_budget, 27000.00),
(@budget_december, @category_expense_transport_budget, 5500.00),

-- Лимиты для квартального бюджета
(@budget_q4, @category_expense_food_budget, 75000.00),
(@budget_q4, @category_expense_transport_budget, 15000.00),
(@budget_q4, @category_expense_utilities_budget, 20000.00),
(@budget_q4, @category_expense_health_budget, 10000.00)
ON DUPLICATE KEY UPDATE 
    limit_amount = VALUES(limit_amount);

-- ============================================
-- 6. Таблица budget_goals (Цели бюджета)
-- ============================================
INSERT INTO budget_goals (user_id, name, description, target_amount, current_amount, target_date, status, category) VALUES
(1, 'Накопить на отпуск', 'Накопить 300000 рублей на отпуск в Европе', 300000.00, 150000.00, '2026-07-01', 'ACTIVE', 'Путешествия'),
(1, 'Купить новый телефон', 'Накопить на новый смартфон', 100000.00, 50000.00, '2026-02-01', 'ACTIVE', 'Техника'),
(1, 'Резервный фонд', 'Создать резервный фонд на 6 месяцев расходов', 800000.00, 300000.00, '2026-12-31', 'ACTIVE', 'Сбережения'),
(1, 'Инвестиционный портфель', 'Увеличить инвестиционный портфель до 500000 рублей', 500000.00, 100000.00, '2027-01-01', 'ACTIVE', 'Инвестиции'),
(1, 'Покупка квартиры', 'Накопить первый взнос на квартиру', 5000000.00, 500000.00, '2028-01-01', 'ACTIVE', 'Недвижимость'),
(1, 'Образование', 'Накопить на обучение за границей', 1500000.00, 200000.00, '2027-09-01', 'ACTIVE', 'Образование')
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
SELECT 'Тестовые данные для пользователя с id = 1 успешно добавлены!' AS message;

SELECT 
    (SELECT COUNT(*) FROM accounts WHERE user_id = 1) AS accounts_count,
    (SELECT COUNT(*) FROM categories WHERE user_id = 1) AS categories_count,
    (SELECT COUNT(*) FROM transactions WHERE user_id = 1) AS transactions_count,
    (SELECT COUNT(*) FROM budgets WHERE user_id = 1) AS budgets_count,
    (SELECT COUNT(*) FROM budget_limits WHERE budget_id IN (SELECT id FROM budgets WHERE user_id = 1)) AS budget_limits_count,
    (SELECT COUNT(*) FROM budget_goals WHERE user_id = 1) AS budget_goals_count;

-- Детальная статистика
SELECT 
    'Детальная статистика:' AS info,
    (SELECT COUNT(*) FROM transactions WHERE user_id = 1 AND type = 'INCOME') AS income_transactions,
    (SELECT COUNT(*) FROM transactions WHERE user_id = 1 AND type = 'EXPENSE') AS expense_transactions,
    (SELECT SUM(amount) FROM transactions WHERE user_id = 1 AND type = 'INCOME') AS total_income,
    (SELECT SUM(amount) FROM transactions WHERE user_id = 1 AND type = 'EXPENSE') AS total_expense,
    (SELECT SUM(amount) FROM transactions WHERE user_id = 1 AND type = 'INCOME') - 
    (SELECT SUM(amount) FROM transactions WHERE user_id = 1 AND type = 'EXPENSE') AS balance;

