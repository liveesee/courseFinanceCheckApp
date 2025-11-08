-- Скрипт для безопасного создания администратора в базе данных budget_db
-- Использование: mysql -u root -p budget_db < create_admin_safe.sql
-- или выполнить через MySQL Workbench / phpMyAdmin

-- Использование базы данных
USE budget_db;

-- Создание администратора (если не существует)
-- Пароль по умолчанию: admin (в реальном приложении должен быть хеширован!)
INSERT IGNORE INTO users (username, email, password, role) 
VALUES ('admin', 'admin@budget.local', 'admin', 'ADMIN');

-- Или обновление существующего пользователя до администратора
UPDATE users 
SET role = 'ADMIN', email = 'admin@budget.local'
WHERE username = 'admin' AND role != 'ADMIN';

-- Проверка создания администратора
SELECT 
    id,
    username,
    email,
    role,
    created_at,
    CASE 
        WHEN role = 'ADMIN' THEN 'Администратор создан/обновлен успешно'
        ELSE 'Ошибка: роль не установлена как ADMIN'
    END AS status
FROM users 
WHERE username = 'admin';

