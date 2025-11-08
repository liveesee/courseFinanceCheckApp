package org.example.client.controller;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXMLLoader;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.Modality;
import javafx.stage.Stage;
import org.example.client.MainApp;
import org.example.client.service.CategoryService;
import org.example.client.service.CategoryService.CategoryDTO;
import org.example.client.util.ToastNotification;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URL;
import java.util.List;
import java.util.ResourceBundle;

/**
 * Контроллер для работы с категориями
 */
public class CategoriesController implements Initializable {
    private static final Logger logger = LoggerFactory.getLogger(CategoriesController.class);
    
    @FXML
    private Button incomeButton;
    
    @FXML
    private Button expenseButton;
    
    @FXML
    private Label categoryLabel;
    
    @FXML
    private TableView<CategoryDTO> categoriesTable;
    
    @FXML
    private TableColumn<CategoryDTO, String> nameColumn;
    
    @FXML
    private TableColumn<CategoryDTO, String> descriptionColumn;
    
    @FXML
    private Button createButton;
    
    @FXML
    private Button deleteButton;
    
    @FXML
    private Button refreshButton;
    
    private ObservableList<CategoryDTO> categoriesData;
    private CategoryService categoryService;
    private CategoryDTO selectedCategory = null;
    private String currentCategoryType = "EXPENSE"; // Храним текущий тип категорий
    
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        categoryService = MainApp.getCategoryService();
        categoriesData = FXCollections.observableArrayList();
        
        // Настройка таблицы категорий
        nameColumn.setCellValueFactory(new PropertyValueFactory<>("name"));
        descriptionColumn.setCellValueFactory(new PropertyValueFactory<>("description"));
        
        // Центрирование данных в колонках
        nameColumn.setCellFactory(column -> {
            TableCell<CategoryDTO, String> cell = new TableCell<CategoryDTO, String>() {
                @Override
                protected void updateItem(String item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty || item == null) {
                        setText(null);
                        setGraphic(null);
                    } else {
                        setText(item);
                        setAlignment(javafx.geometry.Pos.CENTER);
                        setStyle("-fx-alignment: center;");
                    }
                }
            };
            return cell;
        });
        
        // Настройка автоматического растягивания колонок на всю ширину таблицы
        categoriesTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        
        // Устанавливаем минимальную ширину колонок и пропорциональное масштабирование
        nameColumn.setMinWidth(100);
        nameColumn.prefWidthProperty().bind(categoriesTable.widthProperty().multiply(0.4));
        
        descriptionColumn.setMinWidth(150);
        descriptionColumn.prefWidthProperty().bind(categoriesTable.widthProperty().multiply(0.6));
        
        // Отключаем горизонтальный скроллбар
        categoriesTable.skinProperty().addListener((obs, oldSkin, newSkin) -> {
            if (newSkin != null) {
                javafx.scene.control.ScrollBar hScrollBar = (javafx.scene.control.ScrollBar) categoriesTable.lookup(".scroll-bar:horizontal");
                if (hScrollBar != null) {
                    hScrollBar.setVisible(false);
                    hScrollBar.setManaged(false);
                }
            }
        });
        
        categoriesTable.setItems(categoriesData);
        
        // Снимаем выделение при клике на пустое место таблицы
        categoriesTable.setRowFactory(tv -> {
            TableRow<CategoryDTO> row = new TableRow<>();
            row.setOnMouseClicked(event -> {
                if (event.getClickCount() == 1 && row.isEmpty()) {
                    categoriesTable.getSelectionModel().clearSelection();
                }
            });
            return row;
        });
        
        // Настройка отображения для колонки описания с центрированием
        descriptionColumn.setCellFactory(column -> {
            TableCell<CategoryDTO, String> cell = new TableCell<CategoryDTO, String>() {
                @Override
                protected void updateItem(String item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty || item == null) {
                        setText("");
                    } else {
                        setText(item);
                        setAlignment(javafx.geometry.Pos.CENTER);
                        setStyle("-fx-alignment: center;");
                    }
                }
            };
            return cell;
        });
        
        categoriesTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            selectedCategory = newVal;
            logger.info("Выбрана категория: {}", newVal != null ? newVal.getName() : "null");
        });
        
        // Устанавливаем активную кнопку по умолчанию
        expenseButton.getStyleClass().add("active");
        
        // Загружаем данные по умолчанию (расходы)
        showExpense();
    }
    
    @FXML
    private void showIncome() {
        currentCategoryType = "INCOME";
        updateButtonStyles(incomeButton, expenseButton);
        categoryLabel.setText("Категории - Доходы");
        loadCategoriesByType("INCOME");
    }
    
    @FXML
    private void showExpense() {
        currentCategoryType = "EXPENSE";
        updateButtonStyles(expenseButton, incomeButton);
        categoryLabel.setText("Категории - Расходы");
        loadCategoriesByType("EXPENSE");
    }
    
    private void updateButtonStyles(Button activeButton, Button inactiveButton) {
        // Удаляем "active" из обеих кнопок, чтобы избежать дублирования
        activeButton.getStyleClass().removeAll("active");
        inactiveButton.getStyleClass().removeAll("active");
        
        // Убеждаемся, что у обеих кнопок есть класс "tab-button"
        if (!activeButton.getStyleClass().contains("tab-button")) {
            activeButton.getStyleClass().add("tab-button");
        }
        if (!inactiveButton.getStyleClass().contains("tab-button")) {
            inactiveButton.getStyleClass().add("tab-button");
        }
        
        // Добавляем "active" только к активной кнопке
        activeButton.getStyleClass().add("active");
    }
    
    @FXML
    private void handleCreateCategory() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/CreateCategoryView.fxml"));
            Parent root = loader.load();
            
            CreateCategoryController controller = loader.getController();
            
            // Устанавливаем тип категории по умолчанию в зависимости от открытой вкладки
            controller.setDefaultType(currentCategoryType);
            
            Scene scene = new Scene(root, 450, 380);
            scene.getStylesheets().add(getClass().getResource("/styles/application.css").toExternalForm());
            
            Stage stage = new Stage();
            stage.setTitle("Создать новую категорию");
            stage.setScene(scene);
            stage.setMinWidth(450);
            stage.setMinHeight(380);
            stage.initModality(Modality.WINDOW_MODAL);
            stage.initOwner(createButton.getScene().getWindow());
            
            controller.setStage(stage);
            
            stage.setOnCloseRequest(e -> {
                // Обновляем список категорий после закрытия окна
                loadCategoriesByType(currentCategoryType);
            });
            
            stage.showAndWait();
            
            // Обновляем список категорий после закрытия окна
            loadCategoriesByType(currentCategoryType);
        } catch (Exception e) {
            logger.error("Ошибка при открытии окна создания категории", e);
            showAlert("Ошибка", "Не удалось открыть окно создания категории", Alert.AlertType.ERROR);
        }
    }
    
    @FXML
    private void handleDeleteCategory() {
        if (selectedCategory == null) {
            showAlert("Ошибка", "Выберите категорию для удаления", Alert.AlertType.WARNING);
            return;
        }
        
        if (categoryService.deleteCategory(selectedCategory.getId())) {
            showAlert("Успех", "Категория успешно удалена", Alert.AlertType.INFORMATION);
            selectedCategory = null;
            loadCategoriesByType(currentCategoryType);
        } else {
            showAlert("Ошибка", "Не удалось удалить категорию", Alert.AlertType.ERROR);
        }
    }
    
    @FXML
    private void handleRefresh() {
        loadCategoriesByType(currentCategoryType);
    }
    
    private void loadCategoriesByType(String type) {
        try {
            logger.info("Начинаем загрузку категорий типа {}...", type);
            List<CategoryDTO> allCategories = categoryService.getCategories();
            logger.info("Получено категорий от сервиса: {}", allCategories != null ? allCategories.size() : 0);
            
            categoriesData.clear();
            
            if (allCategories != null && !allCategories.isEmpty()) {
                for (CategoryDTO category : allCategories) {
                    if (type.equals(category.getType())) {
                        categoriesData.add(category);
                    }
                }
                
                logger.info("Загружено категорий типа {}: {}", type, categoriesData.size());
                
                // Принудительно обновляем таблицу
                categoriesTable.refresh();
            } else {
                logger.warn("Список категорий пуст");
            }
        } catch (Exception e) {
            logger.error("Ошибка при загрузке категорий типа {}", type, e);
            showAlert("Ошибка", "Не удалось загрузить категории: " + e.getMessage(), Alert.AlertType.ERROR);
        }
    }
    
    
    private void showAlert(String title, String message, Alert.AlertType type) {
        Stage stage = getStage();
        if (stage != null) {
            // Преобразуем Alert.AlertType в NotificationType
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
            ToastNotification.show(stage, message, notificationType);
        }
    }
    
    /**
     * Получает Stage из контроллера
     */
    private Stage getStage() {
        if (categoriesTable != null) {
            return ToastNotification.getStage(categoriesTable);
        }
        if (createButton != null) {
            return ToastNotification.getStage(createButton);
        }
        return null;
    }
}

