package socialnetwork.domain.raport;

import socialnetwork.domain.User;

/**
 * Represents a user and their number of friends.
 *
 * @param user the user
 * @param nrPrieteni the number of friends
 */
public record UserStat(
        User user,
        long nrPrieteni
) {}