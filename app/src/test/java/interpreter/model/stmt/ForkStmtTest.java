package interpreter.model.stmt;

import static org.junit.jupiter.api.Assertions.*;

import interpreter.exceptions.MyException;
import interpreter.model.PrgState;
import interpreter.model.exp.ValueExp;
import interpreter.model.type.IntType;
import interpreter.model.type.RefType;
import interpreter.model.value.IntValue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ForkStmtTest {
    private PrgState parent;
    private final IStmt body = new AssignStmt("v", new ValueExp(new IntValue(32)));

    @BeforeEach
    void setUp() throws MyException {
        parent = PrgState.of(new NopStmt());
        new VarDeclStmt("v", new IntType()).execute(parent);
    }

    @Test
    void forkCreatesAChildWithACopyOfTheSymTableAndTheSharedStructures() throws MyException {
        PrgState child = new ForkStmt(body).execute(parent).orElseThrow();
        assertNotEquals(parent.getId(), child.getId());
        assertSame(parent.getHeap(), child.getHeap());               // shared
        assertSame(parent.getOut(), child.getOut());                 // shared
        assertSame(parent.getFileTable(), child.getFileTable());     // shared
        assertNotSame(parent.getSymTable(), child.getSymTable());    // a copy

        child.oneStep(); // v = 32 in the child
        assertEquals(new IntValue(32), child.getSymTable().lookup("v"));
        assertEquals(new IntValue(0), parent.getSymTable().lookup("v"));
    }

    @Test
    void theChildStartsWithACopyOfTheValuesOfTheParent() throws MyException {
        parent.getSymTable().update("v", new IntValue(10));
        PrgState child = new ForkStmt(body).execute(parent).orElseThrow();
        assertEquals(new IntValue(10), child.getSymTable().lookup("v"));
    }

    @Test
    void aChangeInTheParentIsNotSeenByTheChild() throws MyException {
        PrgState child = new ForkStmt(body).execute(parent).orElseThrow();
        parent.getSymTable().update("v", new IntValue(5));
        assertEquals(new IntValue(0), child.getSymTable().lookup("v"));
    }

    @Test
    void theChildRunsTheBodyOnItsOwnStack() throws MyException {
        PrgState child = new ForkStmt(body).execute(parent).orElseThrow();
        assertEquals("{" + body + "}", child.getExeStack().toString());
        assertNotSame(parent.getExeStack(), child.getExeStack());
    }

    @Test
    void theBodyIsNotExecutedByTheFork() throws MyException {
        new ForkStmt(body).execute(parent);
        assertEquals(new IntValue(0), parent.getSymTable().lookup("v"));
    }

    @Test
    void theStackOfTheParentIsNotChanged() throws MyException {
        String before = parent.getExeStack().toString();
        new ForkStmt(body).execute(parent);
        assertEquals(before, parent.getExeStack().toString());
    }

    @Test
    void theHeapIsReallySharedBetweenTheThreads() throws MyException {
        PrgState child = new ForkStmt(body).execute(parent).orElseThrow();
        int address = child.getHeap().allocate(new IntValue(7));
        assertTrue(parent.getHeap().isDefined(address));
    }

    @Test
    void everyForkCreatesAnotherThread() throws MyException {
        PrgState first = new ForkStmt(body).execute(parent).orElseThrow();
        PrgState second = new ForkStmt(body).execute(parent).orElseThrow();
        assertNotEquals(first.getId(), second.getId());
    }

    @Test
    void aForkInsideAForkCreatesAGrandchild() throws MyException {
        PrgState child = new ForkStmt(new ForkStmt(body)).execute(parent).orElseThrow();
        PrgState grandchild = child.oneStep().orElseThrow();
        assertNotEquals(child.getId(), grandchild.getId());
        assertSame(parent.getHeap(), grandchild.getHeap());
    }

    @Test
    void theNullReferenceOfAForkedVariableIsCopiedToo() throws MyException {
        new VarDeclStmt("r", new RefType(new IntType())).execute(parent);
        PrgState child = new ForkStmt(body).execute(parent).orElseThrow();
        assertEquals(parent.getSymTable().lookup("r"), child.getSymTable().lookup("r"));
    }

    @Test
    void toStringShowsTheBody() {
        assertEquals("fork(nop)", new ForkStmt(new NopStmt()).toString());
    }
}