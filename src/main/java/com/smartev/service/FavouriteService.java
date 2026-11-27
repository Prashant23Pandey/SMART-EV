package com.smartev.service;

import com.smartev.repository.FavouriteRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class FavouriteService {

    private final FavouriteRepository favouriteRepository;

    public FavouriteService(FavouriteRepository favouriteRepository) {
        this.favouriteRepository = favouriteRepository;
    }

    public List<Integer> getFavouriteStationIds(int userId) {
        return favouriteRepository.findStationIdsByUser(userId);
    }

    public boolean isFavourite(int userId, int stationId) {
        return favouriteRepository.isFavourite(userId, stationId);
    }

    public boolean toggleFavourite(int userId, int stationId) {
        if (favouriteRepository.isFavourite(userId, stationId)) {
            favouriteRepository.remove(userId, stationId);
            return false;
        } else {
            favouriteRepository.add(userId, stationId);
            return true;
        }
    }
}
