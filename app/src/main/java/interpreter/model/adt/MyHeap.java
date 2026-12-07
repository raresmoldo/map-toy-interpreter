package interpreter.model.adt;

import interpreter.exceptions.ADTException;
import interpreter.model.value.IValue;
import java.util.HashMap;
import java.util.Map;
import java.util.StringJoiner;
import java.util.TreeMap;

/** Shared by all the threads: every method is synchronized, one thread at a time. */
public class MyHeap implements IHeap {
    private Map<Integer, IValue> heap = new HashMap<>();
    private int nextFree = 1; // address 0 means null

    @Override
    public synchronized int allocate(IValue value) {
        int address = nextFree++;
        heap.put(address, value);
        return address;
    }

    @Override
    public synchronized IValue get(int address) throws ADTException {
        if (!heap.containsKey(address))
            throw new ADTException("address " + address + " is not in the heap");
        return heap.get(address);
    }

    @Override
    public synchronized void update(int address, IValue value) throws ADTException {
        if (!heap.containsKey(address))
            throw new ADTException("address " + address + " is not in the heap");
        heap.put(address, value);
    }

    @Override
    public synchronized boolean isDefined(int address) { return heap.containsKey(address); }

    @Override
    public synchronized Map<Integer, IValue> getContent() { return Map.copyOf(heap); }

    /** Replaces the content. nextFree is kept, so a removed address is never reused. */
    @Override
    public synchronized void setContent(Map<Integer, IValue> content) {
        heap = new HashMap<>(content);
    }

    /** Sorted by address, e.g. {1 -> 20, 2 -> (1, int)}. */
    @Override
    public synchronized String toString() {
        StringJoiner sj = new StringJoiner(", ", "{", "}");
        new TreeMap<>(heap).forEach((a, v) -> sj.add(a + " -> " + v));
        return sj.toString();
    }
}