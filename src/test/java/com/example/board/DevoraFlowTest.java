package com.example.board;

import com.example.board.entity.Member;
import com.example.board.entity.Post;
import com.example.board.entity.PostImage;
import com.example.board.enums.PostType;
import com.example.board.entity.PostLike;
import com.example.board.repository.CategoryRepository;
import com.example.board.repository.MemberRepository;
import com.example.board.repository.PostRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "spring.datasource.url=jdbc:h2:mem:devoraFlow;MODE=MySQL")
@AutoConfigureMockMvc
class DevoraFlowTest {
    private static final String PASSWORD = "devora-test-password";

    @LocalServerPort private int port;
    @Autowired private MockMvc mvc;
    @Autowired private MemberRepository members;
    @Autowired private CategoryRepository categories;
    @Autowired private PostRepository posts;
    @Autowired private EntityManager em;
    @Autowired private TransactionTemplate transactions;

    @Test
    void memberCanRegisterLogInChangePasswordAndLogOut() throws Exception {
        mvc.perform(get("/signup")).andExpect(status().isOk())
                .andExpect(content().string(containsString("name=\"_csrf\"")));
        mvc.perform(post("/signup").with(csrf()).param("username", "keep-this-id").param("email", "invalid"))
                .andExpect(status().isOk()).andExpect(content().string(containsString("keep-this-id")))
                .andExpect(content().string(containsString("이메일 형식이 올바르지 않습니다.")));

        Member member = signup("memberFlow");
        assertThat(member.getPassword()).startsWith("$2").isNotEqualTo(PASSWORD);
        MockHttpSession session = login(member.getEmail(), PASSWORD);
        mvc.perform(get("/members/me").session(session)).andExpect(status().isOk())
                .andExpect(content().string(containsString(member.getEmail())));

        mvc.perform(post("/members/password").session(session).with(csrf())
                        .param("currentPassword", PASSWORD).param("newPassword", "new-password")
                        .param("confirmPassword", "mismatch"))
                .andExpect(status().isOk()).andExpect(content().string(containsString("새 비밀번호가 일치하지 않습니다.")))
                .andExpect(content().string(not(containsString(PASSWORD))));
        mvc.perform(post("/members/password").session(session).with(csrf())
                        .param("currentPassword", PASSWORD).param("newPassword", "new-password")
                        .param("confirmPassword", "new-password"))
                .andExpect(redirectedUrl("/login?passwordChanged"));
        assertThat(session.isInvalid()).isTrue();
        mvc.perform(post("/login").with(csrf()).param("username", member.getEmail()).param("password", PASSWORD))
                .andExpect(redirectedUrl("/login?error"));
        MockHttpSession newSession = login(member.getEmail(), "new-password");
        mvc.perform(post("/logout").session(newSession).with(csrf())).andExpect(redirectedUrl("/login"));
        assertThat(newSession.isInvalid()).isTrue();
    }

    @Test
    void postCrudValidatesInputAndEnforcesOwnership() throws Exception {
        Member writer = signup("writerFlow");
        MockHttpSession owner = login(writer.getEmail(), PASSWORD);
        MockHttpSession other = login(signup("readerFlow").getEmail(), PASSWORD);
        long category = categories.findAll().get(0).getId();

        mvc.perform(get("/")).andExpect(status().isOk());
        mvc.perform(get("/posts/new")).andExpect(redirectedUrl("/login"));
        mvc.perform(get("/posts/new").session(owner)).andExpect(status().isOk());
        mvc.perform(post("/posts").session(owner)).andExpect(status().isForbidden());
        mvc.perform(post("/posts").session(owner).with(csrf()).param("title", " ").param("description", " ")
                        .param("categoryId", Long.toString(category)).param("postType", "QUESTION"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("제목을 입력해주세요.")))
                .andExpect(content().string(containsString("내용을 입력해주세요.")));
        assertThat(posts.findAll()).noneMatch(post -> post.getTitle().isBlank());

        String path = createPost(owner, category, "검색 대상 100%");
        mvc.perform(get("/posts").param("categoryId", Long.toString(category))
                        .param("type", "QUESTION").param("q", "100%"))
                .andExpect(status().isOk()).andExpect(content().string(containsString("검색 대상 100%")));
        mvc.perform(get("/posts").param("type", "STUDY").param("q", "100%"))
                .andExpect(status().isOk()).andExpect(content().string(not(containsString("검색 대상 100%"))));
        mvc.perform(get(path)).andExpect(status().isOk()).andExpect(content().string(containsString("조회 1")));
        mvc.perform(get(path).session(owner)).andExpect(status().isOk())
                .andExpect(content().string(containsString("조회 2")))
                .andExpect(content().string(containsString(writer.getName())));
        mvc.perform(get(path + "/edit").session(other)).andExpect(status().isForbidden());
        mvc.perform(post(path + "/edit").session(other).with(csrf()).param("title", " "))
                .andExpect(status().isForbidden());
        mvc.perform(post(path + "/edit").session(other).with(csrf()).param("title", "다른 사람의 수정")
                        .param("description", "내용").param("categoryId", Long.toString(category)).param("postType", "STUDY"))
                .andExpect(status().isForbidden());
        mvc.perform(post(path + "/delete").session(other).with(csrf())).andExpect(status().isForbidden());

        mvc.perform(get(path + "/edit").session(owner)).andExpect(status().isOk())
                .andExpect(content().string(containsString("검색 대상 100%")));
        mvc.perform(post(path + "/edit").session(owner).with(csrf()).param("title", "수정한 제목")
                        .param("description", "수정한 내용").param("categoryId", Long.toString(category)).param("postType", "STUDY"))
                .andExpect(redirectedUrl(path));
        mvc.perform(get(path).session(owner)).andExpect(status().isOk())
                .andExpect(content().string(containsString("수정한 제목")));
        mvc.perform(get(path + "/delete").session(owner)).andExpect(status().isOk());
        mvc.perform(post(path + "/delete").session(owner).with(csrf())).andExpect(redirectedUrl("/posts"));
        mvc.perform(get(path)).andExpect(status().isNotFound());
    }

    @Test
    void adminCanManageMembersAndDeleteTheirDependentRows() throws Exception {
        Member target = signup("targetFlow");
        MockHttpSession targetSession = login(target.getEmail(), PASSWORD);
        mvc.perform(get("/admin/members").session(targetSession)).andExpect(status().isForbidden());

        Member admin = signup("adminFlow");
        admin.grantAdmin();
        members.save(admin);
        MockHttpSession adminSession = login(admin.getEmail(), PASSWORD);
        String memberPath = "/admin/members/" + target.getUserId();
        mvc.perform(get("/admin/members").session(adminSession)).andExpect(status().isOk())
                .andExpect(content().string(containsString(target.getEmail())))
                .andExpect(content().string(not(containsString(target.getPassword()))));
        mvc.perform(get(memberPath).session(adminSession)).andExpect(status().isOk());
        mvc.perform(get(memberPath + "/edit").session(adminSession)).andExpect(status().isOk());
        mvc.perform(post(memberPath + "/edit").session(adminSession).with(csrf())
                        .param("name", "수정된 이름").param("email", admin.getEmail()))
                .andExpect(status().isOk()).andExpect(content().string(containsString("이미 사용 중인 이메일입니다.")));
        mvc.perform(post(memberPath + "/edit").session(adminSession).with(csrf())
                        .param("name", "수정된 이름").param("email", "updated@example.test"))
                .andExpect(redirectedUrl("/admin/members"));
        assertThat(members.findById(target.getUserId()).orElseThrow().getName()).isEqualTo("수정된 이름");

        long category = categories.findAll().get(0).getId();
        long targetPost = postId(createPost(targetSession, category, "삭제할 회원의 글"));
        long adminPost = postId(createPost(adminSession, category, "유지할 관리자 글"));
        transactions.executeWithoutResult(status -> {
            var targetPostRef = posts.getReferenceById(targetPost);
            var adminPostRef = posts.getReferenceById(adminPost);
            var targetRef = members.getReferenceById(target.getUserId());
            var adminRef = members.getReferenceById(admin.getUserId());
            PostImage image = new PostImage();
            image.setPost(targetPostRef);
            em.persist(image);
            PostLike ownLike = new PostLike();
            ownLike.setPost(targetPostRef);
            ownLike.setMember(targetRef);
            em.persist(ownLike);
            PostLike receivedLike = new PostLike();
            receivedLike.setPost(targetPostRef);
            receivedLike.setMember(adminRef);
            em.persist(receivedLike);
            PostLike otherLike = new PostLike();
            otherLike.setPost(adminPostRef);
            otherLike.setMember(targetRef);
            em.persist(otherLike);
        });

        mvc.perform(get(memberPath + "/delete").session(adminSession)).andExpect(status().isOk());
        mvc.perform(post(memberPath + "/delete").session(adminSession).with(csrf()))
                .andExpect(redirectedUrl("/admin/members"));
        assertThat(members.findById(target.getUserId())).isEmpty();
        assertThat(posts.findById(targetPost)).isEmpty();
        assertThat(posts.findById(adminPost)).isPresent();
        assertThat(em.createQuery("select count(i) from PostImage i", Long.class).getSingleResult()).isZero();
        assertThat(em.createQuery("select count(l) from PostLike l", Long.class).getSingleResult()).isZero();

        mvc.perform(post("/admin/members/" + admin.getUserId() + "/delete").session(adminSession).with(csrf()))
                .andExpect(redirectedUrl("/admin/members")).andExpect(flash().attributeExists("error"));
        assertThat(members.findById(admin.getUserId())).isPresent();
    }

    @Test
    void paginationKeepsFiltersAndVisitsTheNextPage() throws Exception {
        Member writer = signup("pagingFlow");
        var category = categories.findAll().get(0);
        transactions.executeWithoutResult(status -> {
            for (int i = 1; i <= 16; i++) {
                Post post = new Post();
                post.setTitle("페이지 확인 " + i);
                post.setDescription("paging-example");
                post.setAuthor(writer);
                post.setCategory(category);
                post.setPostType(PostType.KNOWLEDGE);
                posts.save(post);
            }
        });

        mvc.perform(get("/posts").param("categoryId", category.getId().toString())
                        .param("type", "KNOWLEDGE").param("q", "paging-example"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("1 / 2")))
                .andExpect(content().string(containsString("q=paging-example&amp;page=1")));
        mvc.perform(get("/posts").param("categoryId", category.getId().toString())
                        .param("type", "KNOWLEDGE").param("q", "paging-example").param("page", "1"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("2 / 2")))
                .andExpect(content().string(containsString("페이지 확인 1</a>")));
    }

    @Test
    void embeddedServerRendersErrorPages() throws Exception {
        HttpClient client = HttpClient.newHttpClient();
        var missing = client.send(HttpRequest.newBuilder(address("/posts/999999")).header("Accept", "text/html").GET().build(),
                HttpResponse.BodyHandlers.ofString());
        assertThat(missing.statusCode()).isEqualTo(404);
        assertThat(missing.body()).contains("페이지를 찾을 수 없습니다");

        var forbidden = client.send(HttpRequest.newBuilder(address("/signup")).header("Accept", "text/html")
                        .POST(HttpRequest.BodyPublishers.noBody()).build(), HttpResponse.BodyHandlers.ofString());
        assertThat(forbidden.statusCode()).isEqualTo(403);
        assertThat(forbidden.body()).contains("접근 권한이 없습니다");
    }

    private URI address(String path) {
        return URI.create("http://localhost:" + port + path);
    }

    private Member signup(String username) throws Exception {
        String email = username + "@example.test";
        mvc.perform(post("/signup").with(csrf()).param("username", username).param("password", PASSWORD)
                        .param("name", "테스트 회원 " + username).param("email", email))
                .andExpect(redirectedUrl("/login"));
        return members.findByEmail(email).orElseThrow();
    }

    private MockHttpSession login(String email, String password) throws Exception {
        return (MockHttpSession) mvc.perform(post("/login").with(csrf())
                        .param("username", email).param("password", password))
                .andExpect(redirectedUrl("/")).andReturn().getRequest().getSession(false);
    }

    private String createPost(MockHttpSession session, long category, String title) throws Exception {
        return mvc.perform(post("/posts").session(session).with(csrf()).param("title", title)
                        .param("description", "게시글 내용").param("categoryId", Long.toString(category))
                        .param("postType", "QUESTION"))
                .andExpect(status().is3xxRedirection()).andReturn().getResponse().getRedirectedUrl();
    }

    private long postId(String path) {
        return Long.parseLong(path.substring("/posts/".length()));
    }
}
