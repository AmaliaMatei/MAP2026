package socialnetwork.controller;

import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.*;
import javafx.stage.Window;

import socialnetwork.domain.User;
import socialnetwork.domain.raport.*;
import socialnetwork.service.RaportService;
import socialnetwork.exceptions.RepositoryException;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Controls the report window and displays report results.
 */
public class RaportController {

    private RaportService raportService;

    private User currentUser;

    private static final DateTimeFormatter FORMATTER =
            DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    @FXML
    private Label currentUserLabel;

    // R1

    @FXML
    private DatePicker fromDatePicker;

    @FXML
    private DatePicker toDatePicker;

    @FXML
    private TableView<IstoricEntry> istoricTable;

    @FXML
    private TableColumn<IstoricEntry, String> dataColumn;

    @FXML
    private TableColumn<IstoricEntry, String> tipColumn;

    @FXML
    private TableColumn<IstoricEntry, String> persoanaColumn;

    @FXML
    private TableColumn<IstoricEntry, String>
            istoricStatusColumn;

    // R2

    @FXML
    private Spinner<Integer> topSpinner;

    @FXML
    private TableView<UserStat> topTable;

    @FXML
    private TableColumn<UserStat, String> topUserColumn;

    @FXML
    private TableColumn<UserStat, Long> nrPrieteniColumn;

    // R3

    @FXML
    private TableView<FriendSuggestion> sugestiiTable;

    @FXML
    private TableColumn<FriendSuggestion, String>
            suggestedUserColumn;

    @FXML
    private TableColumn<FriendSuggestion, Long>
            mutualFriendsColumn;

    // R4

    @FXML
    private PieChart statusChart;

    @FXML
    private BarChart<String, Number> monthlyChart;

    /**
     * Configures the report service and the selected user.
     */
    public void setService(
            RaportService raportService,
            User currentUser) {

        this.raportService = raportService;
        this.currentUser = currentUser;

        currentUserLabel.setText(
                "Utilizator curent: "
                        + currentUser.getFullName()
        );
    }

    /**
     * Initializes the report controls and table columns.
     */
    @FXML
    public void initialize() {

        // R1

        fromDatePicker.setValue(
                LocalDate.now().minusMonths(1)
        );

        toDatePicker.setValue(LocalDate.now());

        dataColumn.setCellValueFactory(cell ->
                new SimpleStringProperty(
                        cell.getValue()
                                .data()
                                .format(FORMATTER)
                )
        );

        tipColumn.setCellValueFactory(cell ->
                new SimpleStringProperty(
                        cell.getValue().tip()
                )
        );

        persoanaColumn.setCellValueFactory(cell ->
                new SimpleStringProperty(
                        cell.getValue().utilizator()
                )
        );

        istoricStatusColumn.setCellValueFactory(cell ->
                new SimpleStringProperty(
                        cell.getValue().status()
                )
        );

        // R2

        topSpinner.setValueFactory(
                new SpinnerValueFactory
                        .IntegerSpinnerValueFactory(
                        1,
                        Integer.MAX_VALUE,
                        5
                )
        );

        topUserColumn.setCellValueFactory(cell ->
                new SimpleStringProperty(
                        cell.getValue()
                                .user()
                                .getFullName()
                )
        );

        nrPrieteniColumn.setCellValueFactory(cell ->
                new ReadOnlyObjectWrapper<>(
                        cell.getValue().nrPrieteni()
                )
        );

        // R3

        suggestedUserColumn.setCellValueFactory(cell ->
                new SimpleStringProperty(
                        cell.getValue()
                                .user()
                                .getFullName()
                )
        );

        mutualFriendsColumn.setCellValueFactory(cell ->
                new ReadOnlyObjectWrapper<>(
                        cell.getValue().nrPrieteniComuni()
                )
        );

        statusChart.setAnimated(false);
        monthlyChart.setAnimated(false);
    }

    /**
     * Returns the owner window of this controller.
     */
    private Window getWindow() {

        return currentUserLabel
                .getScene()
                .getWindow();
    }

    /**
     * Displays an informational message for an empty report.
     */
    private void showEmptyMessage() {

        MessageAlert.showMessage(
                getWindow(),
                Alert.AlertType.INFORMATION,
                "Raport gol",
                "Nu exista date pentru acest raport."
        );
    }

    /**
     * Executes a report and handles repository errors.
     */
    private void executeSafely(Runnable action) {

        try {

            action.run();

        } catch (RepositoryException e) {

            MessageAlert.showErrorMessage(
                    getWindow(),
                    e.getMessage()
            );
        }
    }

    /**
     * R1: Validates the period and displays the history.
     */
    @FXML
    private void handleIstoric() {

        istoricTable.getItems().clear();

        LocalDate from = fromDatePicker.getValue();
        LocalDate to = toDatePicker.getValue();

        if (from == null || to == null) {

            MessageAlert.showErrorMessage(
                    getWindow(),
                    "Selecteaza ambele date."
            );

            return;
        }

        if (from.isAfter(to)) {

            MessageAlert.showErrorMessage(
                    getWindow(),
                    "Data de inceput trebuie sa fie "
                            + "anterioara sau egala cu data de final."
            );

            return;
        }

        executeSafely(() -> {

            List<IstoricEntry> result =
                    raportService.getIstoric(
                            currentUser.getId(),
                            from,
                            to
                    );

            istoricTable.getItems().setAll(result);

            if (result.isEmpty()) {
                showEmptyMessage();
            }
        });
    }

    /**
     * R2: Displays the top N users by number of friends.
     */
    @FXML
    private void handleTop() {

        topTable.getItems().clear();

        executeSafely(() -> {

            int n = topSpinner.getValue();

            List<UserStat> result =
                    raportService.getTopUsers(n);

            topTable.getItems().setAll(result);

            if (result.isEmpty()) {
                showEmptyMessage();
            }
        });
    }

    /**
     * R3: Displays the selected user's friend suggestions.
     */
    @FXML
    private void handleSugestii() {

        sugestiiTable.getItems().clear();

        executeSafely(() -> {

            List<FriendSuggestion> result =
                    raportService.getSugestii(
                            currentUser.getId()
                    );

            sugestiiTable.getItems().setAll(result);

            if (result.isEmpty()) {
                showEmptyMessage();
            }
        });
    }

    /**
     * R4: Displays request and monthly friendship statistics.
     */
    @FXML
    private void handleStatistici() {

        statusChart.getData().clear();
        monthlyChart.getData().clear();

        executeSafely(() -> {

            Statistici result =
                    raportService.getStatistici(
                            currentUser.getId()
                    );

            List<PieChart.Data> pieData =
                    result.cereri()
                            .stream()
                            .map(stat -> new PieChart.Data(
                                    stat.status().name()
                                            + " (" + stat.numar() + ")",
                                    stat.numar()
                            ))
                            .collect(Collectors.toList());

            statusChart.getData().setAll(pieData);

            XYChart.Series<String, Number> series =
                    new XYChart.Series<>();

            series.setName("Prietenii noi");

            List<XYChart.Data<String, Number>> barData =
                    result.prietenii()
                            .stream()
                            .map(stat ->
                                    new XYChart.Data<String, Number>(
                                            stat.luna().toString(),
                                            stat.numar()
                                    )
                            )
                            .collect(Collectors.toList());

            series.getData().setAll(barData);

            monthlyChart.getData().setAll(
                    List.of(series)
            );

            boolean noRequests = result.cereri()
                    .stream()
                    .allMatch(stat -> stat.numar() == 0);

            boolean noFriendships =
                    result.prietenii().isEmpty();

            if (noRequests && noFriendships) {
                showEmptyMessage();
            }
        });
    }
}