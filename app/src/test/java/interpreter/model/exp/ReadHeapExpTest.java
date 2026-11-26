package interpreter.model.exp;

import static org.junit.jupiter.api.Assertions.*;

import interpreter.exceptions.ExpressionException;
import interpreter.exceptions.MyException;
import interpreter.model.adt.IDictionary;
import interpreter.model.adt.IHeap;
import interpreter.model.adt.MyDictionary;
import interpreter.model.adt.MyHeap;
import interpreter.model.type.IntType;
import interpreter.model.type.RefType;
import interpreter.model.value.IValue;
import interpreter.model.value.IntValue;
import interpreter.model.value.RefValue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ReadHeapExpTest {
    private IDictionary<String, IValue> symTable;
    private IHeap heap;

    @BeforeEach
    void setUp() {
        symTable = new MyDictionary<>();
        heap = new MyHeap();
    }

    @Test
    void readsTheValueAtTheAddressOfAReference() throws MyException {
        int a = heap.allocate(new IntValue(20));
        symTable.put("v", new RefValue(a, new IntType()));
        assertEquals(new IntValue(20), new ReadHeapExp(new VarExp("v")).eval(symTable, heap));
    }

    @Test
    void canBeNestedThroughAReferenceToAReference() throws MyException {
        int inner = heap.allocate(new IntValue(20));
        int outer = heap.allocate(new RefValue(inner, new IntType()));
        symTable.put("a", new RefValue(outer, new RefType(new IntType())));
        IExp e = new ReadHeapExp(new ReadHeapExp(new VarExp("a")));
        assertEquals(new IntValue(20), e.eval(symTable, heap));
    }

    @Test
    void anExpressionThatIsNotAReferenceThrows() {
        IExp e = new ReadHeapExp(new ValueExp(new IntValue(1)));
        var ex = assertThrows(ExpressionException.class, () -> e.eval(symTable, heap));
        assertEquals("rH: 1 is not a reference", ex.getMessage());
    }

    @Test
    void anAddressThatIsNotInTheHeapThrows() {
        symTable.put("v", new RefValue(5, new IntType()));
        var ex = assertThrows(ExpressionException.class,
                () -> new ReadHeapExp(new VarExp("v")).eval(symTable, heap));
        assertEquals("rH: address 5 is not in the heap", ex.getMessage());
    }

    @Test
    void theNullReferenceThrows() {
        symTable.put("v", new RefType(new IntType()).defaultValue()); // (0, int)
        assertThrows(ExpressionException.class,
                () -> new ReadHeapExp(new VarExp("v")).eval(symTable, heap));
    }

    @Test
    void readingDoesNotChangeTheHeap() throws MyException {
        int a = heap.allocate(new IntValue(20));
        symTable.put("v", new RefValue(a, new IntType()));
        new ReadHeapExp(new VarExp("v")).eval(symTable, heap);
        assertEquals("{1 -> 20}", heap.toString());
    }

    @Test
    void toStringShowsTheNestedExpression() {
        assertEquals("rH(rH(a))", new ReadHeapExp(new ReadHeapExp(new VarExp("a"))).toString());
    }
}