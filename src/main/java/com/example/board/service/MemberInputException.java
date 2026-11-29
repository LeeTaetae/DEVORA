package com.example.board.service;

public class MemberInputException extends IllegalArgumentException {
    private final String field;

    public MemberInputException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String getField() {
        return field;
    }
}
