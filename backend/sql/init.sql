CREATE DATABASE IF NOT EXISTS novadesk DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE novadesk;

CREATE TABLE IF NOT EXISTS sys_user (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  account VARCHAR(64) NOT NULL UNIQUE,
  password VARCHAR(255) NOT NULL,
  name VARCHAR(64) NOT NULL,
  role VARCHAR(64),
  avatar VARCHAR(255),
  team VARCHAR(128),
  bio VARCHAR(1000),
  default_model VARCHAR(128),
  theme VARCHAR(32),
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS conversation (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  title VARCHAR(200) NOT NULL,
  model VARCHAR(128),
  pinned TINYINT(1) NOT NULL DEFAULT 0,
  favorite TINYINT(1) NOT NULL DEFAULT 0,
  last_message_at DATETIME,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS message (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  conversation_id BIGINT NOT NULL,
  role VARCHAR(20) NOT NULL,
  content LONGTEXT NOT NULL,
  status VARCHAR(20) NOT NULL,
  feedback VARCHAR(20),
  token_count INT,
  model VARCHAR(128),
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS document (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  name VARCHAR(255) NOT NULL,
  category VARCHAR(64),
  type VARCHAR(32),
  size VARCHAR(32),
  status VARCHAR(32) NOT NULL,
  description VARCHAR(500),
  file_path VARCHAR(500),
  content_hash VARCHAR(128),
  raw_content LONGTEXT,
  parse_error VARCHAR(1000),
  chunk_count INT,
  hit_count INT,
  enabled TINYINT(1) NOT NULL DEFAULT 1,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS document_chunk (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  document_id BIGINT NOT NULL,
  chunk_index INT NOT NULL,
  content LONGTEXT NOT NULL,
  keyword_summary VARCHAR(500),
  page_no INT,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS message_source (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  message_id BIGINT NOT NULL,
  document_id BIGINT NOT NULL,
  chunk_id BIGINT NOT NULL,
  score DOUBLE NOT NULL,
  snippet VARCHAR(1000),
  matched_keywords VARCHAR(500),
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS announcement (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  title VARCHAR(200) NOT NULL,
  content TEXT NOT NULL,
  level VARCHAR(32),
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS prompt_template (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  title VARCHAR(200) NOT NULL,
  content TEXT NOT NULL,
  category VARCHAR(64),
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS recommended_question (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  content VARCHAR(255) NOT NULL,
  sort_order INT,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

INSERT INTO announcement (title, content, level) VALUES
('来源展示升级', '回答来源已改为后端检索结果，支持真实来源追踪。', 'info'),
('轻量 RAG 上线', '文档上传后会解析、切片并参与关键词检索。', 'success'),
('支持 SSE 对话', '聊天通过后端代理模型并流式返回。', 'warning');

INSERT INTO prompt_template (title, content, category) VALUES
('生成检查清单', '请基于知识库内容整理 checklist', '通用'),
('总结风险项', '请总结关键风险、依赖项和下一步建议', '分析'),
('改写为周报', '请改写为适合团队周报的简洁版本', '汇报');

INSERT INTO recommended_question (content, sort_order) VALUES
('请总结知识库中关于权限申请的流程', 1),
('根据实施手册整理上线前检查清单', 2),
('提炼运维手册中的告警处理步骤', 3),
('把知识文档改写成适合新人的上手指南', 4);
