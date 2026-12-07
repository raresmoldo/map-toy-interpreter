package interpreter.model.adt;

import static org.junit.jupiter.api.Assertions.*;

import interpreter.ConcurrencyUtil;
import interpreter.model.value.IntValue;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class MyHeapConcurrencyTest {
    @Test
    void concurrentAllocationsGetDistinctAddresses() {
        IHeap heap = new MyHeap();
        try (var executor = Executors.newFixedThreadPool(8)) {
            IntStream.range(0, 10_000).forEach(i ->
                    executor.submit(() -> heap.allocate(new IntValue(i))));
        } // waits for all the tasks
        assertEquals(10_000, heap.getContent().size()); // no allocation is lost
    }

    // A race does not show in every run, so the threads start together, allocate in a tight
    // loop, and the experiment is repeated: without synchronized this test fails reliably.
    @Test
    void noAllocationIsLostWhenManyThreadsAllocateAtTheSameTime() throws Exception {
        for (int round = 0; round < 20; round++) {
            IHeap heap = new MyHeap();
            ConcurrencyUtil.runTogether(8, t -> {
                for (int i = 0; i < 10_000; i++) heap.allocate(new IntValue(i));
            });
            assertEquals(80_000, heap.getContent().size(), "round " + round);
        }
    }

    @Test
    void everyThreadGetsAddressesNobodyElseGot() throws Exception {
        IHeap heap = new MyHeap();
        Set<Integer> all = java.util.Collections.synchronizedSet(new HashSet<>());
        ConcurrencyUtil.runTogether(8, t -> {
            for (int i = 0; i < 5_000; i++) all.add(heap.allocate(new IntValue(i)));
        });
        assertEquals(40_000, all.size()); // 40 000 allocations, 40 000 different addresses
    }
}