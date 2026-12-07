package socialnetwork.utils.observer;

import java.util.ArrayList;
import java.util.List;

/**
 * Manages observers and notifies them
 * when the observed data changes.
 */
public abstract class Observable {

    private final List<Observer> observers =
            new ArrayList<>();

    /**
     * Registers an observer.
     *
     * @param observer the observer to register
     */
    public void addObserver(Observer observer) {

        if (!observers.contains(observer)) {
            observers.add(observer);
        }
    }

    /**
     * Removes a registered observer.
     *
     * @param observer the observer to remove
     */
    public void removeObserver(Observer observer) {
        observers.remove(observer);
    }

    /**
     * Notifies all registered observers.
     */
    protected void notifyObservers() {

        for (Observer observer : new ArrayList<>(observers)) {
            observer.update();
        }
    }
}