
package socialnetwork.repository;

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
import java.sql.Statement;
import java.sql.Types;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * JDBC repository for PostgreSQL users.
 * Supports CRUD operations and SQL pagination.
 */
public class UtilizatorDbRepository
        implements PagingRepository<Long, User> {

    private final Validator<User> validator;
    private final String url;
    private final String username;
    private final String password;

    /**
     * Creates the user database repository.
     *
     * @param validator the user validator
     * @param url the JDBC database URL
     * @param username the database username
     * @param password the database password
     * @throws IllegalArgumentException if configuration is invalid
     */
    public UtilizatorDbRepository(
            Validator<User> validator,
            String url,
            String username,
            String password) {

        if (validator == null
                || url == null || url.trim().isEmpty()
                || username == null || username.trim().isEmpty()
                || password == null) {

            throw new IllegalArgumentException(
                    "Invalid user database configuration."
            );
        }

        this.validator = validator;
        this.url = url;
        this.username = username;
        this.password = password;
    }

    /**
     * Creates a JDBC connection.
     *
     * @return a new database connection
     * @throws SQLException if the connection fails
     */
    private Connection getConnection() throws SQLException {
        return DriverManager.getConnection(
                url, username, password
        );
    }

    /**
     * Maps a result row to a User.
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
     * Binds the personal information of a user.
     *
     * @param statement the prepared statement
     * @param user the user to bind
     * @throws SQLException if binding fails
     */
    private void setUserFields(
            PreparedStatement statement,
            User user) throws SQLException {

        statement.setString(1, user.getFirstName());
        statement.setString(2, user.getLastName());
        statement.setString(3, user.getEmail());

        if (user.getAge() == null) {
            statement.setNull(4, Types.INTEGER);
        } else {
            statement.setInt(4, user.getAge());
        }

        statement.setString(5, user.getCity());
    }

    /**
     * Converts SQL exceptions to repository exceptions.
     *
     * @param operation the operation that failed
     * @param e the original SQL exception
     * @return a repository exception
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
                    "Exista deja o inregistrare cu aceasta cheie.",
                    e
            );
        }

        if ("23503".equals(state)) {
            return new RepositoryException(
                    "Operatia incalca o cheie straina.",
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
     * Saves a user and assigns the database-generated ID.
     *
     * @param entity the new user
     * @throws IllegalArgumentException if user is null
     *         or already has an ID
     * @throws RepositoryException if insertion fails
     */
    @Override
    public void save(User entity) {

        if (entity == null) {
            throw new IllegalArgumentException(
                    "User cannot be null."
            );
        }

        if (entity.getId() != null) {
            throw new IllegalArgumentException(
                    "New database users must have a null ID."
            );
        }

        validator.validate(entity);

        String sql =
                "INSERT INTO users " +
                        "(first_name, last_name, email, age, city) " +
                        "VALUES (?, ?, ?, ?, ?)";

        try (Connection connection = getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(
                             sql,
                             Statement.RETURN_GENERATED_KEYS
                     )) {

            setUserFields(statement, entity);

            int rows = statement.executeUpdate();

            if (rows != 1) {
                throw new RepositoryException(
                        "Utilizatorul nu a fost salvat."
                );
            }

            try (ResultSet keys = statement.getGeneratedKeys()) {

                if (!keys.next()) {
                    throw new RepositoryException(
                            "PostgreSQL nu a returnat ID-ul generat."
                    );
                }

                entity.setId(keys.getLong("id"));
            }

        } catch (SQLException e) {
            throw sqlError("save user", e);
        }
    }

    /**
     * Finds a user by ID.
     *
     * @param id the user identifier
     * @return the user if found
     * @throws IllegalArgumentException if id is null
     * @throws RepositoryException if retrieval fails
     */
    @Override
    public Optional<User> findOne(Long id) {

        if (id == null) {
            throw new IllegalArgumentException(
                    "User ID cannot be null."
            );
        }

        String sql =
                "SELECT id, first_name, last_name, " +
                        "email, age, city " +
                        "FROM users WHERE id = ?";

        try (Connection connection = getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setLong(1, id);

            try (ResultSet rs = statement.executeQuery()) {

                if (rs.next()) {
                    return Optional.of(mapUser(rs));
                }

                return Optional.empty();
            }

        } catch (SQLException e) {
            throw sqlError("find user", e);
        }
    }

    /**
     * Returns every user stored in the database.
     *
     * @return all stored users
     * @throws RepositoryException if retrieval fails
     */
    @Override
    public Collection<User> findAll() {

        List<User> users = new ArrayList<>();

        String sql =
                "SELECT id, first_name, last_name, " +
                        "email, age, city " +
                        "FROM users ORDER BY id";

        try (Connection connection = getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {

            while (rs.next()) {
                users.add(mapUser(rs));
            }

            return users;

        } catch (SQLException e) {
            throw sqlError("find all users", e);
        }
    }

    /**
     * Updates a validated user.
     *
     * @param entity the user with updated information
     * @return null on success, or entity if ID is missing
     * @throws IllegalArgumentException if user or ID is null
     * @throws RepositoryException if updating fails
     */
    @Override
    public User update(User entity) {

        if (entity == null || entity.getId() == null) {
            throw new IllegalArgumentException(
                    "User and ID cannot be null."
            );
        }

        validator.validate(entity);

        String sql =
                "UPDATE users SET " +
                        "first_name = ?, last_name = ?, " +
                        "email = ?, age = ?, city = ? " +
                        "WHERE id = ?";

        try (Connection connection = getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            setUserFields(statement, entity);
            statement.setLong(6, entity.getId());

            int rows = statement.executeUpdate();

            return rows == 0 ? entity : null;

        } catch (SQLException e) {
            throw sqlError("update user", e);
        }
    }

    /**
     * Deletes a user and returns the deleted entity.
     *
     * @param id the user identifier
     * @return the deleted user
     * @throws IllegalArgumentException if id is null
     * @throws EntityNotFoundException if user is missing
     * @throws RepositoryException if deletion fails
     */
    @Override
    public User delete(Long id) {

        if (id == null) {
            throw new IllegalArgumentException(
                    "User ID cannot be null."
            );
        }

        String sql =
                "DELETE FROM users WHERE id = ? " +
                        "RETURNING id, first_name, last_name, " +
                        "email, age, city";

        try (Connection connection = getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setLong(1, id);

            try (ResultSet rs = statement.executeQuery()) {

                if (rs.next()) {
                    return mapUser(rs);
                }

                throw new EntityNotFoundException(
                        "Utilizatorul cu ID " + id
                                + " nu exista."
                );
            }

        } catch (SQLException e) {
            throw sqlError("delete user", e);
        }
    }

    /**
     * Retrieves one page of users directly from PostgreSQL.
     * Both queries run using the same JDBC connection.
     *
     * @param pageable the pagination request
     * @return the page and the total number of users
     * @throws IllegalArgumentException if pageable is null
     * @throws RepositoryException if SQL execution fails
     */
    @Override
    public Page<User> findAllOnPage(Pageable pageable) {

        if (pageable == null) {
            throw new IllegalArgumentException(
                    "Pageable cannot be null."
            );
        }

        String countSql = "SELECT COUNT(*) FROM users";

        String pageSql =
                "SELECT id, first_name, last_name, " +
                        "email, age, city " +
                        "FROM users " +
                        "ORDER BY id LIMIT ? OFFSET ?";

        List<User> users = new ArrayList<>();
        long total = 0;

        long offset =
                (long) pageable.getPageNumber()
                        * pageable.getPageSize();

        try (Connection connection = getConnection()) {

            // Count all users on the same connection.
            try (PreparedStatement countStatement =
                         connection.prepareStatement(countSql);
                 ResultSet rs =
                         countStatement.executeQuery()) {

                if (rs.next()) {
                    total = rs.getLong(1);
                }
            }

            // Load only the requested page.
            try (PreparedStatement pageStatement =
                         connection.prepareStatement(pageSql)) {

                pageStatement.setInt(
                        1, pageable.getPageSize()
                );

                pageStatement.setLong(2, offset);

                try (ResultSet rs =
                             pageStatement.executeQuery()) {

                    while (rs.next()) {
                        users.add(mapUser(rs));
                    }
                }
            }

        } catch (SQLException e) {
            throw sqlError("paginate users", e);
        }

        return new Page<>(users, total);
    }
}
