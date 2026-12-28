package com.pingwatch.exception;

public class ApiError extends RuntimeException {
    public final int status;

    public ApiError(int status, String message) {
        super(message);
        this.status = status;
    }

    public static ApiError missing() { return new ApiError(404, "Not found"); }
    public static ApiError bad(String msg) { return new ApiError(400, msg); }
    public static ApiError conflict(String msg) { return new ApiError(409, msg); }
}
