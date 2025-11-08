package org.example.server.model;

import java.io.Serializable;

/**
 * Модель категории расходов/доходов
 */
public class Category implements Serializable {
    private static final long serialVersionUID = 1L;
    
    private int id;
    private int userId;
    private String name;
    private String type; // INCOME или EXPENSE
    private String description;
    
    public Category() {
    }
    
    public Category(int userId, String name, String type, String description) {
        this.userId = userId;
        this.name = name;
        this.type = type;
        this.description = description;
    }
    
    // Getters and Setters
    public int getId() {
        return id;
    }
    
    public void setId(int id) {
        this.id = id;
    }
    
    public int getUserId() {
        return userId;
    }
    
    public void setUserId(int userId) {
        this.userId = userId;
    }
    
    public String getName() {
        return name;
    }
    
    public void setName(String name) {
        this.name = name;
    }
    
    public String getType() {
        return type;
    }
    
    public void setType(String type) {
        this.type = type;
    }
    
    public String getDescription() {
        return description;
    }
    
    public void setDescription(String description) {
        this.description = description;
    }
    
    @Override
    public String toString() {
        return "Category{" +
                "id=" + id +
                ", userId=" + userId +
                ", name='" + name + '\'' +
                ", type='" + type + '\'' +
                ", description='" + description + '\'' +
                '}';
    }
}
