package com.example.tomatolive.exception;
import java.time.Instant;
import java.util.Map;


public class ErrorResponse {


    private Instant timestamp;
    private int status;
    private String code;
    private String message;
    private Map<String, String> details;

    public ErrorResponse(
            int status,
            String code,
            String message,
            Map<String, String> details) {

        this.timestamp = Instant.now();
        this.status = status;
        this.code = code;
        this.message = message;
        this.details = details;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public int getStatus() {
        return status;
    }

    public String getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }

    public Map<String, String> getDetails() {
        return details;
    }
}
