package com.example.board.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.board.entity.Member;

public interface MemberRepository extends JpaRepository<Member, Long> {
    Optional<Member> findByEmail(String email); // 이메일로 사용자 정보 조회
    Optional<Member> findByUsername(String username);
    boolean existsByEmailAndUserIdNot(String email, Long userId);
    boolean existsByUsername(String username);
    boolean existsByEmail(String email);
}
