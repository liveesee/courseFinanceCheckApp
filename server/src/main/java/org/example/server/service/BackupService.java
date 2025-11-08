package org.example.server.service;

import org.example.server.database.DatabaseManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/**
 * Сервис для резервного копирования и восстановления данных
 */
public class BackupService {
    private static final Logger logger = LoggerFactory.getLogger(BackupService.class);
    private final DatabaseManager dbManager;
    private static final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss");
    
    public BackupService(DatabaseManager dbManager) {
        this.dbManager = dbManager;
    }
    
    /**
     * Создать резервную копию базы данных
     */
    public String createBackup(String backupDir) {
        if (backupDir == null || backupDir.trim().isEmpty()) {
            logger.error("Директория для резервных копий не указана");
            return null;
        }
        
        try {
            String timestamp = LocalDateTime.now().format(formatter);
            String backupFileName = "backup_" + timestamp + ".sql";
            Path backupPathObj = Paths.get(backupDir, backupFileName);
            String backupPath = backupPathObj.toString();
            String sqlFilePath = backupPath;
            String zipPath = backupPath.replace(".sql", ".zip");
            
            // Создаем директорию для бэкапов, если её нет
            Path dirPath = Paths.get(backupDir);
            if (!Files.exists(dirPath)) {
                Files.createDirectories(dirPath);
            }
            
            // Копируем базу данных (MySQL dump в SQL файл)
            try (Connection sourceConn = dbManager.getConnection()) {
                
                // Получаем список всех таблиц и создаем SQL дамп
                DatabaseMetaData metaData = sourceConn.getMetaData();
                ResultSet tables = metaData.getTables(null, null, null, new String[]{"TABLE"});
                
                // Создаем SQL файл для дампа
                try (PrintWriter writer = new PrintWriter(new FileWriter(sqlFilePath))) {
                    writer.println("-- MySQL Dump");
                    writer.println("SET FOREIGN_KEY_CHECKS = 0;");
                    writer.println();
                    
                    while (tables.next()) {
                        String tableName = tables.getString("TABLE_NAME");
                        dumpTable(sourceConn, writer, tableName);
                    }
                    
                    writer.println("SET FOREIGN_KEY_CHECKS = 1;");
                }
                
                tables.close();
                
                // Создаем ZIP архив
                zipFile(sqlFilePath, zipPath);
                
                // Удаляем временный .sql файл
                Files.deleteIfExists(Paths.get(sqlFilePath));
            }
            
            logger.info("Резервная копия создана: {}", zipPath);
            return zipPath;
        } catch (Exception e) {
            logger.error("Ошибка при создании резервной копии", e);
            return null;
        }
    }
    
    /**
     * Восстановить базу данных из резервной копии
     */
    public boolean restoreBackup(String backupFilePath) {
        if (backupFilePath == null || backupFilePath.trim().isEmpty()) {
            logger.error("Путь к файлу резервной копии не указан");
            return false;
        }
        
        if (!backupFilePath.endsWith(".zip")) {
            logger.error("Файл резервной копии должен иметь расширение .zip");
            return false;
        }
        
        try {
            String extractedDbPath = backupFilePath.replace(".zip", ".sql");
            Path extractedPath = Paths.get(extractedDbPath);
            String parentDir = extractedPath.getParent() != null 
                    ? extractedPath.getParent().toString() 
                    : System.getProperty("user.dir");
            
            // Распаковываем архив
            unzipFile(backupFilePath, parentDir);
            
            // Ищем .sql файл в распакованных файлах
            if (!Files.exists(Paths.get(extractedDbPath))) {
                // Если .sql не найден, ищем любой SQL файл
                File dir = new File(parentDir);
                File[] files = dir.listFiles((d, name) -> name.endsWith(".sql"));
                if (files != null && files.length > 0) {
                    extractedDbPath = files[0].getAbsolutePath();
                } else {
                    logger.error("SQL файл не найден в резервной копии");
                    return false;
                }
            }
            
            // Восстанавливаем из SQL дампа
            try (Connection conn = dbManager.getConnection();
                 BufferedReader reader = new BufferedReader(new FileReader(extractedDbPath))) {
                
                // Отключаем внешние ключи для удаления
                try (Statement stmt = conn.createStatement()) {
                    stmt.execute("SET FOREIGN_KEY_CHECKS = 0");
                    
                    // Читаем и выполняем SQL команды из файла
                    StringBuilder sql = new StringBuilder();
                    String line;
                    while ((line = reader.readLine()) != null) {
                        // Пропускаем комментарии
                        if (line.trim().startsWith("--") || line.trim().isEmpty()) {
                            continue;
                        }
                        
                        sql.append(line);
                        
                        // Если строка заканчивается на ;, выполняем запрос
                        if (line.trim().endsWith(";")) {
                            String query = sql.toString().trim();
                            if (!query.isEmpty()) {
                                stmt.execute(query);
                            }
                            sql.setLength(0);
                        }
                    }
                    
                    stmt.execute("SET FOREIGN_KEY_CHECKS = 1");
                }
            }
            
            // Удаляем распакованный файл
            Files.deleteIfExists(Paths.get(extractedDbPath));
            
            logger.info("База данных восстановлена из: {}", backupFilePath);
            return true;
        } catch (Exception e) {
            logger.error("Ошибка при восстановлении резервной копии", e);
            return false;
        }
    }
    
    private void dumpTable(Connection sourceConn, PrintWriter writer, String tableName) throws SQLException {
        // Получаем данные из исходной таблицы
        String selectSql = "SELECT * FROM " + tableName;
        try (PreparedStatement selectStmt = sourceConn.prepareStatement(selectSql);
             ResultSet rs = selectStmt.executeQuery()) {
            
            // Получаем метаданные для получения списка колонок
            ResultSetMetaData metaData = rs.getMetaData();
            int columnCount = metaData.getColumnCount();
            
            writer.println("-- Dumping data for table `" + tableName + "`");
            writer.println("DELETE FROM `" + tableName + "`;");
            
            // Генерируем INSERT запросы
            while (rs.next()) {
                StringBuilder insertSql = new StringBuilder("INSERT INTO `");
                insertSql.append(tableName).append("` (");
                
                for (int i = 1; i <= columnCount; i++) {
                    if (i > 1) insertSql.append(", ");
                    insertSql.append("`").append(metaData.getColumnName(i)).append("`");
                }
                
                insertSql.append(") VALUES (");
                
                for (int i = 1; i <= columnCount; i++) {
                    if (i > 1) insertSql.append(", ");
                    Object value = rs.getObject(i);
                    if (value == null) {
                        insertSql.append("NULL");
                    } else if (value instanceof String) {
                        insertSql.append("'").append(escapeString((String) value)).append("'");
                    } else if (value instanceof java.sql.Timestamp || value instanceof java.sql.Date) {
                        insertSql.append("'").append(value.toString()).append("'");
                    } else {
                        insertSql.append(value);
                    }
                }
                
                insertSql.append(");");
                writer.println(insertSql.toString());
            }
            
            writer.println();
        }
    }
    
    private String escapeString(String str) {
        return str.replace("'", "''").replace("\\", "\\\\");
    }
    
    private void zipFile(String filePath, String zipPath) throws IOException {
        try (FileInputStream fis = new FileInputStream(filePath);
             FileOutputStream fos = new FileOutputStream(zipPath);
             ZipOutputStream zos = new ZipOutputStream(fos)) {
            
            ZipEntry entry = new ZipEntry(Paths.get(filePath).getFileName().toString());
            zos.putNextEntry(entry);
            
            byte[] buffer = new byte[1024];
            int len;
            while ((len = fis.read(buffer)) > 0) {
                zos.write(buffer, 0, len);
            }
            
            zos.closeEntry();
        }
    }
    
    private void unzipFile(String zipPath, String destDir) throws IOException {
        try (ZipInputStream zis = new ZipInputStream(new FileInputStream(zipPath))) {
            ZipEntry entry = zis.getNextEntry();
            
            if (entry != null) {
                String fileName = entry.getName();
                FileOutputStream fos = new FileOutputStream(Paths.get(destDir, fileName).toString());
                
                byte[] buffer = new byte[1024];
                int len;
                while ((len = zis.read(buffer)) > 0) {
                    fos.write(buffer, 0, len);
                }
                
                fos.close();
                zis.closeEntry();
            }
        }
    }
}

