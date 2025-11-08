package org.example.server.util;

/**
 * Протокол обмена сообщениями между клиентом и сервером
 * Протокол для системы учета личного бюджета
 * Поддержка 12 высокоуровневых вариантов использования
 */
public class Protocol {
    // ========== 1. АУТЕНТИФИКАЦИЯ ==========
    public static final String LOGIN = "LOGIN";
    public static final String REGISTER = "REGISTER";
    public static final String LOGOUT = "LOGOUT";
    
    // ========== 2-6. CRUD ОПЕРАЦИИ ==========
    
    // Пользователи (для администратора)
    public static final String CREATE_USER = "CREATE_USER";
    public static final String UPDATE_USER = "UPDATE_USER";
    public static final String UPDATE_USER_ADMIN = "UPDATE_USER_ADMIN";
    public static final String DELETE_USER = "DELETE_USER";
    public static final String GET_USER = "GET_USER";
    public static final String GET_ALL_USERS = "GET_ALL_USERS";
    public static final String UPDATE_DEFAULT_CURRENCY = "UPDATE_DEFAULT_CURRENCY";
    
    // Счета
    public static final String CREATE_ACCOUNT = "CREATE_ACCOUNT";
    public static final String UPDATE_ACCOUNT = "UPDATE_ACCOUNT";
    public static final String DELETE_ACCOUNT = "DELETE_ACCOUNT";
    public static final String GET_ACCOUNT = "GET_ACCOUNT";
    public static final String GET_ACCOUNTS = "GET_ACCOUNTS";
    public static final String UPDATE_ACCOUNT_BALANCE = "UPDATE_ACCOUNT_BALANCE";
    
    // Категории
    public static final String CREATE_CATEGORY = "CREATE_CATEGORY";
    public static final String UPDATE_CATEGORY = "UPDATE_CATEGORY";
    public static final String DELETE_CATEGORY = "DELETE_CATEGORY";
    public static final String GET_CATEGORY = "GET_CATEGORY";
    public static final String GET_CATEGORIES = "GET_CATEGORIES";
    public static final String GET_CATEGORIES_BY_TYPE = "GET_CATEGORIES_BY_TYPE";
    
    // Транзакции
    public static final String CREATE_TRANSACTION = "CREATE_TRANSACTION";
    public static final String UPDATE_TRANSACTION = "UPDATE_TRANSACTION";
    public static final String DELETE_TRANSACTION = "DELETE_TRANSACTION";
    public static final String GET_TRANSACTION = "GET_TRANSACTION";
    public static final String GET_TRANSACTIONS = "GET_TRANSACTIONS";
    public static final String GET_TRANSACTIONS_BY_ACCOUNT = "GET_TRANSACTIONS_BY_ACCOUNT";
    public static final String GET_TRANSACTIONS_BY_DATE_RANGE = "GET_TRANSACTIONS_BY_DATE_RANGE";
    
    // Бюджеты
    public static final String CREATE_BUDGET = "CREATE_BUDGET";
    public static final String UPDATE_BUDGET = "UPDATE_BUDGET";
    public static final String DELETE_BUDGET = "DELETE_BUDGET";
    public static final String GET_BUDGET = "GET_BUDGET";
    public static final String GET_BUDGETS = "GET_BUDGETS";
    public static final String GET_ACTIVE_BUDGETS = "GET_ACTIVE_BUDGETS";
    
    // ========== 7. ПОИСК, СОРТИРОВКА, ФИЛЬТРАЦИЯ ==========
    public static final String SEARCH_ACCOUNTS = "SEARCH_ACCOUNTS";
    public static final String SEARCH_TRANSACTIONS = "SEARCH_TRANSACTIONS";
    public static final String SORT_TRANSACTIONS = "SORT_TRANSACTIONS";
    public static final String FILTER_TRANSACTIONS = "FILTER_TRANSACTIONS";
    public static final String FILTER_BY_CATEGORY = "FILTER_BY_CATEGORY";
    public static final String FILTER_BY_AMOUNT_RANGE = "FILTER_BY_AMOUNT_RANGE";
    public static final String FILTER_BY_DATE = "FILTER_BY_DATE";
    
    // ========== 8. ГЕНЕРАЦИЯ EXCEL ОТЧЕТОВ ==========
    public static final String GENERATE_EXCEL_REPORT = "GENERATE_EXCEL_REPORT";
    public static final String EXCEL_REPORT_READY = "EXCEL_REPORT_READY";
    
    // ========== 9. АНАЛИТИКА (ГРАФИКИ И ДИАГРАММЫ) ==========
    public static final String GET_ANALYTICS = "GET_ANALYTICS";
    public static final String GET_EXPENSE_BY_CATEGORY = "GET_EXPENSE_BY_CATEGORY";
    public static final String GET_INCOME_BY_CATEGORY = "GET_INCOME_BY_CATEGORY";
    public static final String GET_MONTHLY_STATISTICS = "GET_MONTHLY_STATISTICS";
    public static final String GET_SPENDING_TREND = "GET_SPENDING_TREND";
    
    // ========== 10. РЕЗЕРВНОЕ КОПИРОВАНИЕ ==========
    public static final String BACKUP_DATA = "BACKUP_DATA";
    public static final String RESTORE_DATA = "RESTORE_DATA";
    public static final String BACKUP_SUCCESS = "BACKUP_SUCCESS";
    public static final String RESTORE_SUCCESS = "RESTORE_SUCCESS";
    public static final String GET_USER_PASSWORD_FOR_BACKUP = "GET_USER_PASSWORD_FOR_BACKUP";
    
    // ========== ОТВЕТЫ ОТ СЕРВЕРА ==========
    public static final String OK = "OK";
    public static final String ERROR = "ERROR";
    public static final String AUTH_SUCCESS = "AUTH_SUCCESS";
    public static final String AUTH_FAILED = "AUTH_FAILED";
    public static final String REGISTER_SUCCESS = "REGISTER_SUCCESS";
    public static final String REGISTER_FAILED = "REGISTER_FAILED";
    
    public static final String ACCOUNTS_LIST = "ACCOUNTS_LIST";
    public static final String CATEGORIES_LIST = "CATEGORIES_LIST";
    public static final String TRANSACTIONS_LIST = "TRANSACTIONS_LIST";
    public static final String BUDGETS_LIST = "BUDGETS_LIST";
    public static final String USERS_LIST = "USERS_LIST";
    public static final String ANALYTICS_DATA = "ANALYTICS_DATA";
    
    // Разделители
    public static final String DELIMITER = "|";
    public static final String END_OF_MESSAGE = "\n";
    
    // Роли
    public static final String ROLE_ADMIN = "ADMIN";
    public static final String ROLE_USER = "USER";
    
    private Protocol() {
        // Utility class
    }
}
