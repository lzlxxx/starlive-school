package com.starlive.org.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;


import java.util.Date;
@Data
@NoArgsConstructor
@AllArgsConstructor
public class EventScheduleVo {
    private Long id;
    @NotBlank
    private String scheduleName;//日程名称
    @NotNull
    private Date scheduleTime;//日程时间
    @NotBlank
    private String location;//地点
    @Size(max = 100)
    private String description;//描述
}
