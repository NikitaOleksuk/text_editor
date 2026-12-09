package com.editor.macro;

import com.editor.editing.Command;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.ListIterator;


public class MacroCommand implements Command {
    private final List<Command> commands = new ArrayList<>();
    private final String name;

    public MacroCommand(String name) {
        this.name = name;
    }

    public void addCommand(Command cmd) {
        commands.add(cmd);
    }

    public List<Command> getCommands() {
        return Collections.unmodifiableList(commands);
    }

    public String getName() { return name; }

    @Override
    public void execute() {
        for (Command cmd : commands) {
            cmd.execute();
        }
    }

    @Override
    public void undo() {
        ListIterator<Command> iterator = commands.listIterator(commands.size());
        while (iterator.hasPrevious()) {
            iterator.previous().undo();
        }
    }

    @Override
    public String getDescription() {
        return "Macro: " + name;
    }
}
