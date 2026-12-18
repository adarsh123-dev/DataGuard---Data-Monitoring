package com.dataguard.exception;

public class DataSourceNotFoundException extends RuntimeException {

    public DataSourceNotFoundException(String message) {
        super(message);
    }
}