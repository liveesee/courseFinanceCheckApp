package org.example.server.handler;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import org.example.server.database.dao.*;
import org.example.server.model.*;
import org.example.server.service.AnalyticsService;
import org.example.server.service.BackupService;
import org.example.server.service.ExcelReportService;
import org.example.server.util.Protocol;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Обработчик запросов от клиентов для системы учета личного бюджета
 * Вся бизнес-логика реализована на стороне сервера
 */
public class RequestHandler {
    private static final Logger logger = LoggerFactory.getLogger(RequestHandler.class);
    private final UserDAO userDAO;
    private final AccountDAO accountDAO;
    private final CategoryDAO categoryDAO;
    private final TransactionDAO transactionDAO;
    private final BudgetDAO budgetDAO;
    private final ExcelReportService excelReportService;
    private final BackupService backupService;
    private final AnalyticsService analyticsService;
    
    private static final DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter dateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    
    public RequestHandler(UserDAO userDAO, AccountDAO accountDAO, CategoryDAO categoryDAO,
                         TransactionDAO transactionDAO, BudgetDAO budgetDAO,
                         ExcelReportService excelReportService, BackupService backupService,
                         AnalyticsService analyticsService) {
        this.userDAO = userDAO;
        this.accountDAO = accountDAO;
        this.categoryDAO = categoryDAO;
        this.transactionDAO = transactionDAO;
        this.budgetDAO = budgetDAO;
        this.excelReportService = excelReportService;
        this.backupService = backupService;
        this.analyticsService = analyticsService;
    }
    
    /**
     * Проверка прав доступа
     */
    private boolean isAdmin(int userId) {
        User user = userDAO.findById(userId);
        return user != null && user.isAdmin();
    }
    
    // ========== Аутентификация ==========
    
    /**
     * Обработка запроса на регистрацию
     */
    public String handleRegister(String username, String email, String password) {
        if (username == null || username.trim().isEmpty() ||
            email == null || email.trim().isEmpty() ||
            password == null || password.trim().isEmpty()) {
            return Protocol.REGISTER_FAILED + Protocol.DELIMITER + "Все поля обязательны";
        }
        
        if (userDAO.existsByUsername(username)) {
            return Protocol.REGISTER_FAILED + Protocol.DELIMITER + "Пользователь с таким именем уже существует";
        }
        
        if (userDAO.existsByEmail(email)) {
            return Protocol.REGISTER_FAILED + Protocol.DELIMITER + "Пользователь с таким email уже существует";
        }
        
        // Проверяем, есть ли уже пользователи в базе
        // Если нет - первый пользователь получает роль ADMIN
        int userCount = userDAO.countUsers();
        String role = (userCount == 0) ? Protocol.ROLE_ADMIN : Protocol.ROLE_USER;
        
        User newUser = new User(username, email, password);
        newUser.setRole(role);
        
        if (userDAO.createUser(newUser)) {
            String message = (userCount == 0) 
                ? "Регистрация успешна. Вы получили роль администратора." 
                : "Регистрация успешна";
            logger.info("Пользователь {} зарегистрирован с ролью {}", username, role);
            return Protocol.REGISTER_SUCCESS + Protocol.DELIMITER + message;
        } else {
            return Protocol.REGISTER_FAILED + Protocol.DELIMITER + "Ошибка при создании пользователя";
        }
    }
    
    /**
     * Обработка запроса на аутентификацию
     */
    public String handleLogin(String username, String password) {
        User user = userDAO.authenticate(username, password);
        if (user != null) {
            return Protocol.AUTH_SUCCESS + Protocol.DELIMITER + 
                   user.getId() + Protocol.DELIMITER + 
                   user.getEmail() + Protocol.DELIMITER +
                   (user.getRole() != null ? user.getRole() : Protocol.ROLE_USER);
        } else {
            return Protocol.AUTH_FAILED + Protocol.DELIMITER + "Неверные учетные данные";
        }
    }
    
    // ========== Счета ==========
    
    /**
     * Создать новый счет
     */
    public String handleCreateAccount(int userId, String name, String type, double balance, String currency) {
        if (name == null || name.trim().isEmpty() || type == null || type.trim().isEmpty()) {
            return Protocol.ERROR + Protocol.DELIMITER + "Название и тип счета обязательны";
        }
        
        if (balance < 0) {
            return Protocol.ERROR + Protocol.DELIMITER + "Баланс не может быть отрицательным";
        }
        
        Account account = new Account(userId, name, type, balance, currency != null ? currency : "RUB");
        if (accountDAO.createAccount(account)) {
            return Protocol.OK + Protocol.DELIMITER + "Счет создан";
        } else {
            return Protocol.ERROR + Protocol.DELIMITER + "Ошибка при создании счета";
        }
    }
    
    /**
     * Получить все счета пользователя
     */
    public String handleGetAccounts(int userId) {
        List<Account> accounts = accountDAO.findByUserId(userId);
        return formatAccountsList(accounts);
    }
    
    /**
     * Обновить баланс счета
     */
    public String handleUpdateAccountBalance(int accountId, double newBalance) {
        Account account = accountDAO.findById(accountId);
        if (account == null) {
            return Protocol.ERROR + Protocol.DELIMITER + "Счет не найден";
        }
        
        if (newBalance < 0) {
            return Protocol.ERROR + Protocol.DELIMITER + "Баланс не может быть отрицательным";
        }
        
        if (accountDAO.updateBalance(accountId, newBalance)) {
            return Protocol.OK + Protocol.DELIMITER + "Баланс обновлен";
        } else {
            return Protocol.ERROR + Protocol.DELIMITER + "Ошибка при обновлении баланса";
        }
    }
    
    /**
     * Удалить счет
     */
    public String handleDeleteAccount(int userId, int accountId) {
        Account account = accountDAO.findById(accountId);
        if (account == null || account.getUserId() != userId) {
            return Protocol.ERROR + Protocol.DELIMITER + "Счет не найден или не принадлежит пользователю";
        }
        
        if (accountDAO.deleteAccount(accountId)) {
            return Protocol.OK + Protocol.DELIMITER + "Счет удален";
        } else {
            return Protocol.ERROR + Protocol.DELIMITER + "Ошибка при удалении счета";
        }
    }
    
    // ========== Категории ==========
    
    /**
     * Создать новую категорию
     */
    public String handleCreateCategory(int userId, String name, String type, String description) {
        if (name == null || name.trim().isEmpty() || type == null || type.trim().isEmpty()) {
            return Protocol.ERROR + Protocol.DELIMITER + "Название и тип категории обязательны";
        }
        
        if (!type.equals("INCOME") && !type.equals("EXPENSE")) {
            return Protocol.ERROR + Protocol.DELIMITER + "Тип должен быть INCOME или EXPENSE";
        }
        
        // Описание может быть null или пустым - это допустимо
        String desc = (description != null) ? description : "";
        
        Category category = new Category(userId, name, type, desc);
        if (categoryDAO.createCategory(category)) {
            return Protocol.OK + Protocol.DELIMITER + "Категория создана";
        } else {
            return Protocol.ERROR + Protocol.DELIMITER + "Ошибка при создании категории";
        }
    }
    
    /**
     * Получить все категории пользователя
     */
    public String handleGetCategories(int userId) {
        List<Category> categories = categoryDAO.findByUserId(userId);
        return formatCategoriesList(categories);
    }
    
    /**
     * Получить категории по типу
     */
    public String handleGetCategoriesByType(int userId, String type) {
        if (!type.equals("INCOME") && !type.equals("EXPENSE")) {
            return Protocol.ERROR + Protocol.DELIMITER + "Тип должен быть INCOME или EXPENSE";
        }
        
        List<Category> categories = categoryDAO.findByUserIdAndType(userId, type);
        return formatCategoriesList(categories);
    }
    
    /**
     * Удалить категорию
     */
    public String handleDeleteCategory(int userId, int categoryId) {
        Category category = categoryDAO.findById(categoryId);
        if (category == null || category.getUserId() != userId) {
            return Protocol.ERROR + Protocol.DELIMITER + "Категория не найдена или не принадлежит пользователю";
        }
        
        if (categoryDAO.deleteCategory(categoryId)) {
            return Protocol.OK + Protocol.DELIMITER + "Категория удалена";
        } else {
            return Protocol.ERROR + Protocol.DELIMITER + "Ошибка при удалении категории";
        }
    }
    
    // ========== Транзакции ==========
    
    /**
     * Создать новую транзакцию
     */
    public String handleCreateTransaction(int userId, int accountId, int categoryId, 
                                         double amount, String type, String description, String dateStr) {
        // Валидация
        if (amount <= 0) {
            return Protocol.ERROR + Protocol.DELIMITER + "Сумма должна быть больше нуля";
        }
        
        if (!type.equals("INCOME") && !type.equals("EXPENSE")) {
            return Protocol.ERROR + Protocol.DELIMITER + "Тип должен быть INCOME или EXPENSE";
        }
        
        // Проверка существования счета и категории
        Account account = accountDAO.findById(accountId);
        if (account == null || account.getUserId() != userId) {
            return Protocol.ERROR + Protocol.DELIMITER + "Счет не найден или не принадлежит пользователю";
        }
        
        Category category = categoryDAO.findById(categoryId);
        if (category == null || category.getUserId() != userId) {
            return Protocol.ERROR + Protocol.DELIMITER + "Категория не найдена или не принадлежит пользователю";
        }
        
        // Проверка соответствия типа категории и транзакции
        if (!category.getType().equals(type)) {
            return Protocol.ERROR + Protocol.DELIMITER + "Тип категории не соответствует типу транзакции";
        }
        
        // Бизнес-логика: обновление баланса счета
        double newBalance;
        if (type.equals("INCOME")) {
            newBalance = account.getBalance() + amount;
        } else { // EXPENSE
            if (account.getBalance() < amount) {
                return Protocol.ERROR + Protocol.DELIMITER + "Недостаточно средств на счете";
            }
            newBalance = account.getBalance() - amount;
        }
        
        // Создание транзакции
        Transaction transaction = new Transaction(userId, accountId, categoryId, amount, type, description);
        
        // Установка даты транзакции (если указана, иначе используем текущую дату)
        if (dateStr != null && !dateStr.trim().isEmpty()) {
            try {
                LocalDate date = LocalDate.parse(dateStr, dateFormatter);
                // Устанавливаем дату в начале дня (00:00:00)
                transaction.setTransactionDate(date.atStartOfDay());
            } catch (Exception e) {
                logger.warn("Неверный формат даты транзакции: {}, используем текущую дату", dateStr, e);
                // Используем текущую дату по умолчанию
            }
        }
        
        if (!transactionDAO.createTransaction(transaction)) {
            return Protocol.ERROR + Protocol.DELIMITER + "Ошибка при создании транзакции";
        }
        
        // Обновление баланса счета
        if (!accountDAO.updateBalance(accountId, newBalance)) {
            logger.warn("Транзакция создана, но не удалось обновить баланс счета {}", accountId);
        }
        
        return Protocol.OK + Protocol.DELIMITER + "Транзакция создана";
    }
    
    /**
     * Получить все транзакции пользователя
     */
    public String handleGetTransactions(int userId) {
        List<Transaction> transactions = transactionDAO.findByUserId(userId);
        return formatTransactionsList(transactions);
    }
    
    /**
     * Получить транзакции по счету
     */
    public String handleGetTransactionsByAccount(int userId, int accountId) {
        Account account = accountDAO.findById(accountId);
        if (account == null || account.getUserId() != userId) {
            return Protocol.ERROR + Protocol.DELIMITER + "Счет не найден или не принадлежит пользователю";
        }
        
        List<Transaction> transactions = transactionDAO.findByAccountId(accountId);
        return formatTransactionsList(transactions);
    }
    
    /**
     * Получить транзакции за период
     */
    public String handleGetTransactionsByDateRange(int userId, String startDate, String endDate) {
        if (startDate == null || endDate == null || startDate.trim().isEmpty() || endDate.trim().isEmpty()) {
            return Protocol.ERROR + Protocol.DELIMITER + "Даты обязательны";
        }
        
        try {
            List<Transaction> allTransactions = transactionDAO.findByUserId(userId);
            
            // Фильтруем по датам на стороне сервера
            LocalDate startDateParsed = LocalDate.parse(startDate, dateFormatter);
            LocalDate endDateParsed = LocalDate.parse(endDate, dateFormatter);
            LocalDateTime start = startDateParsed.atStartOfDay();
            LocalDateTime end = endDateParsed.atTime(23, 59, 59);
            
            List<Transaction> filtered = allTransactions.stream()
                    .filter(t -> {
                        LocalDateTime date = t.getTransactionDate();
                        return date != null && !date.isBefore(start) && !date.isAfter(end);
                    })
                    .collect(Collectors.toList());
            
            return formatTransactionsList(filtered);
        } catch (Exception e) {
            logger.error("Ошибка при получении транзакций за период", e);
            return Protocol.ERROR + Protocol.DELIMITER + "Неверный формат даты";
        }
    }
    
    /**
     * Удалить транзакцию (с откатом баланса)
     */
    public String handleDeleteTransaction(int userId, int transactionId) {
        Transaction transaction = transactionDAO.findById(transactionId);
        if (transaction == null || transaction.getUserId() != userId) {
            return Protocol.ERROR + Protocol.DELIMITER + "Транзакция не найдена или не принадлежит пользователю";
        }
        
        Account account = accountDAO.findById(transaction.getAccountId());
        if (account == null) {
            return Protocol.ERROR + Protocol.DELIMITER + "Счет не найден";
        }
        
        // Откат баланса
        double newBalance;
        if (transaction.getType().equals("INCOME")) {
            newBalance = account.getBalance() - transaction.getAmount();
        } else { // EXPENSE
            newBalance = account.getBalance() + transaction.getAmount();
        }
        
        if (newBalance < 0 && transaction.getType().equals("INCOME")) {
            logger.warn("Откат транзакции приведет к отрицательному балансу");
        }
        
        if (transactionDAO.deleteTransaction(transactionId)) {
            accountDAO.updateBalance(account.getId(), newBalance);
            return Protocol.OK + Protocol.DELIMITER + "Транзакция удалена";
        } else {
            return Protocol.ERROR + Protocol.DELIMITER + "Ошибка при удалении транзакции";
        }
    }
    
    // ========== Бюджеты ==========
    
    /**
     * Создать новый бюджет
     */
    public String handleCreateBudget(int userId, String name, String startDateStr, 
                                     String endDateStr, double totalAmount, String currency, Integer categoryId) {
        if (name == null || name.trim().isEmpty()) {
            return Protocol.ERROR + Protocol.DELIMITER + "Название бюджета обязательно";
        }
        
        if (totalAmount <= 0) {
            return Protocol.ERROR + Protocol.DELIMITER + "Сумма бюджета должна быть больше нуля";
        }
        
        if (startDateStr == null || endDateStr == null || startDateStr.trim().isEmpty() || endDateStr.trim().isEmpty()) {
            return Protocol.ERROR + Protocol.DELIMITER + "Даты обязательны";
        }
        
        try {
            LocalDate startDate = LocalDate.parse(startDateStr, dateFormatter);
            LocalDate endDate = LocalDate.parse(endDateStr, dateFormatter);
            
            if (endDate.isBefore(startDate)) {
                return Protocol.ERROR + Protocol.DELIMITER + "Дата окончания должна быть позже даты начала";
            }
            
            // Проверяем, что категория принадлежит пользователю и имеет тип EXPENSE
            if (categoryId != null) {
                Category category = categoryDAO.findById(categoryId);
                if (category == null || category.getUserId() != userId) {
                    return Protocol.ERROR + Protocol.DELIMITER + "Категория не найдена или не принадлежит пользователю";
                }
                if (!"EXPENSE".equals(category.getType())) {
                    return Protocol.ERROR + Protocol.DELIMITER + "Категория должна быть типа EXPENSE";
                }
            }
            
            Budget budget = new Budget(userId, name, startDate, endDate, totalAmount, currency != null ? currency : "RUB", categoryId);
            if (budgetDAO.createBudget(budget)) {
                return Protocol.OK + Protocol.DELIMITER + "Бюджет создан";
            } else {
                return Protocol.ERROR + Protocol.DELIMITER + "Ошибка при создании бюджета";
            }
        } catch (Exception e) {
            logger.error("Ошибка при создании бюджета", e);
            return Protocol.ERROR + Protocol.DELIMITER + "Неверный формат даты";
        }
    }
    
    /**
     * Обновить бюджет
     */
    public String handleUpdateBudget(int userId, int budgetId, String name, String startDateStr, 
                                     String endDateStr, double totalAmount, String currency, Integer categoryId) {
        Budget budget = budgetDAO.findById(budgetId);
        if (budget == null || budget.getUserId() != userId) {
            return Protocol.ERROR + Protocol.DELIMITER + "Бюджет не найден или не принадлежит пользователю";
        }
        
        if (name == null || name.trim().isEmpty()) {
            return Protocol.ERROR + Protocol.DELIMITER + "Название бюджета обязательно";
        }
        
        if (totalAmount <= 0) {
            return Protocol.ERROR + Protocol.DELIMITER + "Сумма бюджета должна быть больше нуля";
        }
        
        if (startDateStr == null || endDateStr == null || startDateStr.trim().isEmpty() || endDateStr.trim().isEmpty()) {
            return Protocol.ERROR + Protocol.DELIMITER + "Даты обязательны";
        }
        
        try {
            LocalDate startDate = LocalDate.parse(startDateStr, dateFormatter);
            LocalDate endDate = LocalDate.parse(endDateStr, dateFormatter);
            
            if (endDate.isBefore(startDate)) {
                return Protocol.ERROR + Protocol.DELIMITER + "Дата окончания должна быть позже даты начала";
            }
            
            // Проверяем, что категория принадлежит пользователю и имеет тип EXPENSE
            if (categoryId != null) {
                Category category = categoryDAO.findById(categoryId);
                if (category == null || category.getUserId() != userId) {
                    return Protocol.ERROR + Protocol.DELIMITER + "Категория не найдена или не принадлежит пользователю";
                }
                if (!"EXPENSE".equals(category.getType())) {
                    return Protocol.ERROR + Protocol.DELIMITER + "Категория должна быть типа EXPENSE";
                }
            }
            
            budget.setName(name);
            budget.setStartDate(startDate);
            budget.setEndDate(endDate);
            budget.setTotalAmount(totalAmount);
            budget.setCurrency(currency != null ? currency : "RUB");
            budget.setCategoryId(categoryId);
            
            if (budgetDAO.updateBudget(budget)) {
                return Protocol.OK + Protocol.DELIMITER + "Бюджет обновлен";
            } else {
                return Protocol.ERROR + Protocol.DELIMITER + "Ошибка при обновлении бюджета";
            }
        } catch (Exception e) {
            logger.error("Ошибка при обновлении бюджета", e);
            return Protocol.ERROR + Protocol.DELIMITER + "Неверный формат даты";
        }
    }
    
    /**
     * Получить все бюджеты пользователя
     */
    public String handleGetBudgets(int userId) {
        List<Budget> budgets = budgetDAO.findByUserId(userId);
        return formatBudgetsList(budgets);
    }
    
    /**
     * Получить активные бюджеты
     */
    public String handleGetActiveBudgets(int userId) {
        List<Budget> budgets = budgetDAO.findActiveBudgets(userId);
        return formatBudgetsList(budgets);
    }
    
    /**
     * Удалить бюджет
     */
    public String handleDeleteBudget(int userId, int budgetId) {
        Budget budget = budgetDAO.findById(budgetId);
        if (budget == null || budget.getUserId() != userId) {
            return Protocol.ERROR + Protocol.DELIMITER + "Бюджет не найден или не принадлежит пользователю";
        }
        
        if (budgetDAO.deleteBudget(budgetId)) {
            return Protocol.OK + Protocol.DELIMITER + "Бюджет удален";
        } else {
            return Protocol.ERROR + Protocol.DELIMITER + "Ошибка при удалении бюджета";
        }
    }
    
    // ========== Вспомогательные методы форматирования ==========
    
    private String formatAccountsList(List<Account> accounts) {
        if (accounts == null || accounts.isEmpty()) {
            return Protocol.ACCOUNTS_LIST + Protocol.DELIMITER;
        }
        StringBuilder response = new StringBuilder(Protocol.ACCOUNTS_LIST + Protocol.DELIMITER);
        for (int i = 0; i < accounts.size(); i++) {
            Account acc = accounts.get(i);
            response.append(acc.getId())
                    .append(Protocol.DELIMITER)
                    .append(acc.getName() != null ? acc.getName() : "")
                    .append(Protocol.DELIMITER)
                    .append(acc.getType() != null ? acc.getType() : "")
                    .append(Protocol.DELIMITER)
                    .append(acc.getBalance())
                    .append(Protocol.DELIMITER)
                    .append(acc.getCurrency() != null ? acc.getCurrency() : "");
            if (i < accounts.size() - 1) response.append(";");
        }
        return response.toString();
    }
    
    private String formatCategoriesList(List<Category> categories) {
        if (categories == null || categories.isEmpty()) {
            return Protocol.CATEGORIES_LIST + Protocol.DELIMITER;
        }
        StringBuilder response = new StringBuilder(Protocol.CATEGORIES_LIST + Protocol.DELIMITER);
        for (int i = 0; i < categories.size(); i++) {
            Category cat = categories.get(i);
            response.append(cat.getId())
                    .append(Protocol.DELIMITER)
                    .append(cat.getName() != null ? cat.getName() : "")
                    .append(Protocol.DELIMITER)
                    .append(cat.getType() != null ? cat.getType() : "")
                    .append(Protocol.DELIMITER)
                    .append(cat.getDescription() != null ? cat.getDescription() : "");
            if (i < categories.size() - 1) response.append(";");
        }
        return response.toString();
    }
    
    private String formatTransactionsList(List<Transaction> transactions) {
        if (transactions == null || transactions.isEmpty()) {
            return Protocol.TRANSACTIONS_LIST + Protocol.DELIMITER;
        }
        StringBuilder response = new StringBuilder(Protocol.TRANSACTIONS_LIST + Protocol.DELIMITER);
        for (int i = 0; i < transactions.size(); i++) {
            Transaction t = transactions.get(i);
            // Получаем валюту из счета
            String currency = "RUB"; // По умолчанию
            Account account = accountDAO.findById(t.getAccountId());
            if (account != null && account.getCurrency() != null) {
                currency = account.getCurrency();
            }
            
            response.append(t.getId())
                    .append(Protocol.DELIMITER)
                    .append(t.getAccountId())
                    .append(Protocol.DELIMITER)
                    .append(t.getCategoryId())
                    .append(Protocol.DELIMITER)
                    .append(t.getType() != null ? t.getType() : "")
                    .append(Protocol.DELIMITER)
                    .append(t.getAmount())
                    .append(Protocol.DELIMITER)
                    .append(t.getDescription() != null ? t.getDescription() : "")
                    .append(Protocol.DELIMITER)
                    .append(t.getTransactionDate() != null ? t.getTransactionDate().format(dateTimeFormatter) : "")
                    .append(Protocol.DELIMITER)
                    .append(currency); // Добавляем валюту
            if (i < transactions.size() - 1) response.append(";");
        }
        return response.toString();
    }
    
    private String formatBudgetsList(List<Budget> budgets) {
        if (budgets == null || budgets.isEmpty()) {
            return Protocol.BUDGETS_LIST + Protocol.DELIMITER;
        }
        StringBuilder response = new StringBuilder(Protocol.BUDGETS_LIST + Protocol.DELIMITER);
        for (int i = 0; i < budgets.size(); i++) {
            Budget b = budgets.get(i);
            // Вычисляем сумму потраченных средств по категории за период бюджета
            double spentAmount = 0.0;
            if (b.getCategoryId() != null && b.getStartDate() != null && b.getEndDate() != null) {
                spentAmount = transactionDAO.getTotalByCategoryAndPeriod(
                    b.getCategoryId(),
                    b.getStartDate().format(dateFormatter) + " 00:00:00",
                    b.getEndDate().format(dateFormatter) + " 23:59:59"
                );
            }
            
            response.append(b.getId())
                    .append(Protocol.DELIMITER)
                    .append(b.getName() != null ? b.getName() : "")
                    .append(Protocol.DELIMITER)
                    .append(b.getStartDate() != null ? b.getStartDate().format(dateFormatter) : "")
                    .append(Protocol.DELIMITER)
                    .append(b.getEndDate() != null ? b.getEndDate().format(dateFormatter) : "")
                    .append(Protocol.DELIMITER)
                    .append(b.getTotalAmount())
                    .append(Protocol.DELIMITER)
                    .append(b.getCurrency() != null ? b.getCurrency() : "")
                    .append(Protocol.DELIMITER)
                    .append(b.getCategoryId() != null ? b.getCategoryId() : "")
                    .append(Protocol.DELIMITER)
                    .append(spentAmount);
            if (i < budgets.size() - 1) response.append(";");
        }
        return response.toString();
    }
    
    // Управление пользователями (только для администратора)
    public String handleCreateUser(int adminId, String username, String email, String password, String role) {
        if (!isAdmin(adminId)) {
            return Protocol.ERROR + Protocol.DELIMITER + "Недостаточно прав доступа";
        }
        User user = new User(username, email, password);
        user.setRole(role != null ? role : "USER");
        if (userDAO.createUser(user)) {
            return Protocol.OK + Protocol.DELIMITER + "Пользователь создан";
        }
        return Protocol.ERROR + Protocol.DELIMITER + "Ошибка при создании пользователя";
    }
    
    public String handleUpdateUser(int adminId, int userId, String username, String email, String password, String role) {
        if (!isAdmin(adminId)) {
            return Protocol.ERROR + Protocol.DELIMITER + "Недостаточно прав доступа";
        }
        User user = userDAO.findById(userId);
        if (user == null) {
            return Protocol.ERROR + Protocol.DELIMITER + "Пользователь не найден";
        }
        user.setUsername(username);
        user.setEmail(email);
        user.setPassword(password);
        user.setRole(role);
        if (userDAO.updateUser(user)) {
            return Protocol.OK + Protocol.DELIMITER + "Пользователь обновлен";
        }
        return Protocol.ERROR + Protocol.DELIMITER + "Ошибка при обновлении пользователя";
    }
    
    /**
     * Получить информацию о пользователе
     */
    public String handleGetUser(int userId) {
        User user = userDAO.findById(userId);
        if (user == null) {
            return Protocol.ERROR + Protocol.DELIMITER + "Пользователь не найден";
        }
        
        return Protocol.OK + Protocol.DELIMITER + 
               user.getId() + Protocol.DELIMITER +
               user.getUsername() + Protocol.DELIMITER +
               user.getEmail() + Protocol.DELIMITER +
               (user.getDefaultCurrency() != null ? user.getDefaultCurrency() : "BYN");
    }
    
    /**
     * Обновление главной валюты пользователя
     */
    public String handleUpdateDefaultCurrency(int userId, String defaultCurrency) {
        User user = userDAO.findById(userId);
        if (user == null) {
            return Protocol.ERROR + Protocol.DELIMITER + "Пользователь не найден";
        }
        
        if (defaultCurrency == null || defaultCurrency.trim().isEmpty()) {
            return Protocol.ERROR + Protocol.DELIMITER + "Валюта не может быть пустой";
        }
        
        // Устанавливаем главную валюту
        user.setDefaultCurrency(defaultCurrency);
        
        // Обновляем пользователя в базе данных
        if (userDAO.updateUser(user)) {
            logger.info("Главная валюта пользователя {} обновлена на {}", userId, defaultCurrency);
            return Protocol.OK + Protocol.DELIMITER + "Главная валюта успешно обновлена";
        } else {
            logger.error("Ошибка при обновлении главной валюты пользователя {}", userId);
            return Protocol.ERROR + Protocol.DELIMITER + "Ошибка при обновлении главной валюты";
        }
    }
    
    /**
     * Обновление профиля пользователем (без прав администратора)
     */
    public String handleUpdateUserProfile(int userId, String username, String email, String password) {
        User user = userDAO.findById(userId);
        if (user == null) {
            return Protocol.ERROR + Protocol.DELIMITER + "Пользователь не найден";
        }
        
        // Проверяем, что username не занят другим пользователем
        if (username != null && !username.trim().isEmpty() && !username.equals(user.getUsername())) {
            User existingUser = userDAO.findByUsername(username);
            if (existingUser != null && existingUser.getId() != userId) {
                return Protocol.ERROR + Protocol.DELIMITER + "Пользователь с таким именем уже существует";
            }
        }
        
        // Проверяем, что email не занят другим пользователем
        if (email != null && !email.trim().isEmpty() && !email.equals(user.getEmail())) {
            if (userDAO.existsByEmail(email)) {
                User existingUser = userDAO.findByEmail(email);
                if (existingUser != null && existingUser.getId() != userId) {
                    return Protocol.ERROR + Protocol.DELIMITER + "Пользователь с таким email уже существует";
                }
            }
        }
        
        // Обновляем только переданные поля
        if (username != null && !username.trim().isEmpty()) {
            user.setUsername(username);
        }
        if (email != null && !email.trim().isEmpty()) {
            user.setEmail(email);
        }
        if (password != null && !password.trim().isEmpty()) {
            user.setPassword(password);
        }
        
        if (userDAO.updateUser(user)) {
            return Protocol.OK + Protocol.DELIMITER + "Профиль успешно обновлен";
        }
        return Protocol.ERROR + Protocol.DELIMITER + "Ошибка при обновлении профиля";
    }
    
    public String handleDeleteUser(int adminId, int userId) {
        if (!isAdmin(adminId)) {
            return Protocol.ERROR + Protocol.DELIMITER + "Недостаточно прав доступа";
        }
        // Админ не может удалить сам себя
        if (adminId == userId) {
            return Protocol.ERROR + Protocol.DELIMITER + "Администратор не может удалить сам себя";
        }
        if (userDAO.deleteUser(userId)) {
            return Protocol.OK + Protocol.DELIMITER + "Пользователь удален";
        }
        return Protocol.ERROR + Protocol.DELIMITER + "Ошибка при удалении пользователя";
    }
    
    public String handleGetAllUsers(int adminId) {
        if (!isAdmin(adminId)) {
            return Protocol.ERROR + Protocol.DELIMITER + "Недостаточно прав доступа";
        }
        List<User> users = userDAO.getAllUsers();
        StringBuilder response = new StringBuilder(Protocol.USERS_LIST + Protocol.DELIMITER);
        for (int i = 0; i < users.size(); i++) {
            User u = users.get(i);
            response.append(u.getId()).append(Protocol.DELIMITER)
                    .append(u.getUsername()).append(Protocol.DELIMITER)
                    .append(u.getEmail()).append(Protocol.DELIMITER)
                    .append(u.getRole()).append(Protocol.DELIMITER)
                    .append(u.getCreatedAt() != null ? u.getCreatedAt().format(dateTimeFormatter) : "");
            if (i < users.size() - 1) response.append(";");
        }
        return response.toString();
    }
    
    // ========== 7. ПОИСК, СОРТИРОВКА, ФИЛЬТРАЦИЯ ==========
    
    public String handleSearchAccounts(int userId, String searchTerm, String sortBy, String sortOrder) {
        List<Account> accounts = accountDAO.searchAccounts(userId, searchTerm, sortBy, sortOrder);
        return formatAccountsList(accounts);
    }
    
    public String handleFilterTransactions(int userId, String categoryId, String type, String startDate, String endDate) {
        try {
            List<Transaction> transactions = transactionDAO.findByUserId(userId);
            
            List<Transaction> filtered = transactions.stream()
                    .filter(t -> {
                        if (categoryId != null && !categoryId.isEmpty()) {
                            try {
                                return t.getCategoryId() == Integer.parseInt(categoryId);
                            } catch (NumberFormatException e) {
                                return false;
                            }
                        }
                        return true;
                    })
                    .filter(t -> type == null || type.isEmpty() || t.getType().equals(type))
                    .filter(t -> {
                        if (t.getTransactionDate() == null) return false;
                        LocalDate transDate = t.getTransactionDate().toLocalDate();
                        if (startDate != null && !startDate.isEmpty()) {
                            try {
                                LocalDate start = LocalDate.parse(startDate, dateFormatter);
                                if (transDate.isBefore(start)) return false;
                            } catch (Exception e) {
                                return false;
                            }
                        }
                        if (endDate != null && !endDate.isEmpty()) {
                            try {
                                LocalDate end = LocalDate.parse(endDate, dateFormatter);
                                if (transDate.isAfter(end)) return false;
                            } catch (Exception e) {
                                return false;
                            }
                        }
                        return true;
                    })
                    .collect(Collectors.toList());
            
            return formatTransactionsList(filtered);
        } catch (Exception e) {
            logger.error("Ошибка при фильтрации транзакций", e);
            return Protocol.ERROR + Protocol.DELIMITER + "Ошибка при обработке запроса";
        }
    }
    
    // ========== 8. ГЕНЕРАЦИЯ EXCEL ОТЧЕТОВ ==========
    
    public String handleGenerateExcelReport(int userId, String startDate, String endDate, String filePath) {
        if (startDate == null || endDate == null || filePath == null || 
            startDate.trim().isEmpty() || endDate.trim().isEmpty() || filePath.trim().isEmpty()) {
            return Protocol.ERROR + Protocol.DELIMITER + "Все параметры обязательны";
        }
        
        try {
            String result = excelReportService.generateTransactionReport(userId, startDate, endDate, filePath);
            if (result != null) {
                return Protocol.EXCEL_REPORT_READY + Protocol.DELIMITER + result;
            }
            return Protocol.ERROR + Protocol.DELIMITER + "Ошибка при создании отчета";
        } catch (Exception e) {
            logger.error("Ошибка при генерации Excel отчета", e);
            return Protocol.ERROR + Protocol.DELIMITER + "Ошибка при создании отчета";
        }
    }
    
    // ========== 9. АНАЛИТИКА ==========
    
    public String handleGetExpenseByCategory(int userId, String startDate, String endDate) {
        if (startDate == null || endDate == null || startDate.trim().isEmpty() || endDate.trim().isEmpty()) {
            return Protocol.ERROR + Protocol.DELIMITER + "Даты обязательны";
        }
        try {
            Map<String, Double> expenses = analyticsService.getExpensesByCategory(userId, startDate, endDate);
            return formatAnalyticsMap(expenses);
        } catch (Exception e) {
            logger.error("Ошибка при получении расходов по категориям", e);
            return Protocol.ERROR + Protocol.DELIMITER + "Ошибка при обработке запроса";
        }
    }
    
    public String handleGetIncomeByCategory(int userId, String startDate, String endDate) {
        if (startDate == null || endDate == null || startDate.trim().isEmpty() || endDate.trim().isEmpty()) {
            return Protocol.ERROR + Protocol.DELIMITER + "Даты обязательны";
        }
        try {
            Map<String, Double> income = analyticsService.getIncomeByCategory(userId, startDate, endDate);
            return formatAnalyticsMap(income);
        } catch (Exception e) {
            logger.error("Ошибка при получении доходов по категориям", e);
            return Protocol.ERROR + Protocol.DELIMITER + "Ошибка при обработке запроса";
        }
    }
    
    public String handleGetMonthlyStatistics(int userId, int months) {
        if (months <= 0) {
            return Protocol.ERROR + Protocol.DELIMITER + "Количество месяцев должно быть больше нуля";
        }
        try {
            Map<String, Map<String, Double>> stats = analyticsService.getMonthlyStatistics(userId, months);
            StringBuilder response = new StringBuilder(Protocol.ANALYTICS_DATA + Protocol.DELIMITER);
            stats.forEach((month, data) -> {
                response.append(month).append(Protocol.DELIMITER)
                        .append(data.getOrDefault("income", 0.0)).append(Protocol.DELIMITER)
                        .append(data.getOrDefault("expense", 0.0)).append(Protocol.DELIMITER)
                        .append(data.getOrDefault("balance", 0.0)).append(";");
            });
            return response.toString();
        } catch (Exception e) {
            logger.error("Ошибка при получении месячной статистики", e);
            return Protocol.ERROR + Protocol.DELIMITER + "Ошибка при обработке запроса";
        }
    }
    
    
    // ========== 12. РЕЗЕРВНОЕ КОПИРОВАНИЕ ==========
    
    public String handleBackupData(int adminId, String backupDir) {
        if (!isAdmin(adminId)) {
            return Protocol.ERROR + Protocol.DELIMITER + "Недостаточно прав доступа";
        }
        String backupPath = backupService.createBackup(backupDir);
        if (backupPath != null) {
            return Protocol.BACKUP_SUCCESS + Protocol.DELIMITER + backupPath;
        }
        return Protocol.ERROR + Protocol.DELIMITER + "Ошибка при создании резервной копии";
    }
    
    /**
     * Получить данные пользователя в JSON формате для резервного копирования (для администратора)
     */
    /**
     * Получить пароль пользователя для резервной копии (только для админа)
     */
    public String handleGetUserPasswordForBackup(int adminId, int userId) {
        if (!isAdmin(adminId)) {
            return Protocol.ERROR + Protocol.DELIMITER + "Недостаточно прав доступа";
        }
        
        try {
            User user = userDAO.findById(userId);
            if (user != null && user.getPassword() != null) {
                return Protocol.OK + Protocol.DELIMITER + user.getPassword();
            } else {
                return Protocol.ERROR + Protocol.DELIMITER + "Пользователь не найден";
            }
        } catch (Exception e) {
            logger.error("Ошибка при получении пароля пользователя для резервной копии", e);
            return Protocol.ERROR + Protocol.DELIMITER + "Ошибка при получении пароля: " + e.getMessage();
        }
    }
    
    public String handleGetUserDataForBackup(int adminId, int userId) {
        if (!isAdmin(adminId)) {
            return Protocol.ERROR + Protocol.DELIMITER + "Недостаточно прав доступа";
        }
        
        try {
            Gson gson = new Gson();
            JsonObject userData = new JsonObject();
            
            // Получаем счета пользователя
            List<Account> accounts = accountDAO.findByUserId(userId);
            JsonArray accountsArray = new JsonArray();
            for (Account account : accounts) {
                JsonObject accountObj = new JsonObject();
                accountObj.addProperty("id", account.getId());
                accountObj.addProperty("name", account.getName());
                accountObj.addProperty("type", account.getType());
                accountObj.addProperty("balance", account.getBalance());
                accountObj.addProperty("currency", account.getCurrency());
                accountsArray.add(accountObj);
            }
            userData.add("accounts", accountsArray);
            
            // Получаем категории пользователя
            List<Category> categories = categoryDAO.findByUserId(userId);
            JsonArray categoriesArray = new JsonArray();
            for (Category category : categories) {
                JsonObject categoryObj = new JsonObject();
                categoryObj.addProperty("id", category.getId());
                categoryObj.addProperty("name", category.getName());
                categoryObj.addProperty("type", category.getType());
                categoryObj.addProperty("description", category.getDescription() != null ? category.getDescription() : "");
                categoriesArray.add(categoryObj);
            }
            userData.add("categories", categoriesArray);
            
            // Получаем транзакции пользователя
            List<Transaction> transactions = transactionDAO.findByUserId(userId);
            JsonArray transactionsArray = new JsonArray();
            for (Transaction transaction : transactions) {
                JsonObject transactionObj = new JsonObject();
                transactionObj.addProperty("id", transaction.getId());
                transactionObj.addProperty("accountId", transaction.getAccountId());
                transactionObj.addProperty("categoryId", transaction.getCategoryId());
                transactionObj.addProperty("amount", transaction.getAmount());
                transactionObj.addProperty("type", transaction.getType());
                transactionObj.addProperty("description", transaction.getDescription() != null ? transaction.getDescription() : "");
                if (transaction.getTransactionDate() != null) {
                    transactionObj.addProperty("date", transaction.getTransactionDate().toLocalDate().format(dateFormatter));
                } else {
                    transactionObj.addProperty("date", LocalDate.now().format(dateFormatter));
                }
                transactionsArray.add(transactionObj);
            }
            userData.add("transactions", transactionsArray);
            
            // Получаем бюджеты пользователя
            List<Budget> budgets = budgetDAO.findByUserId(userId);
            JsonArray budgetsArray = new JsonArray();
            for (Budget budget : budgets) {
                JsonObject budgetObj = new JsonObject();
                budgetObj.addProperty("id", budget.getId());
                budgetObj.addProperty("name", budget.getName());
                budgetObj.addProperty("startDate", budget.getStartDate().format(dateFormatter));
                budgetObj.addProperty("endDate", budget.getEndDate().format(dateFormatter));
                budgetObj.addProperty("totalAmount", budget.getTotalAmount());
                budgetObj.addProperty("currency", budget.getCurrency());
                if (budget.getCategoryId() != null) {
                    budgetObj.addProperty("categoryId", budget.getCategoryId());
                } else {
                    budgetObj.add("categoryId", null);
                }
                budgetsArray.add(budgetObj);
            }
            userData.add("budgets", budgetsArray);
            
            // Возвращаем JSON
            String jsonString = gson.toJson(userData);
            return Protocol.BACKUP_SUCCESS + Protocol.DELIMITER + jsonString;
            
        } catch (Exception e) {
            logger.error("Ошибка при получении данных пользователя для резервного копирования", e);
            return Protocol.ERROR + Protocol.DELIMITER + "Ошибка при получении данных пользователя: " + e.getMessage();
        }
    }
    
    public String handleRestoreData(int adminId, String backupFilePath) {
        if (!isAdmin(adminId)) {
            return Protocol.ERROR + Protocol.DELIMITER + "Недостаточно прав доступа";
        }
        if (backupService.restoreBackup(backupFilePath)) {
            return Protocol.RESTORE_SUCCESS + Protocol.DELIMITER + "База данных восстановлена";
        }
        return Protocol.ERROR + Protocol.DELIMITER + "Ошибка при восстановлении";
    }
    
    /**
     * Восстановление данных из JSON файла
     */
    public String handleRestoreDataFromJson(int adminId, String jsonContent) {
        if (!isAdmin(adminId)) {
            return Protocol.ERROR + Protocol.DELIMITER + "Недостаточно прав доступа";
        }
        
        try {
            Gson gson = new Gson();
            JsonObject backupData = gson.fromJson(jsonContent, JsonObject.class);
            
            if (backupData == null || !backupData.has("users")) {
                return Protocol.ERROR + Protocol.DELIMITER + "Неверный формат файла резервной копии";
            }
            
            JsonArray usersArray = backupData.getAsJsonArray("users");
            
            // ШАГ 1: Собираем список всех пользователей из файла (по username и email)
            Set<String> usernamesFromFile = new HashSet<>();
            Set<String> emailsFromFile = new HashSet<>();
            for (JsonElement userElement : usersArray) {
                JsonObject userObj = userElement.getAsJsonObject();
                usernamesFromFile.add(userObj.get("username").getAsString());
                emailsFromFile.add(userObj.get("email").getAsString());
            }
            
            // ШАГ 2: Удаляем всех пользователей, которых нет в файле (кроме текущего админа)
            List<User> allUsers = userDAO.getAllUsers();
            int deletedUsers = 0;
            for (User user : allUsers) {
                // Не удаляем текущего админа, если его нет в файле
                if (user.getId() == adminId && (!usernamesFromFile.contains(user.getUsername()) && !emailsFromFile.contains(user.getEmail()))) {
                    logger.warn("Текущий администратор {} не найден в файле, пропускаем удаление", user.getUsername());
                    continue;
                }
                
                // Удаляем пользователя, если его нет в файле
                if (!usernamesFromFile.contains(user.getUsername()) && !emailsFromFile.contains(user.getEmail())) {
                    if (userDAO.deleteUser(user.getId())) {
                        deletedUsers++;
                        logger.info("Удален пользователь, отсутствующий в файле: ID={}, username={}, email={}", 
                            user.getId(), user.getUsername(), user.getEmail());
                    }
                }
            }
            
            int restoredUsers = 0;
            int restoredAccounts = 0;
            int restoredCategories = 0;
            int restoredTransactions = 0;
            int restoredBudgets = 0;
            
            // ШАГ 3: Восстанавливаем данные для каждого пользователя из файла
            for (JsonElement userElement : usersArray) {
                JsonObject userObj = userElement.getAsJsonObject();
                
                int oldUserId = userObj.get("id").getAsInt();
                String username = userObj.get("username").getAsString();
                String email = userObj.get("email").getAsString();
                String role = userObj.get("role").getAsString();
                // Получаем пароль из файла, если он есть и не пустой, иначе используем временный
                String password;
                boolean hasPasswordInFile = false;
                if (userObj.has("password") && !userObj.get("password").isJsonNull()) {
                    String passwordFromFile = userObj.get("password").getAsString();
                    if (passwordFromFile != null && !passwordFromFile.trim().isEmpty()) {
                        password = passwordFromFile;
                        hasPasswordInFile = true;
                    } else {
                        password = "restore" + oldUserId + "!";
                    }
                } else {
                    password = "restore" + oldUserId + "!";
                }
                
                // Получаем дату создания из файла
                LocalDateTime createdAt = null;
                if (userObj.has("createdAt") && !userObj.get("createdAt").isJsonNull()) {
                    String createdAtStr = userObj.get("createdAt").getAsString();
                    if (createdAtStr != null && !createdAtStr.trim().isEmpty()) {
                        try {
                            createdAt = LocalDateTime.parse(createdAtStr, dateTimeFormatter);
                        } catch (Exception e) {
                            logger.warn("Не удалось распарсить дату создания для пользователя {}: {}", username, createdAtStr);
                        }
                    }
                }
                
                // Проверяем, существует ли пользователь
                // Сначала по ID, затем по username, затем по email
                User existingUser = userDAO.findById(oldUserId);
                int actualUserId;
                
                if (existingUser == null) {
                    // Пользователь не найден по ID, проверяем по username
                    existingUser = userDAO.findByUsername(username);
                    if (existingUser == null) {
                        // Пользователь не найден по username, проверяем по email
                        existingUser = userDAO.findByEmail(email);
                    }
                }
                
                // Если пользователь существует, но с другим ID - удаляем его и создаем заново с правильным ID
                if (existingUser != null && existingUser.getId() != oldUserId) {
                    // Удаляем пользователя с неправильным ID (данные удалятся каскадно)
                    userDAO.deleteUser(existingUser.getId());
                    logger.info("Удален пользователь с неправильным ID {} (должен быть {}), будет создан заново", 
                        existingUser.getId(), oldUserId);
                    existingUser = null;
                }
                
                if (existingUser == null) {
                    // Пользователь не существует, создаем нового с оригинальным ID
                    // Проверяем, не занят ли ID другим пользователем
                    User userWithId = userDAO.findById(oldUserId);
                    if (userWithId != null) {
                        // ID занят другим пользователем - удаляем его
                        userDAO.deleteUser(oldUserId);
                        logger.info("Удален пользователь, занимавший ID {}", oldUserId);
                    }
                    
                    // Используем пароль из файла
                    User newUser = new User(oldUserId, username, email, password, role);
                    newUser.setRole(role != null && !role.isEmpty() ? role : "USER");
                    if (createdAt != null) {
                        newUser.setCreatedAt(createdAt);
                    }
                    
                    if (userDAO.createUserWithId(newUser)) {
                        actualUserId = oldUserId; // Используем оригинальный ID
                        logger.info("Создан пользователь с оригинальным ID {}: username={}, email={}, role={}", 
                            actualUserId, username, email, role);
                        restoredUsers++;
                    } else {
                        logger.error("Не удалось создать пользователя: username={}, email={}", username, email);
                        continue;
                    }
                } else {
                    // Пользователь существует с правильным ID
                    actualUserId = existingUser.getId();
                    logger.info("Найден существующий пользователь с правильным ID {}: username={}, email={}", 
                        actualUserId, username, email);
                    
                    // Обновляем пароль пользователя из файла только если он есть в файле
                    boolean needUpdate = false;
                    if (hasPasswordInFile) {
                        existingUser.setPassword(password);
                        needUpdate = true;
                        logger.info("Пароль пользователя {} будет обновлен из резервной копии", actualUserId);
                    }
                    
                    // Обновляем дату создания из файла
                    if (createdAt != null) {
                        existingUser.setCreatedAt(createdAt);
                        needUpdate = true;
                        logger.info("Дата создания пользователя {} будет обновлена из резервной копии", actualUserId);
                    }
                    
                    if (needUpdate) {
                        if (userDAO.updateUser(existingUser)) {
                            logger.info("Данные пользователя {} обновлены из резервной копии", actualUserId);
                        } else {
                            logger.warn("Не удалось обновить данные пользователя {}", actualUserId);
                        }
                    }
                    
                    restoredUsers++;
                    
                    // УДАЛЯЕМ все существующие данные пользователя перед восстановлением
                    // (чтобы состояние базы точно соответствовало файлу)
                    List<Account> existingAccounts = accountDAO.findByUserId(actualUserId);
                    for (Account account : existingAccounts) {
                        accountDAO.deleteAccount(account.getId());
                    }
                    List<Category> existingCategories = categoryDAO.findByUserId(actualUserId);
                    for (Category category : existingCategories) {
                        categoryDAO.deleteCategory(category.getId());
                    }
                    List<Transaction> existingTransactions = transactionDAO.findByUserId(actualUserId);
                    for (Transaction transaction : existingTransactions) {
                        transactionDAO.deleteTransaction(transaction.getId());
                    }
                    List<Budget> existingBudgets = budgetDAO.findByUserId(actualUserId);
                    for (Budget budget : existingBudgets) {
                        budgetDAO.deleteBudget(budget.getId());
                    }
                    logger.info("Удалены все существующие данные пользователя ID={} перед восстановлением", actualUserId);
                }
                
                // Восстанавливаем счета с оригинальными ID
                if (userObj.has("accounts")) {
                    JsonArray accountsArray = userObj.getAsJsonArray("accounts");
                    for (JsonElement accountElement : accountsArray) {
                        JsonObject accountObj = accountElement.getAsJsonObject();
                        int accountId = accountObj.has("id") ? accountObj.get("id").getAsInt() : -1;
                        String name = accountObj.get("name").getAsString();
                        String type = accountObj.get("type").getAsString();
                        double balance = accountObj.get("balance").getAsDouble();
                        String currency = accountObj.get("currency").getAsString();
                        
                        Account account = new Account();
                        account.setId(accountId);
                        account.setUserId(actualUserId);
                        account.setName(name);
                        account.setType(type);
                        account.setBalance(balance);
                        account.setCurrency(currency);
                        
                        if (accountDAO.createAccountWithId(account)) {
                            restoredAccounts++;
                        }
                    }
                }
                
                // Восстанавливаем категории с оригинальными ID
                if (userObj.has("categories")) {
                    JsonArray categoriesArray = userObj.getAsJsonArray("categories");
                    for (JsonElement categoryElement : categoriesArray) {
                        JsonObject categoryObj = categoryElement.getAsJsonObject();
                        int categoryId = categoryObj.has("id") ? categoryObj.get("id").getAsInt() : -1;
                        String name = categoryObj.get("name").getAsString();
                        String type = categoryObj.get("type").getAsString();
                        String description = categoryObj.has("description") && !categoryObj.get("description").isJsonNull() 
                            ? categoryObj.get("description").getAsString() : "";
                        
                        Category category = new Category();
                        category.setId(categoryId);
                        category.setUserId(actualUserId);
                        category.setName(name);
                        category.setType(type);
                        category.setDescription(description);
                        
                        if (categoryDAO.createCategoryWithId(category)) {
                            restoredCategories++;
                        }
                    }
                }
                
                // Восстанавливаем транзакции с оригинальными ID
                if (userObj.has("transactions")) {
                    JsonArray transactionsArray = userObj.getAsJsonArray("transactions");
                    for (JsonElement transactionElement : transactionsArray) {
                        JsonObject transactionObj = transactionElement.getAsJsonObject();
                        int transactionId = transactionObj.has("id") ? transactionObj.get("id").getAsInt() : -1;
                        int accountId = transactionObj.get("accountId").getAsInt();
                        int categoryId = transactionObj.get("categoryId").getAsInt();
                        double amount = transactionObj.get("amount").getAsDouble();
                        String type = transactionObj.get("type").getAsString();
                        String description = transactionObj.has("description") && !transactionObj.get("description").isJsonNull()
                            ? transactionObj.get("description").getAsString() : "";
                        String dateStr = transactionObj.get("date").getAsString();
                        LocalDate date = LocalDate.parse(dateStr, dateFormatter);
                        LocalDateTime transactionDate = date.atStartOfDay();
                        
                        Transaction transaction = new Transaction();
                        transaction.setId(transactionId);
                        transaction.setUserId(actualUserId);
                        transaction.setAccountId(accountId);
                        transaction.setCategoryId(categoryId);
                        transaction.setAmount(amount);
                        transaction.setType(type);
                        transaction.setDescription(description);
                        transaction.setTransactionDate(transactionDate);
                        
                        if (transactionDAO.createTransactionWithId(transaction)) {
                            restoredTransactions++;
                        }
                    }
                }
                
                // Восстанавливаем бюджеты с оригинальными ID
                if (userObj.has("budgets")) {
                    JsonArray budgetsArray = userObj.getAsJsonArray("budgets");
                    for (JsonElement budgetElement : budgetsArray) {
                        JsonObject budgetObj = budgetElement.getAsJsonObject();
                        int budgetId = budgetObj.has("id") ? budgetObj.get("id").getAsInt() : -1;
                        String name = budgetObj.get("name").getAsString();
                        String startDateStr = budgetObj.get("startDate").getAsString();
                        String endDateStr = budgetObj.get("endDate").getAsString();
                        double totalAmount = budgetObj.get("totalAmount").getAsDouble();
                        String currency = budgetObj.get("currency").getAsString();
                        
                        Integer categoryId = null;
                        if (budgetObj.has("categoryId") && !budgetObj.get("categoryId").isJsonNull()) {
                            categoryId = budgetObj.get("categoryId").getAsInt();
                        }
                        
                        LocalDate startDate = LocalDate.parse(startDateStr, dateFormatter);
                        LocalDate endDate = LocalDate.parse(endDateStr, dateFormatter);
                        
                        Budget budget = new Budget();
                        budget.setId(budgetId);
                        budget.setUserId(actualUserId);
                        budget.setName(name);
                        budget.setStartDate(startDate);
                        budget.setEndDate(endDate);
                        budget.setTotalAmount(totalAmount);
                        budget.setCurrency(currency);
                        budget.setCategoryId(categoryId);
                        
                        if (budgetDAO.createBudgetWithId(budget)) {
                            restoredBudgets++;
                        }
                    }
                }
            }
            
            String message = String.format("Восстановлено: удалено %d пользователей, восстановлено %d пользователей, %d счетов, %d категорий, %d транзакций, %d бюджетов",
                deletedUsers, restoredUsers, restoredAccounts, restoredCategories, restoredTransactions, restoredBudgets);
            
            logger.info("Данные восстановлены из JSON: {}", message);
            logger.debug("Детали восстановления: удалено пользователей={}, восстановлено пользователей={}, счетов={}, категорий={}, транзакций={}, бюджетов={}",
                deletedUsers, restoredUsers, restoredAccounts, restoredCategories, restoredTransactions, restoredBudgets);
            
            if (restoredUsers == 0 && restoredAccounts == 0 && restoredCategories == 0 && 
                restoredTransactions == 0 && restoredBudgets == 0) {
                return Protocol.ERROR + Protocol.DELIMITER + "Не удалось восстановить данные.";
            }
            
            return Protocol.RESTORE_SUCCESS + Protocol.DELIMITER + message;
            
        } catch (Exception e) {
            logger.error("Ошибка при восстановлении данных из JSON", e);
            return Protocol.ERROR + Protocol.DELIMITER + "Ошибка при восстановлении данных: " + e.getMessage();
        }
    }
    
    // ========== Вспомогательные методы форматирования ==========
    
    
    private String formatAnalyticsMap(Map<String, Double> data) {
        if (data == null || data.isEmpty()) {
            return Protocol.ANALYTICS_DATA + Protocol.DELIMITER;
        }
        StringBuilder response = new StringBuilder(Protocol.ANALYTICS_DATA + Protocol.DELIMITER);
        data.forEach((key, value) -> {
            if (key != null && value != null) {
                response.append(key).append(Protocol.DELIMITER)
                        .append(value).append(";");
            }
        });
        return response.toString();
    }
}
