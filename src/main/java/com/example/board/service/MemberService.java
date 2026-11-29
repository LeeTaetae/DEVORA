package com.example.board.service;

import java.nio.charset.StandardCharsets;
import java.util.List;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Transactional;

import com.example.board.dto.AdminMemberUpdateRequest;
import com.example.board.dto.PasswordChangeRequest;
import com.example.board.dto.SignupRequest;
import com.example.board.entity.Member;
import com.example.board.entity.Role;
import com.example.board.repository.MemberRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class MemberService {

    private final MemberRepository memberRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public Long signup(SignupRequest request) {
        if (memberRepository.existsByUsername(request.getUsername())) {
            throw new MemberInputException("username", "이미 사용 중인 아이디입니다.");
        }
        if (memberRepository.existsByEmail(request.getEmail())) {
            throw new MemberInputException("email", "이미 사용 중인 이메일입니다.");
        }

        checkPasswordLength(request.getPassword(), "password");
        Member member = Member.builder()
                .username(request.getUsername())
                .password(passwordEncoder.encode(request.getPassword()))
                .name(request.getName())
                .email(request.getEmail())
                .role(Role.USER)
                .build();

        return memberRepository.save(member).getUserId();
    }

    @Transactional
    public void changePassword(Long memberId, PasswordChangeRequest request) {
        Member member = findById(memberId);
        checkPasswordLength(request.getNewPassword(), "newPassword");

        if (request.getCurrentPassword().getBytes(StandardCharsets.UTF_8).length > 72
                || !passwordEncoder.matches(request.getCurrentPassword(), member.getPassword())) {
            throw new MemberInputException("currentPassword", "현재 비밀번호가 일치하지 않습니다.");
        }

        member.changePassword(passwordEncoder.encode(request.getNewPassword()));
    }

    private void checkPasswordLength(String password, String field) {
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new MemberInputException(field, "비밀번호는 UTF-8 기준 72바이트 이하로 입력해주세요.");
        }
    }

    public List<Member> findAll() {
        return memberRepository.findAll();
    }

    public Member findById(Long id) {
        return memberRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "회원을 찾을 수 없습니다."));
    }

    @Transactional
    public void updateByAdmin(Long id, AdminMemberUpdateRequest request) {
        Member member = findById(id);
        if (memberRepository.existsByEmailAndUserIdNot(request.getEmail(), id)) {
            throw new MemberInputException("email", "이미 사용 중인 이메일입니다.");
        }
        member.updateProfile(request.getName(), request.getEmail());
    }

    @Transactional
    public void delete(Long id) {
        memberRepository.deleteById(id);
    }
}
