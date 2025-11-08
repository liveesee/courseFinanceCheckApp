# Сервер для системы учета личного бюджета

Многопоточный TCP Socket сервер на Java с использованием SQLite для хранения данных.
Предметная область: программное средство учета и ведения личного бюджета.

## Структура проекта

```
src/main/java/org/example/server/
├── Server.java                  # Главный класс сервера
├── ClientHandler.java           # Обработчик клиентских соединений (многопоточность)
├── config/
│   └── ServerConfig.java        # Конфигурация сервера
├── database/
│   ├── DatabaseManager.java     # Менеджер базы данных SQLite
│   └── dao/
│       ├── UserDAO.java         # DAO для работы с пользователями
│       ├── AccountDAO.java      # DAO для работы со счетами
│       ├── CategoryDAO.java    # DAO для работы с категориями
│       ├── TransactionDAO.java # DAO для работы с транзакциями
│       ├── BudgetDAO.java       # DAO для работы с бюджетами
│       └── BudgetLimitDAO.java  # DAO для работы с лимитами бюджета
├── handler/
│   └── RequestHandler.java      # Обработчик запросов (вся бизнес-логика)
├── model/
│   ├── User.java                # Модель пользователя
│   ├── Account.java             # Модель счета
│   ├── Category.java           # Модель категории
│   ├── Transaction.java        # Модель транзакции
│   ├── Budget.java             # Модель бюджета
│   └── BudgetLimit.java        # Модель лимита бюджета
└── util/
    └── Protocol.java            # Протокол обмена сообщениями
```

## База данных

### Структура базы данных (6 связанных таблиц):

1. **users** - Пользователи системы
   - id, username, email, password, created_at
   
2. **accounts** - Счета пользователей (карты, наличные, сбережения)
   - id, user_id, name, account_type, balance, currency, created_at
   - Связана с users через FOREIGN KEY
   
3. **categories** - Категории доходов/расходов
   - id, user_id, name, type (INCOME/EXPENSE), description, created_at
   - Связана с users через FOREIGN KEY
   
4. **transactions** - Транзакции (доходы и расходы)
   - id, user_id, account_id, category_id, type, amount, description, transaction_date
   - Связана с users, accounts, categories через FOREIGN KEY
   
5. **budgets** - Бюджеты на периоды
   - id, user_id, name, start_date, end_date, total_amount, currency
   - Связана с users через FOREIGN KEY
   
6. **budget_limits** - Лимиты бюджета по категориям
   - id, budget_id, category_id, limit_amount
   - Связана с budgets и categories через FOREIGN KEY

Все таблицы связаны через внешние ключи с каскадным удалением.

## Основные компоненты

### 1. Server (Server.java)
- Управляет серверным сокетом
- Принимает входящие соединения
- Использует пул потоков (ExecutorService) для параллельной обработки запросов
- Ограничивает максимальное количество одновременных подключений (100)
- Обеспечивает graceful shutdown

### 2. ClientHandler (ClientHandler.java)
- Обрабатывает каждое клиентское соединение в отдельном потоке
- Читает и отправляет данные через TCP Socket
- Обрабатывает команды протокола
- Управляет состоянием авторизации клиента

### 3. RequestHandler (RequestHandler.java)
- **Вся бизнес-логика реализована на стороне сервера**
- Валидация входных данных
- Обработка транзакций с автоматическим обновлением баланса счетов
- Проверка прав доступа (пользователь может работать только со своими данными)
- Валидация типов категорий и транзакций
- Проверка достаточности средств при расходах
- Статистика по бюджетам

### 4. DatabaseManager (DatabaseManager.java)
- Singleton для управления соединением с SQLite
- Инициализирует базу данных и создает все 6 связанных таблиц
- Создает индексы для оптимизации запросов
- Предоставляет соединения для DAO классов

### 5. DAO классы
- **UserDAO**: CRUD операции для пользователей, аутентификация
- **AccountDAO**: CRUD операции для счетов, обновление баланса
- **CategoryDAO**: CRUD операции для категорий, фильтрация по типу
- **TransactionDAO**: CRUD операции для транзакций, статистика
- **BudgetDAO**: CRUD операции для бюджетов, получение активных бюджетов
- **BudgetLimitDAO**: CRUD операции для лимитов бюджета

## Протокол обмена сообщениями

### Команды аутентификации:
- `LOGIN|username|password` - вход
- `REGISTER|username|email|password` - регистрация
- `LOGOUT` - выход

### Команды для работы со счетами:
- `CREATE_ACCOUNT|name|type|balance|currency` - создать счет
- `GET_ACCOUNTS` - получить все счета пользователя
- `UPDATE_ACCOUNT_BALANCE|accountId|newBalance` - обновить баланс

### Команды для работы с категориями:
- `CREATE_CATEGORY|name|type|description` - создать категорию (type: INCOME или EXPENSE)
- `GET_CATEGORIES` - получить все категории пользователя
- `GET_CATEGORIES_BY_TYPE|type` - получить категории по типу

### Команды для работы с транзакциями:
- `CREATE_TRANSACTION|accountId|categoryId|amount|type|description` - создать транзакцию
  - Автоматически обновляет баланс счета
  - Проверяет достаточность средств для расходов
  - Проверяет соответствие типа категории и транзакции
- `GET_TRANSACTIONS` - получить все транзакции пользователя
- `GET_TRANSACTIONS_BY_ACCOUNT|accountId` - получить транзакции по счету
- `GET_TRANSACTIONS_BY_DATE_RANGE|startDate|endDate` - получить транзакции за период (формат: yyyy-MM-dd)
- `DELETE_TRANSACTION|transactionId` - удалить транзакцию (с откатом баланса)

### Команды для работы с бюджетами:
- `CREATE_BUDGET|name|startDate|endDate|totalAmount|currency` - создать бюджет
- `GET_BUDGETS` - получить все бюджеты пользователя
- `GET_ACTIVE_BUDGETS` - получить активные бюджеты (текущая дата в пределах периода)

### Формат ответов:
- `OK|message` - успешная операция
- `ERROR|reason` - ошибка
- `AUTH_SUCCESS|userId|username` - успешная авторизация
- `AUTH_FAILED|reason` - ошибка авторизации
- `REGISTER_SUCCESS|message` - успешная регистрация
- `REGISTER_FAILED|reason` - ошибка регистрации
- `ACCOUNTS_LIST|...` - список счетов (формат: id|name|type|balance|currency;...)
- `CATEGORIES_LIST|...` - список категорий (формат: id|name|type|description;...)
- `TRANSACTIONS_LIST|...` - список транзакций
- `BUDGETS_LIST|...` - список бюджетов

## Запуск сервера

```bash
mvn clean compile
mvn exec:java -Dexec.mainClass="org.example.server.Server" -Dexec.args="8888"
```

Или:

```bash
java -cp target/classes org.example.server.Server [port]
```

По умолчанию сервер запускается на порту 8888.

## Настройки

В `ServerConfig.java` можно изменить:
- Порт сервера (по умолчанию: 8888)
- Имя базы данных (по умолчанию: server.db)
- Максимальное количество клиентов (по умолчанию: 100)

## Особенности реализации

1. **Многопоточность**: Каждый клиент обрабатывается в отдельном потоке через ExecutorService
   - Параллельная обработка запросов от множества клиентов
   - Thread-safe операции с использованием ConcurrentHashMap
   
2. **Бизнес-логика на сервере**: Вся валидация и бизнес-правила реализованы в RequestHandler
   - Проверка прав доступа
   - Валидация данных
   - Автоматическое обновление балансов при транзакциях
   - Проверка соответствия типов
   - Проверка достаточности средств
   
3. **База данных**: 6 связанных таблиц с внешними ключами
   - Каскадное удаление для целостности данных
   - Индексы для оптимизации запросов
   - Проверки на уровне БД (CHECK constraints)
   
4. **Graceful Shutdown**: Корректное завершение работы сервера
   - Закрытие всех соединений
   - Завершение потоков
   - Закрытие соединения с БД

5. **Логирование**: Использование SLF4J для логирования всех операций

## Зависимости

- SQLite JDBC Driver (3.44.1.0)
- SLF4J для логирования (2.0.9)
- Java 17+
