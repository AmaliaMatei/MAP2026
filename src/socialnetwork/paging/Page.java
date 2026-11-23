
package socialnetwork.paging;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Represents a page of elements and the total
 * number of matching elements.
 *
 * @param <E> the type of elements stored in the page
 */
public class Page<E> {

    private final List<E> elementsOnPage;
    private final long totalNumberOfElements;

    /**
     * Creates a page containing elements and total count.
     *
     * @param elementsOnPage the elements on the current page
     * @param totalNumberOfElements the total number of elements
     * @throws IllegalArgumentException if total is negative
     * @throws NullPointerException if the elements list is null
     */
    public Page(
            List<E> elementsOnPage,
            long totalNumberOfElements) {

        Objects.requireNonNull(
                elementsOnPage,
                "Page elements cannot be null."
        );

        if (totalNumberOfElements < 0) {
            throw new IllegalArgumentException(
                    "Total number of elements cannot be negative."
            );
        }

        this.elementsOnPage =
                Collections.unmodifiableList(
                        new ArrayList<>(elementsOnPage)
                );

        this.totalNumberOfElements =
                totalNumberOfElements;
    }

    /**
     * Returns the elements on the current page.
     *
     * @return an unmodifiable list of elements
     */
    public List<E> getElementsOnPage() {
        return elementsOnPage;
    }

    /**
     * Returns the total number of matching elements.
     *
     * @return the total number of elements
     */
    public long getTotalNumberOfElements() {
        return totalNumberOfElements;
    }

    /**
     * Calculates the total number of pages.
     *
     * @param pageSize the number of elements per page
     * @return the total number of pages
     * @throws IllegalArgumentException if pageSize is not positive
     */
    public long getTotalNumberOfPages(int pageSize) {

        if (pageSize <= 0) {
            throw new IllegalArgumentException(
                    "Page size must be positive."
            );
        }

        return totalNumberOfElements / pageSize
                + (totalNumberOfElements % pageSize == 0 ? 0 : 1);
    }

    /**
     * Checks whether the current page is empty.
     *
     * @return true if the page contains no elements
     */
    public boolean isEmpty() {
        return elementsOnPage.isEmpty();
    }
}
