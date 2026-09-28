package com.editor.service;

import com.editor.command.Command;
import com.editor.command.CommandHistory;
import com.editor.command.MacroCommand;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;


public class MacroService {

    private final Map<String, MacroCommand> macros;
    private MacroCommand currentMacro;
    private boolean recording;
    private String currentMacroName;

    public MacroService() {
        this.macros = new HashMap<>();
        this.recording = false;
    }


    public void startRecording(String macroName) {
        if (recording) {
            throw new IllegalStateException("Already recording a macro.");
        }
        this.recording = true;
        this.currentMacroName = macroName;
        this.currentMacro = new MacroCommand(macroName);
    }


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


    public boolean isRecording() {
        return recording;
    }


    public void recordCommand(Command cmd) {
        if (recording && currentMacro != null) {
            currentMacro.addCommand(cmd);
        }
    }


    public void executeMacro(String name, CommandHistory history) {
        MacroCommand macro = macros.get(name);
        if (macro != null) {
            history.executeCommand(macro);
        }
    }


    public List<String> getMacroNames() {
        return new ArrayList<>(macros.keySet());
    }


    public void deleteMacro(String name) {
        macros.remove(name);
    }


    public MacroCommand getMacro(String name) {
        return macros.get(name);
    }
}
