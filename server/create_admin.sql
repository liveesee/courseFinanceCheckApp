-- Скрипт для создания администратора в базе данных budget_db
-- Использование: mysql -u root -p budget_db < create_admin.sql
-- или выполнить через MySQL Workbench / phpMyAdmin

-- Использование базы данных
USE budget_db;

-- Удаление администратора, если он уже существует (опционально, раскомментируйте при необходимости)
-- DELETE FROM users WHERE username = 'admin';

-- Создание администратора
-- Пароль: admin (в реальном приложении должен быть хеширован!)
INSERT INTO users (username, email, password, role) 
VALUES ('admin', 'admin@budget.local', 'admin', 'ADMIN')
ON DUPLICATE KEY UPDATE 
    email = 'admin@budget.local',
    password = 'admin',
    role = 'ADMIN';

-- Проверка создания администратора
SELECT id, username, email, role, created_at 
FROM users 
WHERE username = 'admin';

-- Вывод сообщения о успешном создании
SELECT 'Администратор успешно создан!' AS message,
       'Логин: admin' AS username,
       'Пароль: admin' AS password,
       'Роль: ADMIN' AS role;

