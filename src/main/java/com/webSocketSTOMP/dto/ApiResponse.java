package com.webSocketSTOMP.dto;


import com.webSocketSTOMP.exception.ErrorDto;

public class ApiResponse<T> {

    private boolean success;
    private String message;
    private T data;
    private ErrorDto error;

    public ApiResponse() {
    }

    public ApiResponse(boolean success, String message, T data, ErrorDto error) {
        this.success = success;
        this.message = message;
        this.data = data;
        this.error = error;
    }

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public T getData() {
        return data;
    }

    public void setData(T data) {
        this.data = data;
    }

    public ErrorDto getError() {
        return error;
    }

    public void setError(ErrorDto error) {
        this.error = error;
    }

    public static <T> ApiResponse<T> ok(T data, String msg) {
        ApiResponse<T> r = new ApiResponse<>();
        r.success = true; r.message = msg; r.data = data; return r;
    }
    public static <T> ApiResponse<T> fail(String msg) {
        ApiResponse<T> r = new ApiResponse<>();
        r.success = false; r.message = msg; return r;
    }
}
