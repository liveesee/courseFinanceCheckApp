package org.example.client.service;

import org.example.client.model.UserSession;
import org.example.client.network.ServerClient;
import org.example.client.util.Protocol;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;

/**
 * Сервис для работы с категориями
 */
public class CategoryService {
    private static final Logger logger = LoggerFactory.getLogger(CategoryService.class);
    private final ServerClient serverClient;
    
    public CategoryService(ServerClient serverClient) {
        this.serverClient = serverClient;
    }
    
    /**
     * Создать категорию
     */
    public boolean createCategory(String name, String type, String description) {
        int userId = UserSession.getInstance().getUserId();
        String desc = (description != null) ? description : "";
        String response = serverClient.sendRequest(
            Protocol.CREATE_CATEGORY,
            String.valueOf(userId),
            name,
            type,
            desc
        );
        return response != null && response.startsWith(Protocol.OK);
    }
    
    /**
     * Получить все категории
     */
    public List<CategoryDTO> getCategories() {
        int userId = UserSession.getInstance().getUserId();
        String response = serverClient.sendRequest(Protocol.GET_CATEGORIES, String.valueOf(userId));
        
        List<CategoryDTO> categories = new ArrayList<>();
        if (response != null && response.startsWith(Protocol.CATEGORIES_LIST)) {
            String[] parts = response.split("\\" + Protocol.DELIMITER, 2);
            if (parts.length > 1) {
                String data = parts[1].trim();
                if (!data.isEmpty()) {
                    String[] items = data.split(";");
                    for (String item : items) {
                        if (item != null && !item.trim().isEmpty()) {
                            // Используем split с limit -1 чтобы сохранить пустые элементы в конце
                            String[] fields = item.split("\\" + Protocol.DELIMITER, -1);
                            if (fields.length >= 4) {
                                try {
                                    CategoryDTO category = new CategoryDTO();
                                    category.setId(Integer.parseInt(fields[0].trim()));
                                    category.setName(fields[1].trim());
                                    category.setType(fields[2].trim());
                                    // Описание может быть пустым или содержать текст
                                    // Не используем trim() для описания, чтобы сохранить оригинальный текст
                                    String description = "";
                                    if (fields.length > 3 && fields[3] != null) {
                                        description = fields[3];
                                    }
                                    category.setDescription(description);
                                    if (category.getDescription() == null) {
                                        category.setDescription("");
                                    }
                                    categories.add(category);
                                } catch (NumberFormatException e) {
                                    // Пропускаем некорректные записи
                                    continue;
                                }
                            }
                        }
                    }
                }
            }
        } else if (response != null && response.startsWith(Protocol.ERROR)) {
            logger.warn("Ошибка получения категорий: {}", response);
        }
        return categories;
    }
    
    /**
     * Получить категории по типу
     */
    public List<CategoryDTO> getCategoriesByType(String type) {
        int userId = UserSession.getInstance().getUserId();
        String response = serverClient.sendRequest(
            Protocol.GET_CATEGORIES_BY_TYPE,
            String.valueOf(userId),
            type
        );
        
        List<CategoryDTO> categories = new ArrayList<>();
        if (response != null && response.startsWith(Protocol.CATEGORIES_LIST)) {
            String[] parts = response.split("\\" + Protocol.DELIMITER, 2);
            if (parts.length > 1 && !parts[1].trim().isEmpty()) {
                String data = parts[1];
                String[] items = data.split(";");
                    for (String item : items) {
                        if (item != null && !item.trim().isEmpty()) {
                            // Используем split с limit -1 чтобы сохранить пустые элементы в конце
                            String[] fields = item.split("\\" + Protocol.DELIMITER, -1);
                            if (fields.length >= 4) {
                                try {
                                    CategoryDTO category = new CategoryDTO();
                                    category.setId(Integer.parseInt(fields[0].trim()));
                                    category.setName(fields[1].trim());
                                    category.setType(fields[2].trim());
                                    // Описание может быть пустым или содержать текст
                                    if (fields.length > 3) {
                                        category.setDescription(fields[3]);
                                    } else {
                                        category.setDescription("");
                                    }
                                    categories.add(category);
                                } catch (NumberFormatException e) {
                                    // Пропускаем некорректные записи
                                    continue;
                                }
                            }
                        }
                    }
            }
        } else if (response != null && response.startsWith(Protocol.ERROR)) {
            logger.warn("Ошибка получения категорий по типу: {}", response);
        }
        return categories;
    }
    
    /**
     * Удалить категорию
     */
    public boolean deleteCategory(int categoryId) {
        int userId = UserSession.getInstance().getUserId();
        String response = serverClient.sendRequest(
            Protocol.DELETE_CATEGORY,
            String.valueOf(userId),
            String.valueOf(categoryId)
        );
        return response != null && response.startsWith(Protocol.OK);
    }
    
    /**
     * DTO для категории
     */
    public static class CategoryDTO {
        private int id;
        private String name;
        private String type; // INCOME или EXPENSE
        private String description;
        
        // Getters and Setters
        public int getId() { return id; }
        public void setId(int id) { this.id = id; }
        
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        
        public String getType() { return type; }
        public void setType(String type) { this.type = type; }
        
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        
        @Override
        public String toString() {
            return name;
        }
    }
}

