package org.example.server.database;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Менеджер для работы с базой данных MySQL
 */
public class DatabaseManager {
    private static final Logger logger = LoggerFactory.getLogger(DatabaseManager.class);
    private static DatabaseManager instance;
    private Connection connection;
    private String dbUrl;
    private String dbHost;
    private int dbPort;
    private String dbName;
    private String dbUser;
    private String dbPassword;
    
    private DatabaseManager(String dbHost, int dbPort, String dbName, String dbUser, String dbPassword) {
        this.dbHost = dbHost;
        this.dbPort = dbPort;
        this.dbName = dbName;
        this.dbUser = dbUser;
        this.dbPassword = dbPassword;
        this.dbUrl = String.format("jdbc:mysql://%s:%d/%s?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true", 
                dbHost, dbPort, dbName);
        initializeDatabase();
    }
    
    public static synchronized DatabaseManager getInstance(String dbHost, int dbPort, String dbName, String dbUser, String dbPassword) {
        if (instance == null) {
            instance = new DatabaseManager(dbHost, dbPort, dbName, dbUser, dbPassword);
        }
        return instance;
    }
    
    public static synchronized DatabaseManager getInstance() {
        if (instance == null) {
            throw new IllegalStateException("DatabaseManager не инициализирован. Используйте getInstance(...)");
        }
        return instance;
    }
    
    /**
     * Инициализация базы данных и создание таблиц
     */
    private void initializeDatabase() {
        try {
            // Сначала подключаемся без указания базы данных для её создания
            String urlWithoutDb = String.format("jdbc:mysql://%s:%d/?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true", 
                    dbHost, dbPort);
            try (Connection tempConnection = DriverManager.getConnection(urlWithoutDb, dbUser, dbPassword);
                 Statement stmt = tempConnection.createStatement()) {
                stmt.executeUpdate("CREATE DATABASE IF NOT EXISTS " + dbName);
                logger.info("База данных '{}' создана или уже существует", dbName);
            }
            
            // Подключаемся к нужной базе данных
            connection = DriverManager.getConnection(dbUrl, dbUser, dbPassword);
            logger.info("Подключение к базе данных установлено: {}", dbUrl);
            createTables();
        } catch (SQLException e) {
            logger.error("Ошибка подключения к базе данных", e);
            throw new RuntimeException("Не удалось подключиться к базе данных", e);
        }
    }
    
    /**
     * Создание таблиц в базе данных
     * Минимум 5 связанных таблиц для учета личного бюджета
     */
    private void createTables() {
        // 1. Таблица пользователей
        String createUsersTable = "CREATE TABLE IF NOT EXISTS users (" +
                "id INT PRIMARY KEY AUTO_INCREMENT," +
                "username VARCHAR(255) UNIQUE NOT NULL," +
                "email VARCHAR(255) UNIQUE NOT NULL," +
                "password VARCHAR(255) NOT NULL," +
                "role VARCHAR(10) DEFAULT 'USER' CHECK(role IN ('ADMIN', 'USER'))," +
                "default_currency VARCHAR(10) DEFAULT 'BYN'," +
                "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP" +
                ")";
        
        // 2. Таблица счетов пользователей (кошельки, банковские счета)
        String createAccountsTable = "CREATE TABLE IF NOT EXISTS accounts (" +
                "id INT PRIMARY KEY AUTO_INCREMENT," +
                "user_id INT NOT NULL," +
                "name VARCHAR(255) NOT NULL," +
                "account_type VARCHAR(50) NOT NULL," +
                "balance DECIMAL(15,2) DEFAULT 0.0," +
                "currency VARCHAR(10) DEFAULT 'RUB'," +
                "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP," +
                "FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE" +
                ")";
        
        // 3. Таблица категорий доходов/расходов
        String createCategoriesTable = "CREATE TABLE IF NOT EXISTS categories (" +
                "id INT PRIMARY KEY AUTO_INCREMENT," +
                "user_id INT NOT NULL," +
                "name VARCHAR(255) NOT NULL," +
                "type VARCHAR(10) NOT NULL CHECK(type IN ('INCOME', 'EXPENSE'))," +
                "description TEXT," +
                "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP," +
                "FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE," +
                "UNIQUE(user_id, name)" +
                ")";
        
        // 4. Таблица транзакций (доходы и расходы)
        String createTransactionsTable = "CREATE TABLE IF NOT EXISTS transactions (" +
                "id INT PRIMARY KEY AUTO_INCREMENT," +
                "user_id INT NOT NULL," +
                "account_id INT NOT NULL," +
                "category_id INT NOT NULL," +
                "type VARCHAR(10) NOT NULL CHECK(type IN ('INCOME', 'EXPENSE'))," +
                "amount DECIMAL(15,2) NOT NULL CHECK(amount > 0)," +
                "description TEXT," +
                "transaction_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP," +
                "FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE," +
                "FOREIGN KEY (account_id) REFERENCES accounts(id) ON DELETE CASCADE," +
                "FOREIGN KEY (category_id) REFERENCES categories(id) ON DELETE CASCADE" +
                ")";
        
        // 5. Таблица бюджетов (периодные бюджеты)
        String createBudgetsTable = "CREATE TABLE IF NOT EXISTS budgets (" +
                "id INT PRIMARY KEY AUTO_INCREMENT," +
                "user_id INT NOT NULL," +
                "name VARCHAR(255) NOT NULL," +
                "start_date DATE NOT NULL," +
                "end_date DATE NOT NULL," +
                "total_amount DECIMAL(15,2) NOT NULL CHECK(total_amount > 0)," +
                "currency VARCHAR(10) DEFAULT 'RUB'," +
                "category_id INT," +
                "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP," +
                "FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE," +
                "FOREIGN KEY (category_id) REFERENCES categories(id) ON DELETE SET NULL" +
                ")";
        
        // Список индексов для создания
        String[] indexStatements = {
            "CREATE INDEX idx_accounts_user_id ON accounts(user_id)",
            "CREATE INDEX idx_categories_user_id ON categories(user_id)",
            "CREATE INDEX idx_transactions_user_id ON transactions(user_id)",
            "CREATE INDEX idx_transactions_account_id ON transactions(account_id)",
            "CREATE INDEX idx_transactions_category_id ON transactions(category_id)",
            "CREATE INDEX idx_transactions_date ON transactions(transaction_date)",
            "CREATE INDEX idx_budgets_user_id ON budgets(user_id)",
            "CREATE INDEX idx_users_role ON users(role)"
        };
        
        try (Statement stmt = connection.createStatement()) {
            stmt.execute(createUsersTable);
            stmt.execute(createAccountsTable);
            stmt.execute(createCategoriesTable);
            stmt.execute(createTransactionsTable);
            stmt.execute(createBudgetsTable);
            
            // Создаем индексы (игнорируем ошибку, если индекс уже существует)
            for (String indexStmt : indexStatements) {
                try {
                    stmt.execute(indexStmt);
                } catch (SQLException e) {
                    // Индекс уже существует, это нормально
                    if (e.getSQLState().equals("42S11") || e.getSQLState().equals("42000")) {
                        logger.debug("Индекс уже существует, пропускаем: {}", indexStmt);
                    } else {
                        logger.warn("Ошибка при создании индекса: {}", indexStmt, e);
                    }
                }
            }
            
            // Миграция: добавляем колонку category_id в таблицу budgets, если её нет
            migrateBudgetsTable(stmt);
            
            // Миграция: добавляем колонку default_currency в таблицу users, если её нет
            migrateUsersTable(stmt);
            
            logger.info("Таблицы базы данных успешно созданы (7 связанных таблиц)");
        } catch (SQLException e) {
            logger.error("Ошибка при создании таблиц", e);
            throw new RuntimeException("Не удалось создать таблицы", e);
        }
    }
    
    /**
     * Миграция таблицы budgets: добавляет колонку category_id, если её нет
     */
    private void migrateBudgetsTable(Statement stmt) {
        try {
            // Проверяем, существует ли колонка category_id
            String checkColumnSql = "SELECT COUNT(*) as count FROM information_schema.COLUMNS " +
                    "WHERE TABLE_SCHEMA = DATABASE() " +
                    "AND TABLE_NAME = 'budgets' " +
                    "AND COLUMN_NAME = 'category_id'";
            
            try (var rs = stmt.executeQuery(checkColumnSql)) {
                if (rs.next() && rs.getInt("count") == 0) {
                    // Колонка не существует, добавляем её
                    logger.info("Выполняется миграция: добавление колонки category_id в таблицу budgets");
                    
                    // Добавляем колонку
                    String alterTableSql = "ALTER TABLE budgets " +
                            "ADD COLUMN category_id INT NULL AFTER currency";
                    stmt.execute(alterTableSql);
                    
                    // Добавляем внешний ключ
                    try {
                        String addForeignKeySql = "ALTER TABLE budgets " +
                                "ADD CONSTRAINT fk_budgets_category_id " +
                                "FOREIGN KEY (category_id) REFERENCES categories(id) ON DELETE SET NULL";
                        stmt.execute(addForeignKeySql);
                        logger.info("Миграция успешно выполнена: колонка category_id добавлена");
                    } catch (SQLException e) {
                        // Внешний ключ может уже существовать или быть проблемой с именем
                        if (e.getSQLState().equals("42000") || e.getMessage().contains("Duplicate key")) {
                            logger.debug("Внешний ключ уже существует или конфликтует, пропускаем");
                        } else {
                            logger.warn("Ошибка при добавлении внешнего ключа для category_id: {}", e.getMessage());
                        }
                    }
                } else {
                    logger.debug("Колонка category_id уже существует в таблице budgets");
                }
            }
        } catch (SQLException e) {
            logger.warn("Ошибка при проверке/добавлении колонки category_id: {}", e.getMessage());
            // Не прерываем выполнение, так как это может быть проблемой с правами доступа
        }
    }
    
    /**
     * Миграция таблицы users: добавляет колонку default_currency, если её нет
     */
    private void migrateUsersTable(Statement stmt) {
        try {
            // Проверяем, существует ли колонка default_currency
            String checkColumnSql = "SELECT COUNT(*) as count FROM information_schema.COLUMNS " +
                    "WHERE TABLE_SCHEMA = DATABASE() " +
                    "AND TABLE_NAME = 'users' " +
                    "AND COLUMN_NAME = 'default_currency'";
            
            try (var rs = stmt.executeQuery(checkColumnSql)) {
                if (rs.next() && rs.getInt("count") == 0) {
                    // Колонка не существует, добавляем её
                    logger.info("Выполняется миграция: добавление колонки default_currency в таблицу users");
                    
                    // Добавляем колонку
                    String alterTableSql = "ALTER TABLE users " +
                            "ADD COLUMN default_currency VARCHAR(10) DEFAULT 'BYN' AFTER role";
                    stmt.execute(alterTableSql);
                    
                    logger.info("Миграция успешно выполнена: колонка default_currency добавлена в таблицу users");
                } else {
                    logger.debug("Колонка default_currency уже существует в таблице users");
                }
            }
        } catch (SQLException e) {
            logger.warn("Ошибка при проверке/добавлении колонки default_currency: {}", e.getMessage());
            // Не прерываем выполнение, так как это может быть проблемой с правами доступа
        }
    }
    
    /**
     * Получить соединение с базой данных
     */
    public Connection getConnection() throws SQLException {
        if (connection == null || connection.isClosed()) {
            connection = DriverManager.getConnection(dbUrl, dbUser, dbPassword);
        }
        return connection;
    }
    
    /**
     * Закрыть соединение с базой данных
     */
    public void close() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
                logger.info("Соединение с базой данных закрыто");
            }
        } catch (SQLException e) {
            logger.error("Ошибка при закрытии соединения с базой данных", e);
        }
    }
}

