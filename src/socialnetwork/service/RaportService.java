package socialnetwork.service;

import socialnetwork.domain.*;
import socialnetwork.domain.raport.*;
import socialnetwork.repository.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Generates friendship reports using stream operations.
 */
public class RaportService {

    private final Repository<Long, User> userRepository;

    private final Repository<Tuple<Long, Long>, Friendship>
            friendshipRepository;

    private final Repository<Long, CererePrietenie>
            cerereRepository;

    /**
     * Creates the report service with the existing repositories.
     */
    public RaportService(
            Repository<Long, User> userRepository,
            Repository<Tuple<Long, Long>, Friendship>
                    friendshipRepository,
            Repository<Long, CererePrietenie>
                    cerereRepository) {

        this.userRepository = userRepository;
        this.friendshipRepository = friendshipRepository;
        this.cerereRepository = cerereRepository;
    }

    /**
     * Returns users indexed by their identifiers.
     */
    private Map<Long, User> getUsersMap() {

        return userRepository.findAll()
                .stream()
                .collect(Collectors.toMap(
                        User::getId,
                        user -> user
                ));
    }

    /**
     * Builds an undirected adjacency map of friendships.
     */
    private Map<Long, Set<Long>> getFriendsMap() {

        return friendshipRepository.findAll()
                .stream()
                .flatMap(friendship -> Stream.of(
                        Map.entry(
                                friendship.getUserId1(),
                                friendship.getUserId2()
                        ),
                        Map.entry(
                                friendship.getUserId2(),
                                friendship.getUserId1()
                        )
                ))
                .collect(Collectors.groupingBy(
                        entry -> entry.getKey(),
                        Collectors.mapping(
                                entry -> entry.getValue(),
                                Collectors.toSet()
                        )
                ));
    }

    /**
     * Checks whether a friendship involves the selected user.
     */
    private boolean involvesUser(
            Friendship friendship, Long userId) {

        return friendship.getUserId1().equals(userId)
                || friendship.getUserId2().equals(userId);
    }

    /**
     * Checks whether a request involves the selected user.
     */
    private boolean involvesUser(
            CererePrietenie cerere, Long userId) {

        return cerere.getFrom().equals(userId)
                || cerere.getTo().equals(userId);
    }

    /**
     * Returns the other participant in a friendship.
     */
    private Long getOtherUser(
            Friendship friendship, Long userId) {

        return friendship.getUserId1().equals(userId)
                ? friendship.getUserId2()
                : friendship.getUserId1();
    }

    /**
     * Returns a user's display name.
     */
    private String getUserName(
            Map<Long, User> users, Long id) {

        User user = users.get(id);

        return user == null
                ? "ID: " + id
                : user.getFullName();
    }

    /**
     * Checks whether a date belongs to an inclusive period.
     */
    private boolean inPeriod(
            LocalDateTime date,
            LocalDate from,
            LocalDate to) {

        LocalDate day = date.toLocalDate();

        return !day.isBefore(from)
                && !day.isAfter(to);
    }

    /**
     * R1: Returns the chronological friendship and request
     * history of the selected user.
     */
    public List<IstoricEntry> getIstoric(
            Long userId,
            LocalDate from,
            LocalDate to) {

        if (from == null || to == null
                || from.isAfter(to)) {

            return List.of();
        }

        Map<Long, User> users = getUsersMap();

        Stream<IstoricEntry> friendships =
                friendshipRepository.findAll()
                        .stream()
                        .filter(f -> involvesUser(f, userId))
                        .filter(f -> inPeriod(
                                f.getFriendshipDate(),
                                from, to
                        ))
                        .map(f -> new IstoricEntry(
                                f.getFriendshipDate(),
                                "Prietenie creata",
                                getUserName(
                                        users,
                                        getOtherUser(f, userId)
                                ),
                                "-"
                        ));

        Stream<IstoricEntry> requests =
                cerereRepository.findAll()
                        .stream()
                        .filter(c -> involvesUser(c, userId))
                        .filter(c -> inPeriod(
                                c.getDate(), from, to
                        ))
                        .map(c -> new IstoricEntry(
                                c.getDate(),

                                c.getFrom().equals(userId)
                                        ? "Cerere trimisa"
                                        : "Cerere primita",

                                getUserName(
                                        users,
                                        c.getFrom().equals(userId)
                                                ? c.getTo()
                                                : c.getFrom()
                                ),

                                c.getStatus().name()
                        ));

        return Stream.concat(friendships, requests)
                .sorted(Comparator.comparing(
                        IstoricEntry::data
                ))
                .collect(Collectors.toList());
    }

    /**
     * R2: Returns the top N users ordered by friend count
     * and then alphabetically by name.
     */
    public List<UserStat> getTopUsers(int n) {

        if (n <= 0) {
            return List.of();
        }

        Map<Long, Set<Long>> friendsMap = getFriendsMap();

        return userRepository.findAll()
                .stream()
                .map(user -> new UserStat(
                        user,
                        friendsMap.getOrDefault(
                                user.getId(),
                                Set.of()
                        ).size()
                ))
                .sorted(
                        Comparator.comparingLong(
                                        UserStat::nrPrieteni
                                ).reversed()
                                .thenComparing(
                                        stat -> stat.user().getLastName(),
                                        String.CASE_INSENSITIVE_ORDER
                                )
                                .thenComparing(
                                        stat -> stat.user().getFirstName(),
                                        String.CASE_INSENSITIVE_ORDER
                                )
                                .thenComparing(
                                        stat -> stat.user().getId()
                                )
                )
                .limit(n)
                .collect(Collectors.toList());
    }

    /**
     * R3: Suggests friends of friends, excluding existing
     * friends and the selected user.
     */
    public List<FriendSuggestion> getSugestii(Long userId) {

        Map<Long, Set<Long>> friendsMap = getFriendsMap();

        Map<Long, User> users = getUsersMap();

        Set<Long> myFriends = friendsMap.getOrDefault(
                userId,
                Set.of()
        );

        return myFriends.stream()

                .flatMap(friendId ->
                        friendsMap.getOrDefault(
                                friendId,
                                Set.of()
                        ).stream()
                )

                .filter(id -> !id.equals(userId))

                .filter(id -> !myFriends.contains(id))

                .filter(users::containsKey)

                .collect(Collectors.groupingBy(
                        id -> id,
                        Collectors.counting()
                ))

                .entrySet()
                .stream()

                .map(entry -> new FriendSuggestion(
                        users.get(entry.getKey()),
                        entry.getValue()
                ))

                .sorted(
                        Comparator.comparingLong(
                                        FriendSuggestion::nrPrieteniComuni
                                ).reversed()
                                .thenComparing(
                                        suggestion ->
                                                suggestion.user().getLastName(),
                                        String.CASE_INSENSITIVE_ORDER
                                )
                                .thenComparing(
                                        suggestion ->
                                                suggestion.user().getFirstName(),
                                        String.CASE_INSENSITIVE_ORDER
                                )
                )

                .collect(Collectors.toList());
    }

    /**
     * R4: Returns friend request statistics by status
     * and friendship statistics by month.
     */
    public Statistici getStatistici(Long userId) {

        Map<StatusCerere, Long> statusCounts =
                cerereRepository.findAll()
                        .stream()
                        .filter(c -> involvesUser(c, userId))
                        .collect(Collectors.groupingBy(
                                CererePrietenie::getStatus,
                                Collectors.counting()
                        ));

        List<StatusStat> cereri =
                Arrays.stream(StatusCerere.values())
                        .map(status -> new StatusStat(
                                status,
                                statusCounts.getOrDefault(
                                        status, 0L
                                )
                        ))
                        .collect(Collectors.toList());

        List<MonthlyStat> prietenii =
                friendshipRepository.findAll()
                        .stream()
                        .filter(f -> involvesUser(f, userId))
                        .collect(Collectors.groupingBy(
                                f -> YearMonth.from(
                                        f.getFriendshipDate()
                                ),
                                Collectors.counting()
                        ))
                        .entrySet()
                        .stream()
                        .sorted(Map.Entry.comparingByKey())
                        .map(entry -> new MonthlyStat(
                                entry.getKey(),
                                entry.getValue()
                        ))
                        .collect(Collectors.toList());

        return new Statistici(cereri, prietenii);
    }
}