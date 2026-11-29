# DEVORA 컴포넌트프로그래밍 실습 보고서

## 1. 프로젝트 개요

DEVORA는 기술 질문, 지식 공유, 오류 해결, 자유 토론, 취업 및 면접, 스터디 모집 글을 다루는 개발자 커뮤니티다. 한국방송통신대학교 대학원 정보과학과 컴포넌트프로그래밍 11강 및 12강 요구사항을 기존 Spring MVC 애플리케이션에 적용했다.

## 2. 개발 환경

Java 17, Spring Boot 4.0.10, Gradle Wrapper, Spring MVC, Spring Data JPA/Hibernate, Spring Security, Thymeleaf, Jakarta Validation을 사용한다. 기본 실행은 Windows에서 MySQL 9.3의 `devora` 스키마와 HTTP 8080 포트를 사용한다. 자동 테스트는 H2 메모리 데이터베이스의 MySQL 호환 모드로 분리했다.

## 3. 데이터베이스 구축 과정

1. 기존 스키마와 테이블이 있다면 백업하고 현재 컬럼과 외래 키를 매핑과 대조한다. 기존 `devora` 스키마는 그대로 사용한다.
2. 새 환경에만 MySQL 관리 도구에서 아래 SQL로 데이터베이스를 준비한다.

   ```sql
   CREATE DATABASE IF NOT EXISTS devora CHARACTER SET utf8mb4;
   ```

3. PowerShell에서 DB 계정을 환경변수로 설정한다. 입력한 비밀번호는 콘솔에 표시되지 않는다.

   ```powershell
   $env:DB_USERNAME = Read-Host 'MySQL 사용자'
   $dbSecret = Read-Host 'MySQL 비밀번호' -AsSecureString
   $env:DB_PASSWORD = [System.Net.NetworkCredential]::new('', $dbSecret).Password
   Remove-Variable dbSecret
   .\gradlew.bat bootRun
   ```

4. Hibernate의 `ddl-auto=update`가 테이블과 제약조건을 반영한다. 기동 시 Java, Spring, React, Python, Database 카테고리가 없는 경우 추가된다.
5. 기존 DB에 구 버전의 게시판 테이블·조인 테이블이 있다면 기동 전에 `SHOW CREATE TABLE`로 외래 키를 확인한다. 예전 매핑에서 생긴 관계 데이터의 이관은 실제 스키마와 행을 확인한 후 진행해야 한다. 자동 테스트의 `create-drop`은 H2 설정에만 적용된다. 현재 MySQL 스키마 점검은 `SHOW CREATE TABLE`과 별도 프로세스의 `ddl-auto=validate`로 수행했다. 실제 제약조건과 환경 차이는 [검증 기록](TEST_RESULT.md)에 정리했다.

## 4. 11강 실습 내용

### 실습 목적

관계형 테이블과 Entity를 매핑하고, Repository와 Service를 거쳐 회원 데이터와 인증 상태를 관리한다.

### 구현 기능과 소스코드

| 구현 기능 | 실제 소스코드 |
|---|---|
| MySQL 연결, 카테고리 초기 데이터 | [application.properties](../src/main/resources/application.properties), [BoardInitialization.java](../src/main/java/com/example/board/config/BoardInitialization.java) |
| 회원·게시글 모델 및 연관관계 | [Member.java](../src/main/java/com/example/board/entity/Member.java), [Post.java](../src/main/java/com/example/board/entity/Post.java), [Category.java](../src/main/java/com/example/board/entity/Category.java), [PostType.java](../src/main/java/com/example/board/enums/PostType.java) |
| 입력·조회 DTO | [SignupRequest.java](../src/main/java/com/example/board/dto/SignupRequest.java), [PasswordChangeRequest.java](../src/main/java/com/example/board/dto/PasswordChangeRequest.java), [MemberView.java](../src/main/java/com/example/board/dto/MemberView.java), [PostView.java](../src/main/java/com/example/board/dto/PostView.java) |
| Repository와 Service | [MemberRepository.java](../src/main/java/com/example/board/repository/MemberRepository.java), [PostRepository.java](../src/main/java/com/example/board/repository/PostRepository.java), [CategoryRepository.java](../src/main/java/com/example/board/repository/CategoryRepository.java), [MemberService.java](../src/main/java/com/example/board/service/MemberService.java), [PostService.java](../src/main/java/com/example/board/service/PostService.java) |
| 가입과 비밀번호 변경 | [SignupController.java](../src/main/java/com/example/board/controller/SignupController.java), [MemberController.java](../src/main/java/com/example/board/controller/MemberController.java), [비밀번호 변경 폼](../src/main/resources/templates/members/password.html) |
| 로그인과 로그아웃 | [UserDetailService.java](../src/main/java/com/example/board/service/UserDetailService.java), [SecurityConfig.java](../src/main/java/com/example/board/config/security/SecurityConfig.java), [로그인 폼](../src/main/resources/templates/login.html), [공통 레이아웃](../src/main/resources/templates/fragments/layout.html) |

### 핵심 소스코드와 동작 원리

`Post.java`의 유형과 작성자 매핑이다.

```java
@Column(name = "post_type", nullable = false)
@Enumerated(EnumType.STRING)
private PostType postType;

@ManyToOne(fetch = FetchType.LAZY)
@JoinColumn(name = "user_id")
private Member author;
```

유형의 Java Enum 이름을 MySQL `posts.post_type`에 저장한다. `posts.user_id`는 `member.user_id`를 참조한다. `PostService`가 트랜잭션 안에서 연관 정보를 읽어 DTO로 반환하므로 화면은 영속성 컨텍스트 밖에서도 작성자와 카테고리를 표시할 수 있다.

`MemberService.signup`에서 중복과 비밀번호 길이를 검사한 뒤 회원을 저장하는 부분이다.

```java
Member member = Member.builder()
        .username(request.getUsername())
        .password(passwordEncoder.encode(request.getPassword()))
        .name(request.getName())
        .email(request.getEmail())
        .role(Role.USER)
        .build();

return memberRepository.save(member).getUserId();
```

`UserDetailService`는 폼에서 전달된 이메일로 회원을 찾는다. Spring Security가 입력 비밀번호와 BCrypt 해시를 비교하고 인증 세션을 생성한다. 비밀번호 변경은 현재 비밀번호를 확인한 뒤 새 해시를 저장하고 현재 세션을 종료한다. 로그아웃 버튼은 CSRF 토큰을 담아 `POST /logout`을 전송한다.

### 실행과 캡처 삽입 위치

3절에 따라 실행하고 [캡처 가이드](SCREENSHOT_GUIDE.md) 01–06을 순서대로 수행한다. MySQL 스키마를 조회하고, 회원가입 후 이메일로 로그인해 마이페이지를 연다. 비밀번호 확인이 일치하지 않는 경우와 변경 성공 후 재로그인·로그아웃을 확인한다.

- **캡처 01–02 삽입** · MySQL 스키마 및 메인 화면
- **캡처 03–04 삽입** · 가입 입력 오류와 가입 후 마이페이지
- **캡처 05–06 삽입** · 비밀번호 확인 오류, 변경 완료 안내 및 로그아웃

### 학습할 핵심 개념

기본 키와 외래 키, JPA 연관관계 및 문자열 Enum, DTO와 트랜잭션, 비밀번호 해시, 인증 세션과 CSRF.

## 5. 12강 실습 내용

### 실습 목적

게시글 CRUD와 관리자 회원 관리를 MVC 화면에 연결하고, 입력 오류와 권한 검사를 서버에서 처리한다.

### 구현 기능과 소스코드

| 구현 기능 | 실제 소스코드 |
|---|---|
| 게시글 작성·목록·상세·수정·삭제 | [PostController.java](../src/main/java/com/example/board/controller/PostController.java), [PostService.java](../src/main/java/com/example/board/service/PostService.java), [게시글 템플릿](../src/main/resources/templates/posts/) |
| 입력값 검증과 BindingResult | [PostRequest.java](../src/main/java/com/example/board/dto/PostRequest.java), [AdminMemberUpdateRequest.java](../src/main/java/com/example/board/dto/AdminMemberUpdateRequest.java), [messages.properties](../src/main/resources/messages.properties), [게시글 폼](../src/main/resources/templates/posts/form.html) |
| 관리자 승격 및 URL 접근 제어 | [BoardInitialization.java](../src/main/java/com/example/board/config/BoardInitialization.java), [SecurityConfig.java](../src/main/java/com/example/board/config/security/SecurityConfig.java) |
| 관리자 회원 목록·상세·수정·삭제 | [AdminMemberController.java](../src/main/java/com/example/board/controller/AdminMemberController.java), [MemberService.java](../src/main/java/com/example/board/service/MemberService.java), [관리자 템플릿](../src/main/resources/templates/admin/) |

### 핵심 소스코드와 동작 원리

`PostController.create`는 요청 DTO를 검증하고 입력 오류를 작성 폼에 다시 표시한다.

```java
public String create(@Valid @ModelAttribute PostRequest postRequest, BindingResult binding,
                     @AuthenticationPrincipal Member member, Model model) {
    if (!binding.hasErrors()) {
        try {
            return "redirect:/posts/" + posts.create(postRequest, member.getUserId());
        } catch (IllegalArgumentException ex) {
            binding.rejectValue("categoryId", "unknownCategory", ex.getMessage());
        }
    }
    return form(model, null);
}
```

`BindingResult`는 제목·본문 누락, 유형 변환 오류, 존재하지 않는 카테고리를 필드에 연결한다. Thymeleaf의 `th:field`와 `th:errors`는 입력값과 메시지를 함께 표시한다. 저장에 성공하면 상세 URL로 리다이렉트한다.

`PostService.requireOwner`는 로그인 회원의 ID를 실제 작성자 ID와 비교한다.

```java
if (memberId == null || post.getAuthor() == null || !memberId.equals(post.getAuthor().getUserId())) {
    throw new AccessDeniedException("게시글 작성자만 수정하거나 삭제할 수 있습니다.");
}
```

서비스는 수정·삭제 화면 진입과 POST 처리에서 작성자 검사를 수행한다. Spring Security의 `.requestMatchers("/admin/**").hasRole("ADMIN")`으로 관리자 URL을 제한한다. 관리자 수정 폼은 이름과 이메일을 검증하고, 삭제 핸들러는 관리자 본인 계정의 삭제를 차단한다.

### 실행과 캡처 삽입 위치

[캡처 가이드](SCREENSHOT_GUIDE.md) 07–16을 따른다. 일반 A로 검증 오류와 글 CRUD를 확인하고, 일반 B로 A의 글 수정·삭제 URL과 관리자 URL을 직접 열어 403을 확인한다. 관리자 전용 계정의 승격은 11절에서 진행한다.

- **캡처 07–09 삽입** · 게시글 입력 오류, 저장 후 상세, 필터 결과
- **캡처 10–12 삽입** · 일반 회원의 접근 제한, 본인 글 수정, 삭제 후 404
- **캡처 13–15 삽입** · 관리자 목록·상세, 회원 수정, 회원 삭제 전후
- **캡처 16 삽입** · CSRF 토큰이 없는 로그아웃 POST의 403

### 학습할 핵심 개념

MVC와 폼 바인딩, `@Valid`·`BindingResult`, 저장 후 리다이렉트, 인증과 인가, 소유권 검사, 상태 변경 요청의 CSRF 보호와 외래 키를 고려한 삭제.

## 6. 주요 Entity 및 DTO

| 대상 | 매핑 또는 역할 |
|---|---|
| `Member` | `member` 테이블의 사용자 ID, 가입 아이디, BCrypt 해시, 이름, 이메일, 역할, 생성일 |
| `Category` | `categories`의 기술 분류 |
| `Post` | `posts`의 제목, 내용, 유형, 조회수, 생성·수정일, 작성자 및 카테고리 FK |
| `PostImage` | `post_images`의 게시글 이미지 메타데이터 및 정렬 순서 |
| `PostLike` | `post_likes`의 게시글과 회원 FK 및 복합 UNIQUE 제약 |
| `PostType` | 여섯 유형을 문자열 Enum으로 저장 |
| `SignupRequest`, `PasswordChangeRequest`, `AdminMemberUpdateRequest` | 회원 관련 입력과 검증 |
| `PostRequest`, `PostView`, `MemberView` | 게시글 폼, 게시글 화면과 비밀번호 필드가 없는 회원 화면 데이터 |

## 7. Repository 및 Service

`MemberRepository`에서 이메일·아이디를 조회하고 중복을 검사한다. `CategoryRepository`는 카테고리를 조회하고 `PostRepository`는 검색 조건, 글 목록과 페이지를 조회한다. `PostService`는 트랜잭션 내에 작성자 및 카테고리를 읽어 DTO를 구성하므로 `open-in-view=false`에서도 템플릿을 렌더링할 수 있다. 게시글 상세의 조회수 갱신과 수정·삭제는 행 잠금을 사용한다.

## 8. Spring Security 인증 및 인가

가입 아이디는 별도로 저장하며 로그인 입력에는 기존 이메일을 사용한다. `UserDetailService`가 회원을 조회하고 Spring Security가 BCrypt 해시와 입력값을 비교한다. 비회원은 메인·목록·상세를 조회할 수 있다. 글 작성 및 비밀번호 변경에는 로그인, 회원 관리에는 `ROLE_ADMIN`이 필요하다. 새 비밀번호로 변경한 후에는 현재 세션을 무효화한다.

## 9. 게시판 CRUD 구현 과정

작성 폼에서 카테고리와 유형을 선택하고 저장하면 상세 화면으로 이동한다. 상세 화면은 조회수와 작성·수정일을 표시한다. 조회수를 늘릴 때 수정일은 유지한다. 작성자의 수정과 삭제 요청은 Service가 다시 권한을 검증한다. 삭제 화면에서 확인하면 POST로 삭제한다. 목록의 카테고리, 유형, 제목·내용 검색은 조합할 수 있으며 페이지 이동 시 조건을 유지한다.

## 10. Validation 및 BindingResult

DTO에 `@NotBlank`, `@NotNull`, `@Size`, `@Email`을 적용한다. 컨트롤러에서는 `@Valid` 다음 인자로 `BindingResult`를 받고 오류가 있으면 같은 템플릿을 반환한다. Thymeleaf는 `th:field`로 입력값을 되살리고 `th:errors`로 필드별 메시지를 표시한다. 중복 아이디·이메일, 비밀번호 확인 불일치, 등록되지 않은 카테고리는 해당 필드에 오류를 추가한다. 비밀번호 입력의 HTML에는 재표시할 값을 넣지 않는다.

## 11. 관리자 기능 구현 과정

### IntelliJ IDEA 한글판에서 기존 회원을 관리자로 승격

| 항목 | 예시 | 입력 위치 |
|---|---|---|
| 가입 아이디 | `devora_admin` | 회원가입 폼의 아이디, 이후 `DEVORA_ADMIN_LOGIN_ID` 값 |
| 로그인 이메일 | `devora-admin@example.test` | 회원가입 폼의 이메일, 이후 로그인 화면의 이메일 |
| 로그인 비밀번호 | 가입할 때 정한 비밀번호 | DEVORA 로그인 화면 |
| MySQL 접속 비밀번호 | 로컬 MySQL 계정의 비밀번호 | 실행 구성의 `DB_PASSWORD` |

1. 서버를 일반 설정으로 실행하고 [회원가입 화면](http://localhost:8080/signup)에서 관리자용 계정을 가입한다. 이미 가입한 계정은 마이페이지의 **아이디** 값을 확인한다.
2. 기존 DEVORA 서버를 종료하여 8080 포트를 비운다. IntelliJ에서 띄웠다면 **실행** 도구 창의 빨간 정지 버튼을 사용한다. PowerShell에서 `bootRun`을 실행했다면 해당 터미널에서 `Ctrl+C`를 누른다.
3. IntelliJ 상단 **실행 → 구성 편집…** 또는 우측 상단 실행 구성 드롭다운의 **구성 편집…**을 연다. 왼쪽에서 **애플리케이션 → DEVORA**를 선택한다. 해당 구성이 없으면 **+ → 애플리케이션**으로 추가하여 이름을 `DEVORA`, JRE를 Java 17, 메인 클래스를 `com.example.board.BoardApplication`, 클래스 경로 모듈을 해당 메인 클래스가 속한 Gradle `main` 모듈로 지정한다.
4. **환경 변수** 입력란 오른쪽의 편집 아이콘을 누른다. 입력란이 숨겨진 버전에서는 **옵션 수정 → 환경 변수**를 선택한다. 기존 `DB_PASSWORD`를 사용하고, DB 계정이 `root`와 다르면 `DB_USERNAME`도 지정한다. **+**를 눌러 이름에 `DEVORA_ADMIN_LOGIN_ID`, 값에 **가입 아이디**(예시 `devora_admin`)를 입력한다. **프로젝트 파일로 저장**은 선택 해제 상태로 둔다.
5. **적용 → 확인** 후 `DEVORA`를 실행한다. 시작 로그에서 `Started BoardApplication`을 확인한다. 지정한 가입 아이디로 회원을 찾지 못하면 기동이 실패하므로 가입 여부, 아이디 철자와 같은 MySQL 스키마에 연결하는지 확인한다.
6. 기존 브라우저 세션에서 로그아웃하거나 새 시크릿 창을 연다. [로그인 화면](http://localhost:8080/login)에서 **가입 이메일**(예시 `devora-admin@example.test`)과 가입 때의 비밀번호로 로그인한다. 헤더의 **회원 관리**를 클릭하고 본인 계정의 역할이 `ADMIN`인지 확인한다.
7. 승격을 확인한 후 서버를 정지하고 실행 구성에서 `DEVORA_ADMIN_LOGIN_ID` 행만 삭제한 뒤 다시 실행한다. `ADMIN` 역할은 MySQL에 저장된다. 환경변수를 제거해도 승격된 계정의 역할은 유지된다.

IntelliJ의 실행 구성에 설정한 환경변수는 해당 실행 프로세스에 전달된다. Codex나 별도로 연 PowerShell에서 실행할 경우 해당 세션에 3절의 DB 환경변수를 지정한다. [JetBrains 실행 구성의 환경 변수 설명](https://www.jetbrains.com/help/idea/program-arguments-and-environment-variables.html)

PowerShell에서 승격하는 경우 3절의 DB 환경변수를 설정한 세션에서 아래 명령을 실행한다.

```powershell
$env:DEVORA_ADMIN_LOGIN_ID = Read-Host '승격할 계정의 가입 아이디'
try {
    .\gradlew.bat bootRun
} finally {
    Remove-Item Env:DEVORA_ADMIN_LOGIN_ID -ErrorAction SilentlyContinue
}
```

관리자 화면은 `MemberView`로 회원 정보를 표시한다. 삭제 대상 회원의 작성 게시글과 관련 이미지 메타데이터·좋아요는 JPA 연쇄 삭제로 같은 트랜잭션에서 처리된다.

## 12. 구현 중 확인한 문제와 조치

기존 설정 파일은 `.yml` 확장자에 properties 문법을 사용했다. 실행 및 테스트 설정을 `application.properties`로 교체했다. 기존 컨트롤러가 반환하던 뷰에 해당하는 템플릿이 없어서 실제 폼과 공통 레이아웃을 추가했다. 미완성 게시판 매핑에 작성자 FK와 양방향 관계의 소유자를 지정하고, 기존 유효한 컬럼 이름을 최대한 유지했다.

## 13. 기능 테스트 결과

Gradle 결과, 시나리오별 검증 범위, MySQL 실행 여부는 [TEST_RESULT.md](TEST_RESULT.md)에 기록했다. 브라우저에서 직접 캡처할 순서는 [SCREENSHOT_GUIDE.md](SCREENSHOT_GUIDE.md)에 정리했다.

## 14. 주요 개념 및 확인 질문

- `@Valid` 뒤에 `BindingResult`를 두면 어떻게 본문 저장 전에 폼 오류를 다룰 수 있는가?
- 목록과 상세를 조회할 때 DTO를 트랜잭션 안에서 조립하면 지연 로딩에 어떤 영향이 있는가?
- 수정 버튼을 숨긴 경우에도 서버가 작성자 ID를 비교해야 하는 이유는 무엇인가?
- CSRF 토큰이 포함된 POST와 작성자 인가 검사가 각각 어떤 요청을 차단하는가?
- `post_likes`의 두 FK에 복합 UNIQUE 제약을 걸면 어떤 행 조합이 허용되는가?

## 15. 참고자료

- 한국방송통신대학교 대학원 컴포넌트프로그래밍 11강 및 12강
- 프레임워크 공식 홈페이지 [Spring Boot](https://spring.io/projects/spring-boot), [Spring Data JPA](https://spring.io/projects/spring-data-jpa), [Spring Security](https://spring.io/projects/spring-security), [Thymeleaf](https://www.thymeleaf.org/)
- 데이터베이스 공식 매뉴얼 [MySQL](https://dev.mysql.com/doc/)
