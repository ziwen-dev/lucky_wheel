CREATE DATABASE IF NOT EXISTS lucky_wheel DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE lucky_wheel;

CREATE TABLE IF NOT EXISTS prize (
  id BIGINT NOT NULL AUTO_INCREMENT,
  rank_name VARCHAR(32) NOT NULL,
  prize_name VARCHAR(100) NOT NULL,
  image_url VARCHAR(255) DEFAULT NULL,
  weight INT NOT NULL DEFAULT 1,
  quantity INT NOT NULL DEFAULT 1,
  sort_order INT NOT NULL DEFAULT 0,
  enabled TINYINT(1) NOT NULL DEFAULT 1,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS participant (
  id BIGINT NOT NULL AUTO_INCREMENT,
  name VARCHAR(64) NOT NULL,
  assigned_prize_id BIGINT DEFAULT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_participant_name (name),
  KEY idx_participant_assigned_prize_id (assigned_prize_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS winning_record (
  id BIGINT NOT NULL AUTO_INCREMENT,
  participant_name VARCHAR(64) NOT NULL,
  prize_id BIGINT NOT NULL,
  rank_name VARCHAR(32) NOT NULL,
  prize_name VARCHAR(100) NOT NULL,
  image_url VARCHAR(255) DEFAULT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_winning_participant_name (participant_name),
  KEY idx_winning_prize_id (prize_id),
  KEY idx_winning_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS app_setting (
  setting_key VARCHAR(64) NOT NULL,
  setting_value TEXT DEFAULT NULL,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (setting_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

INSERT INTO prize (rank_name, prize_name, image_url, weight, quantity, sort_order, enabled)
SELECT '特等奖', '年度好运王', '', 1, 1, 1, 1 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM prize);

INSERT INTO prize (rank_name, prize_name, image_url, weight, quantity, sort_order, enabled)
SELECT '一等奖', '品质好礼', '', 2, 3, 2, 1 FROM DUAL
WHERE (SELECT COUNT(*) FROM prize) = 1;

INSERT INTO prize (rank_name, prize_name, image_url, weight, quantity, sort_order, enabled)
SELECT '二等奖', '精选礼品', '', 3, 5, 3, 1 FROM DUAL
WHERE (SELECT COUNT(*) FROM prize) = 2;

INSERT INTO prize (rank_name, prize_name, image_url, weight, quantity, sort_order, enabled)
SELECT '三等奖', '开心补给包', '', 5, 10, 4, 1 FROM DUAL
WHERE (SELECT COUNT(*) FROM prize) = 3;
