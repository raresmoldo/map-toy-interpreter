package interpreter.controller;

import static org.junit.jupiter.api.Assertions.*;

import interpreter.TestUtil;
import interpreter.exceptions.ExpressionException;
import interpreter.model.PrgState;
import interpreter.model.exp.ReadHeapExp;
import interpreter.model.exp.ValueExp;
import interpreter.model.exp.VarExp;
import interpreter.model.stmt.AssignStmt;
import interpreter.model.stmt.CompStmt;
import interpreter.model.stmt.ForkStmt;
import interpreter.model.stmt.IStmt;
import interpreter.model.stmt.NewStmt;
import interpreter.model.stmt.NopStmt;
import interpreter.model.stmt.PrintStmt;
import interpreter.model.stmt.VarDeclStmt;
import interpreter.model.type.IntType;
import interpreter.model.type.RefType;
import interpreter.model.value.BoolValue;
import interpreter.model.value.IntValue;
import interpreter.repository.Repository;
import interpreter.view.Examples;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ControllerTest {
    @TempDir
    Path dir;

    private Repository repoFor(PrgState state) {
        return new Repository(state, dir.resolve("log.txt").toString());
    }

    private Controller controller(PrgState state, boolean display) {
        return new Controller(repoFor(state), display);
    }

    private PrgState run(IStmt program) throws Exception {
        PrgState state = TestUtil.stateFor(program);
        controller(state, false).allStep(); // display off
        return state;
    }

    private static List<Integer> sortedOut(PrgState state) {
        return state.getOut().toList().stream()
                .map(v -> ((IntValue) v).val()).sorted().toList();
    }

    // ---------- examples of A2 - A4 (one thread each) ----------

    @Test
    void example1PrintsTwo() throws Exception {
        PrgState state = run(Examples.EX1);
        assertTrue(state.getExeStack().isEmpty());
        assertEquals(1, state.getOut().size());
        assertEquals(new IntValue(2), state.getOut().get(0));
        assertEquals(new IntValue(2), state.getSymTable().lookup("v"));
    }

    @Test
    void example2PrintsEighteen() throws Exception {
        PrgState state = run(Examples.EX2);
        assertEquals(new IntValue(18), state.getOut().get(0));
        assertEquals(new IntValue(17), state.getSymTable().lookup("a"));
    }

    @Test
    void example3PrintsTwo() throws Exception {
        PrgState state = run(Examples.EX3);
        assertEquals(new IntValue(2), state.getOut().get(0));
        assertEquals(new BoolValue(true), state.getSymTable().lookup("a"));
    }

    @Test
    void fileExampleReadsBothNumbersAndClosesTheFile() throws Exception {
        Path in = dir.resolve("test.in");
        Files.writeString(in, "15\n50\n");
        PrgState s = run(Examples.fileExample(in.toString()));
        assertEquals("{15, 50}", s.getOut().toString());
        assertTrue(s.getFileTable().toMap().isEmpty());
    }

    @Test
    void example5PrintsFive() throws Exception {
        assertEquals("{5}", run(Examples.EX5).getOut().toString());
    }

    @Test
    void example6EndsWithTheHeapOfTheAssignment() throws Exception {
        PrgState state = run(Examples.EX6);
        assertEquals("{1 -> 20, 2 -> (1, int)}", state.getHeap().toString());
        assertEquals("{v -> (1, int), a -> (2, Ref(int))}", state.getSymTable().toString());
        assertEquals("{(1, int), (2, Ref(int))}", state.getOut().toString());
    }

    @Test
    void example7PrintsTwentyAndTwentyFive() throws Exception {
        assertEquals("{20, 25}", run(Examples.EX7).getOut().toString());
    }

    @Test
    void example8PrintsTwentyAndThirtyFive() throws Exception {
        PrgState state = run(Examples.EX8);
        assertEquals("{1 -> 30}", state.getHeap().toString());
        assertEquals("{20, 35}", state.getOut().toString());
    }

    @Test
    void example9PrintsTwentyBecauseTheCollectorIsSafe() throws Exception {
        PrgState state = run(Examples.EX9);
        assertEquals("{20}", state.getOut().toString());
        assertEquals("{1 -> 20, 2 -> (1, int), 3 -> 30}", state.getHeap().toString());
    }

    @Test
    void example10CountsDownToZero() throws Exception {
        assertEquals("{4, 3, 2, 1, 0}", run(Examples.EX10).getOut().toString());
    }

    // ---------- the fork example ----------

    @Test
    void example11GivesTheResultOfTheAssignment() throws Exception {
        PrgState main = TestUtil.stateFor(Examples.EX11);
        Repository repo = repoFor(main);
        new Controller(repo, false).allStep();

        // the main thread finished first and was removed: the last round had only the child
        List<PrgState> lastRound = repo.getPrgList();
        assertEquals(1, lastRound.size());
        PrgState child = lastRound.get(0);
        assertNotSame(main, child);

        assertEquals("{v -> 10, a -> (1, int)}", main.getSymTable().toString());
        assertEquals("{v -> 32, a -> (1, int)}", child.getSymTable().toString());
        assertEquals("{1 -> 30}", main.getHeap().toString());
        assertSame(main.getHeap(), child.getHeap());
        assertEquals(List.of(10, 30, 30, 32), sortedOut(main)); // the order may vary: sorted
        assertFalse(main.isNotCompleted());
        assertFalse(child.isNotCompleted());
    }

    @Test
    void example12RemovesTheGarbageBetweenTheRounds() throws Exception {
        PrgState state = run(Examples.EX12);
        assertEquals("{2 -> 30}", state.getHeap().toString());
        assertEquals("{30}", state.getOut().toString());
    }

    @Test
    void severalForksAllRun() throws Exception {
        // fork(print(1)); fork(print(2)); fork(print(3)); print(0)
        IStmt program = new CompStmt(new ForkStmt(new PrintStmt(new ValueExp(new IntValue(1)))),
                new CompStmt(new ForkStmt(new PrintStmt(new ValueExp(new IntValue(2)))),
                        new CompStmt(new ForkStmt(new PrintStmt(new ValueExp(new IntValue(3)))),
                                new PrintStmt(new ValueExp(new IntValue(0))))));
        assertEquals(List.of(0, 1, 2, 3), sortedOut(run(program)));
    }

    @Test
    void aForkInsideAForkRuns() throws Exception {
        // int v; v = 7; fork(fork(print(v)))
        IStmt program = new CompStmt(new VarDeclStmt("v", new IntType()),
                new CompStmt(new AssignStmt("v", new ValueExp(new IntValue(7))),
                        new ForkStmt(new ForkStmt(new PrintStmt(new VarExp("v"))))));
        assertEquals(List.of(7), sortedOut(run(program)));
    }

    @Test
    void everyThreadHasItsOwnId() throws Exception {
        PrgState main = TestUtil.stateFor(Examples.EX11);
        Repository repo = repoFor(main);
        new Controller(repo, false).allStep();
        PrgState child = repo.getPrgList().get(0); // the thread of the last round
        assertNotEquals(main.getId(), child.getId());
    }

    @Test
    void anErrorInAChildThreadReachesTheCallerAsAnInterpreterException() {
        // Ref int v; fork(print(rH(v)))   -- v is the null reference
        IStmt program = new CompStmt(new VarDeclStmt("v", new RefType(new IntType())),
                new ForkStmt(new PrintStmt(new ReadHeapExp(new VarExp("v")))));
        var ex = assertThrows(ExpressionException.class, () -> run(program));
        assertEquals("rH: address 0 is not in the heap", ex.getMessage());
    }

    @Test
    void theControllerCanRunAnotherProgramAfterAnError() throws Exception {
        IStmt bad = new PrintStmt(new VarExp("undefined"));
        assertThrows(ExpressionException.class, () -> run(bad));
        assertEquals("{2}", run(Examples.EX1).getOut().toString());
    }

    // ---------- the scheduler ----------

    @Test
    void removeCompletedPrgKeepsOnlyTheRunningStates() {
        PrgState running = TestUtil.stateFor(new NopStmt());
        PrgState completed = TestUtil.emptyState();
        List<PrgState> kept = controller(running, false)
                .removeCompletedPrg(List.of(running, completed));
        assertEquals(List.of(running), kept);
    }

    @Test
    void removeCompletedPrgOfOnlyCompletedStatesIsEmpty() {
        PrgState completed = TestUtil.emptyState();
        assertTrue(controller(completed, false).removeCompletedPrg(List.of(completed)).isEmpty());
    }

    @Test
    void removeCompletedPrgReturnsAListThatCanBeChanged() {
        PrgState running = TestUtil.stateFor(new NopStmt());
        List<PrgState> kept = controller(running, false).removeCompletedPrg(List.of(running));
        assertDoesNotThrow(() -> kept.add(TestUtil.stateFor(new NopStmt())));
    }

    // ---------- the garbage collector sees all the threads ----------

    @Test
    void aLocationReachableOnlyFromTheSymTableOfAChildThreadIsKept() throws Exception {
        // Ref int a; new(a, 20);
        // fork(nop; print(rH(a)));            -- the child keeps a reference to location 1
        // new(a, 30); nop; nop                -- the parent moves on: location 1 is only in the child
        IStmt child = new CompStmt(new NopStmt(), new PrintStmt(new ReadHeapExp(new VarExp("a"))));
        IStmt program = new CompStmt(new VarDeclStmt("a", new RefType(new IntType())),
                new CompStmt(new NewStmt("a", new ValueExp(new IntValue(20))),
                        new CompStmt(new ForkStmt(child),
                                new CompStmt(new NewStmt("a", new ValueExp(new IntValue(30))),
                                        new CompStmt(new NopStmt(), new NopStmt())))));
        PrgState state = run(program);
        assertEquals(List.of(20), sortedOut(state)); // the child still read location 1
    }

    @Test
    void theLogShowsTheGarbageDisappearingBetweenTwoRounds() throws Exception {
        run(Examples.EX12); // Ref int v; new(v, 20); new(v, 30); print(rH(v))
        String log = Files.readString(dir.resolve("log.txt"));
        // after the round of new(v, 30): location 1 is garbage but still in the heap
        String afterStep = "Heap:\n1 --> 20\n2 --> 30\n\n";
        // the collector runs at the start of the next round: location 1 is gone
        String afterCollection = "Heap:\n2 --> 30\n\n";
        assertTrue(log.contains(afterStep));
        assertTrue(log.contains(afterCollection));
        assertTrue(log.indexOf(afterStep) < log.indexOf(afterCollection));
    }

    @Test
    void theLastRoundIsNotFollowedByACollection() throws Exception {
        // Ref int v; new(v, 20); new(v, 30): nothing runs after the last step
        IStmt program = new CompStmt(new VarDeclStmt("v", new RefType(new IntType())),
                new CompStmt(new NewStmt("v", new ValueExp(new IntValue(20))),
                        new NewStmt("v", new ValueExp(new IntValue(30)))));
        assertEquals("{1 -> 20, 2 -> 30}", run(program).getHeap().toString());
    }

    // ---------- display and log ----------

    private List<String> displayedLines(IStmt program) throws Exception {
        PrgState state = TestUtil.stateFor(program);
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        var out = new PrintStream(buffer, true, StandardCharsets.UTF_8);
        new Controller(repoFor(state), true, out).allStep();
        return buffer.toString(StandardCharsets.UTF_8).lines().toList();
    }

    @Test
    void displayShowsTheSixStatesOfExample1() throws Exception {
        List<String> lines = displayedLines(Examples.EX1);
        List<String> stacks = lines.stream().filter(l -> l.startsWith("ExeStack: ")).toList();
        assertEquals(List.of(
                "ExeStack: {(int v; (v = 2; print(v)))}",
                "ExeStack: {int v | (v = 2; print(v))}",
                "ExeStack: {(v = 2; print(v))}",
                "ExeStack: {v = 2 | print(v)}",
                "ExeStack: {print(v)}",
                "ExeStack: {}"), stacks);
    }

    @Test
    void displayPrintsTheIdOfEveryThread() throws Exception {
        List<String> lines = displayedLines(Examples.EX11);
        Set<String> ids = new HashSet<>();
        lines.stream().filter(l -> l.startsWith("Id: ")).forEach(ids::add);
        assertEquals(2, ids.size());
    }

    @Test
    void displayOffPrintsNothing() throws Exception {
        PrgState state = TestUtil.stateFor(Examples.EX1);
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        var out = new PrintStream(buffer, true, StandardCharsets.UTF_8);
        new Controller(repoFor(state), false, out).allStep();
        assertEquals("", buffer.toString(StandardCharsets.UTF_8));
    }

    @Test
    void logFileHasTheStateBeforeAndAfterEveryStep() throws Exception {
        PrgState state = run(Examples.EX1); // 5 steps: 2 states per step
        String log = Files.readString(dir.resolve("log.txt"));
        assertEquals(10, log.split("ExeStack:", -1).length - 1);
        assertTrue(log.startsWith("Id: " + state.getId()
                + "\nExeStack:\n(int v; (v = 2; print(v)))\nSymTable:\nOut:\nFileTable:\nHeap:\n\n"));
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
    void logFileShowsTheStatesOfBothThreads() throws Exception {
        PrgState main = TestUtil.stateFor(Examples.EX11);
        Repository repo = repoFor(main);
        new Controller(repo, false).allStep();
        PrgState child = repo.getPrgList().stream().filter(p -> p != main).findFirst().orElseThrow();
        String log = Files.readString(dir.resolve("log.txt"));

        assertTrue(log.contains("Id: " + main.getId() + "\n"));
        // the first state of the child, right after the fork
        assertTrue(log.contains("Id: " + child.getId() + "\nExeStack:\n"
                + "(wH(a, 30); (v = 32; (print(v); print(rH(a)))))\n"
                + "SymTable:\nv --> 10\na --> (1, int)\n"));
    }

    @Test
    void theLogOfTheSameProgramHasTheSameShapeEveryTime() throws Exception {
        // the ids differ from run to run, the rest of the log does not
        run(Examples.EX9);
        String first = Files.readString(dir.resolve("log.txt")).replaceAll("Id: \\d+", "Id: N");
        Files.delete(dir.resolve("log.txt"));
        run(Examples.EX9);
        assertEquals(first, Files.readString(dir.resolve("log.txt")).replaceAll("Id: \\d+", "Id: N"));
    }
}