USE starlive;

ALTER TABLE video
    ADD COLUMN submit_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    ADD COLUMN review_time DATETIME DEFAULT NULL,
    ADD COLUMN reviewer_id BIGINT DEFAULT NULL,
    ADD COLUMN review_reason VARCHAR(255) DEFAULT NULL;

ALTER TABLE video
    ADD INDEX idx_video_status (status),
    ADD INDEX idx_video_submit_time (submit_time);

CREATE TABLE IF NOT EXISTS video_review_log (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '审核日志主键',
    video_id INT NOT NULL COMMENT '视频ID',
    action VARCHAR(32) NOT NULL COMMENT '审核动作：SUBMIT/APPROVE/REJECT',
    reviewer_id BIGINT DEFAULT NULL COMMENT '审核人ID，历史迁移可为空',
    reason VARCHAR(255) DEFAULT NULL COMMENT '审核备注或驳回原因',
    created_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
    INDEX idx_video_review_log_video_id (video_id),
    INDEX idx_video_review_log_created_time (created_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='视频审核日志表';

UPDATE video
SET
    status = 'approved',
    submit_time = COALESCE(upload_time, create_time, NOW()),
    review_time = COALESCE(upload_time, create_time, NOW()),
    reviewer_id = NULL,
    review_reason = '历史数据迁移，默认已审核'
WHERE id > 0
  AND (
    review_time IS NULL
    OR review_reason IS NULL
    OR submit_time IS NULL
    OR status IS NULL
    OR status <> 'approved'
  );

INSERT INTO video_review_log (video_id, action, reviewer_id, reason, created_time)
SELECT
    v.id,
    'APPROVE',
    NULL,
    '历史数据迁移，默认已审核',
    COALESCE(v.review_time, v.upload_time, v.create_time, NOW())
FROM video v
LEFT JOIN video_review_log l
    ON l.video_id = v.id
WHERE l.id IS NULL;


SELECT id, status, submit_time, review_time, reviewer_id, review_reason
FROM video
ORDER BY id DESC
LIMIT 10;

SELECT COUNT(*) FROM video_review_log;


USE starlive;

START TRANSACTION;

SET @reviewer_phone = '19900000001';
SET @reviewer_password = 'Review123456';
SET @reviewer_name = '视频审核员';

INSERT INTO users (
    username,
    password,
    email,
    phone,
    location,
    ip_address,
    is_test,
    bio,
    followers_count,
    create_time,
    update_time
)
VALUES (
           @reviewer_name,
           SHA2(@reviewer_password, 256),
           CONCAT(@reviewer_phone, '@starlive.com'),
           @reviewer_phone,
           ST_GeomFromText('POINT(116.4074 39.9042)'),
           NULL,
           1,
           '系统审核账号',
           0,
           NOW(),
           NOW()
       );

SET @reviewer_user_id = LAST_INSERT_ID();

INSERT INTO followers (
    follower_id,
    followed_id,
    status,
    create_time,
    update_time
)
VALUES (
           @reviewer_user_id,
           @reviewer_user_id,
           1,
           NOW(),
           NOW()
       );

COMMIT;

SELECT user_id, username, phone, is_test
FROM users
WHERE user_id = @reviewer_user_id;




SELECT id, title, status, submit_time, review_time
FROM video
ORDER BY id DESC
LIMIT 20;


SELECT COUNT(*) AS pending_count
FROM video
WHERE status = 'pending';

SELECT COUNT(*) AS approved_count
FROM video
WHERE status = 'approved';
