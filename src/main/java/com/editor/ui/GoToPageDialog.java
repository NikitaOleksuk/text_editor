package com.editor.ui;

import javafx.scene.control.Alert;
import javafx.scene.control.TextInputDialog;

import java.util.Optional;


public class GoToPageDialog {


    public static Optional<Integer> showAndWait(int totalPages, int currentPage, int pageSize) {
        String initial = String.valueOf(currentPage);
        while (true) {
            TextInputDialog dialog = new TextInputDialog(initial);
            dialog.setTitle("Перейти до сторінки");
            dialog.setHeaderText("Сторінка = " + pageSize + " рядків. Усього сторінок: " + totalPages);
            dialog.setContentText("Номер сторінки (1–" + totalPages + "):");
            Optional<String> result = dialog.showAndWait();
            if (result.isEmpty()) return Optional.empty();
            try {
                int page = Integer.parseInt(result.get().trim());
                if (page >= 1 && page <= totalPages) return Optional.of(page - 1);
            } catch (NumberFormatException ignored) {}
            Alert alert = new Alert(Alert.AlertType.WARNING,
                    "Введіть число від 1 до " + totalPages + ".");
            alert.setHeaderText(null);
            alert.showAndWait();
            initial = result.get();
        }
    }
}
