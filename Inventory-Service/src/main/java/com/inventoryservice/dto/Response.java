package com.inventoryservice.dto;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

import com.fasterxml.jackson.annotation.JsonInclude;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class Response<T> {

    private int code;
    private ResponseStatus status;
    private String message;
    private T data;
    private String timestamp;

    public Response(ResponseStatus status, String message, T data) {
        this.code = status.getCode();
        this.status = status;
        this.message = message;
        this.data = data;
        this.timestamp = formatTimestamp(System.currentTimeMillis());
    }

    public Response(ResponseStatus status, String message) {
        this(status, message, null);
    }

    private String formatTimestamp(long millis) {
        return Instant.ofEpochMilli(millis)
                .atZone(ZoneId.systemDefault())
                .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }
}

