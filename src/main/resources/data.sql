-- ==========================================
-- 1. 부서 (departments) - 5건
-- ==========================================
INSERT INTO departments (name, description, established_date, created_at, updated_at)
VALUES ('인사팀', '채용, 평가, 보상 및 조직문화 관리', '2018-03-01', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
       ('백엔드개발팀', '핵심 서버 및 API 아키텍처 개발', '2019-05-15', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
       ('프론트엔드개발팀', '웹 및 모바일 사용자 인터페이스 개발', '2019-06-01', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
       ('기획팀', '서비스 로드맵 수립 및 프로덕트 매니징', '2020-01-10', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
       ('영업마케팅팀', 'B2B 영업 및 브랜드 마케팅 전략 수행', '2021-08-20', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);


-- ==========================================
-- 2. 파일 (files) - 7건
-- ==========================================
INSERT INTO files (file_name, file_type, size, storage_path, created_at)
VALUES ('profile_emp001.png', 'image/png', 102400, '/storage/profiles/profile_emp001.png',
        CURRENT_TIMESTAMP),
       ('profile_emp002.jpg', 'image/jpeg', 204800, '/storage/profiles/profile_emp002.jpg',
        CURRENT_TIMESTAMP),
       ('profile_emp003.png', 'image/png', 153600, '/storage/profiles/profile_emp003.png',
        CURRENT_TIMESTAMP),
       ('profile_emp004.jpg', 'image/jpeg', 184320, '/storage/profiles/profile_emp004.jpg',
        CURRENT_TIMESTAMP),
       ('profile_emp005.png', 'image/png', 98304, '/storage/profiles/profile_emp005.png',
        CURRENT_TIMESTAMP),
       ('employee_backup_20261207.csv', 'text/csv', 524288,
        '/storage/backups/employee_backup_20261207.csv',
        '2026-12-07 10:00:00+09:00'),
       ('backup_error_20261208.log', 'text/plain', 12288, '/storage/logs/backup_error_20261208.log',
        '2026-12-08 10:00:00+09:00');


-- ==========================================
-- 3. 직원 (employees) - 7건
-- ==========================================
INSERT INTO employees (employee_number, name, email, department_id, position, hire_date, status,
                       created_at, updated_at,
                       profile_image_id)
VALUES ('EMP-2020-001', '김민준', 'minjun.kim@hrbank.com', 1, '팀장', '2020-03-02', 'ACTIVE',
        '2026-11-29 09:00:00+09:00',
        '2026-12-08 14:00:00+09:00', 1),
       ('EMP-2021-002', '이서연', 'seoyeon.lee@hrbank.com', 2, '시니어 개발자', '2021-04-12', 'ACTIVE',
        '2026-11-30 09:00:00+09:00', '2026-12-09 11:00:00+09:00', 2),
       ('EMP-2021-003', '박도윤', 'doyoon.park@hrbank.com', 2, '주니어 개발자', '2021-11-01', 'ACTIVE',
        '2026-12-01 09:00:00+09:00', '2026-12-06 15:00:00+09:00', 3),
       ('EMP-2022-004', '최지우', 'jiwoo.choi@hrbank.com', 3, '프론트엔드 리드', '2022-02-14', 'ON_LEAVE',
        '2026-12-02 09:00:00+09:00', '2026-12-04 16:00:00+09:00', 4),
       ('EMP-2022-005', '정하준', 'hajun.jung@hrbank.com', 4, '프로덕트 오너', '2022-07-04', 'ACTIVE',
        '2026-12-03 09:00:00+09:00', '2026-12-09 13:00:00+09:00', 5),
       ('EMP-2023-006', '강서아', 'seoa.kang@hrbank.com', 5, '마케팅 매니저', '2023-01-09', 'ACTIVE',
        '2026-12-04 09:00:00+09:00', '2026-12-05 10:00:00+09:00', NULL),
       ('EMP-2023-007', '조현우', 'hyunwoo.cho@hrbank.com', 3, '웹 개발자', '2023-05-22', 'RESIGNED',
        '2026-12-05 09:00:00+09:00', '2026-12-07 18:00:00+09:00', NULL);


-- ==========================================
-- 4. 백업 이력 (backup_histories) - 5건
-- ==========================================
INSERT INTO backup_histories (worker, started_at, ended_at, status, file_id)
VALUES ('system', '2026-12-05 02:00:00+09:00', '2026-12-05 02:00:15+09:00', 'COMPLETED', 6),
       ('system', '2026-12-06 02:00:00+09:00', '2026-12-06 02:00:00+09:00', 'SKIPPED', NULL),
       ('192.168.0.15', '2026-12-07 10:00:00+09:00', '2026-12-07 10:00:12+09:00', 'COMPLETED', 6),
       ('system', '2026-12-08 10:00:00+09:00', '2026-12-08 10:00:05+09:00', 'FAILED', 7),
       ('system', '2026-12-09 02:00:00+09:00', '2026-12-09 02:00:00+09:00', 'SKIPPED', NULL);


-- ==========================================
-- 5. 직원 변경 이력 (employee_change_histories) - 5건
-- ==========================================
INSERT INTO employee_change_histories (type, ip_address, created_at, employee_id, employee_number,
                                       employee_name,
                                       profile_image_id, memo)
VALUES ('CREATED', '192.168.0.10', '2026-11-29 09:00:00+09:00', 1, 'EMP-2020-001', '김민준', 1,
        '신규 입사자 등록'),
       ('CREATED', '192.168.0.10', '2026-11-30 09:00:00+09:00', 2, 'EMP-2021-002', '이서연', 2,
        '백엔드 경력직 입사'),
       ('UPDATED', '192.168.0.12', '2026-12-04 16:00:00+09:00', 4, 'EMP-2022-004', '최지우', 4,
        '육아휴직 상태로 변경'),
       ('UPDATED', '192.168.0.12', '2026-12-07 18:00:00+09:00', 7, 'EMP-2023-007', '조현우', NULL,
        '개인 사유 퇴사 처리'),
       ('UPDATED', '192.168.0.15', '2026-12-09 11:00:00+09:00', 2, 'EMP-2021-002', '이서연', 2,
        '직급 승진 반영');


-- ==========================================
-- 6. 변경 상세 로그 (diff_log) - 6건
-- ==========================================
INSERT INTO diff_log (ch_id, property_name, before_value, after_value)
VALUES (1, 'status', NULL, 'ACTIVE'),
       (2, 'department', NULL, '백엔드개발팀'),
       (3, 'status', 'ACTIVE', 'ON_LEAVE'),
       (4, 'status', 'ACTIVE', 'RESIGNED'),
       (5, 'position', '백엔드 개발자', '시니어 개발자'),
       (5, 'updatedAt', '2026-12-01T09:00:00Z', '2026-12-09T11:00:00Z');


-- ==========================================
-- 7. 대시보드 통계 (dashboard_statistics) - 5건
-- ==========================================
INSERT INTO dashboard_statistics (total_employees, active_employees, resigned_employees,
                                  total_departments,
                                  statistics_date, created_at, updated_at)
VALUES (5, 5, 0, 5, '2026-12-05', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
       (6, 5, 0, 5, '2026-12-06', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
       (7, 6, 0, 5, '2026-12-07', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
       (7, 5, 1, 5, '2026-12-08', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
       (7, 5, 1, 5, '2026-12-09', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);