package org.example.client.controller;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXMLLoader;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.StackPane;
import javafx.stage.Modality;
import javafx.stage.Stage;
import org.example.client.MainApp;
import org.example.client.service.BudgetService;
import org.example.client.service.BudgetService.BudgetDTO;
import org.example.client.util.ToastNotification;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URL;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.ResourceBundle;

/**
 * Контроллер для работы с бюджетами
 */
public class BudgetsController implements Initializable {
    private static final Logger logger = LoggerFactory.getLogger(BudgetsController.class);
    private static final DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    
    @FXML
    private TableView<BudgetDTO> budgetsTable;
    
    @FXML
    private TableColumn<BudgetDTO, String> nameColumn;
    
    @FXML
    private TableColumn<BudgetDTO, String> durationColumn;
    
    @FXML
    private TableColumn<BudgetDTO, String> amountColumn;
    
    @FXML
    private TableColumn<BudgetDTO, BudgetDTO> statusColumn;
    
    @FXML
    private Button createButton;
    
    @FXML
    private Button editButton;
    
    @FXML
    private Button deleteButton;
    
    @FXML
    private Button refreshButton;
    
    private ObservableList<BudgetDTO> budgetsData;
    private BudgetService budgetService;
    
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        budgetService = MainApp.getBudgetService();
        budgetsData = FXCollections.observableArrayList();
        
        // Настройка таблицы
        nameColumn.setCellValueFactory(new PropertyValueFactory<>("name"));
        nameColumn.setCellFactory(column -> {
            TableCell<BudgetDTO, String> cell = new TableCell<BudgetDTO, String>() {
                @Override
                protected void updateItem(String item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty || item == null) {
                        setText(null);
                        setGraphic(null);
                    } else {
                        setText(item);
                        setAlignment(Pos.CENTER);
                        setStyle("-fx-alignment: center;");
                    }
                }
            };
            return cell;
        });
        
        // Колонка "Длительность" - вычисляем период между датами
        durationColumn.setCellFactory(column -> {
            TableCell<BudgetDTO, String> cell = new TableCell<BudgetDTO, String>() {
                @Override
                protected void updateItem(String item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty || item == null) {
                        setText(null);
                        setGraphic(null);
                    } else {
                        setText(item);
                        setAlignment(Pos.CENTER);
                        setStyle("-fx-alignment: center;");
                    }
                }
            };
            return cell;
        });
        durationColumn.setCellValueFactory(cellData -> {
            BudgetDTO budget = cellData.getValue();
            if (budget == null || budget.getStartDate() == null || budget.getEndDate() == null) {
                return new javafx.beans.property.SimpleStringProperty("");
            }
            try {
                LocalDate startDate = LocalDate.parse(budget.getStartDate(), dateFormatter);
                LocalDate endDate = LocalDate.parse(budget.getEndDate(), dateFormatter);
                long days = ChronoUnit.DAYS.between(startDate, endDate);
                long months = ChronoUnit.MONTHS.between(startDate, endDate);
                long years = ChronoUnit.YEARS.between(startDate, endDate);
                
                String duration;
                if (years > 0) {
                    duration = years + " " + getYearWord(years);
                } else if (months > 0) {
                    duration = months + " " + getMonthWord(months);
                } else {
                    duration = days + " " + getDayWord(days);
                }
                
                return new javafx.beans.property.SimpleStringProperty(
                    String.format("%s - %s (%s)", 
                        startDate.format(DateTimeFormatter.ofPattern("dd.MM.yyyy")),
                        endDate.format(DateTimeFormatter.ofPattern("dd.MM.yyyy")),
                        duration)
                );
            } catch (Exception e) {
                logger.debug("Ошибка при вычислении длительности бюджета: {}", e.getMessage());
                return new javafx.beans.property.SimpleStringProperty("");
            }
        });
        
        // Колонка "Сумма" - объединяем сумму и валюту
        amountColumn.setCellFactory(column -> {
            TableCell<BudgetDTO, String> cell = new TableCell<BudgetDTO, String>() {
                @Override
                protected void updateItem(String item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty || item == null) {
                        setText(null);
                        setGraphic(null);
                    } else {
                        setText(item);
                        setAlignment(Pos.CENTER);
                        setStyle("-fx-alignment: center;");
                    }
                }
            };
            return cell;
        });
        amountColumn.setCellValueFactory(cellData -> {
            BudgetDTO budget = cellData.getValue();
            if (budget == null) {
                return new javafx.beans.property.SimpleStringProperty("");
            }
            return new javafx.beans.property.SimpleStringProperty(
                String.format("%.2f %s", budget.getTotalAmount(), budget.getCurrency())
            );
        });
        
        // Колонка "Статус" - отображает ProgressBar с текстом внутри
        statusColumn.setCellFactory(column -> {
            TableCell<BudgetDTO, BudgetDTO> cell = new TableCell<BudgetDTO, BudgetDTO>() {
                private final ProgressBar progressBar = new ProgressBar();
                private final Label label = new Label();
                private final StackPane stackPane = new StackPane();
                
                {
                    stackPane.setAlignment(Pos.CENTER);
                    stackPane.getChildren().addAll(progressBar, label);
                    progressBar.setMaxWidth(Double.MAX_VALUE);
                    progressBar.setPrefHeight(25);
                    label.setStyle("-fx-text-fill: #00264d; -fx-font-weight: bold;");
                    StackPane.setAlignment(label, Pos.CENTER);
                }
                
                @Override
                protected void updateItem(BudgetDTO budget, boolean empty) {
                    super.updateItem(budget, empty);
                    if (empty || budget == null) {
                        setText(null);
                        setGraphic(null);
                    } else {
                        double progress = budget.getProgress();
                        progressBar.setProgress(progress);
                        
                        // Форматируем текст: "100.00 / 1000.00 RUB"
                        String statusText = String.format("%.2f / %.2f %s", 
                            budget.getSpentAmount(), 
                            budget.getTotalAmount(), 
                            budget.getCurrency());
                        label.setText(statusText);
                        
                        // Меняем цвет ProgressBar от зеленого к красному
                        // 0.0 = зеленый, 1.0 = красный
                        String colorStyle;
                        if (progress <= 0.5) {
                            // Зеленый к желтому (0.0 - 0.5)
                            double ratio = progress * 2.0; // 0.0 - 1.0
                            int red = (int)(ratio * 255);
                            int green = 255;
                            colorStyle = String.format("-fx-accent: rgb(%d, %d, 0);", red, green);
                        } else {
                            // Желтый к красному (0.5 - 1.0)
                            double ratio = (progress - 0.5) * 2.0; // 0.0 - 1.0
                            int red = 255;
                            int green = (int)(255 * (1.0 - ratio));
                            colorStyle = String.format("-fx-accent: rgb(%d, %d, 0);", red, green);
                        }
                        progressBar.setStyle(colorStyle);
                        
                        // Устанавливаем ширину ProgressBar в зависимости от ширины колонки
                        progressBar.prefWidthProperty().bind(statusColumn.widthProperty().subtract(20));
                        
                        setGraphic(stackPane);
                        setAlignment(Pos.CENTER);
                    }
                }
            };
            return cell;
        });
        statusColumn.setCellValueFactory(cellData -> {
            BudgetDTO budget = cellData.getValue();
            return new javafx.beans.property.SimpleObjectProperty<>(budget);
        });
        
        // Настройка автоматического растягивания колонок на всю ширину таблицы
        budgetsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        
        // Устанавливаем минимальную ширину колонок и пропорциональное масштабирование
        nameColumn.setMinWidth(100);
        nameColumn.prefWidthProperty().bind(budgetsTable.widthProperty().multiply(0.20));
        
        durationColumn.setMinWidth(200);
        durationColumn.prefWidthProperty().bind(budgetsTable.widthProperty().multiply(0.40));
        
        amountColumn.setMinWidth(100);
        amountColumn.prefWidthProperty().bind(budgetsTable.widthProperty().multiply(0.20));
        
        statusColumn.setMinWidth(200);
        statusColumn.prefWidthProperty().bind(budgetsTable.widthProperty().multiply(0.20));
        
        // Отключаем горизонтальный скроллбар
        budgetsTable.skinProperty().addListener((obs, oldSkin, newSkin) -> {
            if (newSkin != null) {
                javafx.scene.control.ScrollBar hScrollBar = (javafx.scene.control.ScrollBar) budgetsTable.lookup(".scroll-bar:horizontal");
                if (hScrollBar != null) {
                    hScrollBar.setVisible(false);
                    hScrollBar.setManaged(false);
                }
            }
        });
        
        budgetsTable.setItems(budgetsData);
        
        // Снимаем выделение при клике на пустое место таблицы
        budgetsTable.setRowFactory(tv -> {
            TableRow<BudgetDTO> row = new TableRow<>();
            row.setOnMouseClicked(event -> {
                if (event.getClickCount() == 1 && row.isEmpty()) {
                    budgetsTable.getSelectionModel().clearSelection();
                }
            });
            return row;
        });
        
        loadBudgets();
    }
    
    private String getDayWord(long days) {
        if (days % 10 == 1 && days % 100 != 11) {
            return "день";
        } else if (days % 10 >= 2 && days % 10 <= 4 && (days % 100 < 10 || days % 100 >= 20)) {
            return "дня";
        } else {
            return "дней";
        }
    }
    
    private String getMonthWord(long months) {
        if (months % 10 == 1 && months % 100 != 11) {
            return "месяц";
        } else if (months % 10 >= 2 && months % 10 <= 4 && (months % 100 < 10 || months % 100 >= 20)) {
            return "месяца";
        } else {
            return "месяцев";
        }
    }
    
    private String getYearWord(long years) {
        if (years % 10 == 1 && years % 100 != 11) {
            return "год";
        } else if (years % 10 >= 2 && years % 10 <= 4 && (years % 100 < 10 || years % 100 >= 20)) {
            return "года";
        } else {
            return "лет";
        }
    }
    
    @FXML
    private void handleCreateBudget() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/CreateBudgetView.fxml"));
            Parent root = loader.load();
            
            CreateBudgetController controller = loader.getController();
            
            Scene scene = new Scene(root, 400, 400);
            scene.getStylesheets().add(getClass().getResource("/styles/application.css").toExternalForm());
            
            Stage stage = new Stage();
            stage.setTitle("Создать новый бюджет");
            stage.setScene(scene);
            stage.initModality(Modality.WINDOW_MODAL);
            stage.initOwner(createButton.getScene().getWindow());
            
            controller.setStage(stage);
            
            stage.setOnCloseRequest(e -> {
                // Обновляем список бюджетов после закрытия окна
                loadBudgets();
            });
            
            stage.showAndWait();
            
            // Обновляем список бюджетов после закрытия окна
            loadBudgets();
        } catch (Exception e) {
            logger.error("Ошибка при открытии окна создания бюджета", e);
            showAlert("Ошибка", "Не удалось открыть окно создания бюджета", Alert.AlertType.ERROR);
        }
    }
    
    @FXML
    private void handleEditBudget() {
        BudgetDTO selected = budgetsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert("Ошибка", "Выберите бюджет для редактирования", Alert.AlertType.WARNING);
            return;
        }
        
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/EditBudgetView.fxml"));
            Parent root = loader.load();
            
            EditBudgetController controller = loader.getController();
            
            Scene scene = new Scene(root, 400, 400);
            scene.getStylesheets().add(getClass().getResource("/styles/application.css").toExternalForm());
            
            Stage stage = new Stage();
            stage.setTitle("Редактировать бюджет");
            stage.setScene(scene);
            stage.initModality(Modality.WINDOW_MODAL);
            stage.initOwner(editButton.getScene().getWindow());
            
            controller.setStage(stage);
            controller.setBudget(selected);
            
            stage.setOnCloseRequest(e -> {
                // Обновляем список бюджетов после закрытия окна
                loadBudgets();
            });
            
            stage.showAndWait();
            
            // Обновляем список бюджетов после закрытия окна
            loadBudgets();
        } catch (Exception e) {
            logger.error("Ошибка при открытии окна редактирования бюджета", e);
            showAlert("Ошибка", "Не удалось открыть окно редактирования бюджета", Alert.AlertType.ERROR);
        }
    }
    
    @FXML
    private void handleDeleteBudget() {
        BudgetDTO selected = budgetsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert("Ошибка", "Выберите бюджет для удаления", Alert.AlertType.WARNING);
            return;
        }
        
        if (budgetService.deleteBudget(selected.getId())) {
            logger.info("Бюджет успешно удален: ID={}", selected.getId());
            showAlert("Успех", "Бюджет успешно удален", Alert.AlertType.INFORMATION);
            loadBudgets();
        } else {
            showAlert("Ошибка", "Не удалось удалить бюджет", Alert.AlertType.ERROR);
        }
    }
    
    @FXML
    private void handleRefresh() {
        loadBudgets();
    }
    
    private void loadBudgets() {
        List<BudgetDTO> budgets = budgetService.getBudgets();
        budgetsData.clear();
        budgetsData.addAll(budgets);
    }
    
    private void showAlert(String title, String message, Alert.AlertType type) {
        Stage stage = getStage();
        if (stage != null) {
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
    
    private Stage getStage() {
        if (budgetsTable != null) {
            return ToastNotification.getStage(budgetsTable);
        }
        if (createButton != null) {
            return ToastNotification.getStage(createButton);
        }
        return null;
    }
}