package interpreter.model.stmt;

import interpreter.exceptions.MyException;
import interpreter.exceptions.StatementException;
import interpreter.model.PrgState;
import interpreter.model.exp.IExp;
import interpreter.model.value.BoolValue;

public record WhileStmt(IExp cond, IStmt body) implements IStmt { // S13
    @Override
    public PrgState execute(PrgState state) throws MyException {
        if (!(cond.eval(state.getSymTable(), state.getHeap()) instanceof BoolValue(boolean c)))
            throw new StatementException("condition " + cond + " is not a boolean");
        if (c) {
            state.getExeStack().push(this); // the loop comes back after the body...
            state.getExeStack().push(body); // ...which is on top, so it runs first
        }
        return state;
    }

    @Override public String toString() { return "(while (" + cond + ") " + body + ")"; }
}