
CREATE TABLE users (
                       user_id BIGINT AUTO_INCREMENT PRIMARY KEY comment '用户唯一ID',
                       username VARCHAR(50) NOT NULL UNIQUE comment '用户名',
                       password VARCHAR(255) NOT NULL comment '密码（需加密处理）',
                       email VARCHAR(100) NOT NULL UNIQUE comment '邮箱',
                       avatar_url VARCHAR(255) comment '头像的URL地址',
                       location POINT comment '地理位置信息（经纬度）',
                       ip_address VARCHAR(45) comment '用户IP地址（IPv6兼容）',
                       bio TEXT comment '用户简介',
                       created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP comment '注册时间',
                       updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP comment '更新时间'
);


CREATE TABLE followers (
                           follower_id BIGINT comment '关注者ID',
                           followed_id BIGINT comment '被关注者ID',
                           created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP comment '关注时间',
                           PRIMARY KEY (follower_id, followed_id),
                           FOREIGN KEY (follower_id) REFERENCES users(user_id) ON DELETE CASCADE,
                           FOREIGN KEY (followed_id) REFERENCES users(user_id) ON DELETE CASCADE
);


CREATE TABLE friends (
                         user_id BIGINT comment '用户ID',
                         friend_id BIGINT comment '好友ID',
                         created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP comment '好友关系创建时间',
                         PRIMARY KEY (user_id, friend_id),
                         FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE,
                         FOREIGN KEY (friend_id) REFERENCES users(user_id) ON DELETE CASCADE
);

CREATE TABLE user_data (
                           user_id BIGINT PRIMARY KEY comment '用户ID',
                           data JSON comment '使用JSON格式存储用户动态数据',
                           FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
);

CREATE SPATIAL INDEX location_idx ON users(location);
