# DEVORA 과제 화면 캡처 순서

MySQL 연결 및 실행은 [실습 보고서](PRACTICE_REPORT.md)의 3절을 따른다. `http://localhost:8080`을 기준으로 표의 경로를 연다. 일반 회원 A와 B, 별도 관리자 계정을 준비한다. `{postId}`, `{memberId}`에는 브라우저에 표시된 실제 ID를 넣는다. 회원·게시글 삭제에는 제출용 테스트 데이터를 사용한다.

경로의 약칭 `java`는 `src/main/java/com/example/board`, `views`는 `src/main/resources/templates`다.

## 직접 실행과 캡처 준비

프로젝트 루트에서 기존 테스트를 다시 실행하려면 다음 명령을 사용한다.

```powershell
.\gradlew.bat compileJava cleanTest test
```

서버가 이미 응답하면 그 서버에서 01–12를 진행할 수 있다. 새로 시작하거나 관리자 승격을 적용할 때는 현재 8080 서버를 종료한 뒤 [보고서 3절과 11절](PRACTICE_REPORT.md)의 PowerShell 명령 또는 IntelliJ 실행 구성으로 시작한다. 8080 포트를 사용하는 프로세스는 아래 명령으로 확인할 수 있다.

```powershell
Get-NetTCPConnection -State Listen -LocalPort 8080 | Select-Object LocalAddress, OwningProcess
```

브라우저 기본 창에서 일반 A, 시크릿 창에서 일반 B로 로그인한다. 관리자 검증은 일반 B를 로그아웃한 뒤 관리자 이메일로 로그인하거나 별도 브라우저 프로필을 사용한다. 관리자 삭제 실습 전에 B 계정으로 삭제용 글을 하나 작성하고 상세 URL을 기록한다. 각 행의 확인 항목은 직접 실행 시 대조할 내용이며, 결과는 보고서 11강·12강의 해당 캡처 위치에 넣는다.

### MySQL 스키마 캡처

MySQL Workbench에서 다음 조회문을 실행한다. `SHOW CREATE TABLE` 결과에서 회원 아이디·이메일 UNIQUE, 글 작성자·카테고리 FK, Enum, 좋아요 복합 UNIQUE가 보이게 캡처한다.

```sql
SHOW CREATE TABLE devora.member;
SHOW CREATE TABLE devora.categories;
SHOW CREATE TABLE devora.posts;
SHOW CREATE TABLE devora.post_images;
SHOW CREATE TABLE devora.post_likes;
```

## 브라우저 검증 순서

| 번호 | 강의 | 목적 | URL | 권한 | 실행 방법 | 확인할 결과 | 보고서 기술 설명 | 관련 경로 |
|---|---|---|---|---|---|---|---|---|
| 01 | 11 | 스키마 확인 | MySQL Workbench의 `devora` | DB 조회 권한 | 위 DDL 조회문을 실행한다 | 다섯 테이블, FK, UNIQUE, NOT NULL, Enum | JPA 매핑과 외래 키, 좋아요 복합 UNIQUE | `java/entity/`, `src/main/resources/application.properties` |
| 02 | 11 | 메인과 공통 레이아웃 | `/` | 비회원 | 메인에서 게시판과 로그인 메뉴를 확인한다 | 헤더, 콘텐츠, 푸터 | Thymeleaf 프래그먼트 재사용 | `views/home.html`, `views/fragments/layout.html` |
| 03 | 11·12 | 가입 입력 오류 | `/signup` | 비회원 | 이메일 형식을 틀리게 입력하거나 가입 아이디·이메일을 중복 입력한다 | 필드 아래 오류, 일반 입력 유지 | DTO Validation과 필드 중복 검사 | `java/controller/SignupController.java`, `views/signup.html` |
| 04 | 11 | 회원가입과 로그인 | `/signup`, `/login`, `/members/me` | 비회원 → 일반 A | 가입 후 이메일로 로그인하고 마이페이지를 연다 | 가입한 아이디·이름·이메일 표시 | UserDetailsService, BCrypt, 조회 DTO | `java/service/UserDetailService.java`, `views/members/profile.html` |
| 05 | 11·12 | 비밀번호 확인 불일치 | `/members/password` | 일반 A | 서로 다른 새 비밀번호와 확인을 제출한다 | 확인 필드 오류 및 빈 비밀번호 입력 | BindingResult 필드 오류 | `java/controller/MemberController.java`, `views/members/password.html` |
| 06 | 11 | 비밀번호 변경 및 로그아웃 | `/members/password`, `/login?passwordChanged` | 일반 A | 올바르게 변경하고 재로그인한 뒤 로그아웃한다 | 변경 완료 안내와 로그아웃 후 로그인 화면 | BCrypt 갱신, 세션 무효화, POST 로그아웃 | `java/service/MemberService.java`, `java/config/security/SecurityConfig.java` |
| 07 | 12 | 게시글 입력 검증 | `/posts/new` | 일반 A | 다시 로그인해 제목과 내용을 비우고 저장한다 | 두 필드 아래 한국어 메시지 | Jakarta Validation과 th:errors | `java/dto/PostRequest.java`, `views/posts/form.html` |
| 08 | 12 | 게시글 작성 및 상세 | `/posts/new`, `/posts/{postId}` | 일반 A | 카테고리·유형을 선택하고 글을 저장한다 | 작성자, 작성·수정일, 조회수, 본문 | 작성자 FK, Enum, 상세 DTO | `java/service/PostService.java`, `views/posts/detail.html` |
| 09 | 12 | 목록 및 필터 | `/posts` | 누구나 | 작성한 글의 카테고리·유형·검색어로 조회한다 | 필터와 검색어, 일치하는 글 | JPA 검색과 페이지네이션 | `java/repository/PostRepository.java`, `views/posts/list.html` |
| 10 | 12 | 타인 글과 관리자 접근 제한 | `/posts/{postId}/edit`, `/admin/members` | 일반 B | B로 로그인해 A의 글 수정·삭제 확인 URL과 관리자 URL을 각각 연다 | 403 화면 | 작성자 인가와 ROLE_ADMIN 검사 | `java/service/PostService.java`, `views/error/403.html` |
| 11 | 12 | 본인 글 수정 | `/posts/{postId}/edit` | 일반 A | 제목이나 본문을 수정해 저장한다 | 변경된 값과 수정일 | 작성자 검증, 트랜잭션 갱신 | `java/controller/PostController.java`, `views/posts/form.html` |
| 12 | 12 | 본인 글 삭제와 404 | `/posts/{postId}/delete`, `/posts/{postId}` | 일반 A | 확인 화면을 캡처한 뒤 삭제하고 기존 상세 URL을 다시 연다 | 삭제 확인, 목록 복귀, 404 화면 | POST 삭제, 미존재 글 처리 | `views/posts/delete.html`, `views/error/404.html` |
| 13 | 12 | 관리자 회원 목록 및 상세 | `/admin/members`, `/admin/members/{memberId}` | 관리자 | 보고서 11절에 따라 가입 아이디로 승격한 계정의 이메일로 로그인해 목록에서 B를 클릭한다 | 회원 목록과 상세, 역할 표시 | ROLE_ADMIN과 회원 조회 DTO | `java/controller/AdminMemberController.java`, `views/admin/member-detail.html` |
| 14 | 12 | 관리자 회원 수정 | `/admin/members/{memberId}/edit` | 관리자 | 테스트 회원 B의 이름과 이메일을 바꾼다 | 입력 검증과 변경된 목록 | DTO 검증, 이메일 중복 처리 | `java/dto/AdminMemberUpdateRequest.java`, `views/admin/member-edit.html` |
| 15 | 12 | 관리자 회원 삭제 | `/admin/members/{memberId}/delete` | 관리자 | B에게 삭제용 글을 준비하고, 삭제 확인 화면과 삭제 후 목록을 캡처한다 | B와 B의 글이 목록에서 사라짐 | FK를 고려한 JPA 연쇄 삭제 | `java/entity/Member.java`, `views/admin/member-delete.html` |
| 16 | 12 | CSRF 보호 | `/logout` | 로그인 회원 | 아래 명령으로 CSRF 토큰이 없는 POST를 보낸 뒤 헤더의 로그아웃 버튼을 누른다 | 개발자 도구의 HTTP 403, 정상 버튼 클릭 후 로그인 화면 | Spring Security CSRF 보호 및 Thymeleaf 토큰 포함 | `java/config/security/SecurityConfig.java`, `views/fragments/layout.html` |

16번은 로그인한 DEVORA 탭에서 `F12 → 콘솔`을 열고 실행한다.

```javascript
fetch('/logout', { method: 'POST' }).then(response => console.log(response.status))
```

비밀번호·해시와 실제 이메일 등 제출에 불필요한 민감 정보가 캡처에 나타나지 않도록 테스트 계정을 사용한다. 캡처 시각과 실습 결과는 본인 PC에서 확인한 값으로 기록한다.
