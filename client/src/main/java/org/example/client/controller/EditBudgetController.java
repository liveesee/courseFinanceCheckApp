package org.example.client.controller;

import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.stage.Stage;
import org.example.client.MainApp;
import org.example.client.service.BudgetService;
import org.example.client.service.BudgetService.BudgetDTO;
import org.example.client.service.CategoryService;
import org.example.client.service.CategoryService.CategoryDTO;
import org.example.client.util.ToastNotification;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URL;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.ResourceBundle;

/**
 * Контроллер для окна редактирования бюджета
 */
public class EditBudgetController implements Initializable {
    private static final Logger logger = LoggerFactory.getLogger(EditBudgetController.class);
    private static final DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    
    @FXML
    private TextField nameField;
    
    @FXML
    private DatePicker startDatePicker;
    
    @FXML
    private DatePicker endDatePicker;
    
    @FXML
    private TextField totalAmountField;
    
    @FXML
    private ComboBox<String> currencyComboBox;
    
    @FXML
    private ComboBox<CategoryDTO> categoryComboBox;
    
    @FXML
    private Button saveButton;
    
    @FXML
    private Button cancelButton;
    
    private Stage stage;
    private BudgetService budgetService;
    private CategoryService categoryService;
    private BudgetDTO budget;
    
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        budgetService = MainApp.getBudgetService();
        categoryService = MainApp.getCategoryService();
        
        // Заполнение ComboBox валют
        currencyComboBox.getItems().addAll(
            "RUB", "USD", "EUR", "GBP", "JPY", "CNY", "CHF", "CAD", "AUD", "NZD"
        );
        
        // Заполнение ComboBox категорий (только типа EXPENSE)
        List<CategoryDTO> categories = categoryService.getCategories();
        categoryComboBox.setCellFactory(param -> new ListCell<CategoryDTO>() {
            @Override
            protected void updateItem(CategoryDTO item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(item.getName());
                }
            }
        });
        categoryComboBox.setButtonCell(new ListCell<CategoryDTO>() {
            @Override
            protected void updateItem(CategoryDTO item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(item.getName());
                }
            }
        });
        
        for (CategoryDTO category : categories) {
            if ("EXPENSE".equals(category.getType())) {
                categoryComboBox.getItems().add(category);
            }
        }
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
    
    public void setBudget(BudgetDTO budget) {
        this.budget = budget;
        if (budget != null) {
            // Заполняем поля данными бюджета
            nameField.setText(budget.getName());
            try {
                LocalDate startDate = LocalDate.parse(budget.getStartDate(), dateFormatter);
                LocalDate endDate = LocalDate.parse(budget.getEndDate(), dateFormatter);
                startDatePicker.setValue(startDate);
                endDatePicker.setValue(endDate);
            } catch (Exception e) {
                logger.error("Ошибка при парсинге дат бюджета", e);
            }
            totalAmountField.setText(String.valueOf(budget.getTotalAmount()));
            currencyComboBox.setValue(budget.getCurrency() != null ? budget.getCurrency() : "RUB");
            
            // Устанавливаем выбранную категорию
            if (budget.getCategoryId() != null) {
                for (CategoryDTO category : categoryComboBox.getItems()) {
                    if (category.getId() == budget.getCategoryId()) {
                        categoryComboBox.setValue(category);
                        break;
                    }
                }
            }
        }
    }
    
    @FXML
    private void handleSave() {
        if (budget == null) {
            showAlert("Ошибка", "Бюджет не выбран", Alert.AlertType.ERROR);
            return;
        }
        
        String name = nameField.getText().trim();
        LocalDate startDate = startDatePicker.getValue();
        LocalDate endDate = endDatePicker.getValue();
        String totalAmountText = totalAmountField.getText().trim();
        String currency = currencyComboBox.getValue();
        
        if (name.isEmpty()) {
            showAlert("Ошибка", "Введите название бюджета", Alert.AlertType.ERROR);
            return;
        }
        
        if (startDate == null) {
            showAlert("Ошибка", "Выберите дату начала", Alert.AlertType.ERROR);
            return;
        }
        
        if (endDate == null) {
            showAlert("Ошибка", "Выберите дату окончания", Alert.AlertType.ERROR);
            return;
        }
        
        if (endDate.isBefore(startDate)) {
            showAlert("Ошибка", "Дата окончания должна быть позже даты начала", Alert.AlertType.ERROR);
            return;
        }
        
        if (totalAmountText.isEmpty()) {
            showAlert("Ошибка", "Введите сумму бюджета", Alert.AlertType.ERROR);
            return;
        }
        
        if (currency == null || currency.isEmpty()) {
            showAlert("Ошибка", "Выберите валюту", Alert.AlertType.ERROR);
            return;
        }
        
        try {
            double totalAmount = Double.parseDouble(totalAmountText);
            
            Integer categoryId = null;
            CategoryDTO selectedCategory = categoryComboBox.getValue();
            if (selectedCategory != null) {
                categoryId = selectedCategory.getId();
            }
            
            boolean success = budgetService.updateBudget(
                budget.getId(),
                name,
                startDate.format(dateFormatter),
                endDate.format(dateFormatter),
                totalAmount,
                currency,
                categoryId
            );
            
            if (success) {
                logger.info("Бюджет успешно обновлен: ID={}", budget.getId());
                // Показываем уведомление относительно главного окна
                Stage mainStage = getMainStage();
                if (mainStage != null) {
                    ToastNotification.showSuccess(mainStage, "Бюджет успешно обновлен");
                }
                if (stage != null) {
                    stage.close();
                }
            } else {
                showAlert("Ошибка", "Не удалось обновить бюджет", Alert.AlertType.ERROR);
            }
        } catch (NumberFormatException e) {
            showAlert("Ошибка", "Неверный формат суммы", Alert.AlertType.ERROR);
        } catch (Exception e) {
            logger.error("Ошибка при обновлении бюджета", e);
            showAlert("Ошибка", "Ошибка при обновлении бюджета: " + e.getMessage(), Alert.AlertType.ERROR);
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
