package interpreter.model;

import static org.junit.jupiter.api.Assertions.*;

import interpreter.TestUtil;
import interpreter.exceptions.MyException;
import interpreter.model.stmt.IStmt;
import interpreter.model.stmt.NopStmt;
import interpreter.model.type.IntType;
import interpreter.model.value.IntValue;
import interpreter.model.value.RefValue;
import interpreter.model.value.StringValue;
import java.io.BufferedReader;
import java.io.StringReader;
import java.util.Map;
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

    @Test
    void toStringShowsTheFiveStructures() {
        PrgState state = PrgState.of(new NopStmt());
        state.getSymTable().put("v", new IntValue(2));
        state.getOut().add(new IntValue(5));
        state.getHeap().allocate(new IntValue(20));
        assertEquals("ExeStack: {nop}\nSymTable: {v -> 2}\nOut: {5}\nFileTable: {}\nHeap: {1 -> 20}",
                state.toString());
    }

    @Test
    void toStringShowsTheNamesOfTheOpenFiles() {
        PrgState state = PrgState.of(new NopStmt());
        state.getFileTable().put(new StringValue("test.in"), new BufferedReader(new StringReader("")));
        assertTrue(state.toString().contains("FileTable: {\"test.in\"}"));
    }

    @Test
    void toLogStringHasTheFiveSectionsOneElementPerLine() {
        PrgState state = PrgState.of(new NopStmt());
        state.getSymTable().put("v", new IntValue(2));
        state.getSymTable().put("w", new IntValue(3));
        state.getOut().add(new IntValue(5));
        state.getFileTable().put(new StringValue("test.in"), new BufferedReader(new StringReader("")));
        state.getHeap().allocate(new IntValue(20));
        assertEquals("ExeStack:\nnop\nSymTable:\nv --> 2\nw --> 3\nOut:\n5\n"
                + "FileTable:\ntest.in\nHeap:\n1 --> 20\n", state.toLogString());
    }

    @Test
    void toLogStringListsTheStackTopFirst() {
        PrgState state = TestUtil.emptyState();
        state.getExeStack().push(new NopStmt());
        state.getExeStack().push(new interpreter.model.stmt.CompStmt(new NopStmt(), new NopStmt()));
        assertEquals("ExeStack:\n(nop; nop)\nnop\nSymTable:\nOut:\nFileTable:\nHeap:\n",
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