# HR Bank Railway 배포

## 배포 전

1. `develop`에서 테스트와 빌드를 확인하고 검토한 변경을 PR로 `main`에 병합한다. Railway 앱 서비스의 배포 브랜치를 `main`으로 지정하고 배포 커밋을 확인한다.
2. JDK 17로 `./gradlew clean test bootJar`를 실행한다. Windows에서는 `gradlew.bat clean test bootJar`를 사용한다.
3. [Railway 요금제](https://docs.railway.com/pricing/free-plan)에서 볼륨 수와 사용량을 확인한다. Free 플랜의 볼륨 1개를 PostgreSQL이 쓰면 같은 프로젝트의 앱에 파일 보존용 볼륨을 추가할 수 없다. 파일 보존이 필요하면 외부 PostgreSQL과 앱 볼륨 조합 또는 추가 볼륨을 지원하는 환경을 선택한다. 앱이 절전 상태인 동안에는 Spring 스케줄러가 실행되지 않는다.

## PostgreSQL 최초 설정

앱을 시작하기 전에 배포 전용 PostgreSQL을 준비한다. DataGrip에서 대상 DB와 스키마를 확인하고 **빈 DB에서 한 번만** [schema.sql](../src/main/resources/schema.sql)을 실행한다. 기존 DB는 테이블과 제약 조건의 차이만 검토해 반영한다. `prod`에서는 자동 테이블 생성과 더미 데이터 입력을 모두 끈다.

```sql
SELECT current_database(), current_schema();
SELECT table_name FROM information_schema.tables
WHERE table_schema = 'public' AND table_type = 'BASE TABLE'
ORDER BY table_name;
```

초기화 후 프로젝트 테이블 7개를 확인한다. 접속 정보가 담긴 화면이나 비밀번호를 저장소에 올리지 않는다.

## 앱 서비스 설정

[Railpack](https://railpack.com/languages/java/)을 사용한다. 같은 프로젝트의 DB 서비스 이름이 `Postgres`일 때 앱의 Variables에 다음 값을 입력한다. 서비스 이름이 다르면 참조 이름도 바꾼다.

```dotenv
RAILPACK_JDK_VERSION=17
SPRING_PROFILES_ACTIVE=prod
DB_URL=jdbc:postgresql://${{Postgres.PGHOST}}:${{Postgres.PGPORT}}/${{Postgres.PGDATABASE}}
DB_USERNAME=${{Postgres.PGUSER}}
DB_PASSWORD=${{Postgres.PGPASSWORD}}
SCHEDULER_BACKUP_RATE=PT1H
```

외부 DB는 공급자가 요구하는 SSL 옵션을 포함한 JDBC URL과 해당 사용자 정보를 직접 등록한다. 앱은 Railway의 `PORT`를 사용하며 값이 없으면 8080을 사용한다.

[앱 볼륨](https://docs.railway.com/volumes)을 `/data`에 연결한 경우 아래 값을 추가한다. 최종 이미지·CSV·실패 로그는 파일 저장소에 보관한다. CSV와 로그 작업 경로는 임시 경로다.

```dotenv
FILE_STORAGE_PATH=/data/files
BACKUP_CSV_PATH=/tmp/hrbank-csv
BACKUP_LOG_PATH=/tmp/hrbank-log
```

볼륨 없이 경로만 지정하면 재배포 후 DB에 메타데이터만 남을 수 있다.

## 배포 확인

- [ ] 앱 시작 로그에서 `prod`, PostgreSQL 연결과 대시보드 통계 초기화 완료를 확인하고 앱 서비스에서 공개 도메인을 생성한다. 공개 테스트에는 가상 직원 정보만 사용한다.
- [ ] 배포 주소의 `/index.html`, `/swagger-ui/index.html`, `/v3/api-docs`에 접근한다.
- [ ] 부서 생성, 이미지 포함 직원 등록·수정, 변경 이력, 대시보드 추이와 수동 백업을 확인한다.
- [ ] 테스트 중 `SCHEDULER_BACKUP_RATE=PT1M`으로 설정해 직원 변경 후 자동 백업의 작업자 `system`과 완료 상태를 확인한다. 확인 후 `PT1H`로 복원한다.
- [ ] 재배포 전후 같은 파일 ID로 `/api/files/{id}/download`를 호출해 이미지, 백업 CSV, 테스트 환경에서 생성한 실패 로그의 내용을 비교한다.
- [ ] 팀에 배포 주소와 Swagger 경로를 공유하고 #30에 확인 결과와 남은 제약을 기록한다.
