package socialnetwork.controller;

import javafx.fxml.FXML;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import socialnetwork.domain.User;
import socialnetwork.service.UserService;
import socialnetwork.exceptions.*;

/**
 * Controls the user creation and editing window.
 */
public class EditUserController {

    private UserService service;

    private Stage stage;

    private User user;

    @FXML
    private TextField firstNameField;

    @FXML
    private TextField lastNameField;

    @FXML
    private TextField emailField;

    @FXML
    private TextField ageField;

    @FXML
    private TextField cityField;

    /**
     * Sets the service and the user to be edited.
     * A null user indicates creation mode.
     */
    public void setService(
            UserService service,
            Stage stage,
            User user) {

        this.service = service;
        this.stage = stage;
        this.user = user;

        if (user != null) {
            setFields(user);
        }
    }

    /**
     * Populates the form with existing user information.
     */
    private void setFields(User user) {

        firstNameField.setText(user.getFirstName());
        lastNameField.setText(user.getLastName());
        emailField.setText(user.getEmail());

        ageField.setText(
                String.valueOf(user.getAge())
        );

        cityField.setText(user.getCity());
    }

    /**
     * Saves the new or updated user.
     */
    @FXML
    private void handleSave() {

        try {

            String firstName =
                    firstNameField.getText().trim();

            String lastName =
                    lastNameField.getText().trim();

            String email =
                    emailField.getText().trim();

            int age = Integer.parseInt(
                    ageField.getText().trim()
            );

            String city =
                    cityField.getText().trim();

            if (user == null) {

                service.addUser(
                        firstName,
                        lastName,
                        email,
                        age,
                        city
                );

            } else {

                service.updateUser(
                        user.getId(),
                        firstName,
                        lastName,
                        email,
                        age,
                        city
                );
            }

            stage.close();

        } catch (NumberFormatException e) {

            MessageAlert.showErrorMessage(
                    stage,
                    "Varsta trebuie sa fie un numar intreg."
            );

        } catch (ValidationException
                 | RepositoryException
                 | IllegalArgumentException
                 | DuplicateEntityException
                 | EntityNotFoundException e) {

            MessageAlert.showErrorMessage(
                    stage, e.getMessage()
            );
        }
    }

    /**
     * Closes the window without saving changes.
     */
    @FXML
    private void handleCancel() {
        stage.close();
    }
}