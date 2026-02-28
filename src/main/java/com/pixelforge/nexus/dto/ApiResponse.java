package com.pixelforge.nexus.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;

import java.time.Instant;
import java.util.Map;

@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ApiResponse<T> {
    private boolean success;
    private String message;
    private T data;
    private Instant timestamp = Instant.now();

    public static <T> ApiResponse<T> ok(T data) {
        var r = new ApiResponse<T>();
        r.success = true;
        r.data = data;
        return r;
    }

    public static <T> ApiResponse<T> ok(String message, T data) {
        var r = ok(data);
        r.message = message;
        return r;
    }

    public static ApiResponse<Void> ok(String message) {
        var r = new ApiResponse<Void>();
        r.success = true;
        r.message = message;
        return r;
    }

    public static ApiResponse<Map<String, String>> error(String message) {
        var r = new ApiResponse<Map<String, String>>();
        r.success = false;
        r.message = message;
        return r;
    }
}
