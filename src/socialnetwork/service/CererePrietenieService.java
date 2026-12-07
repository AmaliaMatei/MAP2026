package socialnetwork.service;

import socialnetwork.domain.CererePrietenie;
import socialnetwork.domain.StatusCerere;
import socialnetwork.domain.User;
import socialnetwork.repository.Repository;
import socialnetwork.exceptions.RepositoryException;
import socialnetwork.utils.observer.Observable;

import java.util.List;

/**
 * Manages friend requests and their lifecycle.
 */
public class CererePrietenieService extends Observable {

    private final Repository<Long, CererePrietenie> repository;

    private final UserService userService;

    private final FriendshipService friendshipService;

    /**
     * Creates the friend request service.
     */
    public CererePrietenieService(
            Repository<Long, CererePrietenie> repository,
            UserService userService,
            FriendshipService friendshipService) {

        this.repository = repository;
        this.userService = userService;
        this.friendshipService = friendshipService;
    }

    /**
     * Sends a friend request between two existing users.
     *
     * @param fromId the sender ID
     * @param toId the recipient ID
     */
    public void sendRequest(Long fromId, Long toId) {

        if (fromId == null || toId == null) {
            throw new IllegalArgumentException(
                    "Selecteaza utilizatorii."
            );
        }

        if (fromId.equals(toId)) {
            throw new IllegalArgumentException(
                    "Nu iti poti trimite o cerere tie insuti."
            );
        }

        userService.getUserOrThrow(fromId);
        userService.getUserOrThrow(toId);

        if (friendshipService.areFriends(fromId, toId)) {
            throw new IllegalArgumentException(
                    "Utilizatorii sunt deja prieteni."
            );
        }

        boolean pendingExists = repository.findAll()
                .stream()
                .anyMatch(cerere ->
                        cerere.getStatus() == StatusCerere.PENDING
                                && (
                                (cerere.getFrom().equals(fromId)
                                        && cerere.getTo().equals(toId))
                                        ||
                                        (cerere.getFrom().equals(toId)
                                                && cerere.getTo().equals(fromId))
                        )
                );

        if (pendingExists) {
            throw new IllegalArgumentException(
                    "Exista deja o cerere PENDING intre utilizatori."
            );
        }

        CererePrietenie cerere =
                new CererePrietenie(fromId, toId);

        repository.save(cerere);

        notifyObservers();
    }

    /**
     * Returns all requests received by a user.
     *
     * @param userId the recipient ID
     * @return the received requests
     */
    public List<CererePrietenie> getReceivedRequests(
            Long userId) {

        return repository.findAll()
                .stream()
                .filter(cerere ->
                        cerere.getTo().equals(userId))
                .toList();
    }

    /**
     * Accepts or rejects a pending friend request.
     *
     * @param requestId the request ID
     * @param currentUserId the responding user ID
     * @param status the selected response
     */
    public void respondToRequest(
            Long requestId,
            Long currentUserId,
            StatusCerere status) {

        CererePrietenie cerere = repository.findOne(requestId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Cererea nu exista."
                        )
                );

        if (!cerere.getTo().equals(currentUserId)) {
            throw new IllegalArgumentException(
                    "Doar destinatarul poate raspunde cererii."
            );
        }

        if (cerere.getStatus() != StatusCerere.PENDING) {
            throw new IllegalArgumentException(
                    "Cererea a primit deja un raspuns."
            );
        }

        if (status != StatusCerere.APPROVED
                && status != StatusCerere.REJECTED) {

            throw new IllegalArgumentException(
                    "Status invalid."
            );
        }

        if (status == StatusCerere.APPROVED) {

            User sender = userService.getUserOrThrow(
                    cerere.getFrom()
            );

            User receiver = userService.getUserOrThrow(
                    cerere.getTo()
            );

            friendshipService.addFriendship(
                    sender, receiver
            );
        }

        cerere.setStatus(status);

        if (repository.update(cerere) != null) {
            throw new RepositoryException(
                    "Cererea nu mai exista."
            );
        }

        notifyObservers();
    }
}