package com.example.board.dto;

import com.example.board.enums.PostType;
import java.time.LocalDateTime;

public record PostView(Long id, String title, String description, Long authorId, String authorName,
                       Long categoryId, String categoryName, PostType postType, int viewCount,
                       LocalDateTime createdAt, LocalDateTime updatedAt) {
    public boolean ownedBy(Long memberId) {
        return memberId != null && memberId.equals(authorId);
    }
}
