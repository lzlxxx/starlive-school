package com.starlive.org.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;



@Data
@AllArgsConstructor
@NoArgsConstructor
public class EventRewardsVo {
    private Long id;
    private String rewardName;//奖励名称
    private String description;//奖励描述
    private int quantity;//奖励数量
}
