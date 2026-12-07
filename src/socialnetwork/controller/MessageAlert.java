package socialnetwork.controller;

import javafx.scene.control.Alert;
import javafx.stage.Window;

/**
 * Displays application messages using JavaFX alerts.
 */
public class MessageAlert {

    /**
     * Displays an error message.
     */
    public static void showErrorMessage(
            Window owner,
            String message) {

        Alert alert = new Alert(Alert.AlertType.ERROR);

        if (owner != null) {
            alert.initOwner(owner);
        }

        alert.setTitle("Eroare");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    /**
     * Displays an informational message.
     */
    public static void showMessage(
            Window owner,
            Alert.AlertType type,
            String title,
            String message) {

        Alert alert = new Alert(type);

        if (owner != null) {
            alert.initOwner(owner);
        }

        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}