
CREATE TABLE users (
                       user_id BIGINT AUTO_INCREMENT PRIMARY KEY,  -- 用户唯一ID
                       username VARCHAR(50) NOT NULL UNIQUE,       -- 用户名
                       password VARCHAR(255) NOT NULL unique ,             -- 密码（需加密处理）
                       email VARCHAR(100) NOT NULL UNIQUE,         -- 邮箱
                       avatar_url VARCHAR(255),                    -- 头像的URL地址
                       location POINT NOT NULL, #经纬度                          -- 地理位置信息（经纬度）
                       ip_address VARCHAR(45),                     -- 用户IP地址（IPv6兼容）
                       bio TEXT,                                   -- 用户简介
                       created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, -- 注册时间
                       updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

create table followers
(
    follower_id bigint not null, -- 关注者ID
    followed_id bigint not null, -- 被关注者ID
    created_at timestamp default current_timestamp, -- 关注时间
    primary key (follower_id, followed_id),-- 外键约束，确保关注者和被关注者都是有效的用户
    FOREIGN KEY (follower_id) REFERENCES users(user_id) ON DELETE CASCADE,
    Foreign Key (followed_id) references users(user_id) ON DELETE CASCADE
);

CREATE TABLE friends (
                         user_id BIGINT,                 -- 用户ID
                         friend_id BIGINT,               -- 好友ID
                         created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                         PRIMARY KEY (user_id, friend_id),
                         FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE,
                         FOREIGN KEY (friend_id) REFERENCES users(user_id) ON DELETE CASCADE
);
CREATE TABLE user_data (
                           user_id BIGINT PRIMARY KEY,      -- 用户ID
                           data JSON,                       -- 使用JSON格式存储用户动态数据
                           FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
);

CREATE SPATIAL INDEX location_idx ON users(location);
