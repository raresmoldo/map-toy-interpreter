package interpreter.model.stmt;

import interpreter.exceptions.MyException;
import interpreter.model.PrgState;
import java.util.Optional;

public interface IStmt {
    /** Applies the rule of the statement; returns the new thread, if the statement creates one. */
    Optional<PrgState> execute(PrgState state) throws MyException;
}