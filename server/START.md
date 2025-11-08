# Инструкция по запуску сервера

## Требования

- Java 17 или выше
- Maven 3.6+
- SQLite 3 (встроен в JDBC драйвер)

## Запуск сервера

### Вариант 1: Через Maven (рекомендуется)

```bash
mvn clean compile exec:java
```

### Вариант 2: Компиляция и запуск вручную

```bash
# Компиляция
mvn clean compile

# Запуск
java -cp target/classes:$(mvn dependency:build-classpath -q -DincludeScope=runtime) \
     org.example.server.Server
```

### Вариант 3: С указанием порта

```bash
mvn clean compile exec:java -Dexec.args="8888"
```

Или:

```bash
java -cp target/classes:$(mvn dependency:build-classpath -q -DincludeScope=runtime) \
     org.example.server.Server 8888
```

### Вариант 4: Создание исполняемого JAR

```bash
mvn clean package
java -jar target/server-1.0-SNAPSHOT.jar
```

## Конфигурация

### Порт сервера

По умолчанию сервер запускается на порту **8888**.

Для изменения порта передайте его в качестве аргумента командной строки:

```bash
java org.example.server.Server 9999
```

Или измените константу в `ServerConfig.java`:

```java
public static final int DEFAULT_PORT = 8888;
```

### База данных

База данных SQLite создается автоматически в файле `server.db` в текущей директории.

Для изменения имени БД отредактируйте `ServerConfig.java`:

```java
public static final String DB_NAME = "server.db";
```

### Максимальное количество клиентов

По умолчанию сервер поддерживает до **100** одновременных подключений.

Для изменения лимита отредактируйте `ServerConfig.java`:

```java
public static final int MAX_CLIENTS = 100;
```

## Первый запуск

1. При первом запуске сервер автоматически создаст базу данных SQLite
2. Создаст все необходимые таблицы (users, accounts, categories, transactions, budgets, budget_limits, notifications, budget_goals)
3. Выведет сообщение о готовности принимать подключения:
   ```
   Сервер запущен на порту 8888
   ```

## Структура данных

После первого запуска создается файл `server.db` со следующей структурой:

- **users** - пользователи (id, username, email, password_hash, role)
- **accounts** - счета (id, user_id, name, type, balance, currency)
- **categories** - категории транзакций (id, user_id, name, type, description)
- **transactions** - транзакции (id, user_id, account_id, category_id, amount, type, description, transaction_date)
- **budgets** - бюджеты (id, user_id, name, start_date, end_date, total_amount, currency)
- **budget_limits** - лимиты по категориям в бюджетах (id, budget_id, category_id, limit_amount)
- **notifications** - уведомления (id, user_id, title, message, notification_date, type, is_read)
- **budget_goals** - цели бюджета (id, user_id, name, description, target_amount, target_date, current_amount, status, category)

## Функциональность

Сервер поддерживает все 12 вариантов использования:

1. ✅ Регистрация и авторизация
2-6. ✅ CRUD операции для всех сущностей:
   - Accounts (счета)
   - Categories (категории)
   - Transactions (транзакции)
   - Budgets (бюджеты)
   - Budget Limits (лимиты)
   - Notifications (уведомления)
   - Budget Goals (цели бюджета)
7. ✅ Поиск, фильтрация, сортировка данных
8. ✅ Генерация Excel отчетов (Apache POI)
9. ✅ Аналитика (графики и диаграммы)
10. ✅ Уведомления и напоминания
11. ✅ Планирование бюджета и отслеживание целей
12. ✅ Резервное копирование и восстановление данных

## Логирование

Сервер использует SLF4J для логирования. Логи выводятся в консоль:

- **INFO** - общая информация (запуск, подключения)
- **DEBUG** - детальная информация (входящие/исходящие запросы)
- **ERROR** - ошибки
- **WARN** - предупреждения

## Остановка сервера

Для корректной остановки сервера:

1. Нажмите `Ctrl+C` в терминале
2. Сервер корректно закроет все соединения и базу данных

Или отправьте сигнал завершения:

```bash
kill -SIGTERM <pid>
```

## Резервное копирование

Для создания резервной копии БД используйте клиентское приложение (требуется права администратора):

```
BACKUP_DATA|/path/to/backup/dir
```

Для восстановления:

```
RESTORE_DATA|/path/to/backup/file.zip
```

## Решение проблем

### Ошибка "Address already in use"

Порт занят другим процессом:

```bash
# Найти процесс, использующий порт
lsof -i :8888

# Завершить процесс
kill -9 <PID>
```

Или запустите сервер на другом порту:

```bash
java org.example.server.Server 9999
```

### Ошибка "Database locked"

SQLite файл заблокирован другим процессом:

1. Проверьте, не запущен ли еще один экземпляр сервера
2. Убедитесь, что все клиентские соединения закрыты
3. Проверьте права доступа к файлу `server.db`

### Ошибка при компиляции

Убедитесь, что установлена Java 17+:

```bash
java -version
```

И Maven 3.6+:

```bash
mvn -version
```

### Сервер не запускается

1. Проверьте наличие всех зависимостей: `mvn dependency:resolve`
2. Проверьте логи в консоли
3. Убедитесь, что порт не занят

## Мониторинг

Сервер ведет статистику:

- Количество активных клиентов
- Обработанные запросы
- Ошибки

Для просмотра используйте логи в консоли.

## Тестирование

После запуска сервера:

1. Убедитесь, что сервер выводит: `Сервер запущен на порту 8888`
2. Запустите клиентское приложение
3. Протестируйте основные операции:
   - Регистрация пользователя
   - Авторизация
   - Создание счетов
   - Добавление транзакций

