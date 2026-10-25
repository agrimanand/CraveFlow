package com.craveflow.service;

import com.craveflow.dto.CreateReviewRequest;
import com.craveflow.dto.PagedResponse;
import com.craveflow.dto.ReviewResponseDto;
import com.craveflow.dto.UpdateReviewRequest;
import com.craveflow.entity.*;
import com.craveflow.enums.OrderStatus;
import com.craveflow.enums.Role;
import com.craveflow.exception.BadRequestException;
import com.craveflow.exception.ResourceNotFoundException;
import com.craveflow.mapper.ReviewMapper;
import com.craveflow.repository.OrderRepository;
import com.craveflow.repository.RestaurantRepository;
import com.craveflow.repository.ReviewRepository;
import com.craveflow.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReviewServiceTest {

    @Mock
    private ReviewRepository reviewRepository;

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private RestaurantRepository restaurantRepository;

    @Mock
    private UserRepository userRepository;

    @Spy
    private ReviewMapper reviewMapper = new ReviewMapper();

    @InjectMocks
    private ReviewService reviewService;

    private User customer;
    private User otherCustomer;
    private User admin;
    private Restaurant restaurant;
    private Order order;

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

        admin = User.builder()
                .name("Admin")
                .email("admin@test.com")
                .role(Role.ADMIN)
                .build();
        admin.setId(UUID.randomUUID());

        restaurant = Restaurant.builder()
                .name("Pizza Napoli")
                .rating(BigDecimal.ZERO)
                .reviewCount(0)
                .build();
        restaurant.setId(UUID.randomUUID());

        order = Order.builder()
                .user(customer)
                .restaurant(restaurant)
                .status(OrderStatus.DELIVERED)
                .totalAmount(new BigDecimal("500.00"))
                .placedAt(Instant.now())
                .build();
        order.setId(UUID.randomUUID());
    }

    @Test
    @DisplayName("Create Review - Success and updates restaurant rating")
    void createReview_success() {
        CreateReviewRequest request = new CreateReviewRequest(order.getId(), 5, "Great pizza!");

        when(userRepository.findByEmail("alice@test.com")).thenReturn(Optional.of(customer));
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));
        when(reviewRepository.existsByUserIdAndOrderId(customer.getId(), order.getId())).thenReturn(false);
        when(reviewRepository.save(any(Review.class))).thenAnswer(invocation -> {
            Review r = invocation.getArgument(0);
            r.setId(UUID.randomUUID());
            return r;
        });
        when(reviewRepository.calculateAverageRatingByRestaurantId(restaurant.getId())).thenReturn(5.0);
        when(reviewRepository.countByRestaurantId(restaurant.getId())).thenReturn(1);
        when(restaurantRepository.findById(restaurant.getId())).thenReturn(Optional.of(restaurant));

        ReviewResponseDto response = reviewService.createReview("alice@test.com", request);

        assertThat(response).isNotNull();
        assertThat(response.rating()).isEqualTo(5);
        assertThat(response.comment()).isEqualTo("Great pizza!");
        assertThat(response.restaurantName()).isEqualTo("Pizza Napoli");

        verify(restaurantRepository).save(argThat(r ->
                r.getRating().compareTo(new BigDecimal("5.0")) == 0 && r.getReviewCount() == 1
        ));
    }

    @Test
    @DisplayName("Create Review - Rejects non-delivered order")
    void createReview_nonDeliveredOrder_throwsException() {
        order.setStatus(OrderStatus.OUT_FOR_DELIVERY);
        CreateReviewRequest request = new CreateReviewRequest(order.getId(), 5, "Too fast!");

        when(userRepository.findByEmail("alice@test.com")).thenReturn(Optional.of(customer));
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> reviewService.createReview("alice@test.com", request))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Only delivered orders can be reviewed");
    }

    @Test
    @DisplayName("Create Review - Rejects reviewing another customer's order")
    void createReview_otherCustomerOrder_throwsException() {
        CreateReviewRequest request = new CreateReviewRequest(order.getId(), 5, "Not mine");

        when(userRepository.findByEmail("bob@test.com")).thenReturn(Optional.of(otherCustomer));
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> reviewService.createReview("bob@test.com", request))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("do not have permission");
    }

    @Test
    @DisplayName("Create Review - Rejects duplicate review")
    void createReview_duplicateReview_throwsException() {
        CreateReviewRequest request = new CreateReviewRequest(order.getId(), 5, "Again");

        when(userRepository.findByEmail("alice@test.com")).thenReturn(Optional.of(customer));
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));
        when(reviewRepository.existsByUserIdAndOrderId(customer.getId(), order.getId())).thenReturn(true);

        assertThatThrownBy(() -> reviewService.createReview("alice@test.com", request))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("already reviewed this order");
    }

    @Test
    @DisplayName("Create Review - Invalid rating rejected")
    void createReview_invalidRating_throwsException() {
        CreateReviewRequest request = new CreateReviewRequest(order.getId(), 6, "Beyond 5");

        when(userRepository.findByEmail("alice@test.com")).thenReturn(Optional.of(customer));
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));
        when(reviewRepository.existsByUserIdAndOrderId(customer.getId(), order.getId())).thenReturn(false);

        assertThatThrownBy(() -> reviewService.createReview("alice@test.com", request))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Rating must be between 1 and 5");
    }

    @Test
    @DisplayName("Get Restaurant Reviews - Returns paginated reviews")
    void getRestaurantReviews_returnsPagedResponse() {
        Review review = Review.builder()
                .user(customer)
                .restaurant(restaurant)
                .order(order)
                .rating(4)
                .comment("Tasty!")
                .build();
        review.setId(UUID.randomUUID());

        Page<Review> page = new PageImpl<>(List.of(review));

        when(restaurantRepository.existsById(restaurant.getId())).thenReturn(true);
        when(reviewRepository.findByRestaurantId(eq(restaurant.getId()), any(Pageable.class))).thenReturn(page);

        PagedResponse<ReviewResponseDto> response = reviewService.getRestaurantReviews(restaurant.getId(), 0, 10);

        assertThat(response).isNotNull();
        assertThat(response.content()).hasSize(1);
        assertThat(response.content().get(0).rating()).isEqualTo(4);
    }

    @Test
    @DisplayName("Update Review - Author updates successfully and recalculates rating")
    void updateReview_authorSuccess() {
        UUID reviewId = UUID.randomUUID();
        Review review = Review.builder()
                .user(customer)
                .restaurant(restaurant)
                .order(order)
                .rating(4)
                .comment("Good")
                .build();
        review.setId(reviewId);

        UpdateReviewRequest req = new UpdateReviewRequest(5, "Even better after reheating!");

        when(userRepository.findByEmail("alice@test.com")).thenReturn(Optional.of(customer));
        when(reviewRepository.findByIdWithDetails(reviewId)).thenReturn(Optional.of(review));
        when(reviewRepository.save(any(Review.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(reviewRepository.calculateAverageRatingByRestaurantId(restaurant.getId())).thenReturn(5.0);
        when(reviewRepository.countByRestaurantId(restaurant.getId())).thenReturn(1);
        when(restaurantRepository.findById(restaurant.getId())).thenReturn(Optional.of(restaurant));

        ReviewResponseDto result = reviewService.updateReview("alice@test.com", reviewId, req);

        assertThat(result.rating()).isEqualTo(5);
        assertThat(result.comment()).isEqualTo("Even better after reheating!");
        verify(reviewRepository).save(review);
    }

    @Test
    @DisplayName("Update Review - Non-author update denied")
    void updateReview_nonAuthor_throwsException() {
        UUID reviewId = UUID.randomUUID();
        Review review = Review.builder()
                .user(customer)
                .restaurant(restaurant)
                .order(order)
                .rating(4)
                .build();
        review.setId(reviewId);

        UpdateReviewRequest req = new UpdateReviewRequest(1, "Hacked");

        when(userRepository.findByEmail("bob@test.com")).thenReturn(Optional.of(otherCustomer));
        when(reviewRepository.findByIdWithDetails(reviewId)).thenReturn(Optional.of(review));

        assertThatThrownBy(() -> reviewService.updateReview("bob@test.com", reviewId, req))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("do not have permission");
    }

    @Test
    @DisplayName("Delete Review - Author deletes successfully")
    void deleteReview_authorSuccess() {
        UUID reviewId = UUID.randomUUID();
        Review review = Review.builder()
                .user(customer)
                .restaurant(restaurant)
                .order(order)
                .rating(5)
                .build();
        review.setId(reviewId);

        when(userRepository.findByEmail("alice@test.com")).thenReturn(Optional.of(customer));
        when(reviewRepository.findByIdWithDetails(reviewId)).thenReturn(Optional.of(review));
        when(reviewRepository.calculateAverageRatingByRestaurantId(restaurant.getId())).thenReturn(null);
        when(reviewRepository.countByRestaurantId(restaurant.getId())).thenReturn(0);
        when(restaurantRepository.findById(restaurant.getId())).thenReturn(Optional.of(restaurant));

        reviewService.deleteReview("alice@test.com", reviewId);

        verify(reviewRepository).delete(review);
        verify(restaurantRepository).save(argThat(r ->
                r.getRating().compareTo(BigDecimal.ZERO) == 0 && r.getReviewCount() == 0
        ));
    }

    @Test
    @DisplayName("Delete Review - Admin deletes successfully")
    void deleteReview_adminSuccess() {
        UUID reviewId = UUID.randomUUID();
        Review review = Review.builder()
                .user(customer)
                .restaurant(restaurant)
                .order(order)
                .rating(5)
                .build();
        review.setId(reviewId);

        when(userRepository.findByEmail("admin@test.com")).thenReturn(Optional.of(admin));
        when(reviewRepository.findByIdWithDetails(reviewId)).thenReturn(Optional.of(review));
        when(reviewRepository.calculateAverageRatingByRestaurantId(restaurant.getId())).thenReturn(null);
        when(reviewRepository.countByRestaurantId(restaurant.getId())).thenReturn(0);
        when(restaurantRepository.findById(restaurant.getId())).thenReturn(Optional.of(restaurant));

        reviewService.deleteReview("admin@test.com", reviewId);

        verify(reviewRepository).delete(review);
    }
}
