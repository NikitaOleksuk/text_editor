package com.editor.service;

import com.editor.command.Command;
import com.editor.command.CommandHistory;
import com.editor.command.MacroCommand;
import com.editor.command.InsertTextCommand;
import com.editor.command.DeleteTextCommand;
import com.editor.db.DatabaseService;
import com.editor.db.DatabaseService.MacroCommandRecord;
import com.editor.model.Document;

import java.util.*;

/**
 * Сервіс макросів з підтримкою бази даних (SQLite).
 * Зберігає записані макроси у БД та завантажує їх при старті.
 */
public class MacroService {

    private final Map<String, MacroCommand> macros = new LinkedHashMap<>();
    private MacroCommand currentMacro = null;
    private boolean recording = false;
    private final DatabaseService db;
    private final Document document;

    public MacroService(DatabaseService db, Document document) {
        this.db = db;
        this.document = document;
        loadFromDatabase();
    }

    /** Завантаження макросів з SQLite при старті. */
    private void loadFromDatabase() {
        for (String name : db.loadMacroNames()) {
            MacroCommand macro = new MacroCommand(name);
            List<MacroCommandRecord> recs = db.loadMacroCommands(name);
            for (MacroCommandRecord r : recs) {
                Command cmd = switch (r.type()) {
                    case "INSERT" -> new InsertTextCommand(document, r.offset(), r.payload());
                    case "DELETE" -> new DeleteTextCommand(document, r.offset(),
                            r.payload() != null ? r.payload().length() : 0);
                    default -> null;
                };
                if (cmd != null) macro.addCommand(cmd);
            }
            macros.put(name, macro);
        }
    }

    /** Почати запис нового макросу з заданим ім'ям. */
    public void startRecording(String macroName) {
        currentMacro = new MacroCommand(macroName);
        recording = true;
    }

    /** Зупинити запис і зберегти макрос у пам'яті та в БД. */
    public void stopRecording() {
        if (!recording || currentMacro == null) return;
        recording = false;
        if (!currentMacro.getCommands().isEmpty()) {
            macros.put(currentMacro.getName(), currentMacro);
            // Серіалізуємо команди в БД
            List<MacroCommandRecord> records = new ArrayList<>();
            for (Command cmd : currentMacro.getCommands()) {
                if (cmd instanceof InsertTextCommand ic) {
                    records.add(new MacroCommandRecord("INSERT", ic.getOffset(), ic.getText()));
                } else if (cmd instanceof DeleteTextCommand dc) {
                    records.add(new MacroCommandRecord("DELETE", dc.getOffset(), dc.getSavedText()));
                }
            }
            db.saveMacro(currentMacro.getName(), records);
        }
        currentMacro = null;
    }

    /** Якщо зараз ведеться запис — додати команду до поточного макросу. */
    public void recordCommand(Command cmd) {
        if (recording && currentMacro != null) {
            currentMacro.addCommand(cmd);
        }
    }

    /** Виконати макрос за ім'ям. */
    public void executeMacro(String name, CommandHistory history) {
        MacroCommand macro = macros.get(name);
        if (macro != null) {
            history.executeCommand(macro);
        }
    }

    /** Перейменувати макрос (і в пам'яті і в БД). */
    public void renameMacro(String oldName, String newName) {
        if (!macros.containsKey(oldName) || newName == null || newName.isBlank()) return;
        MacroCommand macro = macros.remove(oldName);
        List<MacroCommandRecord> recs = db.loadMacroCommands(oldName);
        db.deleteMacro(oldName);
        MacroCommand renamed = new MacroCommand(newName);
        macro.getCommands().forEach(renamed::addCommand);
        macros.put(newName, renamed);
        db.saveMacro(newName, recs);
    }

    public boolean isRecording() { return recording; }
    public List<String> getMacroNames() { return new ArrayList<>(macros.keySet()); }
    public MacroCommand getMacro(String name) { return macros.get(name); }

    public void deleteMacro(String name) {
        macros.remove(name);
        db.deleteMacro(name);
    }
}
