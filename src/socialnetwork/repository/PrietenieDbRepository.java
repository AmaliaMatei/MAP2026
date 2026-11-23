
package socialnetwork.repository;

import socialnetwork.domain.Friendship;
import socialnetwork.domain.Tuple;
import socialnetwork.domain.User;
import socialnetwork.exceptions.EntityNotFoundException;
import socialnetwork.exceptions.RepositoryException;
import socialnetwork.paging.Page;
import socialnetwork.paging.Pageable;
import socialnetwork.validation.Validator;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * JDBC repository for PostgreSQL friendships.
 * Supports CRUD operations and paginated friend lists.
 */
public class PrietenieDbRepository
        implements Repository<Tuple<Long, Long>, Friendship> {

    private final Validator<Friendship> validator;
    private final String url;
    private final String username;
    private final String password;

    /**
     * Creates a friendship database repository.
     *
     * @param validator the friendship validator
     * @param url the JDBC database URL
     * @param username the database username
     * @param password the database password
     * @throws IllegalArgumentException if configuration is invalid
     */
    public PrietenieDbRepository(
            Validator<Friendship> validator,
            String url,
            String username,
            String password) {

        if (validator == null
                || url == null || url.trim().isEmpty()
                || username == null || username.trim().isEmpty()
                || password == null) {

            throw new IllegalArgumentException(
                    "Invalid friendship database configuration."
            );
        }

        this.validator = validator;
        this.url = url;
        this.username = username;
        this.password = password;
    }

    /**
     * Opens a PostgreSQL database connection.
     *
     * @return the new JDBC connection
     * @throws SQLException if connecting fails
     */
    private Connection getConnection() throws SQLException {
        return DriverManager.getConnection(
                url, username, password
        );
    }

    /**
     * Converts a database row into a friendship.
     *
     * @param rs the result set
     * @return the mapped friendship
     * @throws SQLException if reading fails
     */
    private Friendship mapFriendship(ResultSet rs)
            throws SQLException {

        long id1 = rs.getLong("id1");
        long id2 = rs.getLong("id2");

        Timestamp timestamp =
                rs.getTimestamp("friends_from");

        return new Friendship(
                id1,
                id2,
                timestamp.toLocalDateTime()
        );
    }

    /**
     * Converts a result row into a user.
     *
     * @param rs the result set
     * @return the mapped user
     * @throws SQLException if reading fails
     */
    private User mapUser(ResultSet rs) throws SQLException {

        long id = rs.getLong("id");
        String firstName = rs.getString("first_name");
        String lastName = rs.getString("last_name");
        String email = rs.getString("email");

        int ageValue = rs.getInt("age");
        Integer age = rs.wasNull() ? null : ageValue;

        String city = rs.getString("city");

        return new User(
                id,
                firstName,
                lastName,
                email,
                age,
                city
        );
    }

    /**
     * Validates and normalizes a friendship identifier.
     *
     * @param id the composite identifier
     * @return the normalized identifier
     * @throws IllegalArgumentException if ID is invalid
     */
    private Tuple<Long, Long> normalizeId(
            Tuple<Long, Long> id) {

        if (id == null
                || id.getFirst() == null
                || id.getSecond() == null) {

            throw new IllegalArgumentException(
                    "Friendship ID cannot be null."
            );
        }

        long first = id.getFirst();
        long second = id.getSecond();

        if (first <= 0 || second <= 0 || first == second) {
            throw new IllegalArgumentException(
                    "Invalid friendship user IDs."
            );
        }

        if (first < second) {
            return id;
        }

        return new Tuple<>(second, first);
    }

    /**
     * Converts an SQL exception into a repository exception.
     *
     * @param operation the failed operation
     * @param e the SQL exception
     * @return the repository exception
     */
    private RepositoryException sqlError(
            String operation,
            SQLException e) {

        String state = e.getSQLState();

        if ((state != null && state.startsWith("08"))
                || "57P01".equals(state)) {

            return new RepositoryException(
                    "Nu se poate realiza conexiunea la PostgreSQL. "
                            + "Verifica daca serverul este pornit.",
                    e
            );
        }

        if ("23505".equals(state)) {
            return new RepositoryException(
                    "Prietenia exista deja in baza de date.",
                    e
            );
        }

        if ("23503".equals(state)) {
            return new RepositoryException(
                    "Unul dintre utilizatori nu exista.",
                    e
            );
        }

        if ("23502".equals(state)
                || "23514".equals(state)) {

            return new RepositoryException(
                    "Datele incalca o constrangere "
                            + "a bazei de date.",
                    e
            );
        }

        return new RepositoryException(
                "Eroare PostgreSQL la " + operation
                        + ": " + e.getMessage(),
                e
        );
    }

    /**
     * Saves a validated friendship.
     *
     * @param entity the friendship to save
     * @throws IllegalArgumentException if entity is null
     * @throws RepositoryException if insertion fails
     */
    @Override
    public void save(Friendship entity) {

        if (entity == null) {
            throw new IllegalArgumentException(
                    "Friendship cannot be null."
            );
        }

        validator.validate(entity);

        String sql =
                "INSERT INTO friendships " +
                        "(id1, id2, friends_from) VALUES (?, ?, ?)";

        try (Connection connection = getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setLong(1, entity.getUserId1());
            statement.setLong(2, entity.getUserId2());
            statement.setTimestamp(
                    3,
                    Timestamp.valueOf(
                            entity.getFriendshipDate()
                    )
            );

            int rows = statement.executeUpdate();

            if (rows != 1) {
                throw new RepositoryException(
                        "Prietenia nu a fost salvata."
                );
            }

        } catch (SQLException e) {
            throw sqlError("save friendship", e);
        }
    }

    /**
     * Finds a friendship by its composite identifier.
     *
     * @param id the friendship identifier
     * @return the friendship if found
     * @throws IllegalArgumentException if ID is invalid
     * @throws RepositoryException if retrieval fails
     */
    @Override
    public Optional<Friendship> findOne(
            Tuple<Long, Long> id) {

        Tuple<Long, Long> normalized = normalizeId(id);

        String sql =
                "SELECT id1, id2, friends_from " +
                        "FROM friendships WHERE id1 = ? AND id2 = ?";

        try (Connection connection = getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setLong(1, normalized.getFirst());
            statement.setLong(2, normalized.getSecond());

            try (ResultSet rs = statement.executeQuery()) {

                if (rs.next()) {
                    return Optional.of(mapFriendship(rs));
                }

                return Optional.empty();
            }

        } catch (SQLException e) {
            throw sqlError("find friendship", e);
        }
    }

    /**
     * Returns all stored friendships.
     *
     * @return the stored friendships
     * @throws RepositoryException if retrieval fails
     */
    @Override
    public Collection<Friendship> findAll() {

        List<Friendship> friendships = new ArrayList<>();

        String sql =
                "SELECT id1, id2, friends_from " +
                        "FROM friendships ORDER BY id1, id2";

        try (Connection connection = getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {

            while (rs.next()) {
                friendships.add(mapFriendship(rs));
            }

            return friendships;

        } catch (SQLException e) {
            throw sqlError("find all friendships", e);
        }
    }

    /**
     * Updates the date of an existing friendship.
     *
     * @param entity the updated friendship
     * @return null on success, or entity if not found
     * @throws IllegalArgumentException if entity is null
     * @throws RepositoryException if updating fails
     */
    @Override
    public Friendship update(Friendship entity) {

        if (entity == null) {
            throw new IllegalArgumentException(
                    "Friendship cannot be null."
            );
        }

        validator.validate(entity);

        String sql =
                "UPDATE friendships SET friends_from = ? " +
                        "WHERE id1 = ? AND id2 = ?";

        try (Connection connection = getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setTimestamp(
                    1,
                    Timestamp.valueOf(
                            entity.getFriendshipDate()
                    )
            );

            statement.setLong(2, entity.getUserId1());
            statement.setLong(3, entity.getUserId2());

            int rows = statement.executeUpdate();

            return rows == 0 ? entity : null;

        } catch (SQLException e) {
            throw sqlError("update friendship", e);
        }
    }

    /**
     * Deletes a friendship and returns the deleted entity.
     *
     * @param id the composite friendship identifier
     * @return the deleted friendship
     * @throws IllegalArgumentException if ID is invalid
     * @throws EntityNotFoundException if friendship is missing
     * @throws RepositoryException if deletion fails
     */
    @Override
    public Friendship delete(Tuple<Long, Long> id) {

        Tuple<Long, Long> normalized = normalizeId(id);

        String sql =
                "DELETE FROM friendships " +
                        "WHERE id1 = ? AND id2 = ? " +
                        "RETURNING id1, id2, friends_from";

        try (Connection connection = getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setLong(1, normalized.getFirst());
            statement.setLong(2, normalized.getSecond());

            try (ResultSet rs = statement.executeQuery()) {

                if (rs.next()) {
                    return mapFriendship(rs);
                }

                throw new EntityNotFoundException(
                        "Prietenia dintre utilizatorii "
                                + normalized.getFirst()
                                + " si "
                                + normalized.getSecond()
                                + " nu exista."
                );
            }

        } catch (SQLException e) {
            throw sqlError("delete friendship", e);
        }
    }

    /**
     * Retrieves a page of users who are friends
     * with a specified user.
     *
     * The page is selected directly in PostgreSQL
     * using JOIN, LIMIT and OFFSET.
     *
     * @param userId the selected user's ID
     * @param pageable the pagination request
     * @return a page of friends and the total count
     * @throws IllegalArgumentException if arguments are invalid
     * @throws RepositoryException if SQL execution fails
     */
    public Page<User> findFriendsOnPage(
            Long userId,
            Pageable pageable) {

        if (userId == null || userId <= 0) {
            throw new IllegalArgumentException(
                    "User ID must be positive."
            );
        }

        if (pageable == null) {
            throw new IllegalArgumentException(
                    "Pageable cannot be null."
            );
        }

        String countSql =
                "SELECT COUNT(*) FROM friendships " +
                        "WHERE id1 = ? OR id2 = ?";

        String pageSql =
                "SELECT u.id, u.first_name, u.last_name, " +
                        "u.email, u.age, u.city " +
                        "FROM friendships f " +
                        "JOIN users u ON " +
                        "(u.id = CASE WHEN f.id1 = ? " +
                        "THEN f.id2 ELSE f.id1 END) " +
                        "WHERE f.id1 = ? OR f.id2 = ? " +
                        "ORDER BY u.id " +
                        "LIMIT ? OFFSET ?";

        List<User> friends = new ArrayList<>();
        long total = 0;

        long offset =
                (long) pageable.getPageNumber()
                        * pageable.getPageSize();

        try (Connection connection = getConnection()) {

            // Count the selected user's friendships.
            try (PreparedStatement countStatement =
                         connection.prepareStatement(countSql)) {

                countStatement.setLong(1, userId);
                countStatement.setLong(2, userId);

                try (ResultSet rs =
                             countStatement.executeQuery()) {

                    if (rs.next()) {
                        total = rs.getLong(1);
                    }
                }
            }

            // Retrieve only the requested page of friends.
            try (PreparedStatement pageStatement =
                         connection.prepareStatement(pageSql)) {

                pageStatement.setLong(1, userId);
                pageStatement.setLong(2, userId);
                pageStatement.setLong(3, userId);

                pageStatement.setInt(
                        4, pageable.getPageSize()
                );

                pageStatement.setLong(5, offset);

                try (ResultSet rs =
                             pageStatement.executeQuery()) {

                    while (rs.next()) {
                        friends.add(mapUser(rs));
                    }
                }
            }

        } catch (SQLException e) {
            throw sqlError("paginate friends", e);
        }

        return new Page<>(friends, total);
    }
}
