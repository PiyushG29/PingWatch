-- PingWatch database schema (MySQL 8.0+)
-- Run:  mysql -u root -p < schema.sql
-- All timestamps are stored in UTC.

-- 1. users
CREATE TABLE users (
  id             BIGINT       NOT NULL AUTO_INCREMENT,
  name           VARCHAR(100) NOT NULL,
  email          VARCHAR(255) NOT NULL,
  password_hash  VARCHAR(255) NOT NULL,
  created_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_users_email (email)
) ENGINE=InnoDB;

-- 2. projects (a group of related monitors for one website or product)
CREATE TABLE projects (
  id          BIGINT       NOT NULL AUTO_INCREMENT,
  name        VARCHAR(120) NOT NULL,
  owner_id    BIGINT       NOT NULL,
  created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_projects_owner (owner_id),
  CONSTRAINT fk_projects_owner FOREIGN KEY (owner_id) REFERENCES users (id)
) ENGINE=InnoDB;

-- 3. project_members (role per project; roles are always checked from this table)
CREATE TABLE project_members (
  id          BIGINT   NOT NULL AUTO_INCREMENT,
  project_id  BIGINT   NOT NULL,
  user_id     BIGINT   NOT NULL,
  role        ENUM('OWNER','ADMIN','EDITOR','VIEWER') NOT NULL,
  created_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_member_project_user (project_id, user_id),
  KEY idx_member_user (user_id),
  CONSTRAINT fk_member_project FOREIGN KEY (project_id) REFERENCES projects (id) ON DELETE CASCADE,
  CONSTRAINT fk_member_user    FOREIGN KEY (user_id)    REFERENCES users (id)    ON DELETE CASCADE
) ENGINE=InnoDB;

-- 4. invites (single-use, expiring; only the SHA-256 hash of the token is stored)
CREATE TABLE invites (
  id           BIGINT       NOT NULL AUTO_INCREMENT,
  project_id   BIGINT       NOT NULL,
  email        VARCHAR(255) NOT NULL,
  role         ENUM('ADMIN','EDITOR','VIEWER') NOT NULL,
  token_hash   CHAR(64)     NOT NULL,
  invited_by   BIGINT       NULL,
  expires_at   DATETIME     NOT NULL,
  accepted_at  DATETIME     NULL,
  revoked_at   DATETIME     NULL,
  created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_invites_token (token_hash),
  KEY idx_invites_project (project_id),
  CONSTRAINT fk_invites_project FOREIGN KEY (project_id) REFERENCES projects (id) ON DELETE CASCADE,
  CONSTRAINT fk_invites_inviter FOREIGN KEY (invited_by) REFERENCES users (id)    ON DELETE SET NULL
) ENGINE=InnoDB;

-- 5. monitors
CREATE TABLE monitors (
  id                    BIGINT        NOT NULL AUTO_INCREMENT,
  project_id            BIGINT        NOT NULL,
  name                  VARCHAR(120)  NOT NULL,
  url                   VARCHAR(2048) NOT NULL,
  interval_seconds      INT           NOT NULL DEFAULT 60,
  timeout_seconds       INT           NOT NULL DEFAULT 10,
  active                BOOLEAN       NOT NULL DEFAULT TRUE,
  status                ENUM('UNKNOWN','UP','DOWN') NOT NULL DEFAULT 'UNKNOWN',
  consecutive_failures  INT           NOT NULL DEFAULT 0,
  last_checked_at       DATETIME      NULL,
  next_check_at         DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  created_at            DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at            DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_monitors_project (project_id),
  KEY idx_monitors_due (active, next_check_at),
  CONSTRAINT fk_monitors_project FOREIGN KEY (project_id) REFERENCES projects (id) ON DELETE CASCADE,
  CONSTRAINT chk_monitors_interval CHECK (interval_seconds BETWEEN 30 AND 3600),
  CONSTRAINT chk_monitors_timeout  CHECK (timeout_seconds BETWEEN 1 AND 30)
) ENGINE=InnoDB;

-- 6. check_results (system-generated, read-only for users; raw rows deleted after 30 days)
CREATE TABLE check_results (
  id             BIGINT       NOT NULL AUTO_INCREMENT,
  monitor_id     BIGINT       NOT NULL,
  status_code    INT          NULL,
  response_ms    INT          NULL,
  success        BOOLEAN      NOT NULL,
  error_message  VARCHAR(500) NULL,
  checked_at     DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_check_monitor_time (monitor_id, checked_at),
  CONSTRAINT fk_check_monitor FOREIGN KEY (monitor_id) REFERENCES monitors (id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- 7. monitor_hourly_stats (summaries kept after raw check rows are cleaned up)
CREATE TABLE monitor_hourly_stats (
  id              BIGINT   NOT NULL AUTO_INCREMENT,
  monitor_id      BIGINT   NOT NULL,
  hour_start      DATETIME NOT NULL,
  total_checks    INT      NOT NULL,
  failed_checks   INT      NOT NULL,
  avg_response_ms INT      NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_stats_monitor_hour (monitor_id, hour_start),
  CONSTRAINT fk_stats_monitor FOREIGN KEY (monitor_id) REFERENCES monitors (id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- 8. incidents (opened and resolved by the system; never deleted by users)
CREATE TABLE incidents (
  id           BIGINT   NOT NULL AUTO_INCREMENT,
  monitor_id   BIGINT   NOT NULL,
  status       ENUM('ONGOING','RESOLVED') NOT NULL DEFAULT 'ONGOING',
  started_at   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  resolved_at  DATETIME NULL,
  created_at   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_incidents_monitor_status (monitor_id, status),
  KEY idx_incidents_started (started_at),
  CONSTRAINT fk_incidents_monitor FOREIGN KEY (monitor_id) REFERENCES monitors (id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- 9. incident_updates (notes written by team members)
CREATE TABLE incident_updates (
  id           BIGINT   NOT NULL AUTO_INCREMENT,
  incident_id  BIGINT   NOT NULL,
  author_id    BIGINT   NULL,
  message      TEXT     NOT NULL,
  created_at   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_updates_incident (incident_id),
  CONSTRAINT fk_updates_incident FOREIGN KEY (incident_id) REFERENCES incidents (id) ON DELETE CASCADE,
  CONSTRAINT fk_updates_author   FOREIGN KEY (author_id)   REFERENCES users (id)     ON DELETE SET NULL
) ENGINE=InnoDB;

-- 10. status_pages (at most one public page per project)
CREATE TABLE status_pages (
  id          BIGINT       NOT NULL AUTO_INCREMENT,
  project_id  BIGINT       NOT NULL,
  slug        VARCHAR(100) NOT NULL,
  title       VARCHAR(150) NOT NULL,
  created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_status_pages_project (project_id),
  UNIQUE KEY uk_status_pages_slug (slug),
  CONSTRAINT fk_status_pages_project FOREIGN KEY (project_id) REFERENCES projects (id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- 11. status_page_monitors (which monitors appear on a status page)
CREATE TABLE status_page_monitors (
  id              BIGINT NOT NULL AUTO_INCREMENT,
  status_page_id  BIGINT NOT NULL,
  monitor_id      BIGINT NOT NULL,
  display_order   INT    NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_spm_page_monitor (status_page_id, monitor_id),
  CONSTRAINT fk_spm_page    FOREIGN KEY (status_page_id) REFERENCES status_pages (id) ON DELETE CASCADE,
  CONSTRAINT fk_spm_monitor FOREIGN KEY (monitor_id)     REFERENCES monitors (id)     ON DELETE CASCADE
) ENGINE=InnoDB;

