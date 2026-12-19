package com.careerradar.common;

public record ApiResponse<T>(boolean success, T data, Error error) {

    public record Error(String code, String message, Object details) {}

    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(true, data, null);
    }

    public static ApiResponse<Void> fail(String code, String message, Object details) {
        return new ApiResponse<>(false, null, new Error(code, message, details));
    }
}
