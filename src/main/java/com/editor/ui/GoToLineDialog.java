package com.editor.ui;

import javafx.scene.control.Alert;
import javafx.scene.control.TextInputDialog;
import java.util.Optional;

/**
 * Dialog to navigate to a specific line.
 */
public class GoToLineDialog {

    public static Optional<Integer> showAndWait(int maxLines) {
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("Go To Line");
        dialog.setHeaderText("Enter line number (1 - " + maxLines + "):");
        dialog.setContentText("Line:");

        while (true) {
            Optional<String> result = dialog.showAndWait();
            if (result.isPresent()) {
                try {
                    int line = Integer.parseInt(result.get().trim());
                    if (line > 0 && line <= maxLines) {
                        return Optional.of(line - 1); // 0-based index
                    } else {
                        showError("Line number out of range.");
                    }
                } catch (NumberFormatException e) {
                    showError("Please enter a valid integer.");
                }
            } else {
                return Optional.empty();
            }
        }
    }

    private static void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Invalid Input");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
