package interpreter.model.adt;

import interpreter.exceptions.ADTException;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.StringJoiner;

/** Used as FileTable (shared by all the threads) and as SymTable: every method is synchronized. */
public class MyDictionary<K, V> implements IDictionary<K, V> {
    // LinkedHashMap is a HashMap that remembers insertion order, so the display is stable
    private final Map<K, V> map = new LinkedHashMap<>();

    @Override public synchronized boolean isDefined(K key) { return map.containsKey(key); }

    @Override public synchronized V lookup(K key) throws ADTException {
        if (!map.containsKey(key)) throw new ADTException("key " + key + " is not in the dictionary");
        return map.get(key);
    }

    @Override public synchronized void put(K key, V value) { map.put(key, value); }

    @Override public synchronized void update(K key, V value) throws ADTException {
        if (!map.containsKey(key)) throw new ADTException("key " + key + " is not in the dictionary");
        map.put(key, value);
    }

    @Override public synchronized void remove(K key) throws ADTException {
        if (!map.containsKey(key)) throw new ADTException("key " + key + " is not in the dictionary");
        map.remove(key);
    }

    /** A read-only copy that keeps the insertion order (Map.copyOf would shuffle it). */
    @Override public synchronized Map<K, V> toMap() {
        return Collections.unmodifiableMap(new LinkedHashMap<>(map));
    }

    /** The values of a SymTable are immutable records, so a new map with the same entries is enough. */
    @Override public synchronized IDictionary<K, V> copy() {
        MyDictionary<K, V> copy = new MyDictionary<>();
        copy.map.putAll(map);
        return copy;
    }

    /** e.g. {v -> 2, a -> false}. */
    @Override public synchronized String toString() {
        StringJoiner sj = new StringJoiner(", ", "{", "}");
        map.forEach((k, v) -> sj.add(k + " -> " + v));
        return sj.toString();
    }
}