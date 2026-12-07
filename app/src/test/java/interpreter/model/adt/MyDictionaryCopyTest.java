package interpreter.model.adt;

import static org.junit.jupiter.api.Assertions.*;

import interpreter.exceptions.ADTException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MyDictionaryCopyTest {
    private IDictionary<String, Integer> dict;

    @BeforeEach
    void setUp() {
        dict = new MyDictionary<>();
        dict.put("v", 1);
        dict.put("a", 2);
    }

    @Test
    void theCopyHasTheSameEntries() throws ADTException {
        IDictionary<String, Integer> copy = dict.copy();
        assertEquals(1, copy.lookup("v"));
        assertEquals(2, copy.lookup("a"));
        assertEquals(dict.toString(), copy.toString());
    }

    @Test
    void theCopyIsAnotherObject() {
        assertNotSame(dict, dict.copy());
    }

    @Test
    void aChangeInTheCopyIsNotSeenByTheOriginal() throws ADTException {
        IDictionary<String, Integer> copy = dict.copy();
        copy.update("v", 99);
        copy.put("new", 3);
        assertEquals(1, dict.lookup("v"));
        assertFalse(dict.isDefined("new"));
    }

    @Test
    void aChangeInTheOriginalIsNotSeenByTheCopy() throws ADTException {
        IDictionary<String, Integer> copy = dict.copy();
        dict.update("a", 77);
        dict.remove("v");
        assertEquals(2, copy.lookup("a"));
        assertTrue(copy.isDefined("v"));
    }

    @Test
    void aCopyOfAnEmptyDictionaryIsEmpty() {
        assertEquals("{}", new MyDictionary<String, Integer>().copy().toString());
    }
}