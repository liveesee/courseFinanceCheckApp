package org.example.client.service;

import org.example.client.model.UserSession;
import org.example.client.network.ServerClient;
import org.example.client.util.Protocol;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Сервис для работы с пользователями (для администратора)
 */
public class UserService {
    private final ServerClient serverClient;
    
    public UserService(ServerClient serverClient) {
        this.serverClient = serverClient;
    }
    
    /**
     * Получить всех пользователей
     */
    public List<UserDTO> getAllUsers() {
        int userId = UserSession.getInstance().getUserId();
        String response = serverClient.sendRequest(Protocol.GET_ALL_USERS, String.valueOf(userId));
        
        List<UserDTO> users = new ArrayList<>();
        if (response != null && response.startsWith(Protocol.USERS_LIST)) {
            String[] parts = response.split("\\" + Protocol.DELIMITER, 2);
            if (parts.length > 1) {
                String data = parts[1].trim();
                if (!data.isEmpty()) {
                    String[] items = data.split(";");
                    for (String item : items) {
                        if (item != null && !item.trim().isEmpty()) {
                            String[] fields = item.split("\\" + Protocol.DELIMITER);
                            if (fields.length >= 4) {
                                try {
                                    UserDTO user = new UserDTO();
                                    user.setId(Integer.parseInt(fields[0].trim()));
                                    user.setUsername(fields[1].trim());
                                    user.setEmail(fields[2].trim());
                                    user.setRole(fields[3].trim());
                                    // Парсим дату создания, если она есть
                                    if (fields.length >= 5 && !fields[4].trim().isEmpty()) {
                                        try {
                                            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
                                            user.setCreatedAt(LocalDateTime.parse(fields[4].trim(), formatter));
                                        } catch (Exception e) {
                                            // Если не удалось распарсить дату, оставляем null
                                        }
                                    }
                                    users.add(user);
                                } catch (NumberFormatException e) {
                                    // Пропускаем некорректные записи
                                    continue;
                                }
                            }
                        }
                    }
                }
            }
        }
        return users;
    }
    
    /**
     * Создать нового пользователя
     */
    public boolean createUser(String username, String email, String password, String role) {
        int adminId = UserSession.getInstance().getUserId();
        String response = serverClient.sendRequest(
            Protocol.CREATE_USER,
            username,
            email,
            password,
            role != null ? role : Protocol.ROLE_USER
        );
        return response != null && response.startsWith(Protocol.OK);
    }
    
    /**
     * Обновить пользователя
     */
    public boolean updateUser(int userId, String username, String email, String password, String role) {
        int adminId = UserSession.getInstance().getUserId();
        // Используем специальную команду для админа
        String response = serverClient.sendRequest(
            Protocol.UPDATE_USER_ADMIN,
            String.valueOf(userId),
            username,
            email,
            password != null ? password : "",
            role != null ? role : Protocol.ROLE_USER
        );
        return response != null && response.startsWith(Protocol.OK);
    }
    
    /**
     * Удалить пользователя
     */
    public boolean deleteUser(int userId) {
        int adminId = UserSession.getInstance().getUserId();
        String response = serverClient.sendRequest(
            Protocol.DELETE_USER,
            String.valueOf(userId)
        );
        return response != null && response.startsWith(Protocol.OK);
    }
    
    /**
     * DTO для пользователя
     */
    public static class UserDTO {
        private int id;
        private String username;
        private String email;
        private String role;
        private LocalDateTime createdAt;
        
        public int getId() {
            return id;
        }
        
        public void setId(int id) {
            this.id = id;
        }
        
        public String getUsername() {
            return username;
        }
        
        public void setUsername(String username) {
            this.username = username;
        }
        
        public String getEmail() {
            return email;
        }
        
        public void setEmail(String email) {
            this.email = email;
        }
        
        public String getRole() {
            return role;
        }
        
        public void setRole(String role) {
            this.role = role;
        }
        
        public LocalDateTime getCreatedAt() {
            return createdAt;
        }
        
        public void setCreatedAt(LocalDateTime createdAt) {
            this.createdAt = createdAt;
        }
    }
}

