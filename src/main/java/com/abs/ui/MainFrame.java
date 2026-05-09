package com.abs.ui;

import com.abs.model.Template;

import javax.swing.*;
import javax.swing.border.TitledBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.*;
import java.nio.file.*;
import java.sql.*;
import java.util.*;
import java.util.List;

public class MainFrame extends JFrame {
    private JTextField eventNameField, singleLastNameField, singleFirstNameField, singleMiddleNameField,
            singleUniversityField, singleCityField, singleFacultyField;
    private JComboBox<Template> templateCombo;
    private JComboBox<String> docTypeCombo;
    private JTextArea logArea;
    private JButton generateBtn, loadCsvBtn, selectTemplateBtn, deleteTemplateBtn;
    private JTable historyTable;
    private DefaultTableModel tableModel;
    private Connection dbConnection;
    private com.abs.service.GenerationService generatorService;
    private List<com.abs.model.Participant> loadedParticipants = new ArrayList<>();

    public MainFrame(Connection dbConnection) {
        this.dbConnection = dbConnection;
        this.generatorService = new com.abs.service.GenerationService(dbConnection);
        new File("templates").mkdirs();

        setTitle("Генератор грамот и сертификатов");
        setSize(750, 700);
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.addTab("Генерация", createGeneratorPanel());
        tabbedPane.addTab("История", createHistoryPanel());
        add(tabbedPane);

        loadTemplatesFromDb();
        initEvents();
    }

    private JPanel createGeneratorPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));

        // --- 1. ПАНЕЛЬ НАСТРОЕК (ВЕРХ) ---
        JPanel settingsPanel = new JPanel(new GridLayout(4, 2, 5, 5));
        settingsPanel.setBorder(new TitledBorder("Настройки мероприятия"));

        eventNameField = new JTextField("");
        docTypeCombo = new JComboBox<>(new String[]{"Грамота", "Сертификат", "Диплом"});

        templateCombo = new JComboBox<>();
        templateCombo.setPreferredSize(new Dimension(400, 30)); // Увеличили ширину

        selectTemplateBtn = new JButton("Обзор...");
        deleteTemplateBtn = new JButton("Удалить");
        deleteTemplateBtn.setForeground(Color.RED);

        settingsPanel.add(new JLabel("Название мероприятия:"));
        settingsPanel.add(eventNameField);
        settingsPanel.add(new JLabel("Тип документа:"));
        settingsPanel.add(docTypeCombo);
        settingsPanel.add(new JLabel("Выберите шаблон:"));

        JPanel templateActions = new JPanel(new BorderLayout(5, 0));
        templateActions.add(templateCombo, BorderLayout.CENTER);
        JPanel btnGrp = new JPanel(new GridLayout(1, 2, 2, 0));
        btnGrp.add(selectTemplateBtn);
        btnGrp.add(deleteTemplateBtn);
        templateActions.add(btnGrp, BorderLayout.EAST);
        settingsPanel.add(templateActions);

        // --- 2. ПАНЕЛЬ ДАННЫХ (ЦЕНТР) ---
        JPanel inputPanel = new JPanel(new GridLayout(6, 2, 5, 5));
        inputPanel.setBorder(new TitledBorder("Данные участника (для одиночной генерации)"));

        singleLastNameField = new JTextField(); singleFirstNameField = new JTextField();
        singleMiddleNameField = new JTextField(); singleUniversityField = new JTextField();
        singleCityField = new JTextField(); singleFacultyField = new JTextField();

        inputPanel.add(new JLabel("Фамилия:")); inputPanel.add(singleLastNameField);
        inputPanel.add(new JLabel("Имя:")); inputPanel.add(singleFirstNameField);
        inputPanel.add(new JLabel("Отчество:")); inputPanel.add(singleMiddleNameField);
        inputPanel.add(new JLabel("Место обучения (ВУЗ):")); inputPanel.add(singleUniversityField);
        inputPanel.add(new JLabel("Город:")); inputPanel.add(singleCityField);
        inputPanel.add(new JLabel("Факультет:")); inputPanel.add(singleFacultyField);

        // --- 3. ПАНЕЛЬ ДЕЙСТВИЙ И ЛОГОВ (НИЗ) ---
        JPanel bottomPanel = new JPanel();
        bottomPanel.setLayout(new BoxLayout(bottomPanel, BoxLayout.Y_AXIS));

        loadCsvBtn = new JButton("Загрузить список из CSV файла");
        loadCsvBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 35));
        loadCsvBtn.setAlignmentX(Component.CENTER_ALIGNMENT);

        generateBtn = new JButton("СГЕНЕРИРОВАТЬ");
        generateBtn.setBackground(new Color(144, 238, 144));
        generateBtn.setFont(new Font("Arial", Font.BOLD, 14));
        generateBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 45));
        generateBtn.setAlignmentX(Component.CENTER_ALIGNMENT);

        logArea = new JTextArea(10, 0);
        logArea.setEditable(false);
        logArea.setBackground(new Color(245, 245, 245));
        JScrollPane logScroll = new JScrollPane(logArea);
        logScroll.setBorder(new TitledBorder("Лог операций"));

        bottomPanel.add(Box.createRigidArea(new Dimension(0, 10)));
        bottomPanel.add(loadCsvBtn);
        bottomPanel.add(Box.createRigidArea(new Dimension(0, 5)));
        bottomPanel.add(generateBtn);
        bottomPanel.add(Box.createRigidArea(new Dimension(0, 10)));
        bottomPanel.add(logScroll);

        panel.add(settingsPanel, BorderLayout.NORTH);
        panel.add(inputPanel, BorderLayout.CENTER);
        panel.add(bottomPanel, BorderLayout.SOUTH);

        return panel;
    }

    private JPanel createHistoryPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        tableModel = new DefaultTableModel(new String[]{"ID", "Мероприятие", "ФИО", "Статус", "Дата"}, 0);
        historyTable = new JTable(tableModel);
        JButton refreshBtn = new JButton("Обновить историю");
        refreshBtn.addActionListener(e -> updateHistoryTable());
        panel.add(new JScrollPane(historyTable), BorderLayout.CENTER);
        panel.add(refreshBtn, BorderLayout.SOUTH);
        return panel;
    }

    private void initEvents() {
        selectTemplateBtn.addActionListener(e -> handleTemplateSelection());
        deleteTemplateBtn.addActionListener(e -> deleteTemplate());

        loadCsvBtn.addActionListener(e -> {
            loadedParticipants = loadCsvFileRaw();
            if (!loadedParticipants.isEmpty()) log("Успешно загружено участников из CSV: " + loadedParticipants.size());
        });

        generateBtn.addActionListener(e -> {
            List<com.abs.model.Participant> toProcess = new ArrayList<>();
            if (!loadedParticipants.isEmpty()) {
                toProcess.addAll(loadedParticipants);
            } else if (!singleLastNameField.getText().trim().isEmpty()) {
                toProcess.add(new com.abs.model.Participant(
                        singleLastNameField.getText(), singleFirstNameField.getText(), singleMiddleNameField.getText(),
                        singleUniversityField.getText(), singleCityField.getText(), singleFacultyField.getText()
                ));
            }

            if (toProcess.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Введите данные участника или загрузите CSV!");
                return;
            }

            Template sel = (Template) templateCombo.getSelectedItem();
            if (sel == null) { log("Ошибка: Шаблон не выбран!"); return; }

            String event = eventNameField.getText();
            String type = (String) docTypeCombo.getSelectedItem();

            new Thread(() -> {
                generatorService.runGeneration(event, type, sel, toProcess);
                log("Генерация завершена. Файлы в папке output/" + event);
                loadedParticipants.clear();
                updateHistoryTable();
                openResultFolder(event);
            }).start();
        });
    }

    private void handleTemplateSelection() {
        JFileChooser fc = new JFileChooser();
        if (fc.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            File src = fc.getSelectedFile();

            // 1. Проверка на дубликат в БД
            try (PreparedStatement ps = dbConnection.prepareStatement("SELECT title FROM templates WHERE title = ?")) {
                ps.setString(1, src.getName());
                if (ps.executeQuery().next()) {
                    log("Шаблон '" + src.getName() + "' уже есть в базе. Выбираю его.");
                    loadTemplatesFromDb();
                    selectTemplateByName(src.getName());
                    return;
                }
            } catch (SQLException e) { e.printStackTrace(); }

            // 2. Если новый - сохраняем
            String jsonContent = "{}";
            if (src.getName().toLowerCase().matches(".*\\.(png|jpg|jpeg)$")) {
                File jsonFile = new File(src.getParent(), src.getName().substring(0, src.getName().lastIndexOf('.')) + ".json");
                if (jsonFile.exists()) {
                    try { jsonContent = Files.readString(jsonFile.toPath()); }
                    catch (IOException e) { log("Ошибка чтения JSON: " + e.getMessage()); }
                }
            }
            saveTemplateToDb(src, jsonContent);
        }
    }

    private void saveTemplateToDb(File src, String jsonContent) {
        try {
            File dest = new File("templates/" + src.getName());
            Files.copy(src.toPath(), dest.toPath(), StandardCopyOption.REPLACE_EXISTING);

            String sql = "INSERT INTO templates (title, file_path, extension, metadata_json, orientation) VALUES (?, ?, ?, ?, ?) RETURNING id";
            try (PreparedStatement ps = dbConnection.prepareStatement(sql)) {
                ps.setString(1, src.getName());
                ps.setString(2, dest.getAbsolutePath());
                ps.setString(3, src.getName().substring(src.getName().lastIndexOf('.') + 1).toLowerCase());
                ps.setString(4, jsonContent);
                ps.setString(5, "Portrait");

                ResultSet rs = ps.executeQuery();
                if (rs.next()) {
                    int newId = rs.getInt(1);
                    loadTemplatesFromDb();
                    selectTemplateById(newId);
                    log("Шаблон добавлен и выбран: " + src.getName());
                }
            }
        } catch (Exception e) { log("Ошибка сохранения: " + e.getMessage()); }
    }

    private void deleteTemplate() {
        Template selected = (Template) templateCombo.getSelectedItem();
        if (selected == null) return;

        int res = JOptionPane.showConfirmDialog(this,
                "Удалить шаблон '" + selected.title() + "'?");

        if (res == JOptionPane.YES_OPTION) {
            try {
                try (PreparedStatement ps = dbConnection.prepareStatement("DELETE FROM templates WHERE id = ?")) {
                    ps.setInt(1, selected.id());
                    ps.executeUpdate();
                }
                Files.deleteIfExists(Paths.get(selected.filePath()));

                log("Шаблон удален. База данных автоматически обновила историю.");
                loadTemplatesFromDb();
                updateHistoryTable();

            } catch (Exception e) {
                log("Ошибка удаления: " + e.getMessage());
                e.printStackTrace();
            }
        }
    }

    private List<com.abs.model.Participant> loadCsvFileRaw() {
        List<com.abs.model.Participant> list = new ArrayList<>();
        JFileChooser fc = new JFileChooser();
        if (fc.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            try (BufferedReader br = new BufferedReader(new InputStreamReader(
                    new FileInputStream(fc.getSelectedFile()), "windows-1251"))) {
                String line;
                while ((line = br.readLine()) != null) {
                    if (line.trim().isEmpty()) continue;

                    String[] p = line.split(";");
                    if (p.length >= 6) {
                        list.add(new com.abs.model.Participant(p[0].trim(), p[1].trim(), p[2].trim(), p[3].trim(), p[4].trim(), p[5].trim()));
                    }
                }
            } catch (Exception e) {
                log("Ошибка чтения CSV: " + e.getMessage());
            }
        }
        return list;
    }

    private void loadTemplatesFromDb() {
        templateCombo.removeAllItems();
        try (Statement st = dbConnection.createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM templates ORDER BY id DESC")) {
            while (rs.next()) {
                templateCombo.addItem(new Template(rs.getInt("id"), rs.getString("title"),
                        rs.getString("file_path"), rs.getString("extension"), rs.getString("metadata_json")));
            }
        } catch (SQLException e) { log("Ошибка загрузки шаблонов: " + e.getMessage()); }
    }

    private void selectTemplateById(int id) {
        for (int i = 0; i < templateCombo.getItemCount(); i++) {
            if (templateCombo.getItemAt(i).id() == id) {
                templateCombo.setSelectedIndex(i);
                break;
            }
        }
    }

    private void selectTemplateByName(String name) {
        for (int i = 0; i < templateCombo.getItemCount(); i++) {
            if (templateCombo.getItemAt(i).title().equals(name)) {
                templateCombo.setSelectedIndex(i);
                break;
            }
        }
    }

    private void updateHistoryTable() {
        tableModel.setRowCount(0);
        try (Statement st = dbConnection.createStatement();
             ResultSet rs = st.executeQuery("SELECT h.id, e.event_name, h.participant_name, h.status, h.generated_at " +
                     "FROM generation_history h JOIN events e ON h.event_id = e.id ORDER BY h.id DESC")) {
            while (rs.next()) {
                tableModel.addRow(new Object[]{rs.getInt("id"), rs.getString("event_name"),
                        rs.getString("participant_name"), rs.getString("status"), rs.getTimestamp("generated_at")});
            }
        } catch (SQLException e) { e.printStackTrace(); }
    }

    private void openResultFolder(String eventName) {
        try {
            String safeName = eventName.replaceAll("[^a-zA-Z0-9а-яА-Я]", "_");
            File dir = new File("output/" + safeName);
            if (dir.exists()) Desktop.getDesktop().open(dir);
        } catch (Exception ignored) {}
    }

    private void log(String msg) { SwingUtilities.invokeLater(() -> logArea.append("> " + msg + "\n")); }
}