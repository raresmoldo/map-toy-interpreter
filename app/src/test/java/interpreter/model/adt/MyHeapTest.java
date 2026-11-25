package interpreter.model.adt;

import static org.junit.jupiter.api.Assertions.*;

import interpreter.exceptions.ADTException;
import interpreter.model.type.IntType;
import interpreter.model.value.IValue;
import interpreter.model.value.IntValue;
import interpreter.model.value.RefValue;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MyHeapTest {
    private IHeap heap;

    @BeforeEach
    void setUp() {
        heap = new MyHeap();
    }

    @Test
    void allocateReturnsTheAddressesOneTwoThree() {
        assertEquals(1, heap.allocate(new IntValue(10)));
        assertEquals(2, heap.allocate(new IntValue(20)));
        assertEquals(3, heap.allocate(new IntValue(30)));
    }

    @Test
    void addressZeroIsNeverAllocated() {
        heap.allocate(new IntValue(1));
        assertFalse(heap.isDefined(0));
    }

    @Test
    void getReturnsTheStoredValue() throws ADTException {
        int a = heap.allocate(new IntValue(10));
        assertEquals(new IntValue(10), heap.get(a));
    }

    @Test
    void getOfAMissingAddressThrows() {
        var ex = assertThrows(ADTException.class, () -> heap.get(5));
        assertEquals("address 5 is not in the heap", ex.getMessage());
    }

    @Test
    void updateChangesTheValueAtAnExistingAddress() throws ADTException {
        int a = heap.allocate(new IntValue(10));
        heap.update(a, new IntValue(99));
        assertEquals(new IntValue(99), heap.get(a));
    }

    @Test
    void updateOfAMissingAddressThrowsAndAddsNothing() {
        assertThrows(ADTException.class, () -> heap.update(7, new IntValue(1)));
        assertFalse(heap.isDefined(7));
    }

    @Test
    void isDefinedIsTrueOnlyForAllocatedAddresses() {
        int a = heap.allocate(new IntValue(1));
        assertTrue(heap.isDefined(a));
        assertFalse(heap.isDefined(a + 1));
    }

    @Test
    void getContentIsAReadOnlyCopy() {
        heap.allocate(new IntValue(1));
        Map<Integer, IValue> content = heap.getContent();
        assertThrows(UnsupportedOperationException.class, () -> content.put(9, new IntValue(9)));
        heap.allocate(new IntValue(2));
        assertEquals(1, content.size());
    }

    @Test
    void setContentReplacesTheWholeContent() {
        heap.allocate(new IntValue(1));
        heap.allocate(new IntValue(2));
        heap.setContent(Map.of(2, new IntValue(2)));
        assertFalse(heap.isDefined(1));
        assertTrue(heap.isDefined(2));
    }

    @Test
    void anAddressRemovedByTheCollectorIsNeverReused() {
        heap.allocate(new IntValue(1));
        heap.allocate(new IntValue(2));
        heap.setContent(Map.of()); // everything collected
        assertEquals(3, heap.allocate(new IntValue(3)));
    }

    @Test
    void toStringIsSortedByAddress() {
        heap.setContent(Map.of(2, new RefValue(1, new IntType()), 1, new IntValue(20)));
        assertEquals("{1 -> 20, 2 -> (1, int)}", heap.toString());
    }
}