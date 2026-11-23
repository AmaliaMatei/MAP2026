
package socialnetwork.paging;

/**
 * Describes a request for a page of elements.
 * Page numbering starts at zero.
 */
public class Pageable {

    private final int pageNumber;
    private final int pageSize;

    /**
     * Creates a pagination request.
     *
     * @param pageNumber the zero-based page number
     * @param pageSize the number of elements per page
     * @throws IllegalArgumentException if pageNumber is
     *         negative or pageSize is not positive
     */
    public Pageable(int pageNumber, int pageSize) {

        if (pageNumber < 0) {
            throw new IllegalArgumentException(
                    "Numarul paginii nu poate fi negativ."
            );
        }

        if (pageSize <= 0) {
            throw new IllegalArgumentException(
                    "Dimensiunea paginii trebuie sa fie pozitiva."
            );
        }

        this.pageNumber = pageNumber;
        this.pageSize = pageSize;
    }

    /**
     * Returns the zero-based page number.
     *
     * @return the requested page number
     */
    public int getPageNumber() {
        return pageNumber;
    }

    /**
     * Returns the page size.
     *
     * @return the number of elements per page
     */
    public int getPageSize() {
        return pageSize;
    }
}
