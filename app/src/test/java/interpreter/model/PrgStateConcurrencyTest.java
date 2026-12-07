package interpreter.model;

import static org.junit.jupiter.api.Assertions.*;

import interpreter.ConcurrencyUtil;
import interpreter.model.stmt.NopStmt;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class PrgStateConcurrencyTest {
    @Test
    void idsAreDistinctEvenWhenManyThreadsCreateStatesAtTheSameTime() throws Exception {
        for (int round = 0; round < 20; round++) {
            Set<Integer> ids = Collections.synchronizedSet(new HashSet<>());
            ConcurrencyUtil.runTogether(8, t -> {
                for (int i = 0; i < 2_000; i++) ids.add(PrgState.of(new NopStmt()).getId());
            });
            assertEquals(16_000, ids.size(), "round " + round); // two states never share an id
        }
    }
}