package interpreter.model.stmt;

import static org.junit.jupiter.api.Assertions.*;

import interpreter.TestUtil;
import interpreter.controller.Controller;
import interpreter.exceptions.MyException;
import interpreter.exceptions.StatementException;
import interpreter.model.PrgState;
import interpreter.model.exp.ArithExp;
import interpreter.model.exp.ArithOp;
import interpreter.model.exp.RelOp;
import interpreter.model.exp.RelationalExp;
import interpreter.model.exp.ValueExp;
import interpreter.model.exp.VarExp;
import interpreter.model.type.IntType;
import interpreter.model.value.BoolValue;
import interpreter.model.value.IntValue;
import interpreter.repository.Repository;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class WhileStmtTest {
    @TempDir
    Path dir;

    private PrgState state;

    @BeforeEach
    void setUp() {
        state = TestUtil.emptyState();
    }

    // int v; v = n; (while (v > 0) (print(v); v = v - 1))
    private PrgState countDownFrom(int n) throws MyException {
        IStmt loop = new WhileStmt(
                new RelationalExp(RelOp.GT, new VarExp("v"), new ValueExp(new IntValue(0))),
                new CompStmt(new PrintStmt(new VarExp("v")),
                        new AssignStmt("v", new ArithExp(ArithOp.SUB, new VarExp("v"),
                                new ValueExp(new IntValue(1))))));
        PrgState s = PrgState.of(new CompStmt(new VarDeclStmt("v", new IntType()),
                new CompStmt(new AssignStmt("v", new ValueExp(new IntValue(n))), loop)));
        new Controller(new Repository(s, dir.resolve("log.txt").toString()), false).allStep();
        return s;
    }

    @Test
    void aFalseConditionDoesNothing() throws MyException {
        new WhileStmt(new ValueExp(new BoolValue(false)), new NopStmt()).execute(state);
        assertTrue(state.getExeStack().isEmpty());
    }

    @Test
    void aTrueConditionPushesTheLoopAndThenTheBodyOnTop() throws MyException {
        IStmt body = new PrintStmt(new ValueExp(new IntValue(1)));
        WhileStmt loop = new WhileStmt(new ValueExp(new BoolValue(true)), body);
        loop.execute(state);
        assertSame(body, state.getExeStack().pop());  // the body runs first
        assertSame(loop, state.getExeStack().pop());  // then the loop comes back
        assertTrue(state.getExeStack().isEmpty());
    }

    @Test
    void nonBooleanConditionThrows() {
        var loop = new WhileStmt(new ValueExp(new IntValue(1)), new NopStmt());
        var ex = assertThrows(StatementException.class, () -> loop.execute(state));
        assertEquals("condition 1 is not a boolean", ex.getMessage());
    }

    @Test
    void theLoopRunsZeroTimes() throws MyException {
        PrgState s = countDownFrom(0);
        assertEquals(0, s.getOut().size());
        assertEquals(new IntValue(0), s.getSymTable().lookup("v"));
    }

    @Test
    void theLoopRunsOnce() throws MyException {
        PrgState s = countDownFrom(1);
        assertEquals("{1}", s.getOut().toString());
        assertEquals(new IntValue(0), s.getSymTable().lookup("v"));
    }

    @Test
    void theLoopRunsSeveralTimes() throws MyException {
        PrgState s = countDownFrom(4);
        assertEquals("{4, 3, 2, 1}", s.getOut().toString());
        assertEquals(new IntValue(0), s.getSymTable().lookup("v"));
    }

    @Test
    void toStringShowsTheConditionAndTheBody() {
        var loop = new WhileStmt(new ValueExp(new BoolValue(true)), new NopStmt());
        assertEquals("(while (true) nop)", loop.toString());
    }
}