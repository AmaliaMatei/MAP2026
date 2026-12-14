package socialnetwork;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

import socialnetwork.controller.MainController;
import socialnetwork.controller.MessageAlert;
import socialnetwork.domain.*;
import socialnetwork.factory.RepositoryFactory;
import socialnetwork.factory.RepositoryType;
import socialnetwork.repository.Repository;
import socialnetwork.service.*;
import socialnetwork.validation.*;
import socialnetwork.exceptions.*;

import java.io.IOException;

/**
 * Starts the JavaFX social network application.
 */
public class StartApplication extends Application {

    /**
     * Configures application dependencies and opens the GUI.
     *
     * @param stage the primary application stage
     */
    @Override
    public void start(Stage stage) {

        try {

            RepositoryFactory factory =
                    new RepositoryFactory();

            if (factory.getRepositoryType()
                    != RepositoryType.DATABASE) {

                throw new IllegalArgumentException(
                        "Aplicatia necesita repository.type=DATABASE."
                );
            }

            Validator<User> userValidator =
                    new UserValidator();

            Repository<Long, User> userRepository =
                    factory.createUtilizatorRepository(
                            userValidator
                    );

            Validator<Friendship> friendshipValidator =
                    new ExistingUsersFriendshipValidator(
                            userRepository
                    );

            Repository<Tuple<Long, Long>, Friendship>
                    friendshipRepository =
                    factory.createPrietenieRepository(
                            friendshipValidator
                    );

            Repository<Long, CererePrietenie>
                    cerereRepository =
                    factory.createCererePrietenieRepository();

            UserService userService = new UserService(
                    userRepository,
                    friendshipRepository,
                    userValidator,
                    factory.getRepositoryType()
            );

            FriendshipService friendshipService =
                    new FriendshipService(
                            friendshipRepository,
                            userService,
                            friendshipValidator
                    );

            CererePrietenieService cerereService =
                    new CererePrietenieService(
                            cerereRepository,
                            userService,
                            friendshipService
                    );

            RaportService raportService =
                    new RaportService(
                            userRepository,
                            friendshipRepository,
                            cerereRepository
                    );

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/main-view.fxml")
            );

            Scene scene = new Scene(loader.load());

            MainController controller =
                    loader.getController();

            stage.setTitle("Retea de socializare");
            stage.setScene(scene);

            controller.setServices(
                    userService,
                    friendshipService,
                    cerereService,
                    raportService,
                    factory.getPageSize()
            );

            stage.show();

        } catch (IOException e) {

            MessageAlert.showErrorMessage(
                    null,
                    "Interfata grafica nu a putut fi incarcata."
            );

        } catch (ValidationException
                 | RepositoryException
                 | IllegalArgumentException e) {

            MessageAlert.showErrorMessage(
                    null,
                    e.getMessage()
            );
        }
    }
}