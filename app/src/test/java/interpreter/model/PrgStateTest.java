package interpreter.model;

import static org.junit.jupiter.api.Assertions.*;

import interpreter.TestUtil;
import interpreter.exceptions.MyException;
import interpreter.exceptions.StatementException;
import interpreter.model.stmt.CompStmt;
import interpreter.model.stmt.ForkStmt;
import interpreter.model.stmt.IStmt;
import interpreter.model.stmt.NopStmt;
import interpreter.model.type.IntType;
import interpreter.model.value.IntValue;
import interpreter.model.value.RefValue;
import interpreter.model.value.StringValue;
import java.io.BufferedReader;
import java.io.StringReader;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class PrgStateTest {
    @Test
    void theProgramIsOnTheExeStackAtTheStart() throws MyException {
        IStmt program = new NopStmt();
        PrgState state = PrgState.of(program);
        assertSame(program, state.getExeStack().pop());
    }

    @Test
    void allTheStructuresAreEmptyAtTheStart() {
        PrgState state = PrgState.of(new NopStmt());
        assertEquals("{}", state.getSymTable().toString());
        assertEquals(0, state.getOut().size());
        assertTrue(state.getFileTable().toMap().isEmpty());
        assertTrue(state.getHeap().getContent().isEmpty());
    }

    @Test
    void theOriginalProgramIsKept() throws MyException {
        IStmt program = new NopStmt();
        PrgState state = PrgState.of(program);
        state.getExeStack().pop();
        assertSame(program, state.getOriginalProgram());
    }

    @Test
    void eachStateHasItsOwnStructures() {
        PrgState s1 = PrgState.of(new NopStmt());
        PrgState s2 = PrgState.of(new NopStmt());
        s1.getSymTable().put("v", new IntValue(1));
        s1.getHeap().allocate(new IntValue(1));
        assertFalse(s2.getSymTable().isDefined("v"));
        assertTrue(s2.getHeap().getContent().isEmpty());
    }

    // ---------- the id ----------

    @Test
    void idsAreDistinct() {
        Set<Integer> ids = new HashSet<>();
        for (int i = 0; i < 100; i++) ids.add(PrgState.of(new NopStmt()).getId());
        assertEquals(100, ids.size());
    }

    // ---------- the thread ----------

    @Test
    void aStateIsNotCompletedWhileItsStackIsNotEmpty() throws MyException {
        PrgState state = PrgState.of(new NopStmt());
        assertTrue(state.isNotCompleted());
        state.oneStep();
        assertFalse(state.isNotCompleted());
    }

    @Test
    void oneStepOnAnEmptyStackThrows() {
        PrgState state = TestUtil.emptyState();
        var ex = assertThrows(StatementException.class, state::oneStep);
        assertEquals("program state stack is empty", ex.getMessage());
    }

    @Test
    void oneStepExecutesExactlyTheTopStatement() throws MyException {
        PrgState state = PrgState.of(new CompStmt(new NopStmt(), new NopStmt()));
        Optional<PrgState> result = state.oneStep(); // S1: the composition is split in two
        assertTrue(result.isEmpty());
        assertEquals("{nop | nop}", state.getExeStack().toString());
        state.oneStep();
        assertEquals("{nop}", state.getExeStack().toString());
    }

    @Test
    void oneStepReturnsTheNewThreadOfAFork() throws MyException {
        PrgState state = PrgState.of(new ForkStmt(new NopStmt()));
        Optional<PrgState> child = state.oneStep();
        assertTrue(child.isPresent());
        assertNotEquals(state.getId(), child.get().getId());
    }

    // ---------- display and log ----------

    @Test
    void toStringStartsWithTheIdAndShowsTheFiveStructures() {
        PrgState state = PrgState.of(new NopStmt());
        state.getSymTable().put("v", new IntValue(2));
        state.getOut().add(new IntValue(5));
        state.getHeap().allocate(new IntValue(20));
        assertEquals("Id: " + state.getId() + "\nExeStack: {nop}\nSymTable: {v -> 2}\nOut: {5}\n"
                + "FileTable: {}\nHeap: {1 -> 20}", state.toString());
    }

    @Test
    void toStringShowsTheNamesOfTheOpenFiles() {
        PrgState state = PrgState.of(new NopStmt());
        state.getFileTable().put(new StringValue("test.in"), new BufferedReader(new StringReader("")));
        assertTrue(state.toString().contains("FileTable: {\"test.in\"}"));
    }

    @Test
    void toLogStringStartsWithTheIdAndHasFiveSectionsOneElementPerLine() {
        PrgState state = PrgState.of(new NopStmt());
        state.getSymTable().put("v", new IntValue(2));
        state.getSymTable().put("w", new IntValue(3));
        state.getOut().add(new IntValue(5));
        state.getFileTable().put(new StringValue("test.in"), new BufferedReader(new StringReader("")));
        state.getHeap().allocate(new IntValue(20));
        assertEquals("Id: " + state.getId() + "\nExeStack:\nnop\nSymTable:\nv --> 2\nw --> 3\nOut:\n5\n"
                + "FileTable:\ntest.in\nHeap:\n1 --> 20\n", state.toLogString());
    }

    @Test
    void toLogStringListsTheStackTopFirst() {
        PrgState state = TestUtil.emptyState();
        state.getExeStack().push(new NopStmt());
        state.getExeStack().push(new CompStmt(new NopStmt(), new NopStmt()));
        assertEquals("Id: " + state.getId() + "\nExeStack:\n(nop; nop)\nnop\nSymTable:\nOut:\nFileTable:\nHeap:\n",
                state.toLogString());
    }

    @Test
    void theHeapInTheLogIsSortedByAddress() {
        PrgState state = TestUtil.emptyState();
        state.getHeap().setContent(Map.of(
                3, new IntValue(30), 1, new IntValue(20), 2, new RefValue(1, new IntType())));
        assertTrue(state.toLogString().endsWith("Heap:\n1 --> 20\n2 --> (1, int)\n3 --> 30\n"));
    }
}