package org.example.server.service;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.example.server.database.dao.TransactionDAO;
import org.example.server.model.Transaction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.FileOutputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Сервис для генерации Excel отчетов
 */
public class ExcelReportService {
    private static final Logger logger = LoggerFactory.getLogger(ExcelReportService.class);
    private final TransactionDAO transactionDAO;
    private static final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter displayFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");
    
    public ExcelReportService(TransactionDAO transactionDAO) {
        this.transactionDAO = transactionDAO;
    }
    
    /**
     * Генерация Excel отчета за указанный период
     */
    public String generateTransactionReport(int userId, String startDate, String endDate, String filePath) {
        try {
            if (startDate == null || endDate == null || filePath == null) {
                logger.error("Неверные параметры для генерации отчета");
                return null;
            }
            
            List<Transaction> transactions = transactionDAO.findByUserId(userId);
            
            // Фильтруем транзакции по дате
            LocalDate start;
            LocalDate end;
            try {
                start = LocalDate.parse(startDate, formatter);
                end = LocalDate.parse(endDate, formatter);
            } catch (Exception e) {
                logger.error("Неверный формат даты для отчета", e);
                return null;
            }
            
            List<Transaction> filtered = transactions.stream()
                    .filter(t -> {
                        if (t.getTransactionDate() == null) return false;
                        LocalDate transDate = t.getTransactionDate().toLocalDate();
                        return !transDate.isBefore(start) && !transDate.isAfter(end);
                    })
                    .collect(Collectors.toList());
            
            Workbook workbook = new XSSFWorkbook();
            Sheet sheet = workbook.createSheet("Отчет по транзакциям");
            
            // Создаем стили
            CellStyle headerStyle = workbook.createCellStyle();
            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerFont.setFontHeightInPoints((short) 12);
            headerStyle.setFont(headerFont);
            headerStyle.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            headerStyle.setBorderBottom(BorderStyle.THIN);
            headerStyle.setBorderTop(BorderStyle.THIN);
            headerStyle.setBorderLeft(BorderStyle.THIN);
            headerStyle.setBorderRight(BorderStyle.THIN);
            
            // Создаем заголовки
            Row headerRow = sheet.createRow(0);
            String[] headers = {"ID", "Дата", "Тип", "Сумма", "Категория", "Описание", "Счет"};
            for (int i = 0; i < headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
            }
            
            // Заполняем данными
            int rowNum = 1;
            double totalIncome = 0;
            double totalExpense = 0;
            
            for (Transaction transaction : filtered) {
                Row row = sheet.createRow(rowNum++);
                row.createCell(0).setCellValue(transaction.getId());
                row.createCell(1).setCellValue(transaction.getTransactionDate() != null 
                        ? transaction.getTransactionDate().format(displayFormatter) : "");
                row.createCell(2).setCellValue(transaction.getType());
                row.createCell(3).setCellValue(transaction.getAmount());
                row.createCell(4).setCellValue(transaction.getCategoryId());
                row.createCell(5).setCellValue(transaction.getDescription() != null ? transaction.getDescription() : "");
                row.createCell(6).setCellValue(transaction.getAccountId());
                
                if ("INCOME".equals(transaction.getType())) {
                    totalIncome += transaction.getAmount();
                } else {
                    totalExpense += transaction.getAmount();
                }
            }
            
            // Добавляем итоги
            Row summaryRow = sheet.createRow(rowNum++);
            summaryRow.createCell(0).setCellValue("ИТОГО:");
            summaryRow.createCell(2).setCellValue("Доходы:");
            summaryRow.createCell(3).setCellValue(totalIncome);
            summaryRow.createCell(4).setCellValue("Расходы:");
            summaryRow.createCell(5).setCellValue(totalExpense);
            summaryRow.createCell(6).setCellValue("Баланс:");
            summaryRow.createCell(7).setCellValue(totalIncome - totalExpense);
            
            // Автоматически подгоняем ширину столбцов
            for (int i = 0; i < headers.length; i++) {
                sheet.autoSizeColumn(i);
            }
            
            // Сохраняем файл
            try (FileOutputStream fileOut = new FileOutputStream(filePath)) {
                workbook.write(fileOut);
            }
            
            workbook.close();
            
            logger.info("Excel отчет создан: {} для пользователя {}", filePath, userId);
            return filePath;
        } catch (IOException e) {
            logger.error("Ошибка при создании Excel отчета", e);
            return null;
        }
    }
}

