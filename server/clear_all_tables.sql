-- SQL скрипт для очистки всех таблиц базы данных
-- Использование: mysql -u root -p budget_db < clear_all_tables.sql
-- или выполнить через MySQL Workbench / phpMyAdmin
--
-- ВНИМАНИЕ: Этот скрипт удалит ВСЕ данные из всех таблиц!
-- Используйте с осторожностью!

USE budget_db;

-- Отключаем проверку внешних ключей для возможности каскадного удаления
SET FOREIGN_KEY_CHECKS = 0;

-- Очистка таблиц в порядке зависимостей (от зависимых к основным)
TRUNCATE TABLE budget_limits;
TRUNCATE TABLE budget_goals;
TRUNCATE TABLE transactions;
TRUNCATE TABLE budgets;
TRUNCATE TABLE accounts;
TRUNCATE TABLE categories;
TRUNCATE TABLE users;

-- Включаем проверку внешних ключей обратно
SET FOREIGN_KEY_CHECKS = 1;

-- Вывод статистики по очищенным таблицам
SELECT 'Все таблицы успешно очищены!' AS message;
SELECT 
    (SELECT COUNT(*) FROM users) AS users_count,
    (SELECT COUNT(*) FROM accounts) AS accounts_count,
    (SELECT COUNT(*) FROM categories) AS categories_count,
    (SELECT COUNT(*) FROM transactions) AS transactions_count,
    (SELECT COUNT(*) FROM budgets) AS budgets_count,
    (SELECT COUNT(*) FROM budget_limits) AS budget_limits_count,
    (SELECT COUNT(*) FROM budget_goals) AS budget_goals_count;

