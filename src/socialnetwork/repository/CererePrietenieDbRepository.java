package socialnetwork.repository;

import socialnetwork.domain.CererePrietenie;
import socialnetwork.domain.StatusCerere;
import socialnetwork.exceptions.RepositoryException;

import java.sql.*;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * JDBC repository for friend requests.
 */
public class CererePrietenieDbRepository
        implements Repository<Long, CererePrietenie> {

    private final String url;
    private final String username;
    private final String password;

    /**
     * Creates a database repository for friend requests.
     */
    public CererePrietenieDbRepository(
            String url,
            String username,
            String password) {

        this.url = url;
        this.username = username;
        this.password = password;
    }

    /**
     * Opens a database connection.
     */
    private Connection getConnection() throws SQLException {
        return DriverManager.getConnection(
                url, username, password
        );
    }

    /**
     * Converts a database row into a friend request.
     */
    private CererePrietenie mapCerere(ResultSet rs)
            throws SQLException {

        return new CererePrietenie(
                rs.getLong("id"),
                rs.getLong("from_id"),
                rs.getLong("to_id"),
                StatusCerere.valueOf(rs.getString("status")),
                rs.getTimestamp("date").toLocalDateTime()
        );
    }

    /**
     * Saves a new friend request and sets its generated ID.
     */
    @Override
    public void save(CererePrietenie entity) {

        if (entity == null || entity.getId() != null) {
            throw new IllegalArgumentException(
                    "Cerere noua invalida."
            );
        }

        String sql = """
                INSERT INTO friend_requests
                (from_id, to_id, status, date)
                VALUES (?, ?, ?, ?)
                RETURNING id
                """;

        try (Connection connection = getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setLong(1, entity.getFrom());
            statement.setLong(2, entity.getTo());
            statement.setString(3, entity.getStatus().name());

            statement.setTimestamp(
                    4, Timestamp.valueOf(entity.getDate())
            );

            try (ResultSet rs = statement.executeQuery()) {

                if (rs.next()) {
                    entity.setId(rs.getLong("id"));
                } else {
                    throw new RepositoryException(
                            "ID-ul cererii nu a fost generat."
                    );
                }
            }

        } catch (SQLException e) {
            throw new RepositoryException(
                    "Cererea nu a putut fi salvata: "
                            + e.getMessage(), e
            );
        }
    }

    /**
     * Finds a friend request by its ID.
     */
    @Override
    public Optional<CererePrietenie> findOne(Long id) {

        if (id == null) {
            throw new IllegalArgumentException("ID invalid.");
        }

        String sql = """
                SELECT * FROM friend_requests
                WHERE id = ?
                """;

        try (Connection connection = getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setLong(1, id);

            try (ResultSet rs = statement.executeQuery()) {

                if (rs.next()) {
                    return Optional.of(mapCerere(rs));
                }

                return Optional.empty();
            }

        } catch (SQLException e) {
            throw new RepositoryException(
                    "Cererea nu a putut fi gasita.", e
            );
        }
    }

    /**
     * Returns all stored friend requests.
     */
    @Override
    public Collection<CererePrietenie> findAll() {

        List<CererePrietenie> cereri = new ArrayList<>();

        String sql = """
                SELECT * FROM friend_requests
                ORDER BY id
                """;

        try (Connection connection = getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {

            while (rs.next()) {
                cereri.add(mapCerere(rs));
            }

            return cereri;

        } catch (SQLException e) {
            throw new RepositoryException(
                    "Cererile nu au putut fi incarcate.", e
            );
        }
    }

    /**
     * Deletes a friend request by its ID.
     */
    @Override
    public CererePrietenie delete(Long id) {

        if (id == null) {
            throw new IllegalArgumentException("ID invalid.");
        }

        String sql = """
                DELETE FROM friend_requests
                WHERE id = ?
                RETURNING *
                """;

        try (Connection connection = getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setLong(1, id);

            try (ResultSet rs = statement.executeQuery()) {

                if (rs.next()) {
                    return mapCerere(rs);
                }

                return null;
            }

        } catch (SQLException e) {
            throw new RepositoryException(
                    "Cererea nu a putut fi stearsa.", e
            );
        }
    }

    /**
     * Updates the status of an existing friend request.
     */
    @Override
    public CererePrietenie update(CererePrietenie entity) {

        if (entity == null || entity.getId() == null) {
            throw new IllegalArgumentException(
                    "Cerere invalida."
            );
        }

        String sql = """
                UPDATE friend_requests
                SET status = ?
                WHERE id = ?
                """;

        try (Connection connection = getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, entity.getStatus().name());
            statement.setLong(2, entity.getId());

            int rows = statement.executeUpdate();

            return rows == 0 ? entity : null;

        } catch (SQLException e) {
            throw new RepositoryException(
                    "Statusul cererii nu a putut fi actualizat.",
                    e
            );
        }
    }
}