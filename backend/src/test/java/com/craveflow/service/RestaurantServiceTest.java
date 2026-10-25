package com.craveflow.service;

import com.craveflow.dto.PagedResponse;
import com.craveflow.dto.RestaurantDetailResponse;
import com.craveflow.dto.RestaurantResponse;
import com.craveflow.entity.Restaurant;
import com.craveflow.exception.ResourceNotFoundException;
import com.craveflow.mapper.RestaurantMapper;
import com.craveflow.repository.RestaurantRepository;
import com.craveflow.repository.UserRepository;
import com.craveflow.repository.FoodItemRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RestaurantServiceTest {

    @Mock
    private RestaurantRepository restaurantRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private FoodItemRepository foodItemRepository;

    private RestaurantService service;

    @BeforeEach
    void setUp() {
        RestaurantMapper mapper = new RestaurantMapper();
        service = new RestaurantService(restaurantRepository, mapper, userRepository, foodItemRepository);
    }

    private Restaurant buildRestaurant(String name) {
        Restaurant r = new Restaurant();
        r.setId(UUID.randomUUID());
        r.setName(name);
        r.setRating(new BigDecimal("4.5"));
        r.setReviewCount(100);
        r.setDeliveryFee(BigDecimal.ZERO);
        r.setOpen(true);
        r.setActive(true);
        r.setCategories(new HashSet<>());
        return r;
    }

    @Test
    void getRestaurants_defaultSort_sortsByRatingDesc() {
        Page<Restaurant> page = new PageImpl<>(List.of(buildRestaurant("A")));
        when(restaurantRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(page);

        service.getRestaurants(null, 0, 12, null, null, null, null, null, null, null, null);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(restaurantRepository).findAll(any(Specification.class), captor.capture());
        Sort.Order order = captor.getValue().getSort().getOrderFor("rating");
        assertNotNull(order);
        assertTrue(order.isDescending());
    }

    @Test
    void getRestaurants_fastestSort_sortsByDeliveryTimeAsc() {
        Page<Restaurant> page = new PageImpl<>(List.of());
        when(restaurantRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(page);

        service.getRestaurants(null, 0, 10, "fastest", null, null, null, null, null, null, null);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(restaurantRepository).findAll(any(Specification.class), captor.capture());
        Sort.Order order = captor.getValue().getSort().getOrderFor("estimatedDeliveryMin");
        assertNotNull(order);
        assertTrue(order.isAscending());
    }

    @Test
    void getRestaurants_unknownSortKey_fallsBackToRating() {
        Page<Restaurant> page = new PageImpl<>(List.of());
        when(restaurantRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(page);

        service.getRestaurants(null, 0, 10, "invalid_sort", null, null, null, null, null, null, null);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(restaurantRepository).findAll(any(Specification.class), captor.capture());
        Sort.Order order = captor.getValue().getSort().getOrderFor("rating");
        assertNotNull(order);
        assertTrue(order.isDescending());
    }

    @Test
    void getRestaurants_returnsMappedPagedResponse() {
        Restaurant r = buildRestaurant("The Burger House");
        Page<Restaurant> page = new PageImpl<>(List.of(r));
        when(restaurantRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(page);

        PagedResponse<RestaurantResponse> response = service.getRestaurants(null, 0, 12, null, null, null, null, null, null, null, null);

        assertEquals(1, response.content().size());
        assertEquals("The Burger House", response.content().get(0).name());
        assertEquals(0, response.page());
        assertEquals(1, response.totalElements());
        assertFalse(response.hasNext());
    }

    @Test
    void getRestaurantById_notFound_throwsResourceNotFoundException() {
        UUID id = UUID.randomUUID();
        when(restaurantRepository.findByIdWithCategories(id)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.getRestaurantById(id));
    }

    @Test
    void getRestaurantById_found_returnsDetailResponse() {
        Restaurant r = buildRestaurant("Pizza Place");
        r.setAddress("123 Street");
        r.setOpeningHours("9-10 PM");
        when(restaurantRepository.findByIdWithCategories(r.getId())).thenReturn(Optional.of(r));

        RestaurantDetailResponse detail = service.getRestaurantById(r.getId());

        assertEquals("Pizza Place", detail.name());
        assertEquals("123 Street", detail.address());
        assertEquals("9-10 PM", detail.openingHours());
    }

    @Test
    void searchRestaurants_trimsQuery() {
        Page<Restaurant> page = new PageImpl<>(List.of());
        when(restaurantRepository.search(eq("burger"), any(Pageable.class))).thenReturn(page);

        service.searchRestaurants("  burger  ", 0, 10);

        verify(restaurantRepository).search(eq("burger"), any(Pageable.class));
    }
}

