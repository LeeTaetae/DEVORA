# DEVORA 테스트 결과

## Gradle 및 실행 결과

| 검증 | 결과 | 실행 근거 |
|---|---|---|
| `gradlew.bat cleanTest test`의 컴파일 단계 | 통과 | Java 17, 기존 클래스 최신 상태 확인 |
| `gradlew.bat cleanTest test` | 통과 | 테스트 결과 XML 40개 통과, 실패 0, 오류 0, 건너뜀 0 |
| H2 내장 서버 | 통과 | 임의 포트에서 403·404 HTML 응답을 HTTP로 확인 |
| `gradlew.bat bootRun` | 통과 | IntelliJ 실행 구성의 DB 환경변수를 사용한 MySQL 기동 및 8080 홈 HTTP 200 확인 |
| MySQL 스키마 검증 | 통과 | MySQL 9.3.0의 실제 DDL 조회와 별도 프로세스의 Hibernate `validate` 기동 |
| 실제 MySQL HTTP 흐름 | 통과 | 회원·게시글·관리자 시나리오를 세션과 Thymeleaf 폼으로 검증. 브라우저 육안 확인과 캡처는 제출자가 수행한다. |

자동 테스트 집계는 Gradle의 `build/test-results/test` XML 기준이다. H2에서 검증한 기능을 실제 MySQL 검증과 구분한다. 내장 서버의 HTML 오류 페이지 테스트에는 브라우저와 같이 `Accept: text/html`을 지정했다.

## MySQL 스키마 및 H2 차이

MySQL 9.3.0의 기존 `devora` 스키마에 연결해 `SHOW CREATE TABLE`로 다섯 테이블을 확인했다. 별도 로컬 프로세스를 `--spring.jpa.hibernate.ddl-auto=validate` 인자로 실행해 Hibernate 매핑 검증도 통과했다. 각 테이블의 기본 키는 `bigint AUTO_INCREMENT`이며 엔진은 InnoDB다.

| 테이블 | 실제 MySQL 제약조건과 Entity 비교 |
|---|---|
| `member` | `user_name`과 `email`은 각각 UNIQUE 및 NOT NULL. `created_at`, `name`, `password`, `role`도 NOT NULL. `role`의 MySQL ENUM 값은 `ADMIN`, `USER`로 Java `Role`의 이름과 일치한다. |
| `categories` | `category_name`과 `category_created_at`이 NOT NULL. 카테고리 이름에 UNIQUE 제약은 정의되어 있지 않다. |
| `posts` | 제목, 본문, 유형, 조회수, 생성·수정일이 NOT NULL. `user_id → member.user_id`와 `category_id → categories.category_id` FK가 있다. 관계 컬럼 두 개는 Entity 매핑과 같이 NULL 허용이며 점검 당시 이 컬럼이 비어 있는 게시글은 0개였다. 작성 폼 및 서비스는 새 글에 작성자와 유효한 카테고리를 지정한다. `post_type`에는 `CAREER`, `DISCUSSION`, `KNOWLEDGE`, `QUESTION`, `STUDY`, `TROUBLESHOOTING`이 정의되어 있다. |
| `post_images` | `post_post_id → posts.post_id` FK. 이미지 메타데이터와 FK는 매핑과 같이 NULL을 허용한다. |
| `post_likes` | `post_post_id → posts.post_id` 및 `user_id → member.user_id` FK. 양쪽 FK와 생성일은 NOT NULL이며 `(post_post_id, user_id)`에 복합 UNIQUE가 있다. |

두 Enum 필드는 `@Enumerated(EnumType.STRING)`으로 매핑한다. MySQL 실제 요청에서 게시글을 `QUESTION`으로 저장하고 `KNOWLEDGE`로 수정했으며, 회원 역할 `USER`에서 `ADMIN`으로의 변경을 확인했다. 조회한 제약조건과 필수 기능의 매핑에서 불일치를 발견하지 않았다. FK 삭제 규칙은 기본값이고 회원과 게시글의 연쇄 삭제는 JPA가 처리한다. 실제 MySQL에서는 회원 삭제 시 작성 글이 삭제되는 것을 확인했다. 이미지·좋아요 하위 행의 연쇄 삭제 시나리오는 기존 H2 테스트로 확인했다.

| 항목 | H2 자동 테스트 | MySQL 실행 |
|---|---|---|
| 데이터와 스키마 수명 | 메모리 DB, `MODE=MySQL`, `create-drop` | 로컬 영속 DB, 기본 설정 `update`, 별도 검증 시에만 `validate` 인자 적용 |
| 생성 ID와 시각 컬럼 | H2 identity, `timestamp(6)` | InnoDB `AUTO_INCREMENT`, `datetime(6)`, 접속 시간대 `Asia/Seoul` |
| 문자열 비교 | H2 테스트 DB의 비교 규칙 | `utf8mb4_unicode_ci` 비교 규칙이 적용된다. 대소문자가 다른 아이디·이메일도 고유성 검사에서 같은 값으로 취급될 수 있다. |
| 인증 정보 | H2 테스트 사용자 `sa` | MySQL 사용자와 `DB_PASSWORD`를 실행 프로세스에 전달 |

HTTP 검증에는 이번 점검용 회원과 게시글만 사용했다. 점검 후 해당 회원과 게시글이 0건임을 확인했다. 기존 데이터 정리나 DB 초기화는 수행하지 않았다.

## 필수 시나리오

다음 시나리오는 H2 자동 테스트와 실제 MySQL 서버에 대한 HTTP 요청으로 확인했다. 로그인에는 인증 필터와 세션을 사용했고, MySQL HTTP 검증은 렌더링된 Thymeleaf 폼의 URL과 CSRF 토큰을 사용했다.

| 번호 | 시나리오 | 결과 및 확인 내용 |
|---|---|---|
| 1 | 일반 회원가입 | 통과 · 가입 후 이메일로 로그인. BCrypt 저장은 H2 자동 테스트에서 확인 |
| 2 | 로그인 | 통과 · 등록한 이메일로 세션 생성 |
| 3 | 로그아웃 | 통과 · CSRF 포함 POST, 세션 무효화 |
| 4 | 비밀번호 변경 | 통과 · 확인 불일치 표시, 기존 비밀번호 거부 및 새 비밀번호 로그인 |
| 5 | 게시글 작성 | 통과 · 유효한 제목, 내용, 카테고리, 유형 저장 |
| 6 | 게시글 목록 및 상세 | 통과 · 공개 조회, 제목·작성자·조회수 표시 |
| 7 | 본인 게시글 수정 | 통과 · 기존 값 로드, 저장 후 상세에 변경 반영 |
| 8 | 본인 게시글 삭제 | 통과 · 확인 화면, 삭제 후 목록 이동 및 기존 상세 404 |
| 9 | 타인 게시글 수정·삭제 차단 | 통과 · 타인 세션으로 수정 폼 및 직접 POST에 403 |
| 10 | 제목·내용 미입력 | 통과 · 한국어 오류 2개와 미저장 확인 |
| 11 | 일반 회원의 관리자 접근 차단 | 통과 · 일반 회원 세션에 403 |
| 12 | 관리자 로그인 | 통과 · 실제 MySQL에서 환경변수로 기존 계정을 승격한 후 이메일로 로그인 |
| 13 | 관리자 회원 목록 | 통과 · 목록 및 상세 렌더링, 목록에 해시가 표시되지 않음 |
| 14 | 관리자 회원 정보 수정 | 통과 · 중복 이메일 오류, 유효한 이름·이메일로 변경 |
| 15 | 관리자 회원 삭제 | 통과 · 자신의 계정 삭제 차단, 대상 회원과 작성 글 삭제. 이미지 행·관련 좋아요 행은 H2에서 연쇄 삭제 검증 |

카테고리·유형·검색어의 조합 필터와 CSRF 누락 차단을 MySQL에서 확인했다. 검색어에 포함된 `%`의 문자 검색과 페이지 이동 시 조건 유지는 H2 자동 테스트에서 확인했다.

## 요구사항별 상태

| 강의 | 요구사항 | 상태 |
|---|---|---|
| 11 | 데이터베이스 스키마 구축 | 매핑 구현 및 H2 검증, 기존 MySQL 스키마 대조 완료 |
| 11 | 회원 Model·Entity | 기존 구현 유지 및 게시판 연관관계 추가 |
| 11 | 게시글 Model·Entity | 기존 초안 보완 및 H2 검증 |
| 11 | 회원·게시글 DTO | 구현 및 화면 연동 검증 |
| 11 | JPA Repository | 구현 및 H2 검증 |
| 11 | Service 계층 | 구현 및 H2 검증 |
| 11 | Spring Security 로그인 | H2 및 MySQL HTTP 통과 |
| 11 | 로그아웃 | H2 및 MySQL HTTP 통과 |
| 11 | 회원가입 | H2 및 MySQL HTTP 통과 |
| 11 | 비밀번호 변경 | H2 및 MySQL HTTP 통과 |
| 12 | 게시글 작성 | H2 및 MySQL HTTP 통과 |
| 12 | 게시글 조회 | H2 및 MySQL HTTP 통과 |
| 12 | 게시글 수정 | H2 및 MySQL HTTP 통과 |
| 12 | 게시글 삭제 | H2 및 MySQL HTTP 통과 |
| 12 | Validation 입력값 검증 | H2 및 MySQL HTTP 통과 |
| 12 | BindingResult 입력 오류 처리 | H2 및 MySQL HTTP 통과 |
| 12 | Thymeleaf 오류 메시지 표시 | H2 및 MySQL HTTP 통과 |
| 12 | ROLE_ADMIN 인가 | H2 및 MySQL HTTP 통과 |
| 12 | 관리자 회원 목록 조회 | H2 및 MySQL HTTP 통과 |
| 12 | 관리자 회원 정보 수정 | H2 및 MySQL HTTP 통과 |
| 12 | 관리자 회원 삭제 | H2 및 MySQL HTTP 통과 |

P2는 이미지·좋아요 데이터 모델과 회원 및 게시글 삭제에 필요한 연관관계까지 구성했다. 이미지 기능과 좋아요 기능은 이번 필수 기능 검증 범위에서 제외했다.

## 기존 구현 관련 파일

경로의 약칭 `java`는 `src/main/java/com/example/board`, `test`는 `src/test/java/com/example/board`, `res`는 `src/main/resources`다.

- 설정 · `java/config/BoardInitialization.java`, `java/config/security/SecurityConfig.java`, `res/application.properties`, `src/test/resources/application.properties`. 기존 메인 및 테스트 `application.yml`을 교체했다.
- 컨트롤러 · `java/controller/AdminMemberController.java`, `MemberController.java`, `SignupController.java`, `PostController.java`.
- DTO · `java/dto/MemberView.java`, `PostRequest.java`, `PostView.java`.
- 모델 · `java/entity/Member.java`, `Category.java`, `Post.java`, `PostImage.java`, `PostLike.java`, `java/enums/PostType.java`.
- 저장소 · `java/repository/MemberRepository.java`, `CategoryRepository.java`, `PostRepository.java`.
- 서비스 · `java/service/MemberService.java`, `MemberInputException.java`, `PostService.java`.
- 공통 화면 · `res/templates/home.html`, `fragments/layout.html`, `error/403.html`, `error/404.html`, `res/static/css/site.css`, `res/messages.properties`.
- 회원 화면 · `res/templates/login.html`, `signup.html`, `members/profile.html`, `members/password.html`.
- 게시판 화면 · `res/templates/posts/list.html`, `detail.html`, `form.html`, `delete.html`.
- 관리자 화면 · `res/templates/admin/members.html`, `member-detail.html`, `member-edit.html`, `member-delete.html`.
- 테스트 · `test/DevoraFlowTest.java`, `test/controller/MemberControllerTest.java`, `SignupControllerTest.java`, `test/service/MemberServiceTest.java`.
- 제출 문서 · `docs/PRACTICE_REPORT.md`, `docs/SCREENSHOT_GUIDE.md`, `docs/TEST_RESULT.md`.
