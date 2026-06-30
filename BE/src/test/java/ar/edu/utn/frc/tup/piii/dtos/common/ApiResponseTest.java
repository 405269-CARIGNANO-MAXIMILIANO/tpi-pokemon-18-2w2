package ar.edu.utn.frc.tup.piii.dtos.common;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ApiResponseTest {

    @Test
    void testOf() {
        ApiResponse<String> response = ApiResponse.of("hello");
        assertEquals("hello", response.getData());
        assertNotNull(response.getMeta());
        assertNotNull(response.getMeta().getTimestamp());
    }

    @Test
    void testAllArgsConstructor() {
        ApiResponse.Meta meta = new ApiResponse.Meta("2024-01-01T00:00:00Z");
        ApiResponse<Integer> response = new ApiResponse<>(42, meta);
        assertEquals(42, response.getData());
        assertEquals("2024-01-01T00:00:00Z", response.getMeta().getTimestamp());
    }

    @Test
    void testSetters() {
        ApiResponse<String> response = new ApiResponse<>("data", new ApiResponse.Meta("ts"));
        response.setData("newData");
        response.setMeta(new ApiResponse.Meta("newTs"));
        assertEquals("newData", response.getData());
        assertEquals("newTs", response.getMeta().getTimestamp());
    }

    @Test
    void testToString() {
        ApiResponse<String> response = ApiResponse.of("test");
        String s = response.toString();
        assertNotNull(s);
        assertTrue(s.contains("ApiResponse"));
    }

    @Test
    void testHashCode() {
        ApiResponse<String> r = ApiResponse.of("x");
        assertNotNull(r.hashCode());
    }

    @Test
    void testEqualsReflexive() {
        ApiResponse<String> r = ApiResponse.of("x");
        assertEquals(r, r);
    }

    @Test
    void testEqualsNull() {
        assertNotEquals(ApiResponse.of("x"), null);
    }

    @Test
    void testEqualsDifferentType() {
        assertNotEquals(ApiResponse.of("x"), "other");
    }

    @Test
    void testEqualsSymmetric() {
        ApiResponse.Meta meta = new ApiResponse.Meta("ts");
        ApiResponse<String> r1 = new ApiResponse<>("data", meta);
        ApiResponse<String> r2 = new ApiResponse<>("data", meta);
        assertEquals(r1, r2);
        assertEquals(r1.hashCode(), r2.hashCode());
    }

    @Test
    void testEqualsDifferentData() {
        ApiResponse.Meta meta = new ApiResponse.Meta("ts");
        ApiResponse<String> r1 = new ApiResponse<>("data1", meta);
        ApiResponse<String> r2 = new ApiResponse<>("data2", meta);
        assertNotEquals(r1, r2);
    }

    @Test
    void testEqualsDifferentMeta() {
        ApiResponse<String> r1 = new ApiResponse<>("data", new ApiResponse.Meta("ts1"));
        ApiResponse<String> r2 = new ApiResponse<>("data", new ApiResponse.Meta("ts2"));
        assertNotEquals(r1, r2);
    }

    @Test
    void testMetaToString() {
        ApiResponse.Meta meta = new ApiResponse.Meta("ts");
        String s = meta.toString();
        assertNotNull(s);
        assertTrue(s.contains("Meta"));
    }

    @Test
    void testMetaHashCode() {
        ApiResponse.Meta m1 = new ApiResponse.Meta("ts");
        ApiResponse.Meta m2 = new ApiResponse.Meta("ts");
        assertEquals(m1.hashCode(), m2.hashCode());
    }

    @Test
    void testMetaEqualsReflexive() {
        ApiResponse.Meta m = new ApiResponse.Meta("ts");
        assertEquals(m, m);
    }

    @Test
    void testMetaEqualsNull() {
        assertNotEquals(new ApiResponse.Meta("ts"), null);
    }

    @Test
    void testMetaEqualsDifferentType() {
        assertNotEquals(new ApiResponse.Meta("ts"), "other");
    }

    @Test
    void testMetaEqualsDifferentTimestamp() {
        assertNotEquals(new ApiResponse.Meta("ts1"), new ApiResponse.Meta("ts2"));
    }

    @Test
    void testMetaEqualsNullTimestamp() {
        ApiResponse.Meta m1 = new ApiResponse.Meta(null);
        ApiResponse.Meta m2 = new ApiResponse.Meta(null);
        assertEquals(m1, m2);
    }

    @Test
    void testMetaEqualsOneNull() {
        ApiResponse.Meta m1 = new ApiResponse.Meta("ts");
        ApiResponse.Meta m2 = new ApiResponse.Meta(null);
        assertNotEquals(m1, m2);
    }

    @Test
    void testMetaSetTimestamp() {
        ApiResponse.Meta m = new ApiResponse.Meta("ts");
        m.setTimestamp("new_ts");
        assertEquals("new_ts", m.getTimestamp());
    }
}
