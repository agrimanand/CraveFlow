package com.craveflow.service;

import com.craveflow.dto.FavoriteResponseDto;
import com.craveflow.entity.Favorite;
import com.craveflow.entity.Restaurant;
import com.craveflow.entity.User;
import com.craveflow.enums.Role;
import com.craveflow.exception.BadRequestException;
import com.craveflow.exception.ResourceNotFoundException;
import com.craveflow.mapper.FavoriteMapper;
import com.craveflow.repository.FavoriteRepository;
import com.craveflow.repository.RestaurantRepository;
import com.craveflow.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FavoriteServiceTest {

    @Mock
    private FavoriteRepository favoriteRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private RestaurantRepository restaurantRepository;

    @Spy
    private FavoriteMapper favoriteMapper = new FavoriteMapper();

    @InjectMocks
    private FavoriteService favoriteService;

    private User customer;
    private User otherCustomer;
    private Restaurant restaurant;
    private Restaurant inactiveRestaurant;

    @BeforeEach
    void setUp() {
        customer = User.builder()
                .name("Alice")
                .email("alice@test.com")
                .role(Role.CUSTOMER)
                .build();
        customer.setId(UUID.randomUUID());

        otherCustomer = User.builder()
                .name("Bob")
                .email("bob@test.com")
                .role(Role.CUSTOMER)
                .build();
        otherCustomer.setId(UUID.randomUUID());

        restaurant = Restaurant.builder()
                .name("Pizza Palace")
                .rating(BigDecimal.valueOf(4.5))
                .reviewCount(120)
                .deliveryFee(BigDecimal.valueOf(30))
                .isOpen(true)
                .isActive(true)
                .owner(otherCustomer)
                .build();
        restaurant.setId(UUID.randomUUID());
        restaurant.setCategories(new HashSet<>());

        inactiveRestaurant = Restaurant.builder()
                .name("Closed Cafe")
                .isActive(false)
                .owner(otherCustomer)
                .build();
        inactiveRestaurant.setId(UUID.randomUUID());
        inactiveRestaurant.setCategories(new HashSet<>());
    }

    // ══════════════════════════════════════════════════════════════════════
    // Add Favorite
    // ══════════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("Add Favorite")
    class AddFavoriteTests {

        @Test
        @DisplayName("Success - adds restaurant to favorites")
        void addFavorite_success() {
            when(userRepository.findByEmail("alice@test.com")).thenReturn(Optional.of(customer));
            when(restaurantRepository.findById(restaurant.getId())).thenReturn(Optional.of(restaurant));
            when(favoriteRepository.existsByUserIdAndRestaurantId(customer.getId(), restaurant.getId())).thenReturn(false);
            when(favoriteRepository.save(any(Favorite.class))).thenAnswer(invocation -> {
                Favorite f = invocation.getArgument(0);
                f.setId(UUID.randomUUID());
                f.setCreatedAt(Instant.now());
                return f;
            });

            FavoriteResponseDto result = favoriteService.addFavorite("alice@test.com", restaurant.getId());

            assertThat(result).isNotNull();
            assertThat(result.restaurantId()).isEqualTo(restaurant.getId());
            assertThat(result.restaurantName()).isEqualTo("Pizza Palace");
            assertThat(result.isOpen()).isTrue();
            verify(favoriteRepository).save(any(Favorite.class));
        }

        @Test
        @DisplayName("Rejects duplicate favorite")
        void addFavorite_duplicate_throwsException() {
            when(userRepository.findByEmail("alice@test.com")).thenReturn(Optional.of(customer));
            when(restaurantRepository.findById(restaurant.getId())).thenReturn(Optional.of(restaurant));
            when(favoriteRepository.existsByUserIdAndRestaurantId(customer.getId(), restaurant.getId())).thenReturn(true);

            assertThatThrownBy(() -> favoriteService.addFavorite("alice@test.com", restaurant.getId()))
                    .isInstanceOf(BadRequestException.class)
                    .hasMessageContaining("already in your favorites");
        }

        @Test
        @DisplayName("Rejects inactive restaurant")
        void addFavorite_inactiveRestaurant_throwsException() {
            when(userRepository.findByEmail("alice@test.com")).thenReturn(Optional.of(customer));
            when(restaurantRepository.findById(inactiveRestaurant.getId())).thenReturn(Optional.of(inactiveRestaurant));

            assertThatThrownBy(() -> favoriteService.addFavorite("alice@test.com", inactiveRestaurant.getId()))
                    .isInstanceOf(BadRequestException.class)
                    .hasMessageContaining("inactive restaurant");
        }

        @Test
        @DisplayName("User not found")
        void addFavorite_userNotFound_throwsException() {
            when(userRepository.findByEmail("unknown@test.com")).thenReturn(Optional.empty());

            assertThatThrownBy(() -> favoriteService.addFavorite("unknown@test.com", restaurant.getId()))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining("User");
        }

        @Test
        @DisplayName("Restaurant not found")
        void addFavorite_restaurantNotFound_throwsException() {
            UUID unknownId = UUID.randomUUID();
            when(userRepository.findByEmail("alice@test.com")).thenReturn(Optional.of(customer));
            when(restaurantRepository.findById(unknownId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> favoriteService.addFavorite("alice@test.com", unknownId))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining("Restaurant");
        }
    }

    // ══════════════════════════════════════════════════════════════════════
    // Remove Favorite
    // ══════════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("Remove Favorite")
    class RemoveFavoriteTests {

        @Test
        @DisplayName("Success - removes favorite")
        void removeFavorite_success() {
            Favorite favorite = Favorite.builder()
                    .user(customer)
                    .restaurant(restaurant)
                    .build();
            favorite.setId(UUID.randomUUID());

            when(userRepository.findByEmail("alice@test.com")).thenReturn(Optional.of(customer));
            when(favoriteRepository.findByUserIdAndRestaurantId(customer.getId(), restaurant.getId()))
                    .thenReturn(Optional.of(favorite));

            favoriteService.removeFavorite("alice@test.com", restaurant.getId());

            verify(favoriteRepository).delete(favorite);
        }

        @Test
        @DisplayName("Favorite not found")
        void removeFavorite_notFound_throwsException() {
            UUID unknownRestaurantId = UUID.randomUUID();
            when(userRepository.findByEmail("alice@test.com")).thenReturn(Optional.of(customer));
            when(favoriteRepository.findByUserIdAndRestaurantId(customer.getId(), unknownRestaurantId))
                    .thenReturn(Optional.empty());

            assertThatThrownBy(() -> favoriteService.removeFavorite("alice@test.com", unknownRestaurantId))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining("Favorite");
        }

        @Test
        @DisplayName("User not found")
        void removeFavorite_userNotFound_throwsException() {
            when(userRepository.findByEmail("unknown@test.com")).thenReturn(Optional.empty());

            assertThatThrownBy(() -> favoriteService.removeFavorite("unknown@test.com", restaurant.getId()))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining("User");
        }
    }

    // ══════════════════════════════════════════════════════════════════════
    // Get User Favorites
    // ══════════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("Get User Favorites")
    class GetUserFavoritesTests {

        @Test
        @DisplayName("Returns all favorites for user")
        void getUserFavorites_returnsList() {
            Favorite fav1 = Favorite.builder().user(customer).restaurant(restaurant).build();
            fav1.setId(UUID.randomUUID());
            fav1.setCreatedAt(Instant.now());

            when(userRepository.findByEmail("alice@test.com")).thenReturn(Optional.of(customer));
            when(favoriteRepository.findByUserId(customer.getId())).thenReturn(List.of(fav1));

            List<FavoriteResponseDto> result = favoriteService.getUserFavorites("alice@test.com");

            assertThat(result).hasSize(1);
            assertThat(result.get(0).restaurantName()).isEqualTo("Pizza Palace");
        }

        @Test
        @DisplayName("Returns empty list when no favorites")
        void getUserFavorites_empty() {
            when(userRepository.findByEmail("alice@test.com")).thenReturn(Optional.of(customer));
            when(favoriteRepository.findByUserId(customer.getId())).thenReturn(List.of());

            List<FavoriteResponseDto> result = favoriteService.getUserFavorites("alice@test.com");

            assertThat(result).isEmpty();
        }

        @Test
        @DisplayName("User not found")
        void getUserFavorites_userNotFound_throwsException() {
            when(userRepository.findByEmail("unknown@test.com")).thenReturn(Optional.empty());

            assertThatThrownBy(() -> favoriteService.getUserFavorites("unknown@test.com"))
                    .isInstanceOf(ResourceNotFoundException.class);
        }
    }

    // ══════════════════════════════════════════════════════════════════════
    // Is Favorite
    // ══════════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("Is Favorite")
    class IsFavoriteTests {

        @Test
        @DisplayName("Returns true when favorited")
        void isFavorite_true() {
            when(userRepository.findByEmail("alice@test.com")).thenReturn(Optional.of(customer));
            when(favoriteRepository.existsByUserIdAndRestaurantId(customer.getId(), restaurant.getId()))
                    .thenReturn(true);

            boolean result = favoriteService.isFavorite("alice@test.com", restaurant.getId());

            assertThat(result).isTrue();
        }

        @Test
        @DisplayName("Returns false when not favorited")
        void isFavorite_false() {
            when(userRepository.findByEmail("alice@test.com")).thenReturn(Optional.of(customer));
            when(favoriteRepository.existsByUserIdAndRestaurantId(customer.getId(), restaurant.getId()))
                    .thenReturn(false);

            boolean result = favoriteService.isFavorite("alice@test.com", restaurant.getId());

            assertThat(result).isFalse();
        }
    }

    // ══════════════════════════════════════════════════════════════════════
    // Toggle Favorite
    // ══════════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("Toggle Favorite")
    class ToggleFavoriteTests {

        @Test
        @DisplayName("Adds favorite when not present")
        void toggleFavorite_adds() {
            when(userRepository.findByEmail("alice@test.com")).thenReturn(Optional.of(customer));
            when(restaurantRepository.findById(restaurant.getId())).thenReturn(Optional.of(restaurant));
            when(favoriteRepository.findByUserIdAndRestaurantId(customer.getId(), restaurant.getId()))
                    .thenReturn(Optional.empty());
            when(favoriteRepository.save(any(Favorite.class))).thenAnswer(invocation -> {
                Favorite f = invocation.getArgument(0);
                f.setId(UUID.randomUUID());
                f.setCreatedAt(Instant.now());
                return f;
            });

            FavoriteResponseDto result = favoriteService.toggleFavorite("alice@test.com", restaurant.getId());

            assertThat(result).isNotNull();
            assertThat(result.restaurantId()).isEqualTo(restaurant.getId());
            verify(favoriteRepository).save(any(Favorite.class));
        }

        @Test
        @DisplayName("Removes favorite when present")
        void toggleFavorite_removes() {
            Favorite existing = Favorite.builder()
                    .user(customer)
                    .restaurant(restaurant)
                    .build();
            existing.setId(UUID.randomUUID());

            when(userRepository.findByEmail("alice@test.com")).thenReturn(Optional.of(customer));
            when(restaurantRepository.findById(restaurant.getId())).thenReturn(Optional.of(restaurant));
            when(favoriteRepository.findByUserIdAndRestaurantId(customer.getId(), restaurant.getId()))
                    .thenReturn(Optional.of(existing));

            FavoriteResponseDto result = favoriteService.toggleFavorite("alice@test.com", restaurant.getId());

            assertThat(result).isNull();
            verify(favoriteRepository).delete(existing);
            verify(favoriteRepository, never()).save(any(Favorite.class));
        }

        @Test
        @DisplayName("Rejects inactive restaurant")
        void toggleFavorite_inactiveRestaurant_throwsException() {
            when(userRepository.findByEmail("alice@test.com")).thenReturn(Optional.of(customer));
            when(restaurantRepository.findById(inactiveRestaurant.getId())).thenReturn(Optional.of(inactiveRestaurant));

            assertThatThrownBy(() -> favoriteService.toggleFavorite("alice@test.com", inactiveRestaurant.getId()))
                    .isInstanceOf(BadRequestException.class)
                    .hasMessageContaining("inactive restaurant");
        }

        @Test
        @DisplayName("Restaurant not found")
        void toggleFavorite_restaurantNotFound_throwsException() {
            UUID unknownId = UUID.randomUUID();
            when(userRepository.findByEmail("alice@test.com")).thenReturn(Optional.of(customer));
            when(restaurantRepository.findById(unknownId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> favoriteService.toggleFavorite("alice@test.com", unknownId))
                    .isInstanceOf(ResourceNotFoundException.class);
        }
    }
}
