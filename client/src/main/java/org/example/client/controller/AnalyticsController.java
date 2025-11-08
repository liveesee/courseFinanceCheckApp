package org.example.client.controller;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Scene;
import javafx.scene.chart.PieChart;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import org.example.client.MainApp;
import org.example.client.service.AnalyticsService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URL;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.ResourceBundle;

/**
 * Контроллер для аналитики (графики и диаграммы)
 */
public class AnalyticsController implements Initializable {
    private static final Logger logger = LoggerFactory.getLogger(AnalyticsController.class);
    private static final DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter displayFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", new Locale("ru", "RU"));
    
    @FXML
    private Button overallButton;
    
    @FXML
    private Button incomeButton;
    
    @FXML
    private Button expenseButton;
    
    @FXML
    private DatePicker startDatePicker;
    
    @FXML
    private DatePicker endDatePicker;
    
    @FXML
    private PieChart pieChart;
    
    @FXML
    private Button exportButton;
    
    private AnalyticsService analyticsService;
    private org.example.client.service.TransactionService transactionService;
    private org.example.client.service.CategoryService categoryService;
    private String currentTab = "OVERALL";
    
    
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        logger.info("AnalyticsController: initialize() вызван");
        
        try {
            analyticsService = MainApp.getAnalyticsService();
            transactionService = MainApp.getTransactionService();
            categoryService = MainApp.getCategoryService();
            
            // Проверяем, что все поля инициализированы
            if (pieChart == null) {
                logger.error("AnalyticsController: pieChart равен null!");
                return;
            }
            if (overallButton == null) {
                logger.error("AnalyticsController: overallButton равен null!");
                return;
            }
            if (startDatePicker == null || endDatePicker == null) {
                logger.error("AnalyticsController: DatePicker поля равны null!");
                return;
            }
            if (exportButton == null) {
                logger.error("AnalyticsController: exportButton равен null!");
                return;
            }
            
            // Отключаем анимации для круговой диаграммы
            pieChart.setAnimated(false);
            logger.info("AnalyticsController: анимации отключены");
            
            // Устанавливаем активную кнопку по умолчанию
            overallButton.getStyleClass().add("active");
            logger.info("AnalyticsController: активная кнопка установлена");
        
        // Инициализируем DatePicker с значениями по умолчанию (текущий месяц)
        LocalDate today = LocalDate.now();
        startDatePicker.setValue(today.withDayOfMonth(1)); // Первое число месяца
        endDatePicker.setValue(today); // Сегодня
        
        // Кастомизируем ячейки календаря для визуального разделения дат других месяцев
        customizeDatePicker(startDatePicker);
        customizeDatePicker(endDatePicker);
        
        // Настраиваем формат отображения даты
        startDatePicker.setConverter(new javafx.util.StringConverter<LocalDate>() {
            @Override
            public String toString(LocalDate date) {
                if (date != null) {
                    return date.format(displayFormatter);
                }
                return "";
            }
            
            @Override
            public LocalDate fromString(String string) {
                if (string != null && !string.isEmpty()) {
                    try {
                        return LocalDate.parse(string, displayFormatter);
                    } catch (Exception e) {
                        return null;
                    }
                }
                return null;
            }
        });
        
        endDatePicker.setConverter(new javafx.util.StringConverter<LocalDate>() {
            @Override
            public String toString(LocalDate date) {
                if (date != null) {
                    return date.format(displayFormatter);
                }
                return "";
            }
            
            @Override
            public LocalDate fromString(String string) {
                if (string != null && !string.isEmpty()) {
                    try {
                        return LocalDate.parse(string, displayFormatter);
                    } catch (Exception e) {
                        return null;
                    }
                }
                return null;
            }
        });
        
        // Инициализация графика
        updateChart();
        
        logger.info("AnalyticsController: инициализация завершена успешно");
        } catch (Exception e) {
            logger.error("AnalyticsController: ошибка при инициализации", e);
        }
    }
    
    /**
     * Кастомизация DatePicker для визуального разделения дат других месяцев
     */
    private void customizeDatePicker(DatePicker datePicker) {
        datePicker.setDayCellFactory(picker -> {
            DateCell cell = new DateCell() {
                @Override
                public void updateItem(LocalDate item, boolean empty) {
                    super.updateItem(item, empty);
                    
                    if (item != null && !empty) {
                        // Получаем текущий месяц календаря из выбранной даты
                        // Если дата не выбрана, используем текущий месяц
                        LocalDate displayedDate = picker.getValue() != null 
                            ? picker.getValue() 
                            : LocalDate.now();
                        LocalDate displayedMonth = displayedDate.withDayOfMonth(1);
                        
                        // Определяем, является ли дата частью другого месяца
                        boolean isOtherMonth = item.getMonth() != displayedMonth.getMonth() 
                            || item.getYear() != displayedMonth.getYear();
                        
                        if (isOtherMonth) {
                            // Добавляем CSS класс для дат других месяцев
                            getStyleClass().add("other-month");
                            setDisable(false); // Оставляем возможность выбора
                        } else {
                            // Убираем CSS класс для дат текущего месяца
                            getStyleClass().remove("other-month");
                        }
                    } else {
                        // Убираем класс для пустых ячеек
                        getStyleClass().remove("other-month");
                    }
                }
            };
            return cell;
        });
        
        // Обновляем стили при изменении месяца календаря
        datePicker.valueProperty().addListener((obs, oldVal, newVal) -> {
            // Принудительно обновляем календарь для применения стилей
            Platform.runLater(() -> {
                if (datePicker.isShowing()) {
                    datePicker.hide();
                    datePicker.show();
                }
            });
        });
    }
    
    @FXML
    private void showOverall() {
        currentTab = "OVERALL";
        updateButtonStyles(overallButton, incomeButton, expenseButton);
        updateChart();
    }
    
    @FXML
    private void showIncome() {
        currentTab = "INCOME";
        updateButtonStyles(incomeButton, overallButton, expenseButton);
        updateChart();
    }
    
    @FXML
    private void showExpense() {
        currentTab = "EXPENSE";
        updateButtonStyles(expenseButton, overallButton, incomeButton);
        updateChart();
    }
    
    private void updateButtonStyles(Button activeButton, Button inactiveButton1, Button inactiveButton2) {
        // Удаляем "active" из всех кнопок
        activeButton.getStyleClass().removeAll("active");
        inactiveButton1.getStyleClass().removeAll("active");
        inactiveButton2.getStyleClass().removeAll("active");
        
        // Убеждаемся, что у всех кнопок есть класс "tab-button"
        if (!activeButton.getStyleClass().contains("tab-button")) {
            activeButton.getStyleClass().add("tab-button");
        }
        if (!inactiveButton1.getStyleClass().contains("tab-button")) {
            inactiveButton1.getStyleClass().add("tab-button");
        }
        if (!inactiveButton2.getStyleClass().contains("tab-button")) {
            inactiveButton2.getStyleClass().add("tab-button");
        }
        
        // Добавляем "active" только к активной кнопке
        activeButton.getStyleClass().add("active");
    }
    
    @FXML
    private void onDateChanged() {
        // Обновляем график при изменении дат
        updateChart();
    }
    
    /**
     * Показывает диалог экспорта данных
     */
    @FXML
    private void showExportDialog() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/ExportDialog.fxml"));
            VBox dialogPane = loader.load();
            
            ExportDialogController controller = loader.getController();
            
            // Получаем текущие даты
            LocalDate startDate = startDatePicker.getValue() != null 
                ? startDatePicker.getValue() 
                : LocalDate.now().withDayOfMonth(1);
            LocalDate endDate = endDatePicker.getValue() != null 
                ? endDatePicker.getValue() 
                : LocalDate.now();
            
            // Устанавливаем параметры экспорта
            controller.setExportParameters(analyticsService, currentTab, startDate, endDate);
            
            // Создаем диалоговое окно
            Stage dialogStage = new Stage();
            dialogStage.setTitle("Экспорт данных");
            dialogStage.initModality(Modality.WINDOW_MODAL);
            dialogStage.initOwner(exportButton.getScene().getWindow());
            dialogStage.setResizable(false);
            
            Scene scene = new Scene(dialogPane, 400, 250);
            scene.getStylesheets().add(getClass().getResource("/styles/application.css").toExternalForm());
            dialogStage.setScene(scene);
            
            controller.setDialogStage(dialogStage);
            
            dialogStage.showAndWait();
        } catch (Exception e) {
            logger.error("Ошибка при открытии диалога экспорта", e);
        }
    }
    
    private void updateChart() {
        LocalDate startDate;
        LocalDate endDate;
        
        // Получаем даты из DatePicker
        if (startDatePicker.getValue() != null && endDatePicker.getValue() != null) {
            startDate = startDatePicker.getValue();
            endDate = endDatePicker.getValue();
            
            // Проверяем, что начальная дата не позже конечной
            if (startDate.isAfter(endDate)) {
                // Если начальная дата позже конечной, меняем их местами
                LocalDate temp = startDate;
                startDate = endDate;
                endDate = temp;
                startDatePicker.setValue(startDate);
                endDatePicker.setValue(endDate);
            }
        } else {
            // Если даты не выбраны, используем текущий месяц
            LocalDate today = LocalDate.now();
            startDate = today.withDayOfMonth(1);
            endDate = today;
            if (startDatePicker.getValue() == null) {
                startDatePicker.setValue(startDate);
            }
            if (endDatePicker.getValue() == null) {
                endDatePicker.setValue(endDate);
            }
        }
        
        String startDateStr = startDate.format(dateFormatter);
        String endDateStr = endDate.format(dateFormatter);
        
        logger.info("Обновление графика: tab={}, dates={} - {}", 
            currentTab, startDateStr, endDateStr);
        
        // Обновляем график в зависимости от текущего таба
        try {
            switch (currentTab) {
                case "OVERALL":
                    updateOverallChart(startDateStr, endDateStr);
                    break;
                case "INCOME":
                    updateIncomeChart(startDateStr, endDateStr);
                    break;
                case "EXPENSE":
                    updateExpenseChart(startDateStr, endDateStr);
                    break;
            }
        } catch (Exception e) {
            logger.error("Ошибка при обновлении графика", e);
        }
    }
    
    private void updateOverallChart(String startDate, String endDate) {
        List<org.example.client.service.TransactionService.TransactionDTO> transactions = 
            transactionService.getTransactionsByDateRange(startDate, endDate);
        Map<String, Double> data = groupTransactionsByCategory(transactions, true);
        updatePieChart(data, "общее");
    }
    
    private void updateIncomeChart(String startDate, String endDate) {
        List<org.example.client.service.TransactionService.TransactionDTO> transactions = 
            transactionService.getTransactionsByDateRange(startDate, endDate);
        transactions = transactions.stream()
            .filter(t -> "INCOME".equals(t.getType()))
            .collect(java.util.stream.Collectors.toList());
        Map<String, Double> data = groupTransactionsByCategory(transactions, false);
        updatePieChart(data, "доходы");
    }
    
    private void updateExpenseChart(String startDate, String endDate) {
        List<org.example.client.service.TransactionService.TransactionDTO> transactions = 
            transactionService.getTransactionsByDateRange(startDate, endDate);
        transactions = transactions.stream()
            .filter(t -> "EXPENSE".equals(t.getType()))
            .collect(java.util.stream.Collectors.toList());
        Map<String, Double> data = groupTransactionsByCategory(transactions, false);
        updatePieChart(data, "расходы");
    }
    
    private Map<String, Double> groupTransactionsByCategory(
            List<org.example.client.service.TransactionService.TransactionDTO> transactions, 
            boolean includeType) {
        Map<Integer, String> categoryNames = new HashMap<>();
        categoryService.getCategories().forEach(c -> categoryNames.put(c.getId(), c.getName()));
        
        Map<String, Double> result = new HashMap<>();
        for (org.example.client.service.TransactionService.TransactionDTO transaction : transactions) {
            String categoryName = categoryNames.getOrDefault(transaction.getCategoryId(), "Unknown");
            String currency = transaction.getCurrency() != null ? transaction.getCurrency() : "BYN";
            String key = includeType 
                ? categoryName + ("INCOME".equals(transaction.getType()) ? " (Доход)" : " (Расход)") + " (" + currency + ")"
                : categoryName + " (" + currency + ")";
            result.merge(key, transaction.getAmount(), Double::sum);
        }
        return result;
    }
    
    private void updatePieChart(Map<String, Double> data, String chartType) {
        pieChart.getData().clear();
        pieChart.setVisible(false);
        pieChart.setManaged(false);
        
        Platform.runLater(() -> {
            data.forEach((category, amount) -> {
                if (amount > 0) {
                    String currency = category.substring(category.lastIndexOf("(") + 1, category.lastIndexOf(")"));
                    pieChart.getData().add(new PieChart.Data(
                        category + ": " + String.format("%.2f %s", amount, currency), 
                        amount));
                }
            });
            if (pieChart.getData().isEmpty()) {
                pieChart.getData().add(new PieChart.Data("Нет данных", 1.0));
            }
            
            pieChart.setVisible(true);
            pieChart.setManaged(true);
            pieChart.applyCss();
            pieChart.layout();
            
            Platform.runLater(() -> {
                pieChart.layout();
                pieChart.requestLayout();
                if (pieChart.getParent() != null) {
                    pieChart.getParent().requestLayout();
                }
            });
        });
    }
    
}

