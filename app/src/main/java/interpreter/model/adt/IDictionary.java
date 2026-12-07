package interpreter.model.adt;

import interpreter.exceptions.ADTException;
import java.util.Map;

public interface IDictionary<K, V> {
    boolean isDefined(K key);
    V lookup(K key) throws ADTException;
    /** Adds the key, or overwrites its value if the key already exists. */
    void put(K key, V value);
    /** Changes the value of an existing key; throws if the key is missing. */
    void update(K key, V value) throws ADTException;
    /** Removes the key; throws if the key is missing. */
    void remove(K key) throws ADTException;
    /** A read-only copy of the content. */
    Map<K, V> toMap();
    /** New in A5: a new, independent dictionary with the same entries. */
    IDictionary<K, V> copy();
}