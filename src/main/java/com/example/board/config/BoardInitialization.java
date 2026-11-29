package com.example.board.config;

import com.example.board.entity.Category;
import com.example.board.repository.CategoryRepository;
import com.example.board.repository.MemberRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class BoardInitialization {
    @Bean
    ApplicationRunner initializeBoard(CategoryRepository categories, MemberRepository members,
                                      @Value("${DEVORA_ADMIN_LOGIN_ID:}") String adminLoginId) {
        return args -> {
            for (String name : List.of("Java", "Spring", "React", "Python", "Database")) {
                if (!categories.existsByCategoryName(name)) {
                    Category category = new Category();
                    category.setCategoryName(name);
                    categories.save(category);
                }
            }
            if (!adminLoginId.isBlank()) {
                var member = members.findByUsername(adminLoginId).orElseThrow(
                        () -> new IllegalStateException("DEVORA_ADMIN_LOGIN_ID에 등록된 회원이 없습니다."));
                member.grantAdmin();
                members.save(member);
            }
        };
    }
}
