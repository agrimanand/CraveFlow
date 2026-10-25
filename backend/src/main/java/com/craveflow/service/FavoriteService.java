package com.craveflow.service;

import com.craveflow.dto.FavoriteResponseDto;
import com.craveflow.entity.Favorite;
import com.craveflow.entity.Restaurant;
import com.craveflow.entity.User;
import com.craveflow.exception.BadRequestException;
import com.craveflow.exception.ResourceNotFoundException;
import com.craveflow.mapper.FavoriteMapper;
import com.craveflow.repository.FavoriteRepository;
import com.craveflow.repository.RestaurantRepository;
import com.craveflow.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class FavoriteService {

    private final FavoriteRepository favoriteRepository;
    private final UserRepository userRepository;
    private final RestaurantRepository restaurantRepository;
    private final FavoriteMapper favoriteMapper;

    public FavoriteService(FavoriteRepository favoriteRepository,
                           UserRepository userRepository,
                           RestaurantRepository restaurantRepository,
                           FavoriteMapper favoriteMapper) {
        this.favoriteRepository = favoriteRepository;
        this.userRepository = userRepository;
        this.restaurantRepository = restaurantRepository;
        this.favoriteMapper = favoriteMapper;
    }

    @Transactional
    public FavoriteResponseDto addFavorite(String userEmail, UUID restaurantId) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", userEmail));

        Restaurant restaurant = restaurantRepository.findById(restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Restaurant", "id", restaurantId));

        if (!restaurant.isActive()) {
            throw new BadRequestException("Cannot favorite an inactive restaurant.");
        }

        if (favoriteRepository.existsByUserIdAndRestaurantId(user.getId(), restaurantId)) {
            throw new BadRequestException("Restaurant is already in your favorites.");
        }

        Favorite favorite = Favorite.builder()
                .user(user)
                .restaurant(restaurant)
                .build();

        Favorite saved = favoriteRepository.save(favorite);
        return favoriteMapper.toResponseDto(saved);
    }

    @Transactional
    public void removeFavorite(String userEmail, UUID restaurantId) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", userEmail));

        Favorite favorite = favoriteRepository.findByUserIdAndRestaurantId(user.getId(), restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Favorite", "restaurantId", restaurantId));

        favoriteRepository.delete(favorite);
    }

    @Transactional(readOnly = true)
    public List<FavoriteResponseDto> getUserFavorites(String userEmail) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", userEmail));

        return favoriteRepository.findByUserId(user.getId()).stream()
                .map(favoriteMapper::toResponseDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public boolean isFavorite(String userEmail, UUID restaurantId) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", userEmail));

        return favoriteRepository.existsByUserIdAndRestaurantId(user.getId(), restaurantId);
    }

    /**
     * Toggle favorite: adds if not present, removes if present.
     * Returns the favorite DTO if added, null if removed.
     */
    @Transactional
    public FavoriteResponseDto toggleFavorite(String userEmail, UUID restaurantId) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", userEmail));

        Restaurant restaurant = restaurantRepository.findById(restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Restaurant", "id", restaurantId));

        if (!restaurant.isActive()) {
            throw new BadRequestException("Cannot favorite an inactive restaurant.");
        }

        Optional<Favorite> existing = favoriteRepository.findByUserIdAndRestaurantId(user.getId(), restaurantId);

        if (existing.isPresent()) {
            favoriteRepository.delete(existing.get());
            return null;
        }

        Favorite favorite = Favorite.builder()
                .user(user)
                .restaurant(restaurant)
                .build();
        return favoriteMapper.toResponseDto(favoriteRepository.save(favorite));
    }
}
