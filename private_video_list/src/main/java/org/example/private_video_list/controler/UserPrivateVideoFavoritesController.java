package org.example.private_video_list.controler;

import com.starlive.org.result.WebResult;
import com.starlive.org.result.WebResultUtil;
import com.starlive.org.util.JwtUtil;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import org.example.private_video_list.model.UserPrivateVideoFavorites;
import org.example.private_video_list.service.UserPrivateVideoFavoritesService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/favorites")
public class UserPrivateVideoFavoritesController {

    private final UserPrivateVideoFavoritesService favoritesService;

    @Autowired
    public UserPrivateVideoFavoritesController(UserPrivateVideoFavoritesService favoritesService) {
        this.favoritesService = favoritesService;
    }

    @GetMapping("/user")
    public WebResult getFavoritesByUserId(HttpServletRequest request) {

        List<UserPrivateVideoFavorites> favorites = favoritesService.getFavoritesByUserId(request);
        if (favorites.isEmpty()) {
            return WebResultUtil.failure().setMessage("没有收藏"); // 返回404没有收藏
        }
         else {
             return  WebResultUtil.success(favorites).setMessage("获取成功"); // 返回200和收藏列表
        }
    }

    @PostMapping("/addFavorite")
    public WebResult<Void> addFavorite(@RequestBody UserPrivateVideoFavorites favorite) {
        favoritesService.addFavorite(favorite);
        return WebResultUtil.success(); // 返回200表示成功

    }

    @DeleteMapping("/{id}")
    public WebResult<Void> deleteFavorite(@PathVariable Long id) {
        favoritesService.deleteFavorite(id);
        return WebResultUtil.success(); // 返回200表示成功
    }

    @PutMapping("/{id}/status")
    public WebResult<Void> updateFavoriteStatus(@PathVariable Long id, @RequestParam String status) {
        favoritesService.updateFavoriteStatus(id, status);
        return WebResultUtil.success(); // 返回200表示成功
    }
}
