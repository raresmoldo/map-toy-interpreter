package interpreter.model.adt;

import static org.junit.jupiter.api.Assertions.*;

import interpreter.ConcurrencyUtil;
import org.junit.jupiter.api.Test;

class MyListConcurrencyTest {
    @Test
    void noValueIsLostWhenManyThreadsAddAtTheSameTime() throws Exception {
        for (int round = 0; round < 20; round++) {
            IList<Integer> list = new MyList<>();
            ConcurrencyUtil.runTogether(8, t -> {
                for (int i = 0; i < 5_000; i++) list.add(i);
            });
            assertEquals(40_000, list.size(), "round " + round);
        }
    }
}