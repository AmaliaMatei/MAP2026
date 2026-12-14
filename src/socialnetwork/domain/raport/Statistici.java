package socialnetwork.domain.raport;

import java.util.List;

/**
 * Contains the friendship and friend request statistics.
 *
 * @param cereri the request counts grouped by status
 * @param prietenii the friendship counts grouped by month
 */
public record Statistici(
        List<StatusStat> cereri,
        List<MonthlyStat> prietenii
) {}