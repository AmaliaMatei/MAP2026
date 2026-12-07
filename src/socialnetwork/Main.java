package socialnetwork;

import javafx.application.Application;

/**
 * Entry point of the social network application.
 */
public class Main {

    /**
     * Launches the JavaFX application.
     *
     * @param args command-line arguments
     */
    public static void main(String[] args) {

        Application.launch(
                StartApplication.class,
                args
        );
    }
}