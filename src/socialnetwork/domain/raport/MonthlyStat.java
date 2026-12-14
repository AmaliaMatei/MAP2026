package socialnetwork.domain.raport;

import java.time.YearMonth;

/**
 * Represents the number of friendships created in a month.
 *
 * @param luna the year and month
 * @param numar the number of new friendships
 */
public record MonthlyStat(
        YearMonth luna,
        long numar
) {}