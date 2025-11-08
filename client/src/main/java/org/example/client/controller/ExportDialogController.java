package org.example.client.controller;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.*;
import org.apache.poi.xddf.usermodel.chart.*;
import org.example.client.service.AnalyticsService;
import org.example.client.util.ToastNotification;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Map;

/**
 * Контроллер для диалога экспорта данных аналитики
 */
public class ExportDialogController {
    private static final Logger logger = LoggerFactory.getLogger(ExportDialogController.class);
    private static final DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    
    @FXML
    private TextField fileNameField;
    
    @FXML
    private ComboBox<String> fileTypeComboBox;
    
    @FXML
    private Button cancelButton;
    
    @FXML
    private Button exportButton;
    
    private Stage dialogStage;
    private AnalyticsService analyticsService;
    private String currentTab;
    private LocalDate startDate;
    private LocalDate endDate;
    private boolean exportSuccessful = false;
    
    /**
     * Инициализация диалога
     */
    @FXML
    private void initialize() {
        // Заполняем ComboBox типами файлов
        fileTypeComboBox.getItems().addAll("Excel таблица (.xlsx)");
        fileTypeComboBox.getSelectionModel().selectFirst();
        
        // Устанавливаем значение по умолчанию для названия файла
        String defaultFileName = "Аналитика_" + LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        fileNameField.setText(defaultFileName);
    }
    
    /**
     * Устанавливает параметры для экспорта
     */
    public void setExportParameters(AnalyticsService analyticsService, String currentTab, 
                                   LocalDate startDate, LocalDate endDate) {
        this.analyticsService = analyticsService;
        this.currentTab = currentTab;
        this.startDate = startDate;
        this.endDate = endDate;
    }
    
    /**
     * Устанавливает сцену диалога
     */
    public void setDialogStage(Stage dialogStage) {
        this.dialogStage = dialogStage;
    }
    
    /**
     * Обработка нажатия кнопки "Отмена"
     */
    @FXML
    private void handleCancel() {
        dialogStage.close();
    }
    
    /**
     * Обработка нажатия кнопки "Экспорт"
     */
    @FXML
    private void handleExport() {
        String fileName = fileNameField.getText().trim();
        String fileType = fileTypeComboBox.getSelectionModel().getSelectedItem();
        
        // Валидация
        if (fileName.isEmpty()) {
            showAlert("Ошибка", "Пожалуйста, введите название файла.");
            return;
        }
        
        if (fileType == null) {
            showAlert("Ошибка", "Пожалуйста, выберите тип файла.");
            return;
        }
        
        // Выбираем место сохранения файла
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Сохранить файл");
        fileChooser.setInitialFileName(fileName);
        
        // Устанавливаем фильтр расширения в зависимости от типа файла
        if (fileType.contains("Excel")) {
            FileChooser.ExtensionFilter extFilter = new FileChooser.ExtensionFilter("Excel файлы (*.xlsx)", "*.xlsx");
            fileChooser.getExtensionFilters().add(extFilter);
            fileChooser.setSelectedExtensionFilter(extFilter);
        }
        
        File file = fileChooser.showSaveDialog(dialogStage);
        
        if (file != null) {
            try {
                // Добавляем расширение, если его нет
                String filePath = file.getAbsolutePath();
                if (!filePath.endsWith(".xlsx") && fileType.contains("Excel")) {
                    filePath += ".xlsx";
                }
                
                // Экспортируем данные
                exportToExcel(filePath);
                
                if (exportSuccessful) {
                    showAlert("Успех", "Данные успешно экспортированы в файл:\n" + filePath);
                    dialogStage.close();
                } else {
                    showAlert("Ошибка", "Не удалось экспортировать данные.");
                }
            } catch (Exception e) {
                logger.error("Ошибка при экспорте данных", e);
                showAlert("Ошибка", "Произошла ошибка при экспорте данных:\n" + e.getMessage());
            }
        }
    }
    
    /**
     * Экспорт данных в Excel с двумя таблицами (доходы и расходы) и круговой диаграммой
     */
    private void exportToExcel(String filePath) throws IOException {
        String startDateStr = startDate.format(dateFormatter);
        String endDateStr = endDate.format(dateFormatter);
        
        // Получаем данные о доходах и расходах
        Map<String, Double> incomeByCategory = analyticsService.getIncomeByCategory(startDateStr, endDateStr);
        Map<String, Double> expenseByCategory = analyticsService.getExpensesByCategory(startDateStr, endDateStr);
        
        // Проверяем, есть ли данные для экспорта
        if ((incomeByCategory == null || incomeByCategory.isEmpty()) && 
            (expenseByCategory == null || expenseByCategory.isEmpty())) {
            throw new IOException("Нет данных для экспорта");
        }
        
        // Создаем Excel файл
        XSSFWorkbook workbook = new XSSFWorkbook();
        
        // Создаем стили
        CellStyle headerStyle = workbook.createCellStyle();
        Font headerFont = workbook.createFont();
        headerFont.setBold(true);
        headerFont.setFontHeightInPoints((short) 12);
        headerStyle.setFont(headerFont);
        headerStyle.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
        headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        headerStyle.setBorderBottom(BorderStyle.THIN);
        headerStyle.setBorderTop(BorderStyle.THIN);
        headerStyle.setBorderLeft(BorderStyle.THIN);
        headerStyle.setBorderRight(BorderStyle.THIN);
        headerStyle.setAlignment(HorizontalAlignment.CENTER);
        
        CellStyle dataStyle = workbook.createCellStyle();
        dataStyle.setBorderBottom(BorderStyle.THIN);
        dataStyle.setBorderTop(BorderStyle.THIN);
        dataStyle.setBorderLeft(BorderStyle.THIN);
        dataStyle.setBorderRight(BorderStyle.THIN);
        
        // Создаем лист для доходов
        XSSFSheet incomeSheet = workbook.createSheet("Доходы");
        createDataTable(incomeSheet, incomeByCategory, headerStyle, dataStyle, startDateStr, endDateStr);
        
        // Создаем лист для расходов
        XSSFSheet expenseSheet = workbook.createSheet("Расходы");
        createDataTable(expenseSheet, expenseByCategory, headerStyle, dataStyle, startDateStr, endDateStr);
        
        // Создаем лист с диаграммой
        XSSFSheet chartSheet = workbook.createSheet("Диаграмма");
        
        // Создаем объединенные данные для диаграммы
        Map<String, Double> allData = new java.util.HashMap<>();
        incomeByCategory.forEach((category, amount) -> {
            if (amount > 0) {
                allData.put(category + " (Доход)", amount);
            }
        });
        expenseByCategory.forEach((category, amount) -> {
            if (amount > 0) {
                allData.put(category + " (Расход)", amount);
            }
        });
        
        // Создаем таблицу данных для диаграммы
        int chartDataStartRow = createDataTable(chartSheet, allData, headerStyle, dataStyle, startDateStr, endDateStr);
        
        // Создаем круговую диаграмму
        createPieChart(chartSheet, allData, chartDataStartRow);
        
        // Автоматически подгоняем ширину столбцов
        incomeSheet.autoSizeColumn(0);
        incomeSheet.autoSizeColumn(1);
        expenseSheet.autoSizeColumn(0);
        expenseSheet.autoSizeColumn(1);
        chartSheet.autoSizeColumn(0);
        chartSheet.autoSizeColumn(1);
        
        // Сохраняем файл
        try (FileOutputStream fileOut = new FileOutputStream(filePath)) {
            workbook.write(fileOut);
        }
        
        workbook.close();
        exportSuccessful = true;
        
        logger.info("Данные успешно экспортированы в файл: {}", filePath);
    }
    
    /**
     * Создает таблицу данных на листе
     */
    private int createDataTable(XSSFSheet sheet, Map<String, Double> data, 
                                CellStyle headerStyle, CellStyle dataStyle,
                                String startDateStr, String endDateStr) {
        // Создаем заголовки
        Row headerRow = sheet.createRow(0);
        org.apache.poi.ss.usermodel.Cell categoryCell = headerRow.createCell(0);
        categoryCell.setCellValue("Категория");
        categoryCell.setCellStyle(headerStyle);
        
        org.apache.poi.ss.usermodel.Cell amountCell = headerRow.createCell(1);
        amountCell.setCellValue("Сумма");
        amountCell.setCellStyle(headerStyle);
        
        // Заполняем данными
        int rowNum = 1;
        double total = 0;
        
        if (data != null && !data.isEmpty()) {
            for (Map.Entry<String, Double> entry : data.entrySet()) {
                if (entry.getValue() > 0) {
                    Row row = sheet.createRow(rowNum++);
                    
                    org.apache.poi.ss.usermodel.Cell category = row.createCell(0);
                    category.setCellValue(entry.getKey());
                    category.setCellStyle(dataStyle);
                    
                    org.apache.poi.ss.usermodel.Cell amount = row.createCell(1);
                    amount.setCellValue(entry.getValue());
                    amount.setCellStyle(dataStyle);
                    
                    total += entry.getValue();
                }
            }
        }
        
        // Добавляем итоговую строку
        Row totalRow = sheet.createRow(rowNum);
        org.apache.poi.ss.usermodel.Cell totalLabelCell = totalRow.createCell(0);
        totalLabelCell.setCellValue("ИТОГО:");
        totalLabelCell.setCellStyle(headerStyle);
        
        org.apache.poi.ss.usermodel.Cell totalAmountCell = totalRow.createCell(1);
        totalAmountCell.setCellValue(total);
        totalAmountCell.setCellStyle(headerStyle);
        
        // Добавляем информацию о периоде
        Row periodRow = sheet.createRow(rowNum + 1);
        org.apache.poi.ss.usermodel.Cell periodLabelCell = periodRow.createCell(0);
        periodLabelCell.setCellValue("Период:");
        periodLabelCell.setCellStyle(dataStyle);
        
        org.apache.poi.ss.usermodel.Cell periodValueCell = periodRow.createCell(1);
        periodValueCell.setCellValue(startDateStr + " - " + endDateStr);
        periodValueCell.setCellStyle(dataStyle);
        
        return rowNum; // Возвращаем количество строк данных (для диаграммы)
    }
    
    /**
     * Создает круговую диаграмму на листе
     */
    private void createPieChart(XSSFSheet sheet, Map<String, Double> data, int dataRowCount) {
        if (data == null || data.isEmpty() || dataRowCount < 1) {
            return;
        }
        
        try {
            // Создаем объект для рисования
            XSSFDrawing drawing = sheet.createDrawingPatriarch();
            
            // Определяем позицию диаграммы (справа от таблицы)
            // anchor: col1, row1, col2, row2, dx1, dy1, dx2, dy2
            XSSFClientAnchor anchor = drawing.createAnchor(0, 0, 0, 0, 3, 0, 15, 20);
            
            // Создаем диаграмму
            XSSFChart chart = drawing.createChart(anchor);
            chart.setTitleText("Аналитика доходов и расходов");
            chart.setTitleOverlay(false);
            
            // Получаем легенду
            XDDFChartLegend legend = chart.getOrAddLegend();
            legend.setPosition(LegendPosition.BOTTOM);
            
            // Создаем источники данных из таблицы
            // Используем правильный диапазон строк (от 1 до dataRowCount включительно)
            XDDFDataSource<String> categories = XDDFDataSourcesFactory.fromStringCellRange(
                sheet, new CellRangeAddress(1, dataRowCount, 0, 0));
            XDDFNumericalDataSource<Double> values = XDDFDataSourcesFactory.fromNumericCellRange(
                sheet, new CellRangeAddress(1, dataRowCount, 1, 1));
            
            // Создаем круговую диаграмму
            XDDFChartData chartData = chart.createData(ChartTypes.PIE, null, null);
            chartData.setVaryColors(true);
            
            // Добавляем серию данных
            XDDFChartData.Series series = chartData.addSeries(categories, values);
            series.setTitle("Категории", null);
            
            // Применяем данные к диаграмме
            chart.plot(chartData);
            
            logger.info("Круговая диаграмма успешно создана");
            
        } catch (Exception e) {
            logger.warn("Не удалось создать круговую диаграмму: {}", e.getMessage(), e);
            // Продолжаем без диаграммы, если не удалось её создать
        }
    }
    
    /**
     * Показывает toast-уведомление
     */
    private void showAlert(String title, String message) {
        if (dialogStage != null) {
            // Определяем тип уведомления по заголовку
            ToastNotification.NotificationType type = ToastNotification.NotificationType.INFO;
            if (title.contains("Ошибка")) {
                type = ToastNotification.NotificationType.ERROR;
            } else if (title.contains("Успех") || title.contains("Успешно")) {
                type = ToastNotification.NotificationType.SUCCESS;
            } else if (title.contains("Предупреждение") || title.contains("Внимание")) {
                type = ToastNotification.NotificationType.WARNING;
            }
            ToastNotification.show(dialogStage, message, type);
        }
    }
}

