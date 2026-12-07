package socialnetwork.domain;

import java.time.LocalDateTime;

/**
 * Represents a friend request between two users.
 */
public class CererePrietenie implements Entity<Long> {

    private Long id;

    private final Long from;
    private final Long to;

    private StatusCerere status;

    private final LocalDateTime date;

    /**
     * Creates a friend request with the specified data.
     *
     * @param id the request identifier
     * @param from the sender identifier
     * @param to the recipient identifier
     * @param status the request status
     * @param date the creation date
     */
    public CererePrietenie(
            Long id,
            Long from,
            Long to,
            StatusCerere status,
            LocalDateTime date) {

        this.id = id;
        this.from = from;
        this.to = to;
        this.status = status;
        this.date = date;
    }

    /**
     * Creates a new pending friend request.
     *
     * @param from the sender identifier
     * @param to the recipient identifier
     */
    public CererePrietenie(Long from, Long to) {

        this(
                null,
                from,
                to,
                StatusCerere.PENDING,
                LocalDateTime.now()
        );
    }

    /**
     * Returns the request identifier.
     *
     * @return the request ID
     */
    @Override
    public Long getId() {
        return id;
    }

    /**
     * Sets the generated identifier.
     *
     * @param id the generated ID
     */
    public void setId(Long id) {
        this.id = id;
    }

    /**
     * Returns the sender identifier.
     *
     * @return the sender ID
     */
    public Long getFrom() {
        return from;
    }

    /**
     * Returns the recipient identifier.
     *
     * @return the recipient ID
     */
    public Long getTo() {
        return to;
    }

    /**
     * Returns the request status.
     *
     * @return the current status
     */
    public StatusCerere getStatus() {
        return status;
    }

    /**
     * Updates the request status.
     *
     * @param status the new status
     */
    public void setStatus(StatusCerere status) {
        this.status = status;
    }

    /**
     * Returns the request creation date.
     *
     * @return the creation date
     */
    public LocalDateTime getDate() {
        return date;
    }

    @Override
    public String toString() {

        return "CererePrietenie{" +
                "id=" + id +
                ", from=" + from +
                ", to=" + to +
                ", status=" + status +
                ", date=" + date +
                '}';
    }
}