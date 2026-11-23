
package socialnetwork.ui;

import socialnetwork.domain.User;
import socialnetwork.domain.Friendship;

import socialnetwork.service.UserService;
import socialnetwork.service.FriendshipService;
import socialnetwork.service.CommunityService;

import socialnetwork.factory.RepositoryType;
import socialnetwork.paging.Page;
import socialnetwork.paging.Pageable;
import socialnetwork.exceptions.RepositoryException;

import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Scanner;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Stream;

/**
 * Provides the console interface and paginated navigation.
 */
public class ConsoleUI {

    private final UserService users;
    private final FriendshipService friendships;
    private final CommunityService communities;

    private final Scanner scanner;
    private final Map<String, Runnable> actions;
    private final int pageSize;

    /**
     * Creates the console interface.
     *
     * @param users the user service
     * @param friendships the friendship service
     * @param communities the community service
     * @param pageSize the configured page size
     * @throws IllegalArgumentException if pageSize is invalid
     */
    public ConsoleUI(
            UserService users,
            FriendshipService friendships,
            CommunityService communities,
            int pageSize) {

        this.users = Objects.requireNonNull(users);
        this.friendships =
                Objects.requireNonNull(friendships);
        this.communities =
                Objects.requireNonNull(communities);

        if (pageSize <= 0) {
            throw new IllegalArgumentException(
                    "Page size must be positive."
            );
        }

        this.pageSize = pageSize;
        this.scanner = new Scanner(System.in);
        this.actions = new HashMap<>();

        configureActions();
    }

    /**
     * Registers the available menu actions.
     */
    private void configureActions() {

        actions.put("1", this::addUser);
        actions.put("2", this::removeUser);
        actions.put("3", this::showUsers);

        actions.put("4", this::addFriendship);
        actions.put("5", this::removeFriendship);
        actions.put("6", this::showFriendships);

        actions.put("7", () ->
                System.out.println(
                        "Numar comunitati: "
                                + communities.getNumberOfCommunities()
                )
        );

        actions.put("8", this::showMostSociableCommunity);
        actions.put("9", this::showFriendsOfUser);
    }

    /**
     * Reads trimmed input from the console.
     *
     * @param message the displayed prompt
     * @return the input string
     */
    private String read(String message) {

        System.out.print(message);
        return scanner.nextLine().trim();
    }

    /**
     * Selects an existing user by name and optional email.
     *
     * @param message the displayed message
     * @return the selected user
     */
    private User chooseUser(String message) {

        System.out.println(message);

        String firstName = read("Prenume: ");
        String lastName = read("Nume: ");

        String email = null;

        if (users.countByName(firstName, lastName) > 1) {
            email = read(
                    "Exista mai multe persoane. Email: "
            );
        }

        return users.findByName(
                firstName,
                lastName,
                email
        );
    }

    /**
     * Displays the main menu.
     */
    private void showMenu() {

        Stream.of(
                "",
                "       RETEA DE SOCIALIZARE",
                "1. Adauga utilizator",
                "2. Sterge utilizator",
                "3. Afiseaza utilizatori",
                "4. Adauga prietenie",
                "5. Sterge prietenie",
                "6. Afiseaza toate prieteniile",
                "7. Numar comunitati",
                "8. Cea mai sociabila comunitate",
                "9. Prietenii unui utilizator",
                "0. Iesire"
        ).forEach(System.out::println);
    }

    /**
     * Adds a user and displays the assigned ID.
     */
    private void addUser() {

        String firstName = read("Prenume: ");
        String lastName = read("Nume: ");
        String email = read("Email: ");

        int age = Integer.parseInt(
                read("Varsta: ")
        );

        String city = read("Oras: ");

        User user = users.addUser(
                firstName, lastName, email, age, city
        );

        System.out.println(
                "Utilizator adaugat cu succes!"
        );

        System.out.println(
                "ID generat: " + user.getId()
        );
    }

    /**
     * Removes an existing user.
     */
    private void removeUser() {

        User user = chooseUser(
                "Persoana de sters:"
        );

        users.removeUser(
                user.getFirstName(),
                user.getLastName(),
                user.getEmail()
        );

        System.out.println(
                "Utilizator sters cu succes!"
        );
    }

    /**
     * Displays users, using SQL pagination for DATABASE.
     */
    private void showUsers() {

        if (users.getRepositoryType()
                == RepositoryType.DATABASE) {

            navigatePages(users::getUsersOnPage);
            return;
        }

        Collection<User> allUsers = users.getAllUsers();

        if (allUsers.isEmpty()) {
            System.out.println(
                    "Nu exista utilizatori."
            );
            return;
        }

        allUsers.stream()
                .sorted(Comparator.comparing(User::getId))
                .forEach(System.out::println);
    }

    /**
     * Creates a friendship.
     */
    private void addFriendship() {

        User first = chooseUser("Prima persoana:");
        User second = chooseUser("A doua persoana:");

        friendships.addFriendship(first, second);

        System.out.println(
                "Prietenie adaugata cu succes!"
        );
    }

    /**
     * Removes a friendship.
     */
    private void removeFriendship() {

        User first = chooseUser("Prima persoana:");
        User second = chooseUser("A doua persoana:");

        friendships.removeFriendship(first, second);

        System.out.println(
                "Prietenie stearsa cu succes!"
        );
    }

    /**
     * Displays all friendship relationships.
     */
    private void showFriendships() {

        Collection<Friendship> all =
                friendships.getAllFriendships();

        if (all.isEmpty()) {
            System.out.println(
                    "Nu exista prietenii."
            );
            return;
        }

        all.stream()
                .sorted(
                        Comparator.comparing(Friendship::getUserId1)
                                .thenComparing(
                                        Friendship::getUserId2
                                )
                )
                .map(friendship -> {

                    User first = users.getUserOrThrow(
                            friendship.getUserId1()
                    );

                    User second = users.getUserOrThrow(
                            friendship.getUserId2()
                    );

                    return first.getFullName()
                            + " <-> "
                            + second.getFullName()
                            + " | Data: "
                            + friendship.getFriendshipDate();
                })
                .forEach(System.out::println);
    }

    /**
     * Displays friends of a selected user.
     * Uses SQL pagination only for DATABASE.
     */
    private void showFriendsOfUser() {

        User user = chooseUser(
                "Alege utilizatorul pentru lista de prieteni:"
        );

        System.out.println(
                "Prietenii utilizatorului "
                        + user.getFullName() + ":"
        );

        if (users.getRepositoryType()
                == RepositoryType.DATABASE) {

            navigatePages(pageable ->
                    friendships.getFriendsOnPage(
                            user.getId(),
                            pageable
                    )
            );

            return;
        }

        Collection<User> allFriends =
                users.getFriendsOfUser(user.getId());

        if (allFriends.isEmpty()) {
            System.out.println(
                    "Acest utilizator nu are prieteni."
            );
            return;
        }

        allFriends.forEach(System.out::println);
    }

    /**
     * Navigates through pages of users or friends.
     * Data retrieval is delegated to the service.
     *
     * @param pageLoader function returning a requested page
     */
    private void navigatePages(
            Function<Pageable, Page<User>> pageLoader) {

        int pageNumber = 0;

        while (true) {

            Pageable pageable =
                    new Pageable(pageNumber, pageSize);

            Page<User> page = pageLoader.apply(pageable);

            long totalPages =
                    page.getTotalNumberOfPages(pageSize);

            if (totalPages == 0) {
                System.out.println(
                        "Nu exista elemente de afisat."
                );
                System.out.println("Pagina 0 din 0");
                return;
            }

            // If data was removed, the current page
            // may now be beyond the last page.
            if (pageNumber >= totalPages) {
                System.out.println(
                        "Pagina ceruta este goala."
                );
                pageNumber = (int) Math.min(
                        totalPages - 1,
                        Integer.MAX_VALUE
                );
                continue;
            }

            if (page.isEmpty()) {
                System.out.println(
                        "Pagina ceruta este goala."
                );
            } else {
                page.getElementsOnPage()
                        .forEach(System.out::println);
            }

            System.out.println(
                    "Pagina " + (pageNumber + 1)
                            + " din " + totalPages
            );

            System.out.println(
                    "n - Inainte | p - Inapoi | 0 - Meniu"
            );

            String option = read("Navigare: ")
                    .toLowerCase();

            switch (option) {

                case "n":
                    if ((long) pageNumber + 1 < totalPages) {
                        pageNumber++;
                    } else {
                        System.out.println(
                                "Esti deja pe ultima pagina."
                        );
                    }
                    break;

                case "p":
                    if (pageNumber > 0) {
                        pageNumber--;
                    } else {
                        System.out.println(
                                "Esti deja pe prima pagina."
                        );
                    }
                    break;

                case "0":
                    return;

                default:
                    System.out.println(
                            "Comanda invalida. "
                                    + "Foloseste n, p sau 0."
                    );
            }
        }
    }

    /**
     * Displays the most sociable community.
     */
    private void showMostSociableCommunity() {

        Set<Long> ids =
                communities.getMostSociableCommunity();

        if (ids.isEmpty()) {
            System.out.println(
                    "Reteaua este goala."
            );
            return;
        }

        System.out.println(
                "Cea mai sociabila comunitate:"
        );

        ids.stream()
                .sorted()
                .map(users::getUserOrThrow)
                .forEach(System.out::println);

        System.out.println(
                "Cel mai lung drum: "
                        + communities
                        .getMostSociableCommunityPathLength()
        );
    }

    /**
     * Displays the community of a selected user.
     */
    private void showUserCommunity() {

        User user = chooseUser(
                "Cautare comunitate:"
        );

        communities.getCommunityOfUser(user.getId())
                .stream()
                .sorted()
                .map(users::getUserOrThrow)
                .forEach(System.out::println);
    }

    /**
     * Displays the menu and reads an option.
     *
     * @return the selected option
     */
    private String readOption() {

        showMenu();

        if (!scanner.hasNextLine()) {
            return "0";
        }

        return read("Optiune: ");
    }

    /**
     * Executes the selected operation.
     *
     * @param option the selected option
     * @return true if the application should stop
     */
    private boolean executeOption(String option) {

        if ("0".equals(option)) {
            System.out.println("La revedere!");
            return true;
        }

        Runnable action = actions.get(option);

        if (action == null) {
            System.out.println(
                    "Optiune invalida."
            );
            return false;
        }

        try {

            action.run();

        } catch (RepositoryException e) {

            System.out.println(
                    "Eroare de persistenta: "
                            + e.getMessage()
            );

        } catch (RuntimeException e) {

            System.out.println(
                    "Eroare: " + e.getMessage()
            );
        }

        return false;
    }

    /**
     * Starts the interactive console application.
     */
    public void run() {

        Stream.generate(this::readOption)
                .anyMatch(this::executeOption);
    }
}
