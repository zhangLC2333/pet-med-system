package com.petmed.common;

public record ApiResponse<T>(int code, T data, String message) {

    public static <T> ApiResponse<T> success(T data) {
        return new ApiResponse<>(0, data, null);
    }

    public static ApiResponse<Object> error(String message) {
        return new ApiResponse<>(1, null, message);
    }
}
