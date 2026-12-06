package interpreter.model.stmt;

import static org.junit.jupiter.api.Assertions.*;

import interpreter.TestUtil;
import interpreter.exceptions.MyException;
import interpreter.model.PrgState;
import interpreter.model.exp.ValueExp;
import interpreter.model.exp.VarExp;
import interpreter.model.type.IntType;
import interpreter.model.type.RefType;
import interpreter.model.value.BoolValue;
import interpreter.model.value.IntValue;
import interpreter.model.value.StringValue;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class StatementsReturnNoThreadTest {
    @TempDir
    Path dir;

    private PrgState state;
    private ValueExp file;

    @BeforeEach
    void setUp() throws Exception {
        state = TestUtil.emptyState();
        new VarDeclStmt("x", new IntType()).execute(state);
        new VarDeclStmt("r", new RefType(new IntType())).execute(state);
        new NewStmt("r", new ValueExp(new IntValue(5))).execute(state);
        Path f = dir.resolve("numbers.in");
        Files.writeString(f, "7\n");
        file = new ValueExp(new StringValue(f.toString()));
    }

    @AfterEach
    void tearDown() throws Exception {
        TestUtil.closeFiles(state);
    }

    private void assertNoThread(IStmt statement) throws MyException {
        assertTrue(statement.execute(state).isEmpty(), statement + " must not create a thread");
    }

    @Test void compStmt() throws MyException { assertNoThread(new CompStmt(new NopStmt(), new NopStmt())); }
    @Test void varDeclStmt() throws MyException { assertNoThread(new VarDeclStmt("y", new IntType())); }
    @Test void assignStmt() throws MyException { assertNoThread(new AssignStmt("x", new ValueExp(new IntValue(1)))); }
    @Test void printStmt() throws MyException { assertNoThread(new PrintStmt(new VarExp("x"))); }
    @Test void nopStmt() throws MyException { assertNoThread(new NopStmt()); }

    @Test
    void ifStmt() throws MyException {
        assertNoThread(new IfStmt(new ValueExp(new BoolValue(true)), new NopStmt(), new NopStmt()));
    }

    @Test
    void whileStmt() throws MyException {
        assertNoThread(new WhileStmt(new ValueExp(new BoolValue(true)), new NopStmt()));
        assertNoThread(new WhileStmt(new ValueExp(new BoolValue(false)), new NopStmt()));
    }

    @Test void newStmt() throws MyException { assertNoThread(new NewStmt("r", new ValueExp(new IntValue(6)))); }
    @Test void writeHeapStmt() throws MyException { assertNoThread(new WriteHeapStmt("r", new ValueExp(new IntValue(6)))); }

    @Test
    void fileStatements() throws MyException {
        assertNoThread(new OpenRFileStmt(file));
        assertNoThread(new ReadFileStmt(file, "x"));
        assertNoThread(new CloseRFileStmt(file));
    }

    @Test
    void onlyForkCreatesAThread() throws MyException {
        assertTrue(new ForkStmt(new NopStmt()).execute(state).isPresent());
    }
}