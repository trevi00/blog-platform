-- MySQL 초기화 스크립트
CREATE DATABASE IF NOT EXISTS blog_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE blog_db;

-- 권한 설정
GRANT ALL PRIVILEGES ON blog_db.* TO 'blog_user'@'%';
FLUSH PRIVILEGES;

-- 기본 데이터가 필요하면 여기에 INSERT 문 추가
-- 예: INSERT INTO users (username, email, password, role, active, created_at, updated_at) 
--     VALUES ('admin', 'admin@blog.com', '$2a$10$...', 'ADMIN', true, NOW(), NOW());