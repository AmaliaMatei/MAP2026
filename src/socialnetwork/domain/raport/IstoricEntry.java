package socialnetwork.domain.raport;

import java.time.LocalDateTime;

/**
 * Represents an event in a user's friendship history.
 *
 * @param data the event date
 * @param tip the event type
 * @param utilizator the other user's name
 * @param status the request status
 */
public record IstoricEntry(
        LocalDateTime data,
        String tip,
        String utilizator,
        String status
) {}