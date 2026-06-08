package ar.edu.utn.frc.tup.piii.cache;

import ar.edu.utn.frc.tup.piii.dtos.external.PokemonTcgApiResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.external.PokemonTcgCardDto;
import ar.edu.utn.frc.tup.piii.dtos.external.SetData;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;

@Slf4j
@Component
class PokemonTCGApiCaller {

    private static final String BASE_URL = "https://api.pokemontcg.io/v2";

    private final RestClient restClient;

    PokemonTCGApiCaller(@Value("${pokemontcg.api.key:}") String apiKey) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(Duration.ofSeconds(10));

        this.restClient = RestClient.builder()
                .baseUrl(BASE_URL)
                .requestFactory(factory)
                .defaultHeader("X-Api-Key", apiKey)
                .build();
    }

    @Retryable(
            retryFor = RestClientException.class,
            noRetryFor = HttpClientErrorException.class,
            maxAttempts = 3,
            backoff = @Backoff(delay = 1000, multiplier = 2, random = true, maxDelay = 8000)
    )
    PokemonTcgCardDto fetchCardById(String cardId) {
        var response = restClient.get()
                .uri("/cards/{id}", cardId)
                .retrieve()
                .toEntity(SingleCardResponse.class);
        String etag = response.getHeaders().getETag();
        log.info("[ETag probe] card={} etag={} cache-control={}",
                cardId, etag, response.getHeaders().getCacheControl());
        return response.getBody() != null ? response.getBody().data() : null;
    }

    @Retryable(
            retryFor = RestClientException.class,
            noRetryFor = HttpClientErrorException.class,
            maxAttempts = 3,
            backoff = @Backoff(delay = 1000, multiplier = 2, random = true, maxDelay = 8000)
    )
    List<PokemonTcgCardDto> fetchCards(String query) {
        var response = restClient.get()
                .uri(uri -> uri.path("/cards").queryParam("q", query).build())
                .retrieve()
                .body(PokemonTcgApiResponseDto.class);
        return response != null && response.data() != null ? response.data() : List.of();
    }

    @Retryable(
            retryFor = RestClientException.class,
            noRetryFor = HttpClientErrorException.class,
            maxAttempts = 3,
            backoff = @Backoff(delay = 1000, multiplier = 2, random = true, maxDelay = 8000)
    )
    SetData fetchSetById(String setCode) {
        var response = restClient.get()
                .uri("/sets/{id}", setCode)
                .retrieve()
                .body(SetApiResponse.class);
        return response != null ? response.data() : null;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record SingleCardResponse(PokemonTcgCardDto data) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record SetApiResponse(SetData data) {}
}
