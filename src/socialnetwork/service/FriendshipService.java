
package socialnetwork.service;

import socialnetwork.domain.User;
import socialnetwork.domain.Friendship;
import socialnetwork.domain.Tuple;
import socialnetwork.repository.Repository;
import socialnetwork.repository.PrietenieDbRepository;
import socialnetwork.factory.RepositoryType;
import socialnetwork.paging.Page;
import socialnetwork.paging.Pageable;
import socialnetwork.validation.Validator;
import socialnetwork.utils.observer.Observable;

import java.util.Collection;
import java.util.Objects;

/**
 * Manages friendships and provides paginated friend lists.
 */
public class FriendshipService extends Observable {

    private final Repository<Tuple<Long, Long>, Friendship> repository;
    private final UserService users;
    private final Validator<Friendship> validator;

    /**
     * Creates the friendship service.
     *
     * @param repository the friendship repository
     * @param users the user service
     * @param validator the friendship validator
     */
    public FriendshipService(
            Repository<Tuple<Long, Long>, Friendship> repository,
            UserService users,
            Validator<Friendship> validator) {

        this.repository = Objects.requireNonNull(repository);
        this.users = Objects.requireNonNull(users);
        this.validator = Objects.requireNonNull(validator);
    }

    /**
     * Creates a friendship between two existing users.
     *
     * @param first the first user
     * @param second the second user
     * @throws IllegalArgumentException if a user is null
     */
    public void addFriendship(User first, User second) {

        Objects.requireNonNull(first, "first user");
        Objects.requireNonNull(second, "second user");

        users.getUserOrThrow(first.getId());
        users.getUserOrThrow(second.getId());

        Friendship friendship = new Friendship(
                first.getId(),
                second.getId()
        );

        validator.validate(friendship);
        repository.save(friendship);
        notifyObservers();
    }

    /**
     * Removes an existing friendship.
     *
     * @param first the first user
     * @param second the second user
     * @throws IllegalArgumentException if a user is null
     */
    public void removeFriendship(User first, User second) {

        Objects.requireNonNull(first, "first user");
        Objects.requireNonNull(second, "second user");

        users.getUserOrThrow(first.getId());
        users.getUserOrThrow(second.getId());

        Friendship friendship = new Friendship(
                first.getId(),
                second.getId()
        );

        validator.validate(friendship);
        repository.delete(friendship.getId());
        notifyObservers();
    }

    /**
     * Returns all friendships.
     *
     * @return the stored friendships
     */
    public Collection<Friendship> getAllFriendships() {
        return repository.findAll();
    }

    /**
     * Retrieves a page of friends of an existing user.
     * Pagination is supported only for database storage.
     *
     * @param userId the selected user's ID
     * @param pageable the pagination request
     * @return the requested page of friends
     * @throws IllegalArgumentException if arguments are invalid
     * @throws IllegalStateException if database mode is inactive
     */
    public Page<User> getFriendsOnPage(
            Long userId,
            Pageable pageable) {

        if (userId == null || pageable == null) {
            throw new IllegalArgumentException(
                    "User ID and Pageable cannot be null."
            );
        }

        if (users.getRepositoryType() != RepositoryType.DATABASE) {
            throw new IllegalStateException(
                    "Paginarea este disponibila doar pentru DATABASE."
            );
        }

        // Verify that the selected user exists.
        users.getUserOrThrow(userId);

        if (!(repository instanceof PrietenieDbRepository)) {
            throw new IllegalStateException(
                    "Repository-ul nu suporta paginarea prietenilor."
            );
        }

        PrietenieDbRepository dbRepository =
                (PrietenieDbRepository) repository;

        return dbRepository.findFriendsOnPage(
                userId,
                pageable
        );
    }

    /**
     * Checks whether two users are already friends.
     *
     * @param firstId the first user ID
     * @param secondId the second user ID
     * @return true if the friendship exists
     */
    public boolean areFriends(Long firstId, Long secondId) {

        Friendship friendship = new Friendship(
                firstId, secondId
        );

        return repository.findOne(
                friendship.getId()
        ).isPresent();
    }
}
