package com.editor.db;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

/**
 * Сервіс бази даних SQLite.
 * Зберігає макроси, налаштування теми та мови.
 */
public class DatabaseService {

    private static final Logger log = Logger.getLogger(DatabaseService.class.getName());
    private static final String DB_URL = "jdbc:sqlite:" +
            System.getProperty("user.home") + "/text_editor_pro.db";

    private Connection connection;

    public DatabaseService() {
        try {
            connection = DriverManager.getConnection(DB_URL);
            createTables();
        } catch (SQLException e) {
            log.severe("Помилка ініціалізації БД: " + e.getMessage());
        }
    }

    private void createTables() throws SQLException {
        String macros = """
            CREATE TABLE IF NOT EXISTS macros (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL UNIQUE,
                created_at TEXT DEFAULT (datetime('now'))
            )""";

        String macroCommands = """
            CREATE TABLE IF NOT EXISTS macro_commands (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                macro_id INTEGER NOT NULL,
                command_type TEXT NOT NULL,
                target_offset INTEGER,
                text_payload TEXT,
                exec_order INTEGER NOT NULL,
                FOREIGN KEY (macro_id) REFERENCES macros(id) ON DELETE CASCADE
            )""";

        String settings = """
            CREATE TABLE IF NOT EXISTS settings (
                key TEXT PRIMARY KEY,
                value TEXT NOT NULL
            )""";

        try (Statement stmt = connection.createStatement()) {
            stmt.execute(macros);
            stmt.execute(macroCommands);
            stmt.execute(settings);
        }
    }

    // ─── Макроси ──────────────────────────────────────────────────────────────

    public void saveMacro(String name, List<MacroCommandRecord> commands) {
        try {
            // Видаляємо старий якщо є
            deleteMacro(name);

            String insertMacro = "INSERT INTO macros (name) VALUES (?)";
            long macroId;
            try (PreparedStatement ps = connection.prepareStatement(insertMacro,
                    Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, name);
                ps.executeUpdate();
                ResultSet keys = ps.getGeneratedKeys();
                macroId = keys.next() ? keys.getLong(1) : -1;
            }

            if (macroId < 0) return;

            String insertCmd = """
                INSERT INTO macro_commands (macro_id, command_type, target_offset, text_payload, exec_order)
                VALUES (?, ?, ?, ?, ?)""";
            try (PreparedStatement ps = connection.prepareStatement(insertCmd)) {
                for (int i = 0; i < commands.size(); i++) {
                    MacroCommandRecord r = commands.get(i);
                    ps.setLong(1, macroId);
                    ps.setString(2, r.type());
                    ps.setInt(3, r.offset());
                    ps.setString(4, r.payload());
                    ps.setInt(5, i);
                    ps.addBatch();
                }
                ps.executeBatch();
            }
        } catch (SQLException e) {
            log.severe("Помилка збереження макросу: " + e.getMessage());
        }
    }

    public List<String> loadMacroNames() {
        List<String> names = new ArrayList<>();
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT name FROM macros ORDER BY name")) {
            while (rs.next()) names.add(rs.getString("name"));
        } catch (SQLException e) {
            log.severe("Помилка завантаження макросів: " + e.getMessage());
        }
        return names;
    }

    public List<MacroCommandRecord> loadMacroCommands(String macroName) {
        List<MacroCommandRecord> cmds = new ArrayList<>();
        String sql = """
            SELECT mc.command_type, mc.target_offset, mc.text_payload
            FROM macro_commands mc
            JOIN macros m ON m.id = mc.macro_id
            WHERE m.name = ?
            ORDER BY mc.exec_order""";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, macroName);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                cmds.add(new MacroCommandRecord(
                        rs.getString("command_type"),
                        rs.getInt("target_offset"),
                        rs.getString("text_payload")));
            }
        } catch (SQLException e) {
            log.severe("Помилка читання команд макросу: " + e.getMessage());
        }
        return cmds;
    }

    public void deleteMacro(String name) {
        try (PreparedStatement ps = connection.prepareStatement("DELETE FROM macros WHERE name = ?")) {
            ps.setString(1, name);
            ps.executeUpdate();
        } catch (SQLException e) {
            log.severe("Помилка видалення макросу: " + e.getMessage());
        }
    }

    // ─── Налаштування ─────────────────────────────────────────────────────────

    public void saveSetting(String key, String value) {
        String sql = "INSERT OR REPLACE INTO settings (key, value) VALUES (?, ?)";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, key);
            ps.setString(2, value);
            ps.executeUpdate();
        } catch (SQLException e) {
            log.severe("Помилка збереження налаштування: " + e.getMessage());
        }
    }

    public String loadSetting(String key, String defaultValue) {
        String sql = "SELECT value FROM settings WHERE key = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, key);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return rs.getString("value");
        } catch (SQLException e) {
            log.severe("Помилка читання налаштування: " + e.getMessage());
        }
        return defaultValue;
    }

    public void close() {
        try {
            if (connection != null && !connection.isClosed()) connection.close();
        } catch (SQLException ignored) {}
    }

    // ─── Record для передачі команд макросу ────────────────────────────────────

    public record MacroCommandRecord(String type, int offset, String payload) {}
}
