package org.example.client.model;

/**
 * Сессия пользователя (хранит текущего авторизованного пользователя)
 */
public class UserSession {
    private static UserSession instance;
    
    private int userId;
    private String username;
    private String email;
    private String role;
    
    private UserSession() {
    }
    
    public static synchronized UserSession getInstance() {
        if (instance == null) {
            instance = new UserSession();
        }
        return instance;
    }
    
    public void login(int userId, String username, String email, String role) {
        this.userId = userId;
        this.username = username;
        this.email = email;
        this.role = role;
    }
    
    public void logout() {
        this.userId = 0;
        this.username = null;
        this.email = null;
        this.role = null;
    }
    
    public boolean isLoggedIn() {
        return userId > 0;
    }
    
    public boolean isAdmin() {
        return "ADMIN".equals(role);
    }
    
    public int getUserId() {
        return userId;
    }
    
    public String getUsername() {
        return username;
    }
    
    public String getEmail() {
        return email;
    }
    
    public String getRole() {
        return role;
    }
}

