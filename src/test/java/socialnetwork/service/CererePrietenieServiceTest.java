package socialnetwork.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import socialnetwork.domain.*;
import socialnetwork.factory.RepositoryType;
import socialnetwork.repository.Repository;
import socialnetwork.validation.UserValidator;
import socialnetwork.validation.ExistingUsersFriendshipValidator;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

/**
 * Unit tests for friend request operations using mock repositories.
 */
@ExtendWith(MockitoExtension.class)
class CererePrietenieServiceTest {

    @Mock
    private Repository<Long, User> userRepository;

    @Mock
    private Repository<Tuple<Long, Long>, Friendship>
            friendshipRepository;

    @Mock
    private Repository<Long, CererePrietenie>
            cerereRepository;

    private CererePrietenieService cerereService;

    private User firstUser;
    private User secondUser;

    /**
     * Initializes the service using mock repositories.
     */
    @BeforeEach
    void setUp() {

        firstUser = new User(
                1L,
                "Ana",
                "Pop",
                "ana@test.com",
                20,
                "Cluj"
        );

        secondUser = new User(
                2L,
                "Ion",
                "Rus",
                "ion@test.com",
                21,
                "Cluj"
        );

        UserService userService = new UserService(
                userRepository,
                friendshipRepository,
                new UserValidator(),
                RepositoryType.DATABASE
        );

        FriendshipService friendshipService =
                new FriendshipService(
                        friendshipRepository,
                        userService,
                        new ExistingUsersFriendshipValidator(
                                userRepository
                        )
                );

        cerereService = new CererePrietenieService(
                cerereRepository,
                userService,
                friendshipService
        );
    }

    /**
     * Configures the mock repository to return existing users.
     */
    private void mockExistingUsers() {

        when(userRepository.findOne(1L))
                .thenReturn(Optional.of(firstUser));

        when(userRepository.findOne(2L))
                .thenReturn(Optional.of(secondUser));
    }

    /**
     * Verifies that a user cannot send a request to themselves.
     */
    @Test
    void testSendRequestToSelf() {

        assertThrows(
                IllegalArgumentException.class,
                () -> cerereService.sendRequest(1L, 1L)
        );

        verify(cerereRepository, never())
                .save(any(CererePrietenie.class));
    }

    /**
     * Verifies that duplicate pending requests are rejected.
     */
    @Test
    void testDuplicatePendingRequest() {

        mockExistingUsers();

        when(friendshipRepository.findOne(
                any(Tuple.class)
        )).thenReturn(Optional.empty());

        CererePrietenie existingRequest =
                new CererePrietenie(
                        10L,
                        1L,
                        2L,
                        StatusCerere.PENDING,
                        LocalDateTime.now()
                );

        when(cerereRepository.findAll())
                .thenReturn(List.of(existingRequest));

        assertThrows(
                IllegalArgumentException.class,
                () -> cerereService.sendRequest(1L, 2L)
        );

        verify(cerereRepository, never())
                .save(any(CererePrietenie.class));
    }

    /**
     * Verifies that accepting a request creates a friendship.
     */
    @Test
    void testAcceptRequest() {

        mockExistingUsers();

        CererePrietenie request =
                new CererePrietenie(
                        10L,
                        1L,
                        2L,
                        StatusCerere.PENDING,
                        LocalDateTime.now()
                );

        when(cerereRepository.findOne(10L))
                .thenReturn(Optional.of(request));

        when(cerereRepository.update(request))
                .thenReturn(null);

        cerereService.respondToRequest(
                10L,
                2L,
                StatusCerere.APPROVED
        );

        assertEquals(
                StatusCerere.APPROVED,
                request.getStatus()
        );

        verify(friendshipRepository).save(
                argThat(friendship ->
                        friendship.getUserId1().equals(1L)
                                && friendship.getUserId2().equals(2L)
                )
        );

        verify(cerereRepository).update(request);
    }

    /**
     * Verifies that rejecting a request does not create
     * a friendship.
     */
    @Test
    void testRejectRequest() {

        CererePrietenie request =
                new CererePrietenie(
                        10L,
                        1L,
                        2L,
                        StatusCerere.PENDING,
                        LocalDateTime.now()
                );

        when(cerereRepository.findOne(10L))
                .thenReturn(Optional.of(request));

        when(cerereRepository.update(request))
                .thenReturn(null);

        cerereService.respondToRequest(
                10L,
                2L,
                StatusCerere.REJECTED
        );

        assertEquals(
                StatusCerere.REJECTED,
                request.getStatus()
        );

        verify(friendshipRepository, never())
                .save(any(Friendship.class));

        verify(cerereRepository).update(request);
    }
}