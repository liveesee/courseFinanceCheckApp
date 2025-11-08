-- SQL скрипт для удаления таблицы notifications из базы данных
-- Использование: mysql -u root -p budget_db < drop_notifications_table.sql
-- или выполнить через MySQL Workbench / phpMyAdmin

USE budget_db;

-- Отключаем проверку внешних ключей
SET FOREIGN_KEY_CHECKS = 0;

-- Удаляем таблицу notifications
DROP TABLE IF EXISTS notifications;

-- Включаем проверку внешних ключей обратно
SET FOREIGN_KEY_CHECKS = 1;

SELECT 'Таблица notifications успешно удалена!' AS message;

