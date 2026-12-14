package socialnetwork.domain.raport;

import socialnetwork.domain.User;

/**
 * Represents a potential friend and the mutual friend count.
 *
 * @param user the suggested user
 * @param nrPrieteniComuni the number of mutual friends
 */
public record FriendSuggestion(
        User user,
        long nrPrieteniComuni
) {}