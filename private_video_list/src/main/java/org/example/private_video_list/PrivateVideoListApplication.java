package org.example.private_video_list;

import com.starlive.org.util.JwtUtil;
import org.example.private_video_list.Mapper.UserPrivateVideoFavoriteMapper;
import org.example.private_video_list.Mapper.VideoMapper;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ApplicationContext;

import java.util.Arrays;
@SpringBootApplication(exclude = { org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration.class })
//@SpringBootApplication
@MapperScan("org.example.private_video_list.Mapper")
public class PrivateVideoListApplication {
//    @Autowired
//    private static VideoMapper videoMapper;

    public static void main(String[] args) {
        String token = JwtUtil.generateToken("0");
        System.out.println(token);
        System.out.println(JwtUtil.parseToken(token).getSubject());

        ApplicationContext context = SpringApplication.run(PrivateVideoListApplication.class, args);
        // 通过 ApplicationContext 获取 Bean
        UserPrivateVideoFavoriteMapper videoMapper = context.getBean(UserPrivateVideoFavoriteMapper.class);
        Application application = context.getBean(Application.class);
        application.run(1L);
        System.out.println(videoMapper.selectByUserId(1L));
    }

}
