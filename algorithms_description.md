# Описание алгоритмов ключевой бизнес-логики проекта

## 1. Аутентификация и авторизация

### 1.1 Алгоритм входа в систему (LOGIN)

**Клиент:**
```
АЛГОРИТМ: handleLogin(username, password)
ВХОД: username, password
ВЫХОД: boolean (успех/неудача)

1. Отправить запрос на сервер:
   REQUEST = "LOGIN|username|password"
   response = serverClient.sendRequest(REQUEST)

2. Если response == null ИЛИ пустой:
   ВЕРНУТЬ false

3. Разделить ответ по разделителю "|":
   parts = response.split("|")

4. Если parts[0] == "AUTH_SUCCESS":
   a. Извлечь userId из parts[1]
   b. Извлечь email из parts[2]
   c. Извлечь role из parts[3] (если есть, иначе "USER")
   d. Сохранить данные в UserSession:
      UserSession.getInstance().login(userId, username, email, role)
   e. ВЕРНУТЬ true
   
5. Иначе:
   ВЕРНУТЬ false
```

**Сервер:**
```
АЛГОРИТМ: handleLogin(username, password)
ВХОД: username, password
ВЫХОД: String (ответ протокола)

1. Вызвать UserDAO.authenticate(username, password)
   - Поиск пользователя по username
   - Проверка пароля (сравнение хешей)

2. Если пользователь найден И пароль верен:
   ВЕРНУТЬ "AUTH_SUCCESS|userId|email|role"
   
3. Иначе:
   ВЕРНУТЬ "AUTH_FAILED|Неверные учетные данные"
```

### 1.2 Алгоритм регистрации (REGISTER)

**Сервер:**
```
АЛГОРИТМ: handleRegister(username, email, password)
ВХОД: username, email, password
ВЫХОД: String (ответ протокола)

1. ВАЛИДАЦИЯ:
   ЕСЛИ username пустой ИЛИ email пустой ИЛИ password пустой:
      ВЕРНУТЬ "REGISTER_FAILED|Все поля обязательны"

2. ПРОВЕРКА УНИКАЛЬНОСТИ:
   ЕСЛИ userDAO.existsByUsername(username):
      ВЕРНУТЬ "REGISTER_FAILED|Пользователь с таким именем уже существует"
   
   ЕСЛИ userDAO.existsByEmail(email):
      ВЕРНУТЬ "REGISTER_FAILED|Пользователь с таким email уже существует"

3. ОПРЕДЕЛЕНИЕ РОЛИ:
   userCount = userDAO.countUsers()
   ЕСЛИ userCount == 0:
      role = "ADMIN"  // Первый пользователь - администратор
   ИНАЧЕ:
      role = "USER"

4. СОЗДАНИЕ ПОЛЬЗОВАТЕЛЯ:
   newUser = new User(username, email, password)
   newUser.setRole(role)
   newUser.setDefaultCurrency("BYN")
   
   ЕСЛИ userDAO.createUser(newUser):
      ВЕРНУТЬ "REGISTER_SUCCESS|Регистрация успешна"
   ИНАЧЕ:
      ВЕРНУТЬ "REGISTER_FAILED|Ошибка при создании пользователя"
```

---

## 2. Управление транзакциями

### 2.1 Алгоритм создания транзакции

**Сервер:**
```
АЛГОРИТМ: handleCreateTransaction(userId, accountId, categoryId, amount, type, description, dateStr)
ВХОД: userId, accountId, categoryId, amount, type, description, dateStr
ВЫХОД: String (ответ протокола)

1. ВАЛИДАЦИЯ:
   ЕСЛИ amount <= 0:
      ВЕРНУТЬ "ERROR|Сумма должна быть больше нуля"
   
   ЕСЛИ type != "INCOME" И type != "EXPENSE":
      ВЕРНУТЬ "ERROR|Тип должен быть INCOME или EXPENSE"

2. ПРОВЕРКА СУЩЕСТВОВАНИЯ СЧЕТА:
   account = accountDAO.findById(accountId)
   ЕСЛИ account == null ИЛИ account.userId != userId:
      ВЕРНУТЬ "ERROR|Счет не найден или не принадлежит пользователю"

3. ПРОВЕРКА СУЩЕСТВОВАНИЯ КАТЕГОРИИ:
   category = categoryDAO.findById(categoryId)
   ЕСЛИ category == null ИЛИ category.userId != userId:
      ВЕРНУТЬ "ERROR|Категория не найдена или не принадлежит пользователю"

4. ПРОВЕРКА СООТВЕТСТВИЯ ТИПА:
   ЕСЛИ category.type != type:
      ВЕРНУТЬ "ERROR|Тип категории не соответствует типу транзакции"

5. ВЫЧИСЛЕНИЕ НОВОГО БАЛАНСА:
   ЕСЛИ type == "INCOME":
      newBalance = account.balance + amount
   ИНАЧЕ:  // EXPENSE
      ЕСЛИ account.balance < amount:
         ВЕРНУТЬ "ERROR|Недостаточно средств на счете"
      newBalance = account.balance - amount

6. СОЗДАНИЕ ТРАНЗАКЦИИ:
   transaction = new Transaction(userId, accountId, categoryId, amount, type, description)
   
   ЕСЛИ dateStr != null И dateStr не пустой:
      date = LocalDate.parse(dateStr, "yyyy-MM-dd")
      transaction.setTransactionDate(date.atStartOfDay())
   ИНАЧЕ:
      transaction.setTransactionDate(LocalDateTime.now())
   
   ЕСЛИ НЕ transactionDAO.createTransaction(transaction):
      ВЕРНУТЬ "ERROR|Ошибка при создании транзакции"

7. ОБНОВЛЕНИЕ БАЛАНСА СЧЕТА:
   accountDAO.updateBalance(accountId, newBalance)

8. ВЕРНУТЬ "OK|Транзакция создана"
```

### 2.2 Алгоритм удаления транзакции (с откатом баланса)

**Сервер:**
```
АЛГОРИТМ: handleDeleteTransaction(userId, transactionId)
ВХОД: userId, transactionId
ВЫХОД: String (ответ протокола)

1. ПОЛУЧЕНИЕ ТРАНЗАКЦИИ:
   transaction = transactionDAO.findById(transactionId)
   ЕСЛИ transaction == null ИЛИ transaction.userId != userId:
      ВЕРНУТЬ "ERROR|Транзакция не найдена или не принадлежит пользователю"

2. ПОЛУЧЕНИЕ СЧЕТА:
   account = accountDAO.findById(transaction.accountId)
   ЕСЛИ account == null:
      ВЕРНУТЬ "ERROR|Счет не найден"

3. ОТКАТ БАЛАНСА:
   ЕСЛИ transaction.type == "INCOME":
      newBalance = account.balance - transaction.amount
   ИНАЧЕ:  // EXPENSE
      newBalance = account.balance + transaction.amount
   
   ЕСЛИ newBalance < 0 И transaction.type == "INCOME":
      ЛОГИРОВАТЬ предупреждение о возможном отрицательном балансе

4. УДАЛЕНИЕ ТРАНЗАКЦИИ:
   ЕСЛИ transactionDAO.deleteTransaction(transactionId):
      accountDAO.updateBalance(account.id, newBalance)
      ВЕРНУТЬ "OK|Транзакция удалена"
   ИНАЧЕ:
      ВЕРНУТЬ "ERROR|Ошибка при удалении транзакции"
```

---

## 3. Конвертация валют

### 3.1 Алгоритм конвертации валют

**Клиент:**
```
АЛГОРИТМ: convertCurrency(amount, fromCurrency, toCurrency)
ВХОД: amount (сумма), fromCurrency (исходная валюта), toCurrency (целевая валюта)
ВЫХОД: double (конвертированная сумма)

1. ПРОВЕРКА ВАЛИДНОСТИ:
   ЕСЛИ fromCurrency == null ИЛИ toCurrency == null:
      ВЕРНУТЬ amount

2. ПРОВЕРКА РАВЕНСТВА:
   ЕСЛИ fromCurrency == toCurrency:
      ВЕРНУТЬ amount

3. ИНИЦИАЛИЗАЦИЯ КУРСОВ К BYN (базовая валюта):
   exchangeRatesToBYN = {
      "BYN": 1.0,
      "USD": 3.25,
      "EUR": 3.55,
      "RUB": 0.036,
      "PLN": 0.82,
      "CNY": 0.47
   }

4. ПОЛУЧЕНИЕ КУРСОВ:
   fromRate = exchangeRatesToBYN.get(fromCurrency.toUpperCase())
   toRate = exchangeRatesToBYN.get(toCurrency.toUpperCase())
   
   ЕСЛИ fromRate == null ИЛИ toRate == null:
      ВЕРНУТЬ amount  // Если валюта не поддерживается, возвращаем исходную сумму

5. КОНВЕРТАЦИЯ:
   // Конвертируем через BYN: fromCurrency -> BYN -> toCurrency
   amountInBYN = amount * fromRate
   convertedAmount = amountInBYN / toRate
   
   ВЕРНУТЬ convertedAmount
```

### 3.2 Алгоритм расчета сумм по категориям с конвертацией

**Клиент:**
```
АЛГОРИТМ: loadTransactionsByType(type)
ВХОД: type ("INCOME" или "EXPENSE")
ВЫХОД: void (обновляет таблицу сумм по категориям)

1. ПОЛУЧЕНИЕ ГЛАВНОЙ ВАЛЮТЫ:
   defaultCurrency = getDefaultCurrency()  // Запрос к серверу

2. ПОЛУЧЕНИЕ ТРАНЗАКЦИЙ:
   allTransactions = transactionService.getTransactions()
   filteredTransactions = фильтровать по type

3. ПОЛУЧЕНИЕ КАТЕГОРИЙ:
   categories = categoryService.getCategories()
   categoryNames = Map<categoryId, categoryName>

4. ПОЛУЧЕНИЕ ВАЛЮТ СЧЕТОВ:
   accounts = accountService.getAccounts()
   accountCurrencies = Map<accountId, currency>

5. ГРУППИРОВКА И КОНВЕРТАЦИЯ:
   categoryTotals = Map<categoryId, totalAmount>
   
   ДЛЯ КАЖДОЙ transaction В filteredTransactions:
      categoryId = transaction.categoryId
      amount = transaction.amount
      accountId = transaction.accountId
      transactionCurrency = accountCurrencies.get(accountId)
      
      // Конвертируем в главную валюту
      convertedAmount = convertCurrency(amount, transactionCurrency, defaultCurrency)
      
      // Суммируем по категориям
      categoryTotals.merge(categoryId, convertedAmount, Double::sum)

6. СОЗДАНИЕ ЗАПИСЕЙ ДЛЯ ТАБЛИЦЫ:
   ДЛЯ КАЖДОЙ (categoryId, totalAmount) В categoryTotals:
      categoryName = categoryNames.get(categoryId)
      categorySummaryData.add(new CategorySummary(categoryName, totalAmount))

7. СОРТИРОВКА:
   Сортировать categorySummaryData по totalAmount (по убыванию)

8. ОБНОВЛЕНИЕ UI:
   Отобразить данные в таблице
```

---

## 4. Аналитика и статистика

### 4.1 Алгоритм расчета расходов по категориям

**Сервер:**
```
АЛГОРИТМ: getExpensesByCategory(userId, startDate, endDate)
ВХОД: userId, startDate, endDate
ВЫХОД: Map<String, Double> (категория -> сумма)

1. ВАЛИДАЦИЯ ДАТ:
   ЕСЛИ startDate == null ИЛИ endDate == null:
      ВЕРНУТЬ пустой Map

2. ПАРСИНГ ДАТ:
   start = LocalDate.parse(startDate, "yyyy-MM-dd")
   end = LocalDate.parse(endDate, "yyyy-MM-dd")

3. ПОЛУЧЕНИЕ ДАННЫХ:
   transactions = transactionDAO.findByUserId(userId)
   categories = categoryDAO.findByUserId(userId)
   categoryNames = Map<categoryId, categoryName>

4. ФИЛЬТРАЦИЯ И ГРУППИРОВКА:
   expensesByCategory = Map<String, Double>
   
   ДЛЯ КАЖДОЙ transaction В transactions:
      ЕСЛИ transaction.type != "EXPENSE":
         ПРОПУСТИТЬ
      
      ЕСЛИ transaction.transactionDate == null:
         ПРОПУСТИТЬ
      
      transDate = transaction.transactionDate.toLocalDate()
      
      ЕСЛИ transDate.isBefore(start) ИЛИ transDate.isAfter(end):
         ПРОПУСТИТЬ
      
      categoryName = categoryNames.getOrDefault(transaction.categoryId, "Unknown")
      expensesByCategory.merge(categoryName, transaction.amount, Double::sum)

5. ВЕРНУТЬ expensesByCategory
```

### 4.2 Алгоритм расчета месячной статистики

**Сервер:**
```
АЛГОРИТМ: getMonthlyStatistics(userId, months)
ВХОД: userId, months (количество месяцев)
ВЫХОД: Map<String, Map<String, Double>> (месяц -> {income, expense, balance})

1. ИНИЦИАЛИЗАЦИЯ:
   monthlyStats = LinkedHashMap<String, Map<String, Double>>
   transactions = transactionDAO.findByUserId(userId)
   now = LocalDate.now()

2. ДЛЯ КАЖДОГО месяца (от months-1 до 0):
   monthStart = now.minusMonths(i).withDayOfMonth(1)
   
   ЕСЛИ monthStart == текущий месяц:
      monthEnd = now
   ИНАЧЕ:
      monthEnd = monthStart.withDayOfMonth(monthStart.lengthOfMonth())
   
   monthKey = monthStart.format("yyyy-MM")
   stats = {income: 0.0, expense: 0.0}

3. ОБРАБОТКА ТРАНЗАКЦИЙ:
   ДЛЯ КАЖДОЙ transaction В transactions:
      ЕСЛИ transaction.transactionDate == null:
         ПРОПУСТИТЬ
      
      transDate = transaction.transactionDate.toLocalDate()
      
      ЕСЛИ transDate.isBefore(monthStart) ИЛИ transDate.isAfter(monthEnd):
         ПРОПУСТИТЬ
      
      type = transaction.type.toLowerCase()  // "income" или "expense"
      stats.merge(type, transaction.amount, Double::sum)

4. РАСЧЕТ БАЛАНСА:
   stats["balance"] = stats["income"] - stats["expense"]
   monthlyStats.put(monthKey, stats)

5. ВЕРНУТЬ monthlyStats
```

---

## 5. Резервное копирование и восстановление

### 5.1 Алгоритм создания резервной копии

**Сервер:**
```
АЛГОРИТМ: createBackup(backupDir)
ВХОД: backupDir (директория для сохранения)
ВЫХОД: String (путь к файлу резервной копии)

1. СОЗДАНИЕ ИМЕНИ ФАЙЛА:
   timestamp = LocalDateTime.now().format("yyyy-MM-dd_HH-mm-ss")
   backupFileName = "backup_" + timestamp + ".sql"
   backupPath = backupDir + "/" + backupFileName
   zipPath = backupPath.replace(".sql", ".zip")

2. СОЗДАНИЕ ДИРЕКТОРИИ:
   ЕСЛИ директория backupDir не существует:
      Создать директорию backupDir

3. СОЗДАНИЕ SQL ДАМПА:
   connection = dbManager.getConnection()
   metaData = connection.getMetaData()
   tables = metaData.getTables(null, null, null, ["TABLE"])
   
   writer = new PrintWriter(new FileWriter(backupPath))
   writer.println("SET FOREIGN_KEY_CHECKS = 0;")
   
   ДЛЯ КАЖДОЙ таблицы В tables:
      dumpTable(connection, writer, tableName)
      // Генерирует DELETE и INSERT команды для всех строк
   
   writer.println("SET FOREIGN_KEY_CHECKS = 1;")
   writer.close()

4. СОЗДАНИЕ ZIP АРХИВА:
   zipFile(backupPath, zipPath)
   
5. УДАЛЕНИЕ ВРЕМЕННОГО SQL ФАЙЛА:
   Удалить backupPath

6. ВЕРНУТЬ zipPath
```

### 5.2 Алгоритм восстановления из резервной копии

**Сервер:**
```
АЛГОРИТМ: restoreBackup(backupFilePath)
ВХОД: backupFilePath (путь к ZIP файлу)
ВЫХОД: boolean (успех/неудача)

1. ВАЛИДАЦИЯ:
   ЕСЛИ backupFilePath не заканчивается на ".zip":
      ВЕРНУТЬ false

2. РАСПАКОВКА:
   extractedDbPath = backupFilePath.replace(".zip", ".sql")
   unzipFile(backupFilePath, parentDir)

3. ВОССТАНОВЛЕНИЕ ИЗ SQL:
   connection = dbManager.getConnection()
   statement = connection.createStatement()
   statement.execute("SET FOREIGN_KEY_CHECKS = 0")
   
   reader = new BufferedReader(new FileReader(extractedDbPath))
   sql = StringBuilder()
   
   ДЛЯ КАЖДОЙ строки В reader:
      ЕСЛИ строка начинается с "--" ИЛИ пустая:
         ПРОПУСТИТЬ
      
      sql.append(строка)
      
      ЕСЛИ строка заканчивается на ";":
         query = sql.toString().trim()
         ЕСЛИ query не пустой:
            statement.execute(query)
         sql.setLength(0)
   
   statement.execute("SET FOREIGN_KEY_CHECKS = 1")
   reader.close()

4. ОЧИСТКА:
   Удалить extractedDbPath

5. ВЕРНУТЬ true
```

---

## 6. Фильтрация и поиск транзакций

### 6.1 Алгоритм фильтрации транзакций по датам

**Сервер:**
```
АЛГОРИТМ: handleGetTransactionsByDateRange(userId, startDate, endDate)
ВХОД: userId, startDate, endDate
ВЫХОД: String (JSON список транзакций)

1. ВАЛИДАЦИЯ:
   ЕСЛИ startDate == null ИЛИ endDate == null:
      ВЕРНУТЬ "ERROR|Даты обязательны"

2. ПОЛУЧЕНИЕ ТРАНЗАКЦИЙ:
   allTransactions = transactionDAO.findByUserId(userId)

3. ПАРСИНГ ДАТ:
   startDateParsed = LocalDate.parse(startDate, "yyyy-MM-dd")
   endDateParsed = LocalDate.parse(endDate, "yyyy-MM-dd")
   start = startDateParsed.atStartOfDay()
   end = endDateParsed.atTime(23, 59, 59)

4. ФИЛЬТРАЦИЯ:
   filtered = allTransactions.stream()
      .filter(t -> t.transactionDate != null)
      .filter(t -> !t.transactionDate.isBefore(start))
      .filter(t -> !t.transactionDate.isAfter(end))
      .collect(Collectors.toList())

5. ФОРМАТИРОВАНИЕ:
   ВЕРНУТЬ formatTransactionsList(filtered)
```

### 6.2 Алгоритм фильтрации транзакций по множественным критериям

**Сервер:**
```
АЛГОРИТМ: handleFilterTransactions(userId, categoryId, type, startDate, endDate)
ВХОД: userId, categoryId, type, startDate, endDate
ВЫХОД: String (JSON список транзакций)

1. ПОЛУЧЕНИЕ ВСЕХ ТРАНЗАКЦИЙ:
   transactions = transactionDAO.findByUserId(userId)

2. ПРИМЕНЕНИЕ ФИЛЬТРОВ:
   filtered = transactions.stream()
      .filter(t -> {
         ЕСЛИ categoryId != null И categoryId не пустой:
            ВЕРНУТЬ t.categoryId == Integer.parseInt(categoryId)
         ИНАЧЕ:
            ВЕРНУТЬ true
      })
      .filter(t -> {
         ЕСЛИ type != null И type не пустой:
            ВЕРНУТЬ t.type.equals(type)
         ИНАЧЕ:
            ВЕРНУТЬ true
      })
      .filter(t -> {
         ЕСЛИ t.transactionDate == null:
            ВЕРНУТЬ false
         
         transDate = t.transactionDate.toLocalDate()
         
         ЕСЛИ startDate != null И startDate не пустой:
            start = LocalDate.parse(startDate, "yyyy-MM-dd")
            ЕСЛИ transDate.isBefore(start):
               ВЕРНУТЬ false
         
         ЕСЛИ endDate != null И endDate не пустой:
            end = LocalDate.parse(endDate, "yyyy-MM-dd")
            ЕСЛИ transDate.isAfter(end):
               ВЕРНУТЬ false
         
         ВЕРНУТЬ true
      })
      .collect(Collectors.toList())

3. ВЕРНУТЬ formatTransactionsList(filtered)
```

---

## 7. Управление правами доступа

### 7.1 Алгоритм проверки прав доступа

**Сервер:**
```
АЛГОРИТМ: isAdmin(userId)
ВХОД: userId
ВЫХОД: boolean

1. ПОЛУЧЕНИЕ ПОЛЬЗОВАТЕЛЯ:
   user = userDAO.findById(userId)

2. ПРОВЕРКА:
   ЕСЛИ user == null:
      ВЕРНУТЬ false
   
   ВЕРНУТЬ user.role.equals("ADMIN")
```

### 7.2 Алгоритм проверки принадлежности данных пользователю

**Сервер:**
```
АЛГОРИТМ: checkOwnership(userId, resourceUserId)
ВХОД: userId (запрашивающий), resourceUserId (владелец ресурса)
ВЫХОД: boolean

1. ПРОВЕРКА:
   ЕСЛИ userId == resourceUserId:
      ВЕРНУТЬ true
   
   // Администратор может работать с любыми данными
   ЕСЛИ isAdmin(userId):
      ВЕРНУТЬ true
   
   ВЕРНУТЬ false
```

---

## 8. Обработка сетевых запросов

### 8.1 Алгоритм обработки запроса на сервере

**Сервер:**
```
АЛГОРИТМ: processRequest(request)
ВХОД: request (строка протокола)
ВЫХОД: String (ответ протокола)

1. ПАРСИНГ ЗАПРОСА:
   parts = request.split("|", -1)  // -1 сохраняет пустые элементы
   ЕСЛИ parts.length == 0:
      ВЕРНУТЬ "ERROR|Неверный формат запроса"
   
   command = parts[0]

2. ОБРАБОТКА КОМАНДЫ:
   SWITCH command:
      CASE "LOGIN":
         ЕСЛИ parts.length >= 3:
            response = requestHandler.handleLogin(parts[1], parts[2])
            ЕСЛИ response начинается с "AUTH_SUCCESS":
               currentUserId = извлечь userId из response
            ВЕРНУТЬ response
         ИНАЧЕ:
            ВЕРНУТЬ "ERROR|Неверный формат команды LOGIN"
      
      CASE "CREATE_TRANSACTION":
         ЕСЛИ parts.length >= 8:
            userId = currentUserId
            ЕСЛИ userId == null:
               ВЕРНУТЬ "ERROR|Требуется авторизация"
            ВЕРНУТЬ requestHandler.handleCreateTransaction(
               userId, parts[1], parts[2], parts[3], parts[4], parts[5], parts[6], parts[7]
            )
         ИНАЧЕ:
            ВЕРНУТЬ "ERROR|Неверный формат команды"
      
      // ... другие команды
      
      DEFAULT:
         ВЕРНУТЬ "ERROR|Неизвестная команда"

3. ОБРАБОТКА ОШИБОК:
   ЕСЛИ возникло исключение:
      ЛОГИРОВАТЬ ошибку
      ВЕРНУТЬ "ERROR|Ошибка при обработке запроса"
```

### 8.2 Алгоритм отправки запроса на клиенте

**Клиент:**
```
АЛГОРИТМ: sendRequest(command, ...params)
ВХОД: command, params (массив параметров)
ВЫХОД: String (ответ сервера)

1. ПРОВЕРКА СОЕДИНЕНИЯ:
   ЕСЛИ НЕ isConnected ИЛИ socket == null ИЛИ socket.isClosed():
      ЕСЛИ НЕ connect():
         ВЕРНУТЬ "ERROR|Нет соединения с сервером"

2. ФОРМИРОВАНИЕ ЗАПРОСА:
   request = command
   ДЛЯ КАЖДОГО param В params:
      request += "|" + (param != null ? param : "")

3. ОТПРАВКА:
   out.println(request)
   out.flush()

4. ПОЛУЧЕНИЕ ОТВЕТА:
   response = in.readLine()
   ЕСЛИ response == null:
      isConnected = false
      ВЕРНУТЬ "ERROR|Пустой ответ от сервера"
   
   response = response.trim()

5. ОБРАБОТКА ПРИВЕТСТВЕННОГО СООБЩЕНИЯ:
   ЕСЛИ response начинается с "OK|Подключение установлено":
      response = in.readLine()  // Читаем следующий ответ

6. ВЕРНУТЬ response
```

---

## 9. Группировка транзакций для аналитики

### 9.1 Алгоритм группировки транзакций по категориям (клиент)

**Клиент:**
```
АЛГОРИТМ: groupTransactionsByCategory(transactions, includeType)
ВХОД: transactions (список), includeType (boolean)
ВЫХОД: Map<String, Double> (ключ -> сумма)

1. ПОЛУЧЕНИЕ КАТЕГОРИЙ:
   categories = categoryService.getCategories()
   categoryNames = Map<categoryId, categoryName>

2. ГРУППИРОВКА:
   result = Map<String, Double>
   
   ДЛЯ КАЖДОЙ transaction В transactions:
      categoryName = categoryNames.getOrDefault(transaction.categoryId, "Unknown")
      currency = transaction.currency != null ? transaction.currency : "BYN"
      
      ЕСЛИ includeType:
         key = categoryName + (transaction.type == "INCOME" ? " (Доход)" : " (Расход)") + " (" + currency + ")"
      ИНАЧЕ:
         key = categoryName + " (" + currency + ")"
      
      result.merge(key, transaction.amount, Double::sum)

3. ВЕРНУТЬ result
```

---

## 10. Обновление баланса счетов

### 10.1 Алгоритм обновления баланса при создании транзакции

**Сервер:**
```
АЛГОРИТМ: updateAccountBalanceOnTransaction(accountId, amount, type)
ВХОД: accountId, amount, type
ВЫХОД: boolean

1. ПОЛУЧЕНИЕ СЧЕТА:
   account = accountDAO.findById(accountId)
   ЕСЛИ account == null:
      ВЕРНУТЬ false

2. ВЫЧИСЛЕНИЕ НОВОГО БАЛАНСА:
   ЕСЛИ type == "INCOME":
      newBalance = account.balance + amount
   ИНАЧЕ:  // EXPENSE
      ЕСЛИ account.balance < amount:
         ВЕРНУТЬ false  // Недостаточно средств
      newBalance = account.balance - amount

3. ОБНОВЛЕНИЕ:
   ВЕРНУТЬ accountDAO.updateBalance(accountId, newBalance)
```

---

## Особенности реализации

### Потокобезопасность
- Сервер использует `ExecutorService` для обработки клиентских запросов
- Каждый клиент обрабатывается в отдельном потоке (`ClientHandler`)
- Используется `ConcurrentHashMap` для отслеживания активных клиентов

### Транзакционность
- Создание транзакции и обновление баланса выполняются последовательно
- При ошибке создания транзакции баланс не обновляется
- При удалении транзакции баланс откатывается автоматически

### Валидация данных
- Все входные данные валидируются на сервере
- Проверка прав доступа выполняется для каждого запроса
- Проверка существования связанных сущностей (счет, категория) перед операциями

### Обработка ошибок
- Все ошибки логируются на сервере
- Клиент получает понятные сообщения об ошибках
- Сетевые ошибки обрабатываются с автоматическим переподключением

