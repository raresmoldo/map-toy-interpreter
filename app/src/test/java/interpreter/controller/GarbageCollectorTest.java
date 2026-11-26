package interpreter.controller;

import static org.junit.jupiter.api.Assertions.*;

import interpreter.model.type.IntType;
import interpreter.model.type.RefType;
import interpreter.model.value.IValue;
import interpreter.model.value.IntValue;
import interpreter.model.value.RefValue;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class GarbageCollectorTest {
    // the state of Ex9 after new(v, 30): v -> (3, int), a -> (2, Ref(int))
    private final List<IValue> symTable = List.of(
            new RefValue(3, new IntType()), new RefValue(2, new RefType(new IntType())));
    private final Map<Integer, IValue> heap = Map.of(
            1, new IntValue(20), 2, new RefValue(1, new IntType()),
            3, new IntValue(30), 4, new IntValue(7));

    @Test
    void getAddrFromSymTableTakesTheAddressesOfTheReferencesOnly() {
        List<IValue> values = List.of(new IntValue(5), new RefValue(3, new IntType()),
                new RefValue(0, new IntType()));
        assertEquals(Set.of(3, 0), GarbageCollector.getAddrFromSymTable(values));
    }

    @Test
    void keepsTheLocationsReachableThroughTheHeap() {
        Set<Integer> roots = GarbageCollector.getAddrFromSymTable(symTable);
        Map<Integer, IValue> kept = GarbageCollector.safeGarbageCollector(roots, heap);
        assertEquals(Set.of(1, 2, 3), kept.keySet()); // 4 is garbage, 1 is not
    }

    @Test
    void removesTheLocationsNobodyCanReach() {
        Set<Integer> roots = GarbageCollector.getAddrFromSymTable(symTable);
        Map<Integer, IValue> kept = GarbageCollector.safeGarbageCollector(roots, heap);
        assertFalse(kept.containsKey(4));
    }

    @Test
    void theUnsafeCollectorWronglyRemovesALocationReachableThroughTheHeap() {
        Set<Integer> roots = GarbageCollector.getAddrFromSymTable(symTable);
        Map<Integer, IValue> kept = GarbageCollector.unsafeGarbageCollector(roots, heap);
        assertEquals(Set.of(2, 3), kept.keySet()); // location 1 is lost: the bug of Ex9
    }

    @Test
    void keptLocationsKeepTheirValues() {
        Set<Integer> roots = GarbageCollector.getAddrFromSymTable(symTable);
        Map<Integer, IValue> kept = GarbageCollector.safeGarbageCollector(roots, heap);
        assertEquals(new IntValue(20), kept.get(1));
        assertEquals(new RefValue(1, new IntType()), kept.get(2));
    }

    // Laboratory 8, exercise 2
    @Test
    void exercise2KeepsOnlyTheReachableAddresses() {
        List<IValue> sym = List.of(new RefValue(3, new RefType(new IntType())),   // a
                new RefValue(0, new IntType()));                                  // c: null
        Map<Integer, IValue> h = Map.of(
                1, new IntValue(7), 2, new IntValue(8),
                3, new RefValue(2, new IntType()),
                4, new RefValue(1, new IntType()),
                5, new RefValue(4, new RefType(new IntType())));
        Set<Integer> roots = GarbageCollector.getAddrFromSymTable(sym);
        assertEquals(Set.of(0, 2, 3), GarbageCollector.reachableAddresses(roots, h));
        assertEquals(Set.of(2, 3), GarbageCollector.safeGarbageCollector(roots, h).keySet());
        assertEquals(Set.of(3), GarbageCollector.unsafeGarbageCollector(roots, h).keySet());
    }

    @Test
    void reachableAddressesFollowsAChainOfReferences() {
        Map<Integer, IValue> h = Map.of(
                1, new RefValue(2, new IntType()),
                2, new RefValue(3, new IntType()),
                3, new IntValue(0));
        assertEquals(Set.of(1, 2, 3), GarbageCollector.reachableAddresses(Set.of(1), h));
    }

    @Test
    void reachableAddressesEndsEvenIfTheLocationsFormACycle() {
        Map<Integer, IValue> h = Map.of(
                1, new RefValue(2, new IntType()),
                2, new RefValue(1, new IntType()));
        assertEquals(Set.of(1, 2), GarbageCollector.reachableAddresses(Set.of(1), h));
    }

    @Test
    void aLocationThatRefersToItselfIsHandled() {
        Map<Integer, IValue> h = Map.of(1, new RefValue(1, new IntType()));
        assertEquals(Set.of(1), GarbageCollector.reachableAddresses(Set.of(1), h));
    }

    @Test
    void noRootsMeansEverythingIsGarbage() {
        assertTrue(GarbageCollector.safeGarbageCollector(Set.of(), heap).isEmpty());
    }

    @Test
    void anEmptyHeapStaysEmpty() {
        assertTrue(GarbageCollector.safeGarbageCollector(Set.of(1, 2), Map.of()).isEmpty());
    }

    @Test
    void theCollectorDoesNotChangeItsInput() {
        Map<Integer, IValue> before = Map.copyOf(heap);
        GarbageCollector.safeGarbageCollector(Set.of(3), heap);
        assertEquals(before, heap);
    }
}