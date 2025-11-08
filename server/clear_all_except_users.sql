-- SQL скрипт для удаления всех данных из таблиц, кроме пользователей
-- Использование: mysql -u root -p budget_db < clear_all_except_users.sql
-- или выполнить через MySQL Workbench / phpMyAdmin
--
-- ВНИМАНИЕ: Этот скрипт удалит ВСЕ данные из всех таблиц, кроме таблицы users!
-- Пользователи останутся, но все их данные (счета, категории, транзакции, бюджеты) будут удалены!
-- Используйте с осторожностью!

USE budget_db;

-- Отключаем проверку внешних ключей для возможности каскадного удаления
SET FOREIGN_KEY_CHECKS = 0;

-- Очистка таблиц в порядке зависимостей (от зависимых к основным)
-- Начинаем с самых зависимых таблиц

-- 1. Лимиты бюджетов (зависит от budgets и categories)
TRUNCATE TABLE budget_limits;

-- 2. Цели бюджета (зависит от users, но users оставляем)
TRUNCATE TABLE budget_goals;

-- 3. Транзакции (зависит от accounts и categories)
TRUNCATE TABLE transactions;

-- 4. Бюджеты (зависит от users и categories)
TRUNCATE TABLE budgets;

-- 5. Счета (зависит от users)
TRUNCATE TABLE accounts;

-- 6. Категории (зависит от users)
TRUNCATE TABLE categories;

-- Включаем проверку внешних ключей обратно
SET FOREIGN_KEY_CHECKS = 1;

-- Вывод статистики по очищенным таблицам
SELECT 'Все данные успешно удалены, пользователи сохранены!' AS message;

SELECT 
    (SELECT COUNT(*) FROM users) AS users_count,
    (SELECT COUNT(*) FROM accounts) AS accounts_count,
    (SELECT COUNT(*) FROM categories) AS categories_count,
    (SELECT COUNT(*) FROM transactions) AS transactions_count,
    (SELECT COUNT(*) FROM budgets) AS budgets_count,
    (SELECT COUNT(*) FROM budget_limits) AS budget_limits_count,
    (SELECT COUNT(*) FROM budget_goals) AS budget_goals_count;

-- Вывод списка сохраненных пользователей
SELECT 'Сохраненные пользователи:' AS info;
SELECT id, username, email, role, created_at FROM users ORDER BY id;

