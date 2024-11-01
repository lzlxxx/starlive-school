package org.example.private_video_list.service;

import com.starlive.org.util.JwtUtil;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import org.example.private_video_list.Mapper.UserPrivateVideoFavoriteMapper;
import org.example.private_video_list.model.UserPrivateVideoFavorites;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class UserPrivateVideoFavoritesService {

    private final UserPrivateVideoFavoriteMapper favoritesMapper;

    @Autowired
    public UserPrivateVideoFavoritesService(UserPrivateVideoFavoriteMapper favoritesMapper) {
        this.favoritesMapper = favoritesMapper;
    }

    public List<UserPrivateVideoFavorites> getFavoritesByUserId(HttpServletRequest request) {
//        if()

        Long userId=0l;
        // 获取请求中的Cookies
        Cookie[] cookies = request.getCookies();

        // 检查是否有Cookies
        if (cookies != null) {
            for (Cookie cookie : cookies) {
                if (cookie.getName().equals("token")) {
                    userId = Long.parseLong(JwtUtil.parseToken(cookie.getValue()).getSubject());

                }
            }
        }
        else{
           return  null;
        }

        return favoritesMapper.selectByUserId(userId);
    }

    public void addFavorite(UserPrivateVideoFavorites favorite) {
        favorite.setCreated_At(LocalDateTime.now());
        favorite.setUpdated_At(LocalDateTime.now());
        favoritesMapper.insert(favorite);
    }

    public void deleteFavorite(Long id) {
        favoritesMapper.deleteById(id);
    }

    public void updateFavoriteStatus(Long id, String status) {
        favoritesMapper.updateStatusById(id, status, LocalDateTime.now());
    }
}
