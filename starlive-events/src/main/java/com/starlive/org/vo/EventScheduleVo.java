package com.starlive.org.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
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
