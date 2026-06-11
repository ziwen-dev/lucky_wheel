-- 已有数据库执行此脚本
USE lucky_wheel;

ALTER TABLE prize
  ADD COLUMN quantity INT NOT NULL DEFAULT 1 COMMENT '奖品数量' AFTER weight;
