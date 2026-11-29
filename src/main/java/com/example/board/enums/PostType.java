package com.example.board.enums;

public enum PostType {
    QUESTION("기술 질문"),
    KNOWLEDGE("지식 공유"),
    TROUBLESHOOTING("오류 해결"),
    DISCUSSION("자유 토론"),
    CAREER("취업 및 면접"),
    STUDY("스터디 모집");

    private final String label;

    PostType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
