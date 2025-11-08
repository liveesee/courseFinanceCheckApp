package org.example.client.controller;

import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.stage.Stage;
import org.example.client.MainApp;
import org.example.client.service.CategoryService;
import org.example.client.util.ToastNotification;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URL;
import java.util.ResourceBundle;

/**
 * Контроллер для окна создания новой категории
 */
public class CreateCategoryController implements Initializable {
    private static final Logger logger = LoggerFactory.getLogger(CreateCategoryController.class);
    
    @FXML
    private TextField nameField;
    
    @FXML
    private ComboBox<String> typeComboBox;
    
    @FXML
    private TextArea descriptionArea;
    
    @FXML
    private Button createButton;
    
    @FXML
    private Button cancelButton;
    
    private Stage stage;
    private CategoryService categoryService;
    
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        categoryService = MainApp.getCategoryService();
        
        // Заполнение ComboBox типов категорий
        typeComboBox.getItems().addAll("INCOME", "EXPENSE");
        typeComboBox.setValue("EXPENSE"); // Значение по умолчанию, будет переопределено через setDefaultType
    }
    
    public void setStage(Stage stage) {
        this.stage = stage;
        // Применяем стили к сцене
        if (stage != null && stage.getScene() != null) {
            stage.getScene().getStylesheets().add(
                getClass().getResource("/styles/application.css").toExternalForm()
            );
        }
    }
    
    /**
     * Устанавливает тип категории по умолчанию в зависимости от открытой вкладки
     */
    public void setDefaultType(String categoryType) {
        if (categoryType != null && (categoryType.equals("INCOME") || categoryType.equals("EXPENSE"))) {
            typeComboBox.setValue(categoryType);
        }
    }
    
    @FXML
    private void handleCreate() {
        String name = nameField.getText().trim();
        String type = typeComboBox.getValue();
        // Описание может быть пустым - это допустимо
        String description = descriptionArea.getText();
        
        if (name.isEmpty()) {
            showAlert("Ошибка", "Введите название категории", Alert.AlertType.ERROR);
            return;
        }
        
        if (type == null || type.isEmpty()) {
            showAlert("Ошибка", "Выберите тип категории", Alert.AlertType.ERROR);
            return;
        }
        
        try {
            boolean success = categoryService.createCategory(name, type, description);
            if (success) {
                logger.info("Категория успешно создана: {} ({})", name, type);
                // Показываем уведомление относительно главного окна
                Stage mainStage = getMainStage();
                if (mainStage != null) {
                    ToastNotification.showSuccess(mainStage, "Категория успешно создана");
                }
                if (stage != null) {
                    stage.close();
                }
            } else {
                showAlert("Ошибка", "Не удалось создать категорию", Alert.AlertType.ERROR);
            }
        } catch (Exception e) {
            logger.error("Ошибка при создании категории", e);
            showAlert("Ошибка", "Ошибка при создании категории: " + e.getMessage(), Alert.AlertType.ERROR);
        }
    }
    
    @FXML
    private void handleCancel() {
        if (stage != null) {
            stage.close();
        }
    }
    
    private void showAlert(String title, String message, Alert.AlertType type) {
        Stage mainStage = getMainStage();
        if (mainStage != null) {
            ToastNotification.NotificationType notificationType = ToastNotification.NotificationType.INFO;
            if (type == Alert.AlertType.ERROR) {
                notificationType = ToastNotification.NotificationType.ERROR;
            } else if (type == Alert.AlertType.WARNING) {
                notificationType = ToastNotification.NotificationType.WARNING;
            } else if (type == Alert.AlertType.INFORMATION) {
                if (title.contains("Успех") || title.contains("Успешно")) {
                    notificationType = ToastNotification.NotificationType.SUCCESS;
                } else {
                    notificationType = ToastNotification.NotificationType.INFO;
                }
            }
            ToastNotification.show(mainStage, message, notificationType);
        }
    }
    
    /**
     * Получает главное окно приложения
     */
    private Stage getMainStage() {
        if (stage != null && stage.getOwner() != null) {
            return (Stage) stage.getOwner();
        }
        return null;
    }
}

