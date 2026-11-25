package interpreter.model.type;

import static org.junit.jupiter.api.Assertions.*;

import interpreter.model.value.BoolValue;
import interpreter.model.value.IntValue;
import interpreter.model.value.StringValue;
import org.junit.jupiter.api.Test;
import interpreter.model.value.RefValue;

class TypeTest {
    @Test
    void defaultValueOfIntIsZero() {
        assertEquals(new IntValue(0), new IntType().defaultValue());
    }

    @Test
    void defaultValueOfBoolIsFalse() {
        assertEquals(new BoolValue(false), new BoolType().defaultValue());
    }

    @Test
    void intAndBoolTypesAreDifferent() {
        assertNotEquals(new IntType(), new BoolType());
    }

    @Test
    void sameTypesAreEqual() {
        assertEquals(new IntType(), new IntType());
    }

    @Test
    void toStringUsesLanguageKeywords() {
        assertEquals("int", new IntType().toString());
        assertEquals("bool", new BoolType().toString());
    }
    @Test
    void defaultValueOfStringIsTheEmptyString() {
        assertEquals(new StringValue(""), new StringType().defaultValue());
    }

    @Test
    void stringTypeIsDifferentFromIntAndBool() {
        assertNotEquals(new StringType(), new IntType());
        assertNotEquals(new StringType(), new BoolType());
    }

    @Test
    void stringTypeToStringIsTheKeyword() {
        assertEquals("string", new StringType().toString());
    }
    @Test
    void refValueHasARefTypeOfItsLocationType() {
        assertEquals(new RefType(new IntType()), new RefValue(1, new IntType()).getType());
        assertEquals(new RefType(new RefType(new IntType())),
                new RefValue(2, new RefType(new IntType())).getType());
    }

    @Test
    void refValuesWithTheSameAddressAndLocationTypeAreEqual() {
        assertEquals(new RefValue(1, new IntType()), new RefValue(1, new IntType()));
        assertNotEquals(new RefValue(1, new IntType()), new RefValue(2, new IntType()));
        assertNotEquals(new RefValue(1, new IntType()), new RefValue(1, new BoolType()));
    }

    @Test
    void refValueToStringShowsTheAddressAndTheLocationType() {
        assertEquals("(1, int)", new RefValue(1, new IntType()).toString());
        assertEquals("(2, Ref(int))", new RefValue(2, new RefType(new IntType())).toString());
    }
}
