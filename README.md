# HRBank - Team 01

[팀 협업 문서 (Notion)](https://app.notion.com/p/HR-BANK-dde8c05685bf82fdb1ca81e9469ab9e4)

## 팀원 구성

| 팀원 | 담당 기능 | GitHub |
| --- | --- | --- |
| 최승용 | 직원 정보 관리 | [daybreak0762](https://github.com/daybreak0762) |
| 임찬혁 | 부서 관리, 파일 관리 및 직원 삭제 | [wnowback](https://github.com/wnowback) |
| 김태경 | 직원 정보 변경 이력 관리 | [devTK3](https://github.com/devTK3) |
| 신승헌 | 데이터 백업 관리 | [sshoney8756](https://github.com/sshoney8756) |
| 장치욱 | 백업 이력 조회 및 백업 상태 처리 | [Jangchiwook](https://github.com/Jangchiwook) |
| 이가온 | 직원 집계 및 통계 관리 | [gaon0731](https://github.com/gaon0731) |

---

## 프로젝트 소개

HRBank는 기업의 직원 정보와 부서 정보를 체계적으로 관리하기 위한 인적 자원 관리 시스템입니다. 직원 및 부서 관리, 직원 정보 변경 이력 추적, 파일 관리, CSV 기반 데이터 백업, 직원 현황 및 통계 조회 기능을 제공하는 Spring Boot 기반의 RESTful API를 구축하였습니다.

- 프로젝트 기간: 2026.12.07 ~ <!-- 종료일 기입 -->
- 개발 인원: 백엔드 6명
- 프로젝트 유형: 코드잇 Spring 초급 프로젝트

### 프로젝트 관련 문서

- [요구사항 정의서](https://docs.google.com/spreadsheets/d/1ZSV80-q8ZVM9ApFvAjGYX_FiUqOc4dKPgKQzy5fusAM/edit?gid=891721274#gid=891721274)
- [ERDCloud](https://www.erdcloud.com/d/wkAuB3C5GTmm9xh9s)
- [API 명세서 (Swagger)](http://sprint-project-1196140422.ap-northeast-2.elb.amazonaws.com/sb/hrbank/api/swagger-ui/index.html)
- [Figma](https://www.figma.com/design/upRG6mxvfQnYZSdboRwh6H/HRBank?node-id=0-1&t=nc2AabUmN2jb2c1i-1)

---

## 기술 스택

| 구분 | 기술 스택 |
| --- | --- |
| Language | Java 17 |
| Backend | Spring Boot 4.2.0, Spring Web MVC, Bean Validation |
| ORM | Spring Data JPA, JPA Criteria API |
| Database | H2 (Local), PostgreSQL (Production) |
| Build Tool | Gradle |
| Library | Lombok, MapStruct 1.5.5.Final |
| Scheduling | Spring Scheduler |
| API Documentation | Springdoc OpenAPI 3.2.1, Swagger UI |
| Test | JUnit 5, Spring Boot Test |
| Version Control | Git, GitHub |
| Collaboration | Notion, Discord, Google Sheets, GitHub Projects |
| API Test | Swagger, Postman |
| Database Design | ERDCloud |
| Deployment | Railway, Railway Volume|

---

## 주요 기능 및 구현 화면

<!-- 배포 완료 후 실제 배포 URL 기입: [HRBank 바로가기](배포 URL) -->

### 대시보드

<img width="1355" height="746" alt="스크린샷 2026-12-14 오후 3 35 04" src="https://github.com/user-attachments/assets/ba4538ba-0261-4150-803d-7eb15d1510f8" />


<img width="1353" height="737" alt="스크린샷 2026-12-14 오후 2 59 17" src="https://github.com/user-attachments/assets/16dca564-6747-4c1b-8456-676d6d1f7eb4" />



### 직원 관리

<img width="1372" height="756" alt="스크린샷 2026-12-14 오후 3 01 03" src="https://github.com/user-attachments/assets/ea3256ca-cc9b-4fc2-9c08-4a4e6603fe98" />


#### 직원 등록

<img width="1371" height="748" alt="스크린샷 2026-12-14 오후 3 02 17" src="https://github.com/user-attachments/assets/1dcd6028-54b9-4ddd-b34d-4806f740ff9f" />

#### 직원 수정

<img width="1359" height="758" alt="스크린샷 2026-12-14 오후 3 10 05" src="https://github.com/user-attachments/assets/f9d5454b-d768-4174-be7e-b5b68d303c48" />

#### 직원 삭제

<img width="1373" height="756" alt="스크린샷 2026-12-14 오후 3 03 28" src="https://github.com/user-attachments/assets/7ff7f0a0-4d6c-4456-8439-ce4e8fb3722b" />

#### 직원 조회 및 검색

<img width="1372" height="755" alt="스크린샷 2026-12-14 오후 3 05 24" src="https://github.com/user-attachments/assets/671c7724-fec9-4152-920b-a10fbc33ad4d" />

### 부서 관리

<img width="1373" height="761" alt="스크린샷 2026-12-14 오후 3 05 59" src="https://github.com/user-attachments/assets/a881010a-da98-4df7-a828-99116967c37e" />

### 직원 정보 변경 이력

<img width="1374" height="752" alt="스크린샷 2026-12-14 오후 3 07 22" src="https://github.com/user-attachments/assets/74ef2709-27c3-4471-beb4-3f16779323d5" />


### 데이터 백업 관리

<img width="1372" height="747" alt="스크린샷 2026-12-14 오후 3 07 35" src="https://github.com/user-attachments/assets/3d73f0b9-d9c4-4704-9324-620053c577d2" />


---

## 팀원별 구현 기능 상세

### 최승용

- **직원 등록 및 상세 조회 API**
  - 이름, 이메일, 부서, 직함, 입사일을 기반으로 직원 등록
  - 이메일 중복 검증 및 사원번호 자동 생성
  - Multipart 요청을 통한 선택적 프로필 이미지 등록
  - ID 기반 직원 상세 조회
- **직원 정보 수정 API**
  - 사원번호를 제외한 직원 정보 수정 및 재직 상태 변경
  - 프로필 이미지 교체 및 기존 파일 정리
  - 직원 등록·수정과 변경 이력 관리 기능 연동
- **직원 목록 조회 API**
  - 이름 또는 이메일, 사원번호, 부서명, 직함, 입사일 범위, 상태를 활용한 검색
  - 이름, 입사일, 사원번호 기준 정렬
  - 커서 기반 페이지네이션 및 다음 페이지 정보 반환

### 임찬혁

- **부서 관리 API**
  - 부서 등록, 수정, 삭제 및 상세 조회
  - 부서명 중복 검증 및 소속 직원이 존재하는 부서의 삭제 제한
  - 부서명 또는 설명을 활용한 부분 일치 검색
  - 이름 및 설립일 기준 정렬과 커서 기반 페이지네이션
- **파일 관리 API 및 저장소 구현**
  - `BinaryContent`를 통한 파일 메타데이터 관리
  - `FileStorage` 인터페이스 및 `LocalFileStorage` 구현체를 통한 파일 저장 책임 분리
  - 실제 파일은 로컬 디스크에 저장하고 메타데이터는 DB에 저장
  - 파일 ID 기반 다운로드 API 제공
  - 직원 프로필 이미지 등록·수정·삭제 및 백업 CSV·오류 로그 저장 기능 연동
  - 트랜잭션 완료 여부에 따른 파일 정리 처리 및 관련 테스트 작성
- **직원 삭제 API**
  - `DELETE /api/employees/{id}`를 통한 직원 삭제
  - 직원 존재 여부 검증 및 삭제 전 변경 이력 기록
  - 직원 정보 삭제 및 연관 프로필 이미지 파일 정리
  - 삭제 성공 시 HTTP 204 No Content 반환

### 김태경

- **직원 정보 변경 이력 기록**
  - 직원 등록·수정·삭제 시 변경 유형 및 사원번호 기록
  - 변경된 속성의 이전 값과 이후 값 비교 및 저장
  - 변경 시간, 요청 IP 주소, 사용자 메모 기록
  - 변경 이력과 직원 관리 기능 연동
- **변경 이력 목록 조회 API**
  - 사원번호, 메모, IP 주소, 변경 시간 범위 및 변경 유형을 활용한 검색
  - 복수 조건 AND 처리 및 IP·변경 시간 기준 정렬
  - 커서 기반 페이지네이션 적용
- **변경 이력 상세 및 건수 조회 API**
  - ID를 통한 변경 이력 상세 조회 및 속성별 변경 전후 값 반환
  - 최근 일주일 및 지정 기간의 변경 이력 건수 조회
  - 대시보드 통계 기능 연동

### 신승헌

- **백업 실행 및 필요 여부 판단** (장치욱과 공동 개발)
  - 수동 백업 요청 처리 및 백업 진행 이력 생성
  - 최근 성공 백업의 종료 시간과 직원 변경 이력의 최신 시간을 비교하여 백업 필요 여부 판단
  - 데이터 변경이 없는 경우 `SKIPPED` 상태 기록
  - `IN_PROGRESS` 상태 존재 여부 확인을 통한 중복 백업 요청 제한
- **CSV 백업 및 오류 로그 생성**
  - 직원 전체 데이터를 UTF-8 CSV 파일로 생성
  - JPA Stream과 `BufferedWriter`를 활용한 순차 처리
  - 1,000건 단위로 버퍼를 비우고 영속성 컨텍스트를 정리하여 CSV 생성 단계의 메모리 부담 완화
  - 백업 실패 시 오류 로그 생성 및 임시 파일 정리
  - 파일 관리 기능과 연동하여 백업 파일 다운로드 지원
- **자동 백업 스케줄러**
  - `@Scheduled`를 활용하여 설정된 주기로 백업 실행 (기본 1시간)
  - 자동 백업 작업자는 `system`, 수동 백업 작업자는 요청 IP로 기록
  - 수동 및 자동 백업의 공통 실행 로직 구성

### 장치욱

- **백업 이력 목록 조회 API**
  - `GET /api/backups`를 통한 백업 이력 조회
  - JPA Criteria API를 활용하여 작업자, 시작 시간 범위, 백업 상태에 따른 동적 검색 조건 구성
  - 작업자 부분 일치 검색 및 복수 조건 AND 처리
  - 시작 시간, 종료 시간, 상태에 따른 오름차순·내림차순 정렬
  - 종료 시간이 없는 백업 이력은 정렬 방향과 관계없이 마지막에 배치
  - 정렬 값과 ID를 함께 사용하는 커서 기반 페이지네이션 및 `size + 1` 조회를 통한 다음 페이지 존재 여부 판단
  - 검색 범위, 정렬 필드, 페이지 크기, 커서와 ID에 대한 요청 검증
- **최근 백업 정보 조회 API**
  - `GET /api/backups/latest`를 통한 상태별 최근 백업 정보 조회
  - 상태 미지정 시 `COMPLETED`를 기본값으로 적용
  - 종료 시간 내림차순 및 ID 보조 정렬을 통한 조회
  - 조회 결과가 없는 경우 HTTP 200과 JSON `null` 반환
  - 유효하지 않은 상태값에 대한 예외 처리 및 대시보드 연동
- **백업 성공 및 실패 상태 처리** (신승헌·임찬혁과 연동)
  - 백업 작업 결과에 따라 `COMPLETED` 또는 `FAILED`로 상태 갱신
  - 백업 종료 시간 기록 및 결과 파일 메타데이터 연동
  - 백업 실행 기능과 상태 갱신 로직의 책임 분리 및 트랜잭션 적용
  - 파일 관리 기능과 CSV·오류 로그 저장 연동

### 이가온

- **직원 현황 조회 API**
  - 전체 직원 수 집계
  - 직원 상태 및 입사일 조건에 따른 직원 수 조회
  - 이번 달 신규 입사자 수 집계 지원
  - 조회 대상이 존재하지 않는 경우 0 반환
- **직원 수 변동 추이 API**
  - 기본 월 단위 조회 시 최근 12개월간 직원 수 조회
  - 일, 주, 월, 분기, 연도 단위의 직원 수 변동 추이 조회
  - 직원 수 증감 및 증감률 계산
  - 입사일 및 변경 이력을 활용한 과거 직원 현황 복원
- **부서별 및 직무별 직원 분포 API**
  - 부서별 직원 수 및 비율 집계
  - 직무별 직원 수 및 비율 집계
  - 직원 상태에 따른 통계 조회
  - 집계 대상이 없는 경우 빈 목록 반환
- **대시보드 통계 관리 및 성능 최적화**
  - 통계 데이터 초기 생성 및 누락 데이터 복구
  - Spring Scheduler를 활용한 통계 데이터 자동 갱신
  - 직원 입사일 변경에 따른 과거 통계 소급 반영
  - 직원 데이터 500건 단위 분할 조회를 통한 메모리 사용량 최적화

---

## ERD

<!-- ERD 이미지 첨부 -->

[전체 ERD 확인하기](https://www.erdcloud.com/d/wkAuB3C5GTmm9xh9s)

직원, 부서, 파일 메타데이터, 직원 변경 이력, 백업 이력, 직원 통계 등의 도메인을 중심으로 데이터베이스를 설계하였습니다.

---

## 파일 구조

도메인 기반 패키지 구조를 적용하고, 각 도메인 내에서 Controller, Service, Repository, Entity, DTO, Mapper 등의 책임을 구분하였습니다.

```plaintext
.
├── src
│   ├── main
│   │   ├── java/discodeit/hrbank/demo
│   │   │   ├── domain
│   │   │   │   ├── backup
│   │   │   │   │   ├── controller
│   │   │   │   │   │   ├── api
│   │   │   │   │   │   └── BackupHistoryController.java
│   │   │   │   │   ├── converter
│   │   │   │   │   ├── dto
│   │   │   │   │   ├── entity
│   │   │   │   │   ├── mapper
│   │   │   │   │   ├── repository
│   │   │   │   │   │   └── BackupHistoryQueryRepositoryImpl.java
│   │   │   │   │   └── service
│   │   │   │   │       ├── BackupCsvManager.java
│   │   │   │   │       ├── BackupHistoryService.java
│   │   │   │   │       └── BackupService.java
│   │   │   │   ├── dashboard
│   │   │   │   │   ├── controller
│   │   │   │   │   │   └── api
│   │   │   │   │   ├── dto
│   │   │   │   │   ├── entity
│   │   │   │   │   ├── initializer
│   │   │   │   │   ├── mapper
│   │   │   │   │   ├── repository
│   │   │   │   │   ├── scheduler
│   │   │   │   │   │   └── DashboardStatisticsScheduler.java
│   │   │   │   │   └── service
│   │   │   │   ├── department
│   │   │   │   │   ├── controller
│   │   │   │   │   │   └── api
│   │   │   │   │   ├── dto
│   │   │   │   │   ├── entity
│   │   │   │   │   ├── mapper
│   │   │   │   │   ├── repository
│   │   │   │   │   └── service
│   │   │   │   ├── employee
│   │   │   │   │   ├── controller
│   │   │   │   │   │   └── api
│   │   │   │   │   ├── dto
│   │   │   │   │   ├── entity
│   │   │   │   │   ├── event
│   │   │   │   │   ├── mapper
│   │   │   │   │   ├── repository
│   │   │   │   │   │   └── projection
│   │   │   │   │   └── service
│   │   │   │   ├── file
│   │   │   │   │   ├── controller
│   │   │   │   │   │   └── api
│   │   │   │   │   ├── dto
│   │   │   │   │   ├── entity
│   │   │   │   │   ├── mapper
│   │   │   │   │   ├── repository
│   │   │   │   │   ├── service
│   │   │   │   │   └── storage
│   │   │   │   │       ├── FileStorage.java
│   │   │   │   │       └── LocalFileStorage.java
│   │   │   │   ├── global
│   │   │   │   │   ├── dto
│   │   │   │   │   │   └── CursorPageResponseDto.java
│   │   │   │   │   └── util
│   │   │   │   │       └── ClientIpExtractor.java
│   │   │   │   └── history
│   │   │   │       ├── controller
│   │   │   │       │   └── api
│   │   │   │       ├── dto
│   │   │   │       ├── entity
│   │   │   │       ├── mapper
│   │   │   │       ├── repository
│   │   │   │       │   └── projection
│   │   │   │       └── service
│   │   │   ├── global
│   │   │   │   └── exception
│   │   │   │       ├── BusinessLogicException.java
│   │   │   │       ├── ErrorResponse.java
│   │   │   │       ├── ExceptionCode.java
│   │   │   │       └── GlobalExceptionHandler.java
│   │   │   └── DemoApplication.java
│   │   └── resources
│   │       ├── static
│   │       ├── application.yaml
│   │       ├── application-local.yaml
│   │       ├── application-prod.yaml
│   │       ├── schema.sql
│   │       └── data.sql
│   └── test/java/discodeit/hrbank/demo
│       ├── domain
│       │   ├── backup
│       │   ├── dashboard
│       │   ├── department
│       │   ├── employee
│       │   ├── file
│       │   └── history
│       └── DemoApplicationTests.java
├── gradle/wrapper
├── build.gradle
├── settings.gradle
├── gradlew
├── gradlew.bat
├── .gitignore
└── README.md
```

---

## 주요 API

| 도메인 | Method | Endpoint | 기능 |
| --- | --- | --- | --- |
| 직원 | POST | `/api/employees` | 직원 등록 |
| 직원 | GET | `/api/employees` | 직원 목록 조회 |
| 직원 | GET | `/api/employees/{id}` | 직원 상세 조회 |
| 직원 | PATCH | `/api/employees/{id}` | 직원 정보 수정 |
| 직원 | DELETE | `/api/employees/{id}` | 직원 삭제 |
| 부서 | POST | `/api/departments` | 부서 등록 |
| 부서 | GET | `/api/departments` | 부서 목록 조회 |
| 부서 | GET | `/api/departments/{id}` | 부서 상세 조회 |
| 부서 | PATCH | `/api/departments/{id}` | 부서 수정 |
| 부서 | DELETE | `/api/departments/{id}` | 부서 삭제 |
| 변경 이력 | GET | `/api/change-logs` | 변경 이력 목록 조회 |
| 변경 이력 | GET | `/api/change-logs/{id}` | 변경 이력 상세 조회 |
| 변경 이력 | GET | `/api/change-logs/count` | 변경 이력 건수 조회 |
| 파일 | GET | `/api/files/{fileId}/download` | 파일 다운로드 |
| 백업 | POST | `/api/backups` | 수동 백업 실행 |
| 백업 | GET | `/api/backups` | 백업 이력 목록 조회 |
| 백업 | GET | `/api/backups/latest` | 최근 백업 정보 조회 |
| 통계 | GET | `/api/employees/count` | 직원 수 조회 |
| 통계 | GET | `/api/employees/stats/trend` | 직원 수 변동 추이 조회 |
| 통계 | GET | `/api/employees/stats/distribution` | 부서별·직무별 직원 분포 조회 |

---

## 협업 방식

- `main`, `develop`, `feature` 브랜치 기반 협업
- GitHub Issues 및 Projects를 활용한 이슈 단위 작업 관리
- 매일 오전 10시 데일리 스크럼 및 작업 현황 공유
- Pull Request 등록 후 24시간 이내 코드 리뷰 진행, 리뷰 승인 후 Merge
- 공통 설정 변경 시 팀원 간 사전 공유
- Notion을 통한 회의록, 요구사항, 코드 및 네이밍 컨벤션 관리

---

## 트러블슈팅

### 1. 대용량 직원 통계 집계 시 메모리 사용량 개선 (이가온)

#### 발생한 문제

- 통계 초기화 과정에서 반복적인 데이터베이스 조회를 줄였지만, 직원 수가 증가할수록 메모리 사용량이 증가하는 문제가 발생했습니다.

#### 원인 분석

- 전체 직원 상태를 Map에 저장하는 구조로 인해 많은 데이터를 메모리에 보관해야 했습니다.
- 통계 집계에 필요하지 않은 데이터까지 조회하면서 메모리 사용 부담이 증가했습니다.

#### 해결 방법

- DTO Projection을 활용하여 통계 집계에 필요한 데이터만 조회했습니다.
- Keyset Pagination을 적용하여 직원 데이터를 500건씩 분할 조회했습니다.
- Stream을 활용하여 직원 변경 이력을 순차적으로 처리했습니다.
- 사원번호를 기준으로 직원별 통계 결과를 누적하도록 개선했습니다.

#### 개선 결과

- 전체 직원 상태를 메모리에 보관하는 구조를 제거했습니다.
- H2 및 PostgreSQL 환경에서 성능 측정 및 통계 정합성 검증을 진행했습니다.

#### 배운 점 및 개선 사항

- 데이터베이스 조회 횟수와 메모리 사용량을 함께 고려해야 한다는 것을 배웠습니다.
- 대용량 데이터를 처리할 때 분할 조회와 순차 처리의 중요성을 이해했습니다.
- 성능 개선 과정에서도 기존 통계 결과가 동일하게 유지되는지 검증하는 것이 중요하다는 것을 배웠습니다.

---

### 2. H2와 PostgreSQL 간 쿼리 호환성 문제 해결

#### 발생한 문제

- H2 환경에서 정상적으로 동작하던 직원 수 조회 API가 PostgreSQL 환경에서 오류가 발생했습니다.
- 일부 검색 조건을 입력하지 않은 경우 직원 수를 정상적으로 조회할 수 없었습니다.

#### 원인 분석

- 기존 JPQL에서는 선택적인 검색 조건을 처리하기 위해 `IS NULL`을 사용했습니다.
- H2와 PostgreSQL의 매개변수 타입 추론 방식 차이로 인해 PostgreSQL에서 일부 NULL 매개변수의 데이터 타입을 판단하지 못하는 문제가 발생했습니다.

#### 해결 방법

- 기존 JPQL 쿼리를 JPA Criteria API 기반 동적 쿼리로 변경했습니다.
- 값이 존재하는 검색 조건만 쿼리에 추가하여 NULL 매개변수 처리 문제를 해결했습니다.
- 직원 목록 조회와 직원 수 조회의 공통 검색 조건을 하나의 메서드로 분리하여 중복 코드를 제거했습니다.

#### 개선 결과

- H2 및 PostgreSQL 환경에서 동일한 검색 조건을 처리할 수 있도록 개선했습니다.
- 검색 조건의 유무에 따른 직원 수 조회 테스트를 보강했습니다.

#### 배운 점 및 개선 사항

- 동일한 쿼리라도 데이터베이스에 따라 동작 방식이 달라질 수 있다는 것을 배웠습니다.
- 동적 쿼리를 활용하여 선택적인 검색 조건을 유연하게 처리하는 방법을 익혔습니다.
- 개발 단계에서도 운영 환경과 동일한 데이터베이스를 활용한 테스트가 중요하다는 것을 깨달았습니다.


### 1. 대용량 이미지 업로드 시 응답이 오지 않는 문제 (최승용)

#### 발생한 문제

- 프로필 이미지가 크면 500 "서버 내부 오류"가 나거나, 아예 응답 없이 연결이 끊김

#### 원인 분석

- multipart 크기 설정이 없어서 Spring 기본값(파일 1MB)이 적용됨
- `MaxUploadSizeExceededException`을 처리하는 핸들러가 없어서 500으로 응답
- Tomcat `max-swallow-size`(기본 2MB)를 넘는 요청은 본문을 버리지 않고 연결을 끊음

#### 해결 방법

- `max-file-size`, `max-request-size` 설정
- `max-swallow-size: -1` 설정
- 전역 핸들러에서 400과 명확한 메시지로 응답

#### 배운 점 및 개선 사항

- 예외가 컨트롤러에 도달하기 전(서블릿 컨테이너 단계)에도 발생할 수 있다.

---

### 2. @RequestPart 이름 불일치로 프로필이 조용히 무시된 문제

#### 발생한 문제

- 이미지를 보내도 `profileImageId`가 null이고, 에러도 없음

#### 원인 분석

- 코드는 `@RequestPart("profileImage")`, Swagger와 프론트는 `profile`로 전송
- `required = false`라서 예외 없이 null이 들어감

#### 해결 방법

- 파트명을 Swagger 명세(`profile`)에 맞춤

#### 배운 점 및 개선 사항

- `required = false`는 실수를 숨길 수 있다.
- API 명세와 파라미터 이름을 대조하는 습관

---

### 3. Criteria API 동적 쿼리에서 생긴 연쇄 에러 (목록 조회)

#### 발생한 문제

- `Could not resolve attribute 'departmentName'`
- `No enum constant ...EmployeeStatus.%ACTIVE%`
- 날짜 파싱 에러

#### 원인 분석

- `root.get()`에 엔티티 필드명이 아니라 DTO 필드명을 넣음
- 완전 일치와 범위 조건에 LIKE용 패턴 함수(`%값%`)를 적용함

#### 해결 방법

- `department.name` 경로 탐색
- `hireDate` 하나로 범위 비교
- 상태는 `equal`로 값 그대로 비교

#### 배운 점 및 개선 사항

- DTO 필드와 엔티티 필드의 구분
- 조건 종류(부분 일치, 범위, 완전 일치)별로 쓰는 연산이 다르다.
- 스택 트레이스에서 `Caused by`와 내 패키지 줄을 찾는 법


### 1. 백업 종료 시간이 null인 데이터의 정렬 문제 (장치욱)

#### 발생한 문제

백업 이력을 종료 시간(`endedAt`) 기준으로 정렬할 때, 백업이 진행 중인 `IN_PROGRESS` 상태의 데이터는 종료 시간이 존재하지 않아 정렬 방향에 따라 목록의 앞부분에 배치될 수 있었습니다.

요구사항에서는 오름차순과 내림차순에 관계없이 종료 시간이 없는 데이터를 항상 목록의 마지막에 배치해야 했습니다.

#### 원인 분석

- 일반적인 `ASC`, `DESC` 정렬만으로는 `null` 값의 위치를 일관되게 제어하기 어려웠습니다.
- 데이터베이스마다 `null` 값에 대한 기본 정렬 방식이 다를 수 있었습니다.
- 종료 시간이 `null`인 데이터가 여러 건 존재할 경우 종료 시간만으로는 데이터 간 정렬 순서를 구분할 수 없었습니다.

#### 해결 방법

- JPA Criteria API의 `CASE WHEN` 표현식을 활용하여 종료 시간이 `null`인 데이터에는 1, 종료 시간이 존재하는 데이터에는 0을 부여했습니다.
- 해당 값을 우선 오름차순으로 정렬한 후, 사용자가 요청한 종료 시간 정렬 조건을 적용했습니다.
- 종료 시간이 동일하거나 `null`인 데이터는 ID를 보조 정렬 기준으로 사용했습니다.

이를 통해 정렬 방향과 관계없이 종료 시간이 없는 데이터를 항상 목록의 마지막에 배치하도록 구현했습니다.

#### 배운 점 및 개선 사항

- 단순히 오름차순과 내림차순을 적용하는 것만으로는 비즈니스 요구사항을 충족하기 어려울 수 있다는 점을 배웠습니다.
- Criteria API를 활용하면 일반적인 정렬 조건뿐만 아니라 조건에 따른 정렬 우선순위도 직접 구성할 수 있다는 점을 학습했습니다.
- 정렬 조건을 구현할 때 정상적인 데이터뿐만 아니라 `null` 값과 중복된 값에 대한 처리도 함께 고려해야 한다는 점을 알게 되었습니다.
- 향후 다양한 정렬 방향과 `null` 데이터 조합에 대한 테스트를 보완하여 정렬의 안정성을 높이고자 합니다.

---

### 2. 커서 기반 페이지네이션에서 동일한 정렬 값에 따른 데이터 누락 문제

#### 발생한 문제

백업 이력 목록 조회에 커서 기반 페이지네이션을 적용하는 과정에서 동일한 시작 시간, 종료 시간 또는 백업 상태를 가진 데이터가 페이지 경계에 위치할 경우 일부 데이터가 누락될 가능성이 있었습니다.

특히 백업 상태는 한정된 Enum 값으로 구성되어 있어 동일한 정렬 값을 가진 데이터가 다수 존재할 수 있었습니다.

#### 원인 분석

- 정렬 값만을 커서로 사용하면 동일한 값을 가진 여러 데이터를 구분할 수 없었습니다.
- 다음 페이지 조회 시 커서 값보다 크거나 작은 데이터만 조회하면 동일한 정렬 값을 가진 나머지 데이터가 조회 대상에서 제외될 수 있었습니다.
- 종료 시간이 `null`인 데이터는 일반적인 크기 비교 연산만으로 다음 페이지 조회 조건을 구성하기 어려웠습니다.

#### 해결 방법

- 정렬 값과 데이터의 고유 ID를 함께 사용하는 복합 커서 방식을 적용했습니다.
- `cursor`와 `idAfter`를 함께 전달받아 다음 페이지 조회 조건을 구성했습니다.
- 정렬 값이 동일한 경우 ID를 추가로 비교하여 아직 조회하지 않은 데이터를 조회하도록 구현했습니다.
- 종료 시간이 `null`인 데이터는 ID를 기준으로 조회할 수 있도록 별도의 커서 조건을 구성했습니다.
- 요청한 페이지 크기보다 한 건을 추가로 조회하는 `size + 1` 방식을 적용하여 별도의 다음 페이지 확인 쿼리 없이 `hasNext`를 판단하도록 구현했습니다.
- 전체 검색 결과 개수를 조회할 때는 커서 조건을 제외하여 페이지 이동에 영향을 받지 않도록 처리했습니다.

#### 배운 점 및 개선 사항

- 커서 기반 페이지네이션에서는 정렬 기준과 다음 페이지 조회 조건이 반드시 일치해야 한다는 점을 배웠습니다.
- 정렬 값의 고유성이 보장되지 않는 경우 ID와 같은 고유 식별자를 보조 정렬 기준으로 사용해야 한다는 점을 이해했습니다.
- 페이지네이션은 단순히 데이터를 나누어 반환하는 기능이 아니라 데이터의 누락과 중복을 방지할 수 있도록 설계해야 한다는 점을 알게 되었습니다.
- 향후 대량의 백업 이력 데이터를 활용하여 페이지 경계에서의 데이터 정합성을 검증하고, 복합 인덱스 적용을 통한 조회 성능 개선도 고려하고자 합니다.

---

### 3. 백업 상태별 정렬과 커서 비교 기준의 불일치 문제

#### 발생한 문제

백업 상태를 기준으로 정렬하고 커서 기반 페이지네이션을 적용할 때, 목록 조회에 사용되는 상태 정렬 순서와 다음 페이지 조회에 사용되는 상태 비교 기준이 일치하지 않으면 데이터가 누락되거나 중복 조회될 가능성이 있었습니다.

#### 원인 분석

- 백업 상태는 `IN_PROGRESS`, `COMPLETED`, `FAILED`, `SKIPPED`의 Enum 값으로 관리되고 있었습니다.
- Java Enum의 선언 순서와 데이터베이스에 저장된 문자열의 정렬 순서가 반드시 일치하는 것은 아니었습니다.
- 목록 조회와 커서 비교에서 서로 다른 정렬 기준을 사용하면 페이지 간 데이터의 일관성을 보장하기 어려웠습니다.

#### 해결 방법

- `getStatusSortRank()` 메서드를 활용하여 각 백업 상태에 명시적인 정렬 순서를 부여했습니다.
- JPA Criteria API의 `CASE WHEN` 표현식을 사용하여 상태별 정렬 기준을 구성했습니다.
- 목록 조회와 커서 비교에 동일한 상태별 정렬 순서를 적용했습니다.
- 동일한 백업 상태를 가진 데이터는 ID를 보조 정렬 기준으로 사용하여 데이터 간 순서를 구분했습니다.

이를 통해 백업 상태 기준 정렬과 커서 기반 페이지네이션의 조회 기준이 일관되도록 구현했습니다.

#### 배운 점 및 개선 사항

- Java에서 관리하는 Enum과 데이터베이스에서 관리하는 값의 정렬 방식에 차이가 발생할 수 있다는 점을 배웠습니다.
- 동적 쿼리를 구현할 때 각각의 조회 조건뿐만 아니라 정렬과 페이지네이션 사이의 연관성도 고려해야 한다는 점을 이해했습니다.
- 명시적인 정렬 기준을 정의함으로써 Enum 선언 순서나 데이터베이스의 기본 문자열 정렬 방식에 대한 의존성을 줄일 수 있었습니다.
- 향후 백업 상태가 추가되거나 변경될 경우에도 정렬 기준을 일관되게 유지할 수 있도록 상태별 정렬 규칙의 공통화와 테스트 코드 보완을 고려하고자 합니다.


### 1. 변경 이력 엔티티 생성 로직 중복 및 불완전한 연관관계 생성 가능성 (김태경)

#### 발생한 문제

- 직원 등록(`recordCreated`), 수정(`recordUpdated`), 삭제(`recordDeleted`) 이력을 저장할 때마다 `HistoryService` 내부에 빌더를 통한 엔티티 생성, `DiffLog` 연관관계 연결, `save()` 호출 코드가 반복되어 서비스 메서드가 길어졌습니다.
- 외부에서 빌더를 직접 호출할 경우 `DiffLog` 연관관계가 누락된 불완전한 이력 엔티티가 생성될 수도 있었습니다.

#### 원인 분석

- `EmployeeChangeHistory`에 `@Builder`가 열려 있어 엔티티 생성 시 `addDiffLog()` 호출이 강제되지 않았습니다.
- 세 가지 이력 기록 메서드(`recordCreated`, `recordUpdated`, `recordDeleted`)가 동일한 엔티티 조립 및 저장 절차를 각각 중복 구현하고 있었습니다.

#### 해결 방법

- 엔티티 생성 책임을 정적 팩토리 메서드로 캡슐화하고, 서비스의 저장 절차를 공통 메서드로 수정했습니다.

#### 배운 점 및 개선 사항

- 객체를 편하게 생성하기 위해 `@Builder`를 사용하기보다 연관관계 설정처럼 생성 시 반드시 함께 보장되어야 하는 규칙이 있을 때는 정적 팩토리 메서드로 생성하는 것이 도메인 일관성을 지키는 데 효과적임을 배웠습니다.

---

### 2. 직원 CUD 시 변경 이력 자동 기록 및 클라이언트 IP 추출 누락 문제

#### 발생한 문제

- `HttpServletRequest.getRemoteAddr()`만 사용하면 실제 클라이언트 IP가 아닌 프록시 주소가 기록될 수 있으며, `request`나 `remoteAddr`가 `null` 또는 공백일 때 방어 처리가 없으면 예외나 제약 위반이 발생할 수 있었습니다.
- 직원 수정(`update`)의 경우 엔티티 값이 변경되기 전에 변경 전 스냅샷(`EmployeeSnapshot`)을 확보해야 변경 전/후 비교(`DiffLog`)가 가능합니다.

#### 해결 방법

공통 IP 추출 유틸리티를 분리하고 직원 CUD 흐름과 변경 이력 기록(`HistoryService`)을 연동했습니다.

- **공통 IP 추출 유틸리티(`ClientIpExtractor`) 구현:** `X-Forwarded-For` 헤더를 우선 확인해 첫 번째 IP를 추출하고, `request` 또는 `remoteAddr`가 `null`/공백인 경우 `"unknown"`으로 처리했습니다.
- **직원 CUD 이력 연동:** `EmployeeController`의 등록/수정/삭제 요청에서 `ClientIpExtractor.extract(request)`로 IP를 추출해 서비스로 전달하고, `EmployeeService.create()` 저장 후 `historyService.recordCreated()`를 호출하도록 연동했습니다.

#### 배운 점 및 개선 사항

- 실제 배포 환경에서는 `getRemoteAddr()` 대신 `X-Forwarded-For` 등의 프록시 헤더를 고려해야 한다는 점과, DB의 `NOT NULL` 제약을 지키기 위한 방어 로직의 중요성을 배웠습니다.
- JPA 영속성 컨텍스트에서 관리되는 엔티티는 상태 변경 시 이전 값이 덮어씌워지므로, 변경 이력(diff)을 정확히 남기려면 수정 직전 시점의 상태를 스냅샷(`EmployeeSnapshot`)으로 먼저 캡처해 두어야 한다는 점을 배웠습니다.

---

### 3. 변경 이력 상세 조회 성능 및 도메인 예외 처리 불일치 문제

#### 발생한 문제

- 변경 이력 단건 상세 조회(`GET /api/change-logs/{id}`) 시 변경 상세 내역(`diffs`)을 함께 조회해야 했습니다.
- 목록·건수 조회 및 파라미터 검증 과정에서 도메인별 예외 처리 방식이 `IllegalArgumentException`이나 `ResponseStatusException`으로 나뉘어 있어 전역 `ErrorResponse` 규격과 통일할 필요가 있었습니다.

#### 원인 분석

- `EmployeeChangeHistory`와 연관된 `diffLogs` 조회 시 지연 로딩에 따른 추가 쿼리 발생이나 `INNER JOIN` 사용 시 `diffLogs`가 없는 이력이 누락될 여지가 있었습니다.
- `ChangeLogSearchRequestDto`, `HistoryController`, `HistoryService`에서 직접 던지는 예외가 프로젝트 공통 예외(`BusinessLogicException` / `ExceptionCode`)와 일치하지 않는 구간이 있었습니다.

#### 해결 방법

상세 조회 쿼리를 수정하고 변경 이력 도메인의 예외 처리를 `BusinessLogicException`과 `ExceptionCode`로 통일했습니다.

- **`LEFT JOIN FETCH` 단건 상세 조회:** `EmployeeChangeHistoryRepository.findWithDiffLogsById`에 `LEFT JOIN FETCH`를 적용해 한 번의 조회로 상세 이력을 가져오면서 `diffLogs`가 없는 이력도 누락 없이 조회되도록 했습니다.
- **도메인 전용 `ExceptionCode` 추가:** `CHANGE_LOG_NOT_FOUND` 및 `CHANGE_LOG_INVALID_*` 코드를 정의하고, `ChangeLogSearchRequestDto` 내부 검증과 `parseSortDirection()`에서 `BusinessLogicException`을 직접 발생시키도록 변경했습니다.
- **컨트롤러·서비스 예외 정리:** `HistoryController.getAllChangeLogs()`의 `try-catch` 및 `ResponseStatusException`을 제거하고, `HistoryService.countChangeLogs()`의 날짜 범위 역전 예외를 `ExceptionCode.INVALID_DATE_TIME_RANGE`로 교체했습니다.

#### 배운 점 및 개선 사항

- 연관 컬렉션을 조회할 때 `INNER JOIN FETCH`와 `LEFT JOIN FETCH`의 결과 차이를 이해하고, 하위 데이터가 비어 있을 수 있는 단건 상세 조회에서는 `LEFT JOIN FETCH`가 안전하다는 점을 배웠습니다.
- 도메인 전반의 예외를 공통 `BusinessLogicException`과 `ExceptionCode`로 통일하면 컨트롤러의 중복 `try-catch`를 줄이고 프론트엔드에 일관된 에러 응답 스펙(`ErrorResponse`)을 제공할 수 있음을 확인했습니다.


### 1. 대량 데이터 백업 과정에서 발생할 수 있는 OOM 문제 (신승헌)

#### 발생한 문제

- 전체 직원 데이터를 CSV로 백업할 때, 데이터를 한 번에 조회하면 메모리 사용량이 증가하여 OOM이 발생할 가능성이 있었습니다.

#### 원인 분석

- 조회한 엔티티가 메모리에 적재되고, JPA 영속성 컨텍스트에서도 계속 관리되면서 메모리 부담이 누적될 수 있었습니다.

#### 해결 방법

- JPA Stream과 Iterator를 활용해 데이터를 순차적으로 조회하고 CSV 파일에 기록하도록 변경했습니다.
- Fetch Size를 1,000으로 설정하고, 1,000건마다 `BufferedWriter.flush()`와 `EntityManager.clear()`를 호출하도록 구현했습니다.
- `EntityGraph`를 적용해 필요한 연관 데이터도 함께 조회하도록 구성했습니다.

#### 배운 점 및 개선 사항

- 대량 데이터 처리에서는 조회 방식뿐만 아니라 영속성 컨텍스트와 파일 출력 버퍼의 메모리 관리도 중요하다는 것을 배웠습니다.
- 향후 실제 대량 데이터 환경에서 메모리 사용량과 처리 시간을 측정해 적절한 배치 크기를 검증하고 개선할 필요가 있습니다.

---

### 2. 백업 및 오류 로그 파일 생성 과정에서 발생하는 예외 상황

#### 발생한 문제

- CSV 파일 생성 및 기록에 실패할 수 있으며, 실패 후 임시 파일 삭제나 오류 로그 생성 과정에서도 추가 예외가 발생할 수 있었습니다.

#### 원인 분석

- 백업은 파일 생성, 기록, 저장, 이력 갱신 등 여러 단계로 이루어져 있어 각 단계에서 발생하는 예외를 고려해야 했습니다.
- 특히 후속 정리 과정에서 발생한 예외가 최초 예외를 덮어쓰면 실제 장애 원인을 파악하기 어려웠습니다.

#### 해결 방법

- 파일 생성 및 기록 실패 시 임시 파일을 정리하고, 백업 이력을 `FAILED` 상태로 갱신하도록 처리했습니다.
- 임시 파일 삭제에 실패하더라도 오류 로그 생성과 이력 갱신을 진행하도록 예외 처리 흐름을 구성했습니다.
- `addSuppressed()`를 활용해 후속 처리 중 발생한 예외를 최초 예외에 추가하여 여러 예외 정보를 보존했습니다.

#### 배운 점 및 개선 사항

- 예외 처리는 최초 오류를 전달하는 것뿐만 아니라, 실패 이후의 정리 과정에서 발생할 수 있는 예외까지 고려해야 한다는 것을 배웠습니다.
- 향후 파일 저장 과정에서 스트림 기반 처리를 적용하고, 예외 유형별 로깅 및 복구 전략을 구체화하면 안정성을 더욱 높일 수 있을 것입니다.




---

## 프로젝트 회고록

이번 프로젝트는 부트캠프에서 처음으로 여러 팀원과 함께 진행한 프로젝트로, Spring Boot 기반의 RESTful API 설계와 JPA를 활용한 데이터 관리 등 전반적인 백엔드 개발 과정과 협업을 경험할 수 있었습니다.

다만 개발 초기에 도메인 간 의존성과 작업 우선순위를 충분히 고려하지 않아 기능 연동에 어려움이 있었으며, 세부적인 코드 컨벤션을 정하지 않아 코드 충돌을 해결하는 과정에서도 아쉬움이 남았습니다. 또한 Criteria API를 활용한 동적 쿼리 구현 과정에서 필드명과 타입 처리에 대한 이해가 부족했음을 느꼈습니다.

다음 프로젝트에서는 공통 엔티티와 Repository 구축을 우선적으로 진행하고, 인터페이스와 DTO 규약, 세부적인 코드 컨벤션을 사전에 정하여 협업의 효율성을 높이고 싶습니다. 또한 QueryDSL과 같은 새로운 기술도 활용해 보며 기술적인 역량을 발전시키고자 합니다.

### 발표 자료

<!-- PPT 또는 PDF 링크 첨부 -->

### 시연 영상

(https://drive.google.com/file/d/1fBy6ed383Ad8K4OLWdtfIROpIsjQ66x1/view?usp=sharing)
