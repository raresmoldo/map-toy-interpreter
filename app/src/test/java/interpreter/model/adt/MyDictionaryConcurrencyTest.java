package interpreter.model.adt;

import static org.junit.jupiter.api.Assertions.*;

import interpreter.ConcurrencyUtil;
import org.junit.jupiter.api.Test;

class MyDictionaryConcurrencyTest {
    @Test
    void noEntryIsLostWhenManyThreadsPutAtTheSameTime() throws Exception {
        for (int round = 0; round < 20; round++) {
            IDictionary<Integer, Integer> dict = new MyDictionary<>();
            ConcurrencyUtil.runTogether(8, t -> {
                for (int i = 0; i < 5_000; i++) dict.put(t * 5_000 + i, i); // distinct keys per thread
            });
            assertEquals(40_000, dict.toMap().size(), "round " + round);
        }
    }
}