package ar.edu.utn.frc.tup.piii.dtos.common;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.Instant;

/**
 * Generic API response wrapper following the project response contract.
 */
@Data
@AllArgsConstructor
public class ApiResponse<T> {

    private T data;
    private Meta meta;

    public static <T> ApiResponse<T> of(T data) {
        return new ApiResponse<>(data, new Meta(Instant.now().toString()));
    }

    @Data
    @AllArgsConstructor
    public static class Meta {
        private String timestamp;
    }
}
