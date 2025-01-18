package com.starlive.org.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("friends")
public class Friend {
    private Long userId;
    private Long friendId;
    private LocalDateTime createTime;
} 