package org.example.server.config;

/**
 * Конфигурация сервера
 */
public class ServerConfig {
    public static final int DEFAULT_PORT = 8888;
    
    // MySQL настройки по умолчанию
    public static final String DB_HOST = "localhost";
    public static final int DB_PORT = 3306;
    public static final String DB_NAME = "budget_db";
    public static final String DB_USER = "root";        // ИЗМЕНИТЕ НА ВАШЕ ИМЯ ПОЛЬЗОВАТЕЛЯ
    public static final String DB_PASSWORD = "ufuFhbyf231";       // ИЗМЕНИТЕ НА ВАШ ПАРОЛЬ
    
    public static final int MAX_CLIENTS = 100;
    public static final int BUFFER_SIZE = 8192;
    
    private int port;
    private String dbHost;
    private int dbPort;
    private String dbName;
    private String dbUser;
    private String dbPassword;
    
    public ServerConfig() {
        this.port = DEFAULT_PORT;
        this.dbHost = DB_HOST;
        this.dbPort = DB_PORT;
        this.dbName = DB_NAME;
        this.dbUser = DB_USER;
        this.dbPassword = DB_PASSWORD;
    }
    
    public ServerConfig(int port, String dbHost, int dbPort, String dbName, String dbUser, String dbPassword) {
        this.port = port;
        this.dbHost = dbHost;
        this.dbPort = dbPort;
        this.dbName = dbName;
        this.dbUser = dbUser;
        this.dbPassword = dbPassword;
    }
    
    // Getters and Setters
    public int getPort() {
        return port;
    }
    
    public void setPort(int port) {
        this.port = port;
    }
    
    public String getDbHost() {
        return dbHost;
    }
    
    public void setDbHost(String dbHost) {
        this.dbHost = dbHost;
    }
    
    public int getDbPort() {
        return dbPort;
    }
    
    public void setDbPort(int dbPort) {
        this.dbPort = dbPort;
    }
    
    public String getDbName() {
        return dbName;
    }
    
    public void setDbName(String dbName) {
        this.dbName = dbName;
    }
    
    public String getDbUser() {
        return dbUser;
    }
    
    public void setDbUser(String dbUser) {
        this.dbUser = dbUser;
    }
    
    public String getDbPassword() {
        return dbPassword;
    }
    
    public void setDbPassword(String dbPassword) {
        this.dbPassword = dbPassword;
    }
}

