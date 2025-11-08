-- SQL скрипт для добавления поля category_id в таблицу budgets
-- Использование: mysql -u root -p budget_db < add_category_id_to_budgets.sql

USE budget_db;

-- Добавляем поле category_id в таблицу budgets
ALTER TABLE budgets 
ADD COLUMN category_id INT NULL AFTER currency;

-- Добавляем внешний ключ для category_id
ALTER TABLE budgets 
ADD CONSTRAINT fk_budgets_category_id 
FOREIGN KEY (category_id) REFERENCES categories(id) ON DELETE SET NULL;

