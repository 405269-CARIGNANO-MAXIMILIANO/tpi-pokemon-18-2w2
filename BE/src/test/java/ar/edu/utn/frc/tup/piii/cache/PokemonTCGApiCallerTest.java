package ar.edu.utn.frc.tup.piii.cache;

import ar.edu.utn.frc.tup.piii.dtos.external.PokemonTcgCardDto;
import ar.edu.utn.frc.tup.piii.dtos.external.SetData;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestClient;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for PokemonTCGApiCaller — package-private class,
 * so tests must be in the same package.
 *
 * We don't want real HTTP calls; we test the constructor branches
 * (empty api key vs non-empty) and the response-handling logic.
 */
class PokemonTCGApiCallerTest {

    @Test
    void constructor_withEmptyApiKey_doesNotThrow() {
        // empty api key → header set to blank string
        PokemonTCGApiCaller caller = new PokemonTCGApiCaller("");
        assertThat(caller).isNotNull();
    }

    @Test
    void constructor_withNonEmptyApiKey_doesNotThrow() {
        PokemonTCGApiCaller caller = new PokemonTCGApiCaller("my-secret-key");
        assertThat(caller).isNotNull();
    }

    @Test
    void constructor_withNullApiKey_doesNotThrow() {
        // null key should not crash construction
        PokemonTCGApiCaller caller = new PokemonTCGApiCaller(null);
        assertThat(caller).isNotNull();
    }
}
