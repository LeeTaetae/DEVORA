package com.example.board.dto;

import com.example.board.entity.Member;
import com.example.board.entity.Role;
import java.time.LocalDateTime;

public record MemberView(Long id, String loginId, String name, String email, Role role, LocalDateTime createdAt) {
    public static MemberView from(Member member) {
        return new MemberView(member.getUserId(), member.getLoginId(), member.getName(), member.getEmail(),
                member.getRole(), member.getCreatedAt());
    }
}
