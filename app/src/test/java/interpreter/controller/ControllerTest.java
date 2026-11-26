package interpreter.controller;

import static org.junit.jupiter.api.Assertions.*;

import interpreter.TestUtil;
import interpreter.exceptions.ExpressionException;
import interpreter.exceptions.MyException;
import interpreter.exceptions.StatementException;
import interpreter.model.PrgState;
import interpreter.model.exp.ReadHeapExp;
import interpreter.model.exp.ValueExp;
import interpreter.model.exp.VarExp;
import interpreter.model.stmt.CompStmt;
import interpreter.model.stmt.IStmt;
import interpreter.model.stmt.NewStmt;
import interpreter.model.stmt.NopStmt;
import interpreter.model.stmt.PrintStmt;
import interpreter.model.stmt.VarDeclStmt;
import interpreter.model.type.IntType;
import interpreter.model.type.RefType;
import interpreter.model.value.BoolValue;
import interpreter.model.value.IntValue;
import interpreter.model.value.RefValue;
import interpreter.repository.Repository;
import interpreter.view.Examples;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ControllerTest {
    @TempDir
    Path dir;

    private Controller controller(PrgState state, boolean display) {
        return new Controller(new Repository(state, dir.resolve("log.txt").toString()), display);
    }

    private PrgState run(IStmt program) throws MyException {
        PrgState state = TestUtil.stateFor(program);
        controller(state, false).allStep(); // display off
        return state;
    }

    // ---------- examples of A2 and A3 ----------

    @Test
    void example1PrintsTwo() throws MyException {
        PrgState state = run(Examples.EX1);
        assertTrue(state.getExeStack().isEmpty());
        assertEquals(1, state.getOut().size());
        assertEquals(new IntValue(2), state.getOut().get(0));
        assertEquals(new IntValue(2), state.getSymTable().lookup("v"));
    }

    @Test
    void example2PrintsEighteen() throws MyException {
        PrgState state = run(Examples.EX2);
        assertEquals(1, state.getOut().size());
        assertEquals(new IntValue(18), state.getOut().get(0));
        assertEquals(new IntValue(17), state.getSymTable().lookup("a"));
        assertEquals(new IntValue(18), state.getSymTable().lookup("b"));
    }

    @Test
    void example3PrintsTwo() throws MyException {
        PrgState state = run(Examples.EX3);
        assertEquals(1, state.getOut().size());
        assertEquals(new IntValue(2), state.getOut().get(0));
        assertEquals(new BoolValue(true), state.getSymTable().lookup("a"));
    }

    @Test
    void fileExampleReadsBothNumbersAndClosesTheFile() throws Exception {
        Path in = dir.resolve("test.in");
        Files.writeString(in, "15\n50\n");
        PrgState s = run(Examples.fileExample(in.toString()));
        assertEquals(2, s.getOut().size());
        assertEquals(new IntValue(15), s.getOut().get(0));
        assertEquals(new IntValue(50), s.getOut().get(1));
        assertTrue(s.getFileTable().toMap().isEmpty());
    }

    @Test
    void fileExampleOnAnEmptyFilePrintsZeroZero() throws Exception {
        Path in = dir.resolve("empty.in");
        Files.writeString(in, "");
        PrgState s = run(Examples.fileExample(in.toString()));
        assertEquals(new IntValue(0), s.getOut().get(0));
        assertEquals(new IntValue(0), s.getOut().get(1));
    }

    @Test
    void example5PrintsFive() throws MyException {
        PrgState state = run(Examples.EX5);
        assertEquals(1, state.getOut().size());
        assertEquals(new IntValue(5), state.getOut().get(0));
    }

    // ---------- examples of A4 ----------

    @Test
    void example6EndsWithTheHeapOfTheAssignment() throws MyException {
        PrgState state = run(Examples.EX6);
        assertEquals("{1 -> 20, 2 -> (1, int)}", state.getHeap().toString());
        assertEquals("{v -> (1, int), a -> (2, Ref(int))}", state.getSymTable().toString());
        assertEquals("{(1, int), (2, Ref(int))}", state.getOut().toString());
    }

    @Test
    void example7PrintsTwentyAndTwentyFive() throws MyException {
        PrgState state = run(Examples.EX7);
        assertEquals("{1 -> 20, 2 -> (1, int)}", state.getHeap().toString());
        assertEquals("{v -> (1, int), a -> (2, Ref(int))}", state.getSymTable().toString());
        assertEquals("{20, 25}", state.getOut().toString());
    }

    @Test
    void example8PrintsTwentyAndThirtyFive() throws MyException {
        PrgState state = run(Examples.EX8);
        assertEquals("{1 -> 30}", state.getHeap().toString());
        assertEquals("{v -> (1, int)}", state.getSymTable().toString());
        assertEquals("{20, 35}", state.getOut().toString());
    }

    @Test
    void example9PrintsTwentyBecauseTheCollectorIsSafe() throws MyException {
        PrgState state = run(Examples.EX9);
        assertEquals("{20}", state.getOut().toString());
        // location 1 is reachable through location 2, so nothing was collected
        assertEquals("{1 -> 20, 2 -> (1, int), 3 -> 30}", state.getHeap().toString());
    }

    @Test
    void example10CountsDownToZero() throws MyException {
        PrgState state = run(Examples.EX10);
        assertEquals("{4, 3, 2, 1, 0}", state.getOut().toString());
        assertEquals(new IntValue(0), state.getSymTable().lookup("v"));
    }

    // ---------- garbage collection in the controller ----------

    // Ref int v; new(v, 20); new(v, 30)  -- location 1 becomes garbage
    private static final IStmt GARBAGE = new CompStmt(new VarDeclStmt("v", new RefType(new IntType())),
            new CompStmt(new NewStmt("v", new ValueExp(new IntValue(20))),
                    new NewStmt("v", new ValueExp(new IntValue(30)))));

    @Test
    void aLocationNobodyCanReachIsRemovedFromTheHeap() throws MyException {
        PrgState state = run(GARBAGE);
        assertEquals(Map.of(2, new IntValue(30)), state.getHeap().getContent());
        assertEquals(new RefValue(2, new IntType()), state.getSymTable().lookup("v"));
    }

    @Test
    void theLogShowsTheHeapBeforeAndAfterTheCollection() throws Exception {
        run(GARBAGE);
        String log = Files.readString(dir.resolve("log.txt"));
        String before = "Heap:\n1 --> 20\n2 --> 30\n\n"; // after new(v, 30), before the collection
        String after = "Heap:\n2 --> 30\n\n";             // right after the collection
        assertTrue(log.contains(before));
        assertTrue(log.contains(after));
        assertTrue(log.indexOf(before) < log.indexOf(after));
    }

    @Test
    void theVariableStillReadsItsOwnLocationAfterTheOldOneWasCollected() {
        // Ref int v; new(v, 20); new(v, 30); print(rH(v)): v points to location 2, not to 1
        IStmt ok = new CompStmt(GARBAGE, new PrintStmt(new ReadHeapExp(new VarExp("v"))));
        assertDoesNotThrow(() -> run(ok));
    }

    @Test
    void readingTheNullReferenceStopsTheProgram() {
        IStmt program = new CompStmt(new VarDeclStmt("v", new RefType(new IntType())),
                new PrintStmt(new ReadHeapExp(new VarExp("v"))));
        var ex = assertThrows(ExpressionException.class, () -> run(program));
        assertEquals("rH: address 0 is not in the heap", ex.getMessage());
    }

    // ---------- the steps ----------

    @Test
    void oneStepOnAnEmptyStackThrows() {
        PrgState state = TestUtil.emptyState();
        Controller controller = controller(state, false);
        var ex = assertThrows(StatementException.class, () -> controller.oneStep(state));
        assertEquals("execution stack is empty", ex.getMessage());
    }

    @Test
    void oneStepExecutesExactlyOneStatement() throws MyException {
        PrgState state = TestUtil.stateFor(new CompStmt(new NopStmt(), new NopStmt()));
        Controller controller = controller(state, false);
        controller.oneStep(state);              // S1: the composition is split in two
        assertEquals("{nop | nop}", state.getExeStack().toString());
        controller.oneStep(state);
        assertEquals("{nop}", state.getExeStack().toString());
    }

    @Test
    void aFurtherStepAfterTheEndIsAnError() throws MyException {
        PrgState state = TestUtil.stateFor(new NopStmt());
        Controller controller = controller(state, false);
        controller.allStep();
        assertThrows(StatementException.class, () -> controller.oneStep(state));
    }

    // ---------- display and log ----------

    private List<String> displayedLines(IStmt program) throws MyException {
        PrgState state = TestUtil.stateFor(program);
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        var out = new PrintStream(buffer, true, StandardCharsets.UTF_8);
        new Controller(new Repository(state, dir.resolve("log.txt").toString()), true, out).allStep();
        return buffer.toString(StandardCharsets.UTF_8).lines().toList();
    }

    @Test
    void displayShowsTheSixStatesOfExample1() throws MyException {
        List<String> lines = displayedLines(Examples.EX1);
        List<String> stacks = lines.stream().filter(l -> l.startsWith("ExeStack: ")).toList();
        List<String> outs = lines.stream().filter(l -> l.startsWith("Out: ")).toList();
        assertEquals(List.of(
                "ExeStack: {(int v; (v = 2; print(v)))}",
                "ExeStack: {int v | (v = 2; print(v))}",
                "ExeStack: {(v = 2; print(v))}",
                "ExeStack: {v = 2 | print(v)}",
                "ExeStack: {print(v)}",
                "ExeStack: {}"), stacks);
        assertEquals(List.of(
                "Out: {}", "Out: {}", "Out: {}", "Out: {}", "Out: {}", "Out: {2}"), outs);
    }

    @Test
    void displayOffPrintsNothing() throws MyException {
        PrgState state = TestUtil.stateFor(Examples.EX1);
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        var out = new PrintStream(buffer, true, StandardCharsets.UTF_8);
        new Controller(new Repository(state, dir.resolve("log.txt").toString()), false, out).allStep();
        assertEquals("", buffer.toString(StandardCharsets.UTF_8));
    }

    @Test
    void logFileContainsTheFiveSectionsInOrder() throws Exception {
        run(Examples.EX1);
        String log = Files.readString(dir.resolve("log.txt"));
        int a = log.indexOf("ExeStack:"), b = log.indexOf("SymTable:"),
                c = log.indexOf("Out:"), d = log.indexOf("FileTable:"), e = log.indexOf("Heap:");
        assertTrue(0 <= a && a < b && b < c && c < d && d < e);
    }

    @Test
    void logFileHasTheInitialStateAndTwoStatesPerStep() throws Exception {
        run(Examples.EX1); // 5 steps: 1 + 5 * 2 states (before and after each collection)
        String log = Files.readString(dir.resolve("log.txt"));
        assertEquals(11, log.split("ExeStack:", -1).length - 1);
        assertTrue(log.startsWith("ExeStack:\n(int v; (v = 2; print(v)))\nSymTable:\nOut:\nFileTable:\nHeap:\n\n"));
    }

    @Test
    void twoRunsOfTheSameProgramGiveTheSameLog() throws Exception {
        run(Examples.EX9);
        String first = Files.readString(dir.resolve("log.txt"));
        Files.delete(dir.resolve("log.txt"));
        run(Examples.EX9);
        assertEquals(first, Files.readString(dir.resolve("log.txt")));
    }
}