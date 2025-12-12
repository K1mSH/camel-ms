# Camel Sync Manager

Spring Boot + Apache Camel 기반의 DB 동기화 및 프로시저 관리 시스템

## 주요 기능

### 1. 프로시저 관리
- SQL 프로시저 등록/수정/삭제
- Cron 기반 스케줄 실행
- 수동 실행 지원
- 실행 로그 및 이력 관리
- 실행 상태 모니터링 (성공/실패/실행중)

### 2. DB 연결 관리
- 다중 데이터베이스 연결 관리
- 동적 DataSource 생성
- 연결 테스트 기능
- 비밀번호 AES-256-GCM 암호화 저장
- Oracle, MySQL, PostgreSQL, MariaDB, SQL Server 지원

### 3. 모듈 모니터링
- 외부 모듈 상태 체크
- 연결 상태 대시보드
- 장애 로그 관리
- 자동 새로고침 (30초)

### 4. 테이블 매핑
- Source-Target 컬럼 매핑 설정
- 데이터 변환 규칙 정의
- PK/필수값 설정

## 기술 스택

- **Backend**: Spring Boot 3.x, Apache Camel
- **Database**: JPA/Hibernate, HikariCP
- **Frontend**: Thymeleaf, Bootstrap 5, Bootstrap Icons
- **Build**: Gradle

## 실행 방법

### 요구사항
- Java 17+
- Gradle 8.x

### 빌드
```bash
./gradlew clean build
```

### 실행
```bash
./gradlew bootRun
```

또는

```bash
java -jar build/libs/dbsync-manager-camel-1.0.0.jar
```

### 접속
- URL: http://localhost:8087
- 기본 진입점: `/procedure` (프로시저 관리)

## 설정

### application.properties
```properties
# 서버 설정
server.port=8080

# 데이터베이스 설정
spring.datasource.url=jdbc:oracle:thin:@localhost:1521:xe
spring.datasource.username=user
spring.datasource.password=password
spring.datasource.driver-class-name=oracle.jdbc.OracleDriver

# JPA 설정
spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=false
```

## 프로젝트 구조

```
src/main/java/com/gims/camel/
├── config/          # 설정 클래스
├── controller/      # API 및 View 컨트롤러
├── dto/             # 데이터 전송 객체
├── entity/          # JPA 엔티티
├── repository/      # JPA 리포지토리
├── route/           # Camel 라우트
├── service/         # 비즈니스 로직
└── util/            # 유틸리티 클래스

src/main/resources/
├── templates/       # Thymeleaf 템플릿
│   ├── connection/  # DB 연결 관리
│   ├── mapping/     # 테이블 매핑
│   ├── monitoring/  # 모듈 모니터링
│   └── procedure/   # 프로시저 관리
└── application.properties
```

## API 엔드포인트

### 프로시저 API
| Method | URL | 설명 |
|--------|-----|------|
| GET | `/api/procedure/list` | 프로시저 목록 조회 |
| GET | `/api/procedure/{id}` | 프로시저 상세 조회 |
| POST | `/api/procedure/save` | 프로시저 저장 |
| POST | `/api/procedure/{id}/execute` | 프로시저 실행 |
| POST | `/api/procedure/{id}/toggle` | 활성화/비활성화 |
| GET | `/api/procedure/logs` | 실행 로그 조회 |

### DB 연결 API
| Method | URL | 설명 |
|--------|-----|------|
| GET | `/api/connection/list` | 연결 목록 조회 |
| GET | `/api/connection/active` | 활성 연결 목록 |
| POST | `/api/connection/save` | 연결 저장 |
| POST | `/api/connection/{id}/test` | 연결 테스트 |
| DELETE | `/api/connection/{id}` | 연결 삭제 |

### 모니터링 API
| Method | URL | 설명 |
|--------|-----|------|
| GET | `/api/monitoring/status` | 모듈 상태 조회 |
| POST | `/api/monitoring/status/check` | 전체 상태 체크 |
| POST | `/api/monitoring/status/check/{id}` | 개별 모듈 체크 |
| GET | `/api/monitoring/logs` | 장애 로그 조회 |

## 화면 구성

| 경로 | 화면 |
|------|------|
| `/procedure` | 프로시저 관리 대시보드 |
| `/procedure/logs` | 실행 로그 |
| `/connection` | DB 연결 관리 |
| `/monitoring` | 모듈 모니터링 대시보드 |
| `/monitoring/logs` | 장애 로그 |
| `/mapping` | 테이블 매핑 목록 |

## 데이터베이스 테이블

- `DB_PROCEDURE_TB` - 프로시저 정보
- `PROCEDURE_EXEC_LOG_TB` - 프로시저 실행 로그
- `DB_CONNECTION_TB` - DB 연결 정보
- `SYNC_MODULE_TB` - 동기화 모듈 정보
- `MODULE_STATUS_LOG_TB` - 모듈 상태 로그
- `TABLE_MAPPING_TB` - 테이블 매핑 정보
- `COLUMN_MAPPING_TB` - 컬럼 매핑 정보
