package socialnetwork.utils.observer;

/**
 * Defines an observer that receives notifications
 * when the observed data changes.
 */
public interface Observer {

    /**
     * Updates the observer after a data change.
     */
    void update();
}