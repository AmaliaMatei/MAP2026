
package socialnetwork.repository;

import socialnetwork.domain.Entity;
import socialnetwork.paging.Page;
import socialnetwork.paging.Pageable;
import socialnetwork.exceptions.RepositoryException;

/**
 * Extends the standard repository contract
 * with database pagination support.
 *
 * @param <ID> the entity identifier type
 * @param <E> the entity type
 */
public interface PagingRepository<ID, E extends Entity<ID>>
        extends Repository<ID, E> {

    /**
     * Retrieves a page of entities.
     *
     * @param pageable the requested page information
     * @return the page and the total element count
     * @throws IllegalArgumentException if pageable is null
     * @throws RepositoryException if retrieval fails
     */
    Page<E> findAllOnPage(Pageable pageable);
}
