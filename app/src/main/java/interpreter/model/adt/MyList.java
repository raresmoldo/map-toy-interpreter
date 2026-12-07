package interpreter.model.adt;

import interpreter.exceptions.ADTException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.StringJoiner;

/** Shared by all the threads (it is the Out): every method is synchronized. */
public class MyList<T> implements IList<T> {
    private final List<T> list = new ArrayList<>();

    @Override public synchronized void add(T v) { list.add(v); }

    @Override public synchronized T get(int index) throws ADTException {
        if (index < 0 || index >= list.size())
            throw new ADTException("index " + index + " is out of bounds (size " + list.size() + ")");
        return list.get(index);
    }

    @Override public synchronized int size() { return list.size(); }

    /** A read-only copy, in insertion order. */
    @Override public synchronized List<T> toList() {
        return Collections.unmodifiableList(new ArrayList<>(list));
    }

    /** e.g. {1, 2}: 1 was added first. */
    @Override public synchronized String toString() {
        StringJoiner sj = new StringJoiner(", ", "{", "}");
        for (T t : list) sj.add(String.valueOf(t));
        return sj.toString();
    }
}