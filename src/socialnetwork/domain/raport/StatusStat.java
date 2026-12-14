package socialnetwork.domain.raport;

import socialnetwork.domain.StatusCerere;

/**
 * Represents the number of friend requests with a given status.
 *
 * @param status the request status
 * @param numar the number of requests
 */
public record StatusStat(
        StatusCerere status,
        long numar
) {}