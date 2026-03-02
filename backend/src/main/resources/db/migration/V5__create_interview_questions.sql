CREATE TABLE IF NOT EXISTS interview_questions (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    session_id BIGINT NOT NULL COMMENT '所属会话',
    question_text TEXT NOT NULL COMMENT '面试官问题',
    question_source VARCHAR(20) DEFAULT 'recognized' COMMENT '问题来源',
    ai_answer_text LONGTEXT COMMENT 'AI生成的回答',
    ai_model_used VARCHAR(100) COMMENT '使用的AI模型',
    response_time_ms INT COMMENT 'AI响应耗时(毫秒)',
    user_feedback TINYINT COMMENT '用户反馈:1=有用,0=无用',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (session_id) REFERENCES interview_sessions(id) ON DELETE CASCADE,
    INDEX idx_session_id (session_id),
    INDEX idx_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='问答记录表';
