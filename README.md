# 💻 DEVORA

> Connect. Share. Grow.
>
> 개발자의 질문이 지식이 되고, 지식이 성장으로 이어지는 공간.

## 📌 프로젝트 소개

DEVORA는 개발자들이 개발 과정에서 발생하는 기술적 문제, 오류 해결 방법 및 개발 지식을 공유할 수 있는 웹 커뮤니티 플랫폼입니다.

Spring Boot 기반의 MVC 아키텍처를 활용하여 회원 관리, 인증 및 인가, 게시판 CRUD, 입력값 검증, 관리자 기능을 제공합니다.

본 프로젝트는 한국방송통신대학교 대학원 정보과학과 컴포넌트프로그래밍 11강 및 12강 실습 내용을 기반으로 진행합니다.

## 🎯 프로젝트 목표

- Spring Boot 기반 웹 애플리케이션 개발
- Spring MVC 아키텍처의 이해 및 적용
- Spring Data JPA를 활용한 데이터베이스 관리
- Entity와 DTO의 역할 분리
- Spring Security 기반 인증 및 인가 구현
- 게시판 CRUD 및 사용자 권한 검증
- Validation과 BindingResult를 활용한 입력값 검증
- Thymeleaf 기반 서버 사이드 렌더링 구현
- GitHub를 활용한 협업 및 버전 관리

## 🛠️ 기술 스택

| 구분 | 기술 |
|---|---|
| Language | Java 17 |
| Framework | Spring Boot 4.0.10 |
| Backend | Spring MVC |
| ORM | Spring Data JPA, Hibernate |
| Security | Spring Security |
| Database | MySQL |
| Frontend | HTML5, CSS3, JavaScript |
| Template Engine | Thymeleaf |
| Validation | Jakarta Bean Validation |
| Build Tool | Gradle |
| IDE | IntelliJ IDEA |
| Version Control | Git, GitHub |

## ✨ 주요 기능

| 대상 | 구현된 기능 |
|---|---|
| 비회원 | 회원가입, 아이디·이메일 중복 검사, 이메일 로그인, 게시글 목록·상세 조회 |
| 일반 회원 | 마이페이지, 비밀번호 변경과 재로그인, 로그아웃, 게시글 작성, 본인 글 수정·삭제 |
| 관리자 | 회원 목록·상세 조회, 이름·이메일 수정, 대상 회원 삭제, 관리자 본인 계정 삭제 차단 |
| 게시판 | 기술 카테고리와 게시글 유형, 제목·본문 검색, 조건을 유지하는 페이지 이동, 상세 조회수 |
| 공통 | Thymeleaf 레이아웃, 입력값 오류 표시, CSRF 보호, 서버 측 접근 제어, 403·404 화면 |

### 데이터 모델까지 구현된 기능

이미지와 좋아요는 테이블 매핑과 게시글·회원 삭제 시 필요한 연관관계까지 구현되어 있습니다. 이미지 첨부·미리보기 UI와 좋아요 등록·취소·개수 UI는 미구현 상태입니다.

## 🔐 사용자 권한

| 기능 | 비회원 | 일반 회원 | 관리자 |
|---|:---:|:---:|:---:|
| 회원가입 | O | O | O |
| 로그인 화면 접근 | O | O | O |
| 게시글 조회 | O | O | O |
| 게시글 작성 | X | O | O |
| 본인 게시글 수정 | X | O | O |
| 본인 게시글 삭제 | X | O | O |
| 타인 게시글 수정 | X | X | X |
| 타인 게시글 삭제 | X | X | X |
| 비밀번호 변경 | X | O | O |
| 관리자 페이지 접근 | X | X | O |
| 회원 목록 조회 | X | X | O |
| 회원 정보 수정 | X | X | O |
| 다른 회원 삭제 | X | X | O |

## 🏗️ 시스템 아키텍처

Browser (HTML / CSS / JavaScript)
↓
Spring Security
↓
Controller (Spring MVC)
↓
Service (Business Logic)
↓
Repository (Spring Data JPA)
↓
MySQL Database

Spring MVC에서 요청을 받고 Service와 Repository로 업무 규칙과 데이터 접근을 분리합니다.

| 계층 | 역할 |
|---|---|
| Controller | 사용자 요청 처리 및 View 반환 |
| Service | 비즈니스 로직 및 트랜잭션 처리 |
| Repository | JPA 기반 데이터베이스 접근 |
| Entity | 데이터베이스 테이블과 객체 매핑 |
| DTO | 계층 간 데이터 전달 및 입력값 검증 |
| Config | Spring Security 및 애플리케이션 설정 |
| View | Thymeleaf 기반 HTML 렌더링 |

## 🗄️ 데이터베이스 설계

| 실제 테이블 | 주요 컬럼 및 관계 |
|---|---|
| `member` | `user_id` PK, `user_name` 및 `email` 각각 UNIQUE, `password`에 BCrypt 해시 저장, `role`은 `USER` 또는 `ADMIN` |
| `categories` | `category_id` PK, 카테고리 이름과 생성일 |
| `posts` | `post_id` PK, `user_id`는 회원 FK, `category_id`는 카테고리 FK. 제목·본문·유형·조회수·생성일·수정일을 저장 |
| `post_images` | `post_image_id` PK, 게시글 FK와 이미지 메타데이터 |
| `post_likes` | `post_like_id` PK, 게시글과 회원 FK, `(post_post_id, user_id)` 복합 UNIQUE |

회원과 게시글, 카테고리와 게시글은 각각 1:N 관계입니다. `Role`과 `PostType`은 Java Enum의 이름을 저장합니다.

## 📂 프로젝트 구조

- `src/main/java/com/example/board`
  - `config` · Spring Security와 시작 시 카테고리 및 관리자 설정
  - `controller` · URL 매핑, 폼 바인딩 및 화면 반환
  - `dto`, `entity`, `enums` · 입력과 조회 데이터, JPA 매핑 및 게시글 유형
  - `service`, `repository` · 업무 규칙, 트랜잭션 및 데이터 접근
- `src/main/resources`
  - `templates` · `home.html`, `login.html`, `signup.html`, `members/`, `posts/`, `admin/`, `error/`, `fragments/`
  - `static/css/site.css` · 공통 스타일
  - `application.properties`, `messages.properties` · MySQL 실행 및 입력 오류 메시지 설정
- `src/test` · 자동 테스트 및 H2 설정
- `docs` · 실습 보고서, 테스트 결과, 캡처 가이드

## 👥 팀 구성 및 역할 분담

### Developer A — 회원 및 관리자 시스템

- Member Entity 및 DTO 구현
- MemberRepository 및 MemberService 구현
- 회원가입 및 회원 입력값 검증
- Spring Security 설정
- 로그인 및 로그아웃
- 비밀번호 변경
- ROLE_USER 및 ROLE_ADMIN 권한 분리
- 관리자 회원 목록 조회
- 관리자 회원 정보 수정 및 삭제
- 회원 및 관리자 관련 Thymeleaf 화면 구현
- 담당 기능 테스트

### Developer B — 게시판 및 공통 UI 시스템

- Post Entity 및 DTO 구현
- PostRepository 및 PostService 구현
- Member와 Post의 JPA 연관관계 설정
- 게시글 목록 및 상세 조회
- 게시글 작성, 수정, 삭제
- 게시글 작성자 권한 검증
- Validation 및 BindingResult 오류 처리
- 메인 페이지 및 공통 UI 구현
- Header, Footer, CSS 구현
- 게시판 관련 Thymeleaf 화면 구현
- 담당 기능 테스트

### 공통 작업

- 프로젝트 초기 환경 설정
- 데이터베이스 스키마 설계
- GitHub 브랜치 관리
- 코드 리뷰 및 Pull Request
- 기능 통합 및 테스트
- 실습 결과 정리

## 🌿 Git Branch Strategy

| 브랜치 | 담당 | 설명 |
|---|---|---|
| main | 공통 | 최종 통합 브랜치 |
| feat/member-admin | Developer A | 회원, 인증, 관리자 기능 |
| feat/board-ui | Developer B | 게시판, Validation, 공통 UI |

각 개발자는 담당 브랜치에서 개발을 진행하며, 기능 구현 및 테스트 완료 후 Pull Request를 통해 main 브랜치에 병합합니다.

## 📝 Commit Convention

| Type | Description |
|---|---|
| feat | 새로운 기능 추가 |
| fix | 버그 수정 |
| refactor | 코드 리팩토링 |
| style | 코드 스타일 및 UI 수정 |
| docs | 문서 수정 |
| test | 테스트 코드 추가 및 수정 |
| chore | 프로젝트 설정 및 기타 작업 |
| design | 화면 디자인 변경 |

### Commit Message Example

- feat: 게시글 작성 기능 구현
- feat: Spring Security 로그인 기능 구현
- fix: 게시글 작성자 권한 검증 오류 수정
- refactor: 게시글 Service 로직 개선
- test: 게시판 CRUD 테스트 추가
- docs: README 프로젝트 설명 수정
- chore: Spring Boot 프로젝트 초기 설정

## 📅 개발 계획

계획 기간 · 2026.11.24 ~ 2026.11.29

| 날짜 | 개발 내용 |
|---|---|
| 11.24 | 프로젝트 초기 설정 및 DB 설계 |
| 11.25 | 회원 관리 및 게시판 핵심 기능 구현 |
| 11.26 | 인증·인가 및 게시판 CRUD 구현 |
| 11.27 | 관리자 기능, Validation 및 UI 구현 |
| 11.28 | 코드 통합 및 기능 테스트 |
| 11.29 | 실습 보고서 작성 및 최종 제출 |

## 📚 강의 실습 내용

### 11강 — 웹 애플리케이션 개발 (1)

- 데이터베이스 스키마 구축
- 회원 및 게시글 Model, DTO 설계
- JPA Repository 구현
- Service 계층 구현
- Spring Security 기반 로그인 및 로그아웃
- 회원가입 및 비밀번호 변경

### 12강 — 웹 애플리케이션 개발 (2)

- 게시글 작성 및 목록·상세 조회
- 게시글 수정(Update)
- 게시글 삭제(Delete)
- Validation 기반 입력값 검증
- BindingResult 기반 오류 처리
- ROLE_ADMIN 관리자 권한 설정
- 관리자 회원 목록 조회
- 관리자 회원 정보 수정 및 삭제

## 🚀 프로젝트 실행 환경

Java 17, MySQL, Gradle Wrapper가 필요합니다. 기본 URL은 `http://localhost:8080`이고, 기존 MySQL의 `devora` 스키마를 사용합니다.

프로젝트 루트에서 PowerShell을 열고 실행합니다. 현재 PowerShell에서만 DB 환경변수가 설정됩니다.

```powershell
$env:DB_USERNAME = Read-Host 'MySQL 사용자'
$dbSecret = Read-Host 'MySQL 비밀번호' -AsSecureString
$env:DB_PASSWORD = [System.Net.NetworkCredential]::new('', $dbSecret).Password
Remove-Variable dbSecret
.\gradlew.bat bootRun
```

IntelliJ 실행 구성의 환경변수는 해당 구성으로 앱을 실행할 때 적용됩니다. `DB_USERNAME`의 기본값은 `root`이며 `DB_PASSWORD`에 연결 계정의 비밀번호를 설정합니다. 실제 비밀번호는 로컬 실행 환경에만 입력합니다.

관리자로 실습하려면 일반 회원을 먼저 가입시킨 후, 실행 구성의 `DEVORA_ADMIN_LOGIN_ID`에 **가입 아이디**를 설정하고 서버를 한 번 재시작합니다. 로그인 화면에서는 **가입 이메일**과 가입 비밀번호를 입력합니다. 승격 결과가 MySQL에 저장되면 환경변수 항목을 제거해도 권한은 유지됩니다. [IntelliJ 한글판 승격 순서](docs/PRACTICE_REPORT.md#11-관리자-기능-구현-과정)

## 🧪 테스트와 제출 자료

```powershell
.\gradlew.bat compileJava cleanTest test
```

자동 테스트는 H2 메모리 DB에서 실행합니다. MySQL 스키마와 필수 기능의 HTTP 검증은 실제 MySQL 환경에서 별도로 수행했습니다.

- [실습 보고서](docs/PRACTICE_REPORT.md)
- [브라우저 검증 및 캡처 순서](docs/SCREENSHOT_GUIDE.md)
- [테스트 결과와 MySQL 스키마 대조](docs/TEST_RESULT.md)

## 📖 References

- 한국방송통신대학교 대학원 컴포넌트프로그래밍 11강, 12강
- Spring Boot: https://spring.io/projects/spring-boot
- Spring Data JPA: https://spring.io/projects/spring-data-jpa
- Spring Security: https://spring.io/projects/spring-security
- Thymeleaf: https://www.thymeleaf.org/
- MySQL: https://dev.mysql.com/doc/

---

**DEVORA — Connect. Share. Grow.**

개발자의 경험이 모두의 지식이 되는 공간.
