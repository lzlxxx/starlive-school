package org.example.private_video_list;


import org.example.private_video_list.model.UserPrivateVideoFavorites;
import org.example.private_video_list.service.UserPrivateVideoFavoritesService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class Application {

    private final UserPrivateVideoFavoritesService favoritesService;

    @Autowired
    public Application(UserPrivateVideoFavoritesService favoritesService) {
        this.favoritesService = favoritesService;
    }

    public void run(Long userId) {
//        List<UserPrivateVideoFavorites> favorites = favoritesService.getFavoritesByUserId(userId);
//        System.out.println(favorites);/
    }
}

