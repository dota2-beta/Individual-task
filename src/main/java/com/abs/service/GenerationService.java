package com.abs.service;

import com.abs.model.Participant;
import com.abs.model.Template;

import java.io.File;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class GenerationService {
    private final Connection db;
    private final Map<String, DocumentGenerator> generators = new HashMap<>();

    public GenerationService(Connection db) {
        this.db = db;
        generators.put("docx", new DocxGenerator());
        generators.put("pdf", new PdfGenerator());
        generators.put("png", new ImageGenerator());
        generators.put("jpg", new ImageGenerator());
        generators.put("jpeg", new ImageGenerator());
    }

    public void runGeneration(String eventName, String type, Template template, List<Participant> participants) {
        // 1. Создаем директорию мероприятия (заменяем пробелы на подчеркивания для безопасности)
        String safeEventName = eventName.replaceAll("[^a-zA-Z0-9а-яА-Я]", "_");
        File eventDir = new File("output/" + safeEventName);
        if (!eventDir.exists()) {
            eventDir.mkdirs();
        }

        // 2. Проходим по списку участников
        for (Participant p : participants) {
            try {
                // Извлекаем базовые поля для имени файла. Если их нет, будет пустота
                String lastName = p.get("lastName");
                String firstName = p.get("firstName");

                String date = LocalDate.now().toString(); // ГГГГ-ММ-ДД
                String fileName = String.format("%s_%s_%s_%s.%s",
                        type, p.lastName(), p.firstName(), date, template.extension().toLowerCase());

                File outFile = new File(eventDir, fileName);

                // 3. Вызываем нужный генератор в зависимости от расширения
                DocumentGenerator generator = generators.get(template.extension().toLowerCase());
                if (generator == null) {
                    throw new RuntimeException("Не найден генератор для формата: " + template.extension());
                }

                generator.generate(template, p, outFile.getAbsolutePath());

                // 4. Логируем успешный результат
                logToHistory(eventName, template.id(), p, type, outFile.getAbsolutePath(), "SUCCESS");

            } catch (Exception e) {
                e.printStackTrace();
                logToDb("ERROR", "Generator", "Ошибка для участника " + p.lastName() + ": " + e.getMessage());
                try {
                    String errorMessage = "ERROR: " + e.getMessage();
                    if (errorMessage.length() > 20) {
                        errorMessage = errorMessage.substring(0, 150);
                    }
                    logToHistory(eventName, template.id(), p, type, "NONE", errorMessage);
                } catch (Exception ignored) {}
            }
        }
    }

    private void logToHistory(String eventName, int templateId, Participant p, String type, String path, String status) throws SQLException {
        int eventId = getOrCreateEvent(eventName);

        String sql = "INSERT INTO generation_history (event_id, template_id, participant_name, institution, document_type, output_file_path, status) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = db.prepareStatement(sql)) {
            ps.setInt(1, eventId);
            ps.setInt(2, templateId);
            ps.setString(3, p.get("lastName") + " " + p.get("firstName"));
            ps.setString(4, p.get("university"));
            ps.setString(5, type);
            ps.setString(6, path);
            ps.setString(7, status);
            ps.executeUpdate();
        }
    }

    private int getOrCreateEvent(String eventName) throws SQLException {
        // Проверяем, есть ли уже такое мероприятие
        PreparedStatement checkStmt = db.prepareStatement("SELECT id FROM events WHERE event_name = ?");
        checkStmt.setString(1, eventName);
        ResultSet rs = checkStmt.executeQuery();
        if (rs.next()) {
            return rs.getInt("id");
        }

        // Если нет - создаем
        PreparedStatement insertStmt = db.prepareStatement("INSERT INTO events (event_name, folder_path) VALUES (?, ?) RETURNING id");
        insertStmt.setString(1, eventName);
        insertStmt.setString(2, "output/" + eventName.replaceAll("[^a-zA-Z0-9а-яА-Я]", "_"));
        ResultSet rsInsert = insertStmt.executeQuery();
        if (rsInsert.next()) {
            return rsInsert.getInt(1);
        }
        throw new SQLException("Не удалось создать мероприятие в БД");
    }

    // Добавь этот метод в GenerationService
    private void logToDb(String level, String module, String message) {
        String sql = "INSERT INTO app_logs (log_level, module_name, message) VALUES (?, ?, ?)";
        try (PreparedStatement ps = db.prepareStatement(sql)) {
            ps.setString(1, level);
            ps.setString(2, module);
            ps.setString(3, message);
            ps.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Ошибка записи лога в БД: " + e.getMessage());
        }
    }
}