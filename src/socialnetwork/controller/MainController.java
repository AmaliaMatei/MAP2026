package socialnetwork.controller;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.util.StringConverter;

import socialnetwork.domain.User;
import socialnetwork.domain.CererePrietenie;
import socialnetwork.domain.StatusCerere;
import socialnetwork.service.UserService;
import socialnetwork.service.FriendshipService;
import socialnetwork.service.CererePrietenieService;
import socialnetwork.paging.Page;
import socialnetwork.paging.Pageable;
import socialnetwork.exceptions.*;
import socialnetwork.utils.observer.Observer;
import socialnetwork.service.RaportService;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Controls the main social network window.
 */
public class MainController implements Observer {

    private UserService userService;
    private FriendshipService friendshipService;
    private CererePrietenieService cerereService;
    private RaportService raportService;
    private int pageSize;
    private int usersPage = 0;
    private int friendsPage = 0;

    private User currentUser;

    private boolean refreshing;

    private final ObservableList<User> usersModel =
            FXCollections.observableArrayList();

    private final ObservableList<User> friendsModel =
            FXCollections.observableArrayList();

    private final ObservableList<CererePrietenie> requestsModel =
            FXCollections.observableArrayList();

    @FXML
    private TableView<User> usersTable;

    @FXML
    private TableColumn<User, Long> idColumn;

    @FXML
    private TableColumn<User, String> firstNameColumn;

    @FXML
    private TableColumn<User, String> lastNameColumn;

    @FXML
    private TableColumn<User, String> emailColumn;

    @FXML
    private TableColumn<User, Integer> ageColumn;

    @FXML
    private TableColumn<User, String> cityColumn;

    @FXML
    private TableView<User> friendsTable;

    @FXML
    private TableColumn<User, String> friendNameColumn;

    @FXML
    private TableView<CererePrietenie> requestsTable;

    @FXML
    private TableColumn<CererePrietenie, String> senderColumn;

    @FXML
    private TableColumn<CererePrietenie, StatusCerere> statusColumn;

    @FXML
    private TableColumn<CererePrietenie, LocalDateTime> dateColumn;

    @FXML
    private Label usersPageLabel;

    @FXML
    private Label friendsPageLabel;

    @FXML
    private Label currentUserLabel;

    @FXML
    private Button previousUsersButton;

    @FXML
    private Button nextUsersButton;

    @FXML
    private Button previousFriendsButton;

    @FXML
    private Button nextFriendsButton;

    @FXML
    private ComboBox<User> recipientComboBox;

    /**
     * Configures the services and registers the observer.
     */
    public void setServices(
            UserService userService,
            FriendshipService friendshipService,
            CererePrietenieService cerereService,
            RaportService raportService,
            int pageSize) {

        this.userService = userService;
        this.friendshipService = friendshipService;
        this.cerereService = cerereService;
        this.raportService = raportService;
        this.pageSize = pageSize;

        userService.addObserver(this);
        friendshipService.addObserver(this);
        cerereService.addObserver(this);

        update();
    }

    /**
     * Initializes the JavaFX controls.
     */
    @FXML
    public void initialize() {

        idColumn.setCellValueFactory(
                new PropertyValueFactory<>("id"));

        firstNameColumn.setCellValueFactory(
                new PropertyValueFactory<>("firstName"));

        lastNameColumn.setCellValueFactory(
                new PropertyValueFactory<>("lastName"));

        emailColumn.setCellValueFactory(
                new PropertyValueFactory<>("email"));

        ageColumn.setCellValueFactory(
                new PropertyValueFactory<>("age"));

        cityColumn.setCellValueFactory(
                new PropertyValueFactory<>("city"));

        friendNameColumn.setCellValueFactory(
                new PropertyValueFactory<>("fullName"));

        statusColumn.setCellValueFactory(
                new PropertyValueFactory<>("status"));

        dateColumn.setCellValueFactory(
                new PropertyValueFactory<>("date"));

        senderColumn.setCellValueFactory(cell ->
                new SimpleStringProperty(
                        userService.getUserOrThrow(
                                cell.getValue().getFrom()
                        ).getFullName()
                )
        );

        usersTable.setItems(usersModel);
        friendsTable.setItems(friendsModel);
        requestsTable.setItems(requestsModel);

        usersTable.getSelectionModel()
                .selectedItemProperty()
                .addListener((observable, oldUser, newUser) -> {

                    if (!refreshing) {

                        currentUser = newUser;
                        friendsPage = 0;

                        executeSafely(this::loadCurrentUserData);
                    }
                });

        recipientComboBox.setConverter(
                new StringConverter<User>() {

                    @Override
                    public String toString(User user) {
                        if (user == null) {
                            return "";
                        }

                        return user.getFullName()
                                + " (ID: " + user.getId() + ")";
                    }

                    @Override
                    public User fromString(String value) {
                        return null;
                    }
                }
        );
    }

    /**
     * Reloads the models after a service notification.
     */
    @Override
    public void update() {

        executeSafely(() -> {
            loadUsers();
            loadCurrentUserData();
        });
    }

    /**
     * Loads a page of users and preserves the selection.
     */
    private void loadUsers() {

        Long selectedId = currentUser == null
                ? null : currentUser.getId();

        Page<User> page = userService.getUsersOnPage(
                new Pageable(usersPage, pageSize)
        );

        long totalPages = Math.max(
                1, page.getTotalNumberOfPages(pageSize)
        );

        if (usersPage >= totalPages) {

            usersPage = (int) totalPages - 1;

            page = userService.getUsersOnPage(
                    new Pageable(usersPage, pageSize)
            );
        }

        refreshing = true;

        try {

            usersModel.setAll(page.getElementsOnPage());

            User selected = usersModel.stream()
                    .filter(user ->
                            Objects.equals(user.getId(), selectedId))
                    .findFirst()
                    .orElse(null);

            currentUser = selected;

            if (selected == null) {
                usersTable.getSelectionModel().clearSelection();
                friendsPage = 0;
            } else {
                usersTable.getSelectionModel().select(selected);
            }

        } finally {
            refreshing = false;
        }

        usersPageLabel.setText(
                "Pagina " + (usersPage + 1)
                        + " din " + totalPages
        );

        previousUsersButton.setDisable(usersPage == 0);

        nextUsersButton.setDisable(
                usersPage + 1 >= totalPages
        );
    }

    /**
     * Loads data related to the selected user.
     */
    private void loadCurrentUserData() {

        if (currentUser == null) {

            currentUserLabel.setText(
                    "Selecteaza un utilizator."
            );

            friendsModel.clear();
            requestsModel.clear();
            recipientComboBox.getItems().clear();

            friendsPageLabel.setText("Pagina 0 din 0");

            previousFriendsButton.setDisable(true);
            nextFriendsButton.setDisable(true);

            return;
        }

        currentUserLabel.setText(
                "Utilizator curent: "
                        + currentUser.getFullName()
        );

        recipientComboBox.getItems().setAll(
                userService.getAllUsers()
                        .stream()
                        .filter(user ->
                                !user.getId()
                                        .equals(currentUser.getId()))
                        .toList()
        );

        requestsModel.setAll(
                cerereService.getReceivedRequests(
                        currentUser.getId()
                )
        );

        loadFriends();
    }

    /**
     * Loads a page of friends.
     */
    private void loadFriends() {

        if (currentUser == null) {
            return;
        }

        Page<User> page = friendshipService.getFriendsOnPage(
                currentUser.getId(),
                new Pageable(friendsPage, pageSize)
        );

        long totalPages = Math.max(
                1, page.getTotalNumberOfPages(pageSize)
        );

        if (friendsPage >= totalPages) {

            friendsPage = (int) totalPages - 1;

            page = friendshipService.getFriendsOnPage(
                    currentUser.getId(),
                    new Pageable(friendsPage, pageSize)
            );
        }

        friendsModel.setAll(page.getElementsOnPage());

        friendsPageLabel.setText(
                "Pagina " + (friendsPage + 1)
                        + " din " + totalPages
        );

        previousFriendsButton.setDisable(friendsPage == 0);

        nextFriendsButton.setDisable(
                friendsPage + 1 >= totalPages
        );
    }

    /**
     * Executes a GUI operation and displays specific errors.
     */
    private void executeSafely(Runnable action) {

        try {
            action.run();

        } catch (ValidationException
                 | RepositoryException
                 | IllegalArgumentException
                 | DuplicateEntityException
                 | EntityNotFoundException e) {

            MessageAlert.showErrorMessage(
                    usersTable.getScene() == null
                            ? null
                            : usersTable.getScene().getWindow(),
                    e.getMessage()
            );
        }
    }

    /**
     * Opens the previous user page.
     */
    @FXML
    private void handlePreviousUsers() {

        if (usersPage > 0) {
            usersPage--;
            update();
        }
    }

    /**
     * Opens the next user page.
     */
    @FXML
    private void handleNextUsers() {
        usersPage++;
        update();
    }

    /**
     * Opens the previous friend page.
     */
    @FXML
    private void handlePreviousFriends() {

        if (friendsPage > 0) {
            friendsPage--;
            executeSafely(this::loadFriends);
        }
    }

    /**
     * Opens the next friend page.
     */
    @FXML
    private void handleNextFriends() {

        friendsPage++;
        executeSafely(this::loadFriends);
    }

    /**
     * Opens the add user window.
     */
    @FXML
    private void handleAdd() {
        showEditDialog(null);
    }

    /**
     * Opens the edit window for the selected user.
     */
    @FXML
    private void handleEdit() {

        if (currentUser == null) {

            MessageAlert.showErrorMessage(
                    usersTable.getScene().getWindow(),
                    "Selecteaza un utilizator."
            );

            return;
        }

        showEditDialog(currentUser);
    }

    /**
     * Deletes the selected user after confirmation.
     */
    @FXML
    private void handleDelete() {

        executeSafely(() -> {

            if (currentUser == null) {
                throw new IllegalArgumentException(
                        "Selecteaza un utilizator."
                );
            }

            Alert alert = new Alert(
                    Alert.AlertType.CONFIRMATION
            );

            alert.initOwner(
                    usersTable.getScene().getWindow()
            );

            alert.setTitle("Confirmare");
            alert.setHeaderText(null);

            alert.setContentText(
                    "Sigur doresti sa stergi utilizatorul "
                            + currentUser.getFullName() + "?"
            );

            if (alert.showAndWait().orElse(ButtonType.CANCEL)
                    == ButtonType.OK) {

                userService.removeUserById(
                        currentUser.getId()
                );
            }
        });
    }

    /**
     * Sends a friend request to the selected recipient.
     */
    @FXML
    private void handleSendRequest() {

        executeSafely(() -> {

            User recipient = recipientComboBox.getValue();

            if (currentUser == null || recipient == null) {
                throw new IllegalArgumentException(
                        "Selecteaza expeditorul si destinatarul."
                );
            }

            cerereService.sendRequest(
                    currentUser.getId(),
                    recipient.getId()
            );

            MessageAlert.showMessage(
                    usersTable.getScene().getWindow(),
                    Alert.AlertType.INFORMATION,
                    "Succes",
                    "Cererea de prietenie a fost trimisa."
            );
        });
    }

    /**
     * Accepts the selected friend request.
     */
    @FXML
    private void handleAccept() {
        respond(StatusCerere.APPROVED);
    }

    /**
     * Rejects the selected friend request.
     */
    @FXML
    private void handleReject() {
        respond(StatusCerere.REJECTED);
    }

    /**
     * Sends the selected response to the service.
     */
    private void respond(StatusCerere status) {

        executeSafely(() -> {

            CererePrietenie cerere =
                    requestsTable.getSelectionModel()
                            .getSelectedItem();

            if (currentUser == null || cerere == null) {
                throw new IllegalArgumentException(
                        "Selecteaza o cerere de prietenie."
                );
            }

            cerereService.respondToRequest(
                    cerere.getId(),
                    currentUser.getId(),
                    status
            );
        });
    }

    /**
     * Opens a modal window for adding or editing a user.
     */
    private void showEditDialog(User user) {

        try {

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/edit-user-view.fxml")
            );

            Stage stage = new Stage();

            stage.setScene(new Scene(loader.load()));

            stage.setTitle(
                    user == null
                            ? "Adaugare utilizator"
                            : "Modificare utilizator"
            );

            stage.initModality(Modality.WINDOW_MODAL);

            stage.initOwner(
                    usersTable.getScene().getWindow()
            );

            EditUserController controller =
                    loader.getController();

            controller.setService(userService, stage, user);

            stage.showAndWait();

        } catch (IOException e) {

            MessageAlert.showErrorMessage(
                    usersTable.getScene().getWindow(),
                    "Fereastra de editare nu a putut fi deschisa."
            );
        }
    }

    /**
     * Opens the report window for the selected user.
     */
    @FXML
    private void handleRapoarte() {

        if (currentUser == null) {

            MessageAlert.showErrorMessage(
                    usersTable.getScene().getWindow(),
                    "Selecteaza mai intai un utilizator."
            );

            return;
        }

        try {

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/raport-view.fxml")
            );

            Scene scene = new Scene(loader.load());

            RaportController controller =
                    loader.getController();

            controller.setService(
                    raportService,
                    currentUser
            );

            Stage stage = new Stage();

            stage.setTitle("Rapoarte");

            stage.initOwner(
                    usersTable.getScene().getWindow()
            );

            stage.initModality(
                    Modality.WINDOW_MODAL
            );

            stage.setScene(scene);

            stage.showAndWait();

        } catch (IOException e) {

            MessageAlert.showErrorMessage(
                    usersTable.getScene().getWindow(),
                    "Fereastra de rapoarte nu a putut fi deschisa."
            );
        }
    }
}