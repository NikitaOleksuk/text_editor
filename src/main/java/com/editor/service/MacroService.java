package com.editor.service;

import com.editor.command.Command;
import com.editor.command.CommandHistory;
import com.editor.command.MacroCommand;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Сервіс для роботи з макросами.
 * Дозволяє записувати, зберігати та виконувати послідовності команд.
 */
public class MacroService {

    private final Map<String, MacroCommand> macros;
    private MacroCommand currentMacro;
    private boolean recording;
    private String currentMacroName;

    public MacroService() {
        this.macros = new HashMap<>();
        this.recording = false;
    }

    /**
     * Починає запис макросу.
     * @param macroName ім'я макросу
     */
    public void startRecording(String macroName) {
        if (recording) {
            throw new IllegalStateException("Already recording a macro.");
        }
        this.recording = true;
        this.currentMacroName = macroName;
        this.currentMacro = new MacroCommand(macroName);
    }

    /**
     * Зупиняє запис макросу та зберігає його.
     */
    public void stopRecording() {
        if (!recording) {
            throw new IllegalStateException("Not currently recording.");
        }
        this.recording = false;
        if (currentMacroName != null && currentMacro != null) {
            macros.put(currentMacroName, currentMacro);
        }
        this.currentMacroName = null;
        this.currentMacro = null;
    }

    /**
     * Перевіряє, чи йде запис макросу.
     * @return true, якщо йде запис
     */
    public boolean isRecording() {
        return recording;
    }

    /**
     * Додає команду до поточного макросу під час запису.
     * @param cmd команда
     */
    public void recordCommand(Command cmd) {
        if (recording && currentMacro != null) {
            currentMacro.addCommand(cmd);
        }
    }

    /**
     * Виконує збережений макрос за його іменем через історію команд.
     * @param name ім'я макросу
     * @param history історія команд
     */
    public void executeMacro(String name, CommandHistory history) {
        MacroCommand macro = macros.get(name);
        if (macro != null) {
            history.executeCommand(macro);
        }
    }

    /**
     * Повертає список імен збережених макросів.
     * @return список імен
     */
    public List<String> getMacroNames() {
        return new ArrayList<>(macros.keySet());
    }

    /**
     * Видаляє макрос за ім'ям.
     * @param name ім'я макросу
     */
    public void deleteMacro(String name) {
        macros.remove(name);
    }

    /**
     * Повертає об'єкт макросу за його іменем.
     * @param name ім'я макросу
     * @return об'єкт макросу або null, якщо такого немає
     */
    public MacroCommand getMacro(String name) {
        return macros.get(name);
    }
}
