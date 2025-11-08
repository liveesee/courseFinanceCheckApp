package org.example.client.service;

import org.example.client.model.UserSession;
import org.example.client.network.ServerClient;
import org.example.client.util.Protocol;

/**
 * Сервис для аутентификации и регистрации
 */
public class AuthService {
    private final ServerClient serverClient;
    
    public AuthService(ServerClient serverClient) {
        this.serverClient = serverClient;
    }
    
    /**
     * Вход в систему
     */
    public boolean login(String username, String password) {
        String response = serverClient.sendRequest(Protocol.LOGIN, username, password);
        if (response == null || response.trim().isEmpty()) {
            return false;
        }
        
        String[] parts = response.split("\\" + Protocol.DELIMITER);
        if (parts.length > 0 && Protocol.AUTH_SUCCESS.equals(parts[0])) {
            if (parts.length >= 3) {
                try {
                    int userId = Integer.parseInt(parts[1].trim());
                    String email = parts[2].trim();
                    String role = parts.length > 3 ? parts[3].trim() : Protocol.ROLE_USER;
                    UserSession.getInstance().login(userId, username, email, role);
                    return true;
                } catch (NumberFormatException e) {
                    return false;
                }
            }
        }
        return false;
    }
    
    /**
     * Регистрация нового пользователя
     */
    public boolean register(String username, String email, String password) {
        String response = serverClient.sendRequest(Protocol.REGISTER, username, email, password);
        if (response == null || response.trim().isEmpty()) {
            return false;
        }
        
        String[] parts = response.split("\\" + Protocol.DELIMITER);
        return parts.length > 0 && Protocol.REGISTER_SUCCESS.equals(parts[0]);
    }
    
    /**
     * Выход из системы
     */
    public void logout() {
        serverClient.sendRequest(Protocol.LOGOUT);
        UserSession.getInstance().logout();
        // Закрываем соединение после выхода, чтобы при следующем входе создалось новое
        serverClient.disconnect();
    }
}

