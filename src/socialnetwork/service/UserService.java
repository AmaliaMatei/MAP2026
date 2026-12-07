
package socialnetwork.service;

import socialnetwork.domain.User;
import socialnetwork.domain.Friendship;
import socialnetwork.domain.Tuple;
import socialnetwork.repository.Repository;
import socialnetwork.repository.PagingRepository;
import socialnetwork.factory.RepositoryType;
import socialnetwork.paging.Page;
import socialnetwork.paging.Pageable;
import socialnetwork.validation.Validator;
import socialnetwork.exceptions.DuplicateEntityException;
import socialnetwork.exceptions.EntityNotFoundException;
import socialnetwork.utils.observer.Observable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Manages users and provides paginated user retrieval.
 */
public class UserService extends Observable {

    private final Repository<Long, User> users;
    private final Repository<Tuple<Long, Long>, Friendship> friendships;
    private final Validator<User> validator;
    private final RepositoryType repositoryType;

    /**
     * Creates the user service.
     *
     * @param users the user repository
     * @param friendships the friendship repository
     * @param validator the user validator
     * @param repositoryType the configured repository type
     */
    public UserService(
            Repository<Long, User> users,
            Repository<Tuple<Long, Long>, Friendship> friendships,
            Validator<User> validator,
            RepositoryType repositoryType) {

        this.users = Objects.requireNonNull(users);
        this.friendships = Objects.requireNonNull(friendships);
        this.validator = Objects.requireNonNull(validator);
        this.repositoryType = Objects.requireNonNull(repositoryType);
    }

    /**
     * Returns the current repository type.
     *
     * @return the repository type
     */
    public RepositoryType getRepositoryType() {
        return repositoryType;
    }

    /**
     * Generates the next ID for memory and file storage.
     *
     * @return the next available user ID
     */
    public Long nextId() {
        return users.findAll()
                .stream()
                .map(User::getId)
                .max(Long::compareTo)
                .orElse(0L) + 1;
    }

    /**
     * Adds a user to the social network.
     *
     * @param firstName the first name
     * @param lastName the last name
     * @param email the email address
     * @param age the age
     * @param city the city
     * @return the saved user
     * @throws DuplicateEntityException if email already exists
     */
    public User addUser(
            String firstName,
            String lastName,
            String email,
            Integer age,
            String city) {

        Long id = repositoryType == RepositoryType.DATABASE
                ? null
                : nextId();

        User user = new User(
                id, firstName, lastName, email, age, city
        );

        validator.validate(user);

        if (repositoryType == RepositoryType.FILE) {
            validateFileFields(user);
        }

        boolean emailExists = users.findAll()
                .stream()
                .anyMatch(existing ->
                        existing.getEmail() != null
                                && email != null
                                && existing.getEmail()
                                .equalsIgnoreCase(email.trim())
                );

        if (emailExists) {
            throw new DuplicateEntityException(
                    "Exista deja un utilizator cu acest email."
            );
        }

        users.save(user);
        notifyObservers();
        return user;
    }

    /**
     * Validates fields used by file persistence.
     *
     * @param user the user to validate
     * @throws IllegalArgumentException if a field is unsafe
     */
    private void validateFileFields(User user) {

        String[] fields = {
                user.getFirstName(),
                user.getLastName(),
                user.getEmail(),
                user.getCity()
        };

        boolean invalid = Arrays.stream(fields)
                .filter(Objects::nonNull)
                .anyMatch(field ->
                        field.contains(";")
                                || field.contains("\t")
                                || field.contains("\n")
                                || field.contains("\r")
                );

        if (invalid) {
            throw new IllegalArgumentException(
                    "Campurile nu pot contine separatori de fisier."
            );
        }
    }

    /**
     * Finds a user or throws an exception.
     *
     * @param id the user ID
     * @return the existing user
     * @throws EntityNotFoundException if the user is missing
     */
    public User getUserOrThrow(Long id) {

        return users.findOne(id)
                .orElseThrow(() ->
                        new EntityNotFoundException(
                                "Utilizatorul cu ID " + id
                                        + " nu exista."
                        )
                );
    }

    /**
     * Returns all users.
     *
     * @return the stored users
     */
    public Collection<User> getAllUsers() {
        return users.findAll();
    }

    /**
     * Retrieves a page of users from PostgreSQL.
     *
     * @param pageable the pagination request
     * @return the requested page of users
     * @throws IllegalArgumentException if pageable is null
     * @throws IllegalStateException if database mode is inactive
     */
    public Page<User> getUsersOnPage(Pageable pageable) {

        if (pageable == null) {
            throw new IllegalArgumentException(
                    "Pageable cannot be null."
            );
        }

        if (repositoryType != RepositoryType.DATABASE) {
            throw new IllegalStateException(
                    "Paginarea este disponibila doar pentru DATABASE."
            );
        }

        if (!(users instanceof PagingRepository)) {
            throw new IllegalStateException(
                    "Repository-ul nu suporta paginarea."
            );
        }

        @SuppressWarnings("unchecked")
        PagingRepository<Long, User> pagingRepository =
                (PagingRepository<Long, User>) users;

        return pagingRepository.findAllOnPage(pageable);
    }

    /**
     * Counts users with a given full name.
     *
     * @param firstName the first name
     * @param lastName the last name
     * @return the number of matching users
     */
    public long countByName(
            String firstName,
            String lastName) {

        return users.findAll()
                .stream()
                .filter(user ->
                        user.getFirstName()
                                .equalsIgnoreCase(firstName.trim())
                                && user.getLastName()
                                .equalsIgnoreCase(lastName.trim())
                )
                .count();
    }

    /**
     * Finds a user by name and optional email.
     *
     * @param firstName the first name
     * @param lastName the last name
     * @param email optional email
     * @return the matching user
     * @throws EntityNotFoundException if no user matches
     * @throws IllegalArgumentException if the name is ambiguous
     */
    public User findByName(
            String firstName,
            String lastName,
            String email) {

        List<User> matches = users.findAll()
                .stream()
                .filter(user ->
                        user.getFirstName()
                                .equalsIgnoreCase(firstName.trim())
                                && user.getLastName()
                                .equalsIgnoreCase(lastName.trim())
                )
                .collect(Collectors.toList());

        if (matches.isEmpty()) {
            throw new EntityNotFoundException(
                    "Nu exista persoana "
                            + firstName + " " + lastName
            );
        }

        if (email != null && !email.trim().isEmpty()) {

            return matches.stream()
                    .filter(user ->
                            user.getEmail() != null
                                    && user.getEmail()
                                    .equalsIgnoreCase(email.trim())
                    )
                    .findFirst()
                    .orElseThrow(() ->
                            new EntityNotFoundException(
                                    "Emailul nu corespunde persoanei."
                            )
                    );
        }

        if (matches.size() > 1) {
            throw new IllegalArgumentException(
                    "Exista mai multe persoane cu acest nume. "
                            + "Introdu si emailul."
            );
        }

        return matches.get(0);
    }

    /**
     * Returns the friends of an existing user.
     *
     * @param id the user ID
     * @return distinct friends sorted by name and ID
     * @throws EntityNotFoundException if user is missing
     */
    public List<User> getFriendsOfUser(Long id) {

        getUserOrThrow(id);

        return friendships.findAll()
                .stream()
                .filter(friendship ->
                        friendship.getUserId1().equals(id)
                                || friendship.getUserId2().equals(id)
                )
                .flatMap(friendship ->
                        Stream.of(
                                friendship.getUserId1(),
                                friendship.getUserId2()
                        )
                )
                .filter(otherId -> !otherId.equals(id))
                .distinct()
                .map(this::getUserOrThrow)
                .sorted(
                        Comparator.comparing(User::getLastName)
                                .thenComparing(User::getFirstName)
                                .thenComparing(User::getId)
                )
                .collect(Collectors.toList());
    }

    /**
     * Removes a user and associated friendships.
     *
     * PostgreSQL uses ON DELETE CASCADE.
     * File and memory storage remove friendships explicitly.
     *
     * @param firstName the first name
     * @param lastName the last name
     * @param email optional email
     * @throws EntityNotFoundException if the user is missing
     */
    public void removeUser(
            String firstName,
            String lastName,
            String email) {

        User user = findByName(
                firstName,
                lastName,
                email
        );

        if (repositoryType != RepositoryType.DATABASE) {

            List<Tuple<Long, Long>> friendshipIds =
                    friendships.findAll()
                            .stream()
                            .filter(friendship ->
                                    friendship.getUserId1()
                                            .equals(user.getId())
                                            || friendship.getUserId2()
                                            .equals(user.getId())
                            )
                            .map(Friendship::getId)
                            .collect(Collectors.toList());

            friendshipIds.forEach(friendships::delete);
        }

        users.delete(user.getId());
        notifyObservers();
    }

    /**
     * Removes a user identified by its ID.
     *
     * @param id the user identifier
     */
    public void removeUserById(Long id) {

        getUserOrThrow(id);

        if (repositoryType != RepositoryType.DATABASE) {

            List<Tuple<Long, Long>> friendshipIds =
                    friendships.findAll()
                            .stream()
                            .filter(friendship ->
                                    friendship.getUserId1().equals(id)
                                            || friendship.getUserId2().equals(id))
                            .map(Friendship::getId)
                            .collect(Collectors.toList());

            friendshipIds.forEach(friendships::delete);
        }

        users.delete(id);
        notifyObservers();
    }

    /**
     * Updates the personal information of an existing user.
     *
     * @param id the user identifier
     * @param firstName the new first name
     * @param lastName the new last name
     * @param email the new email address
     * @param age the new age
     * @param city the new city
     */
    public void updateUser(
            Long id,
            String firstName,
            String lastName,
            String email,
            Integer age,
            String city) {

        getUserOrThrow(id);

        User updatedUser = new User(
                id, firstName, lastName, email, age, city
        );

        validator.validate(updatedUser);

        if (repositoryType == RepositoryType.FILE) {
            validateFileFields(updatedUser);
        }

        boolean emailExists = users.findAll()
                .stream()
                .anyMatch(user ->
                        !user.getId().equals(id)
                                && user.getEmail() != null
                                && user.getEmail().equalsIgnoreCase(email)
                );

        if (emailExists) {
            throw new DuplicateEntityException(
                    "Exista deja un utilizator cu acest email."
            );
        }

        if (users.update(updatedUser) != null) {
            throw new EntityNotFoundException(
                    "Utilizatorul nu mai exista."
            );
        }

        notifyObservers();
    }
}
