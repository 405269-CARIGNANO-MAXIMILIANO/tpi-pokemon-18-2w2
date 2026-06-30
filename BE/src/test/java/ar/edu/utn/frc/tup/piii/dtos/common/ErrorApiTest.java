package ar.edu.utn.frc.tup.piii.dtos.common;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ErrorApiTest {

    private ErrorApi buildDefault() {
        return ErrorApi.builder()
                .timestamp("2024-01-01T00:00:00Z")
                .status(400)
                .error("Bad Request")
                .message("Invalid input")
                .build();
    }

    @Test
    void testNoArgsConstructorAndSetters() {
        ErrorApi e = new ErrorApi();
        e.setTimestamp("ts");
        e.setStatus(500);
        e.setError("Internal Server Error");
        e.setMessage("Something went wrong");

        assertEquals("ts", e.getTimestamp());
        assertEquals(500, e.getStatus());
        assertEquals("Internal Server Error", e.getError());
        assertEquals("Something went wrong", e.getMessage());
    }

    @Test
    void testAllArgsConstructor() {
        ErrorApi e = new ErrorApi("ts", 404, "Not Found", "Resource not found");
        assertEquals(404, e.getStatus());
        assertEquals("Not Found", e.getError());
    }

    @Test
    void testBuilder() {
        ErrorApi e = buildDefault();
        assertNotNull(e);
        assertEquals(400, e.getStatus());
        assertEquals("Bad Request", e.getError());
    }

    @Test
    void testToString() {
        String s = buildDefault().toString();
        assertNotNull(s);
        assertTrue(s.contains("ErrorApi"));
    }

    @Test
    void testHashCode() {
        assertNotNull(buildDefault().hashCode());
        assertNotNull(new ErrorApi().hashCode());
    }

    @Test
    void testEqualsReflexive() {
        ErrorApi e = buildDefault();
        assertEquals(e, e);
    }

    @Test
    void testEqualsNull() {
        assertNotEquals(buildDefault(), null);
    }

    @Test
    void testEqualsDifferentType() {
        assertNotEquals(buildDefault(), "other");
    }

    @Test
    void testEqualsSymmetric() {
        ErrorApi e1 = new ErrorApi("ts", 400, "Bad Request", "msg");
        ErrorApi e2 = new ErrorApi("ts", 400, "Bad Request", "msg");
        assertEquals(e1, e2);
        assertEquals(e1.hashCode(), e2.hashCode());
    }

    @Test
    void testEqualsDifferentFields() {
        ErrorApi base = new ErrorApi("ts", 400, "Bad Request", "msg");

        assertNotEquals(base, new ErrorApi("other_ts", 400, "Bad Request", "msg"));
        assertNotEquals(base, new ErrorApi("ts", 500, "Bad Request", "msg"));
        assertNotEquals(base, new ErrorApi("ts", 400, "Server Error", "msg"));
        assertNotEquals(base, new ErrorApi("ts", 400, "Bad Request", "other msg"));
    }

    @Test
    void testEqualsNullFields() {
        assertEquals(new ErrorApi(), new ErrorApi());
    }

    @Test
    void testEqualsOneNullOneNot() {
        ErrorApi e1 = new ErrorApi();
        e1.setTimestamp("ts");
        ErrorApi e2 = new ErrorApi();
        assertNotEquals(e1, e2);
    }
}
