package interpreter.repository;

import static org.junit.jupiter.api.Assertions.*;

import interpreter.TestUtil;
import interpreter.exceptions.MyException;
import interpreter.exceptions.RepositoryException;
import interpreter.model.PrgState;
import interpreter.model.stmt.NopStmt;
import interpreter.model.value.IntValue;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class RepositoryTest {
    @TempDir
    Path dir;

    private PrgState state;
    private Path log;
    private IRepository repo;

    @BeforeEach
    void setUp() {
        state = TestUtil.stateFor(new NopStmt());
        log = dir.resolve("log.txt");
        repo = new Repository(state, log.toString());
    }

    @Test
    void theRepositoryStartsWithTheMainProgramOnly() {
        assertEquals(List.of(state), repo.getPrgList());
    }

    @Test
    void getPrgListReturnsACopy() {
        List<PrgState> list = repo.getPrgList();
        list.add(TestUtil.stateFor(new NopStmt()));
        assertEquals(1, repo.getPrgList().size());
    }

    @Test
    void setPrgListReplacesTheListWithACopy() {
        PrgState other = TestUtil.stateFor(new NopStmt());
        List<PrgState> list = new ArrayList<>(List.of(state, other));
        repo.setPrgList(list);
        list.clear(); // the repository must not be affected
        assertEquals(List.of(state, other), repo.getPrgList());
    }

    @Test
    void logWritesTheStateItReceives() throws Exception {
        PrgState other = TestUtil.stateFor(new NopStmt());
        repo.logPrgStateExec(other);
        assertEquals(other.toLogString() + "\n", Files.readString(log));
    }

    @Test
    void logAppendsToTheExistingFile() throws Exception {
        repo.logPrgStateExec(state);
        state.getOut().add(new IntValue(1));
        repo.logPrgStateExec(state);
        String content = Files.readString(log);
        assertEquals(2, content.split("ExeStack:", -1).length - 1);
        assertTrue(content.contains("Out:\n1\n"));
    }

    @Test
    void theLogShowsWhichThreadEachStateBelongsTo() throws Exception {
        PrgState other = TestUtil.stateFor(new NopStmt());
        repo.logPrgStateExec(state);
        repo.logPrgStateExec(other);
        String content = Files.readString(log);
        assertTrue(content.contains("Id: " + state.getId() + "\n"));
        assertTrue(content.contains("Id: " + other.getId() + "\n"));
    }

    @Test
    void anUnwritableLogFileThrowsARepositoryException() {
        // a folder cannot be opened as a file
        IRepository bad = new Repository(state, dir.toString());
        var ex = assertThrows(RepositoryException.class, () -> bad.logPrgStateExec(state));
        assertTrue(ex.getMessage().startsWith("cannot write the log file"));
    }

    @Test
    void repositoryExceptionIsAMyException() {
        assertTrue(MyException.class.isAssignableFrom(RepositoryException.class));
    }
}