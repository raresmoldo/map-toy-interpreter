package interpreter.model.stmt;

import static org.junit.jupiter.api.Assertions.*;

import interpreter.TestUtil;
import interpreter.exceptions.ExpressionException;
import interpreter.exceptions.MyException;
import interpreter.exceptions.StatementException;
import interpreter.model.PrgState;
import interpreter.model.exp.ValueExp;
import interpreter.model.exp.VarExp;
import interpreter.model.type.IntType;
import interpreter.model.type.RefType;
import interpreter.model.value.BoolValue;
import interpreter.model.value.IntValue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class WriteHeapStmtTest {
    private PrgState state;

    @BeforeEach
    void setUp() throws MyException {
        state = TestUtil.emptyState();
        new VarDeclStmt("v", new RefType(new IntType())).execute(state);
        new NewStmt("v", new ValueExp(new IntValue(20))).execute(state); // v -> (1, int), 1 -> 20
    }

    @Test
    void changesTheHeapLocationTheVariableRefersTo() throws MyException {
        new WriteHeapStmt("v", new ValueExp(new IntValue(30))).execute(state);
        assertEquals(new IntValue(30), state.getHeap().get(1));
    }

    @Test
    void doesNotChangeTheVariableItself() throws MyException {
        var before = state.getSymTable().lookup("v");
        new WriteHeapStmt("v", new ValueExp(new IntValue(30))).execute(state);
        assertEquals(before, state.getSymTable().lookup("v"));
    }

    @Test
    void theNewValueCanBeComputedFromTheHeap() throws MyException {
        new WriteHeapStmt("v", new interpreter.model.exp.ArithExp(
                interpreter.model.exp.ArithOp.ADD,
                new interpreter.model.exp.ReadHeapExp(new VarExp("v")),
                new ValueExp(new IntValue(5)))).execute(state);
        assertEquals(new IntValue(25), state.getHeap().get(1));
    }

    @Test
    void variableNotDeclaredThrows() {
        var ex = assertThrows(StatementException.class,
                () -> new WriteHeapStmt("x", new ValueExp(new IntValue(1))).execute(state));
        assertEquals("wH: x is not declared", ex.getMessage());
    }

    @Test
    void variableThatIsNotAReferenceThrows() throws MyException {
        new VarDeclStmt("n", new IntType()).execute(state);
        var ex = assertThrows(StatementException.class,
                () -> new WriteHeapStmt("n", new ValueExp(new IntValue(1))).execute(state));
        assertEquals("wH: n is not a reference", ex.getMessage());
    }

    @Test
    void addressNotInTheHeapThrows() throws MyException {
        new VarDeclStmt("w", new RefType(new IntType())).execute(state); // (0, int): null
        var ex = assertThrows(StatementException.class,
                () -> new WriteHeapStmt("w", new ValueExp(new IntValue(1))).execute(state));
        assertEquals("wH: address 0 is not in the heap", ex.getMessage());
    }

    @Test
    void valueOfTheWrongTypeThrowsAndKeepsTheOldValue() throws MyException {
        assertThrows(StatementException.class,
                () -> new WriteHeapStmt("v", new ValueExp(new BoolValue(true))).execute(state));
        assertEquals(new IntValue(20), state.getHeap().get(1));
    }

    @Test
    void errorInTheExpressionIsPropagated() {
        assertThrows(ExpressionException.class,
                () -> new WriteHeapStmt("v", new VarExp("undefined")).execute(state));
    }

    @Test
    void toStringShowsTheVariableAndTheExpression() {
        assertEquals("wH(v, 30)", new WriteHeapStmt("v", new ValueExp(new IntValue(30))).toString());
    }
}