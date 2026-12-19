-- test DB for gradlew test (MYSQL_USER only gets MYSQL_DATABASE by default)
CREATE DATABASE IF NOT EXISTS career_radar_test CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
GRANT ALL PRIVILEGES ON career_radar_test.* TO 'radar'@'%';
