package com.craveflow.service;

import com.craveflow.dto.CreateReviewRequest;
import com.craveflow.dto.PagedResponse;
import com.craveflow.dto.ReviewResponseDto;
import com.craveflow.dto.UpdateReviewRequest;
import com.craveflow.entity.Order;
import com.craveflow.entity.Restaurant;
import com.craveflow.entity.Review;
import com.craveflow.entity.User;
import com.craveflow.enums.OrderStatus;
import com.craveflow.enums.Role;
import com.craveflow.exception.BadRequestException;
import com.craveflow.exception.ResourceNotFoundException;
import com.craveflow.mapper.ReviewMapper;
import com.craveflow.repository.OrderRepository;
import com.craveflow.repository.RestaurantRepository;
import com.craveflow.repository.ReviewRepository;
import com.craveflow.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.UUID;

@Service
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final OrderRepository orderRepository;
    private final RestaurantRepository restaurantRepository;
    private final UserRepository userRepository;
    private final ReviewMapper reviewMapper;

    public ReviewService(ReviewRepository reviewRepository,
                         OrderRepository orderRepository,
                         RestaurantRepository restaurantRepository,
                         UserRepository userRepository,
                         ReviewMapper reviewMapper) {
        this.reviewRepository = reviewRepository;
        this.orderRepository = orderRepository;
        this.restaurantRepository = restaurantRepository;
        this.userRepository = userRepository;
        this.reviewMapper = reviewMapper;
    }

    @Transactional
    public ReviewResponseDto createReview(String userEmail, CreateReviewRequest request) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", userEmail));

        if (request == null || request.orderId() == null) {
            throw new BadRequestException("Order ID is required.");
        }

        Order order = orderRepository.findById(request.orderId())
                .orElseThrow(() -> new ResourceNotFoundException("Order", "id", request.orderId()));

        if (user.getRole() == Role.CUSTOMER && !order.getUser().getId().equals(user.getId())) {
            throw new BadRequestException("You do not have permission to review this order.");
        }

        if (order.getStatus() != OrderStatus.DELIVERED) {
            throw new BadRequestException("Only delivered orders can be reviewed.");
        }

        if (reviewRepository.existsByUserIdAndOrderId(user.getId(), order.getId())) {
            throw new BadRequestException("You have already reviewed this order.");
        }

        if (request.rating() == null || request.rating() < 1 || request.rating() > 5) {
            throw new BadRequestException("Rating must be between 1 and 5.");
        }

        Restaurant restaurant = order.getRestaurant();
        if (restaurant == null) {
            throw new BadRequestException("Order is not associated with a restaurant.");
        }

        Review review = Review.builder()
                .user(user)
                .order(order)
                .restaurant(restaurant)
                .rating(request.rating())
                .comment(request.comment())
                .build();

        Review savedReview = reviewRepository.save(review);
        updateRestaurantRating(restaurant.getId());

        return reviewMapper.toResponseDto(savedReview);
    }

    @Transactional(readOnly = true)
    public PagedResponse<ReviewResponseDto> getRestaurantReviews(UUID restaurantId, int page, int size) {
        if (!restaurantRepository.existsById(restaurantId)) {
            throw new ResourceNotFoundException("Restaurant", "id", restaurantId);
        }

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<Review> reviewPage = reviewRepository.findByRestaurantId(restaurantId, pageable);

        List<ReviewResponseDto> content = reviewPage.getContent().stream()
                .map(reviewMapper::toResponseDto)
                .toList();

        return new PagedResponse<>(
                content,
                reviewPage.getNumber(),
                reviewPage.getSize(),
                reviewPage.getTotalElements(),
                reviewPage.getTotalPages(),
                reviewPage.hasNext()
        );
    }

    @Transactional
    public ReviewResponseDto updateReview(String userEmail, UUID reviewId, UpdateReviewRequest request) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", userEmail));

        Review review = reviewRepository.findByIdWithDetails(reviewId)
                .orElseThrow(() -> new ResourceNotFoundException("Review", "id", reviewId));

        if (!review.getUser().getId().equals(user.getId())) {
            throw new BadRequestException("You do not have permission to update this review.");
        }

        if (request.rating() == null || request.rating() < 1 || request.rating() > 5) {
            throw new BadRequestException("Rating must be between 1 and 5.");
        }

        review.setRating(request.rating());
        review.setComment(request.comment());

        Review updatedReview = reviewRepository.save(review);
        updateRestaurantRating(review.getRestaurant().getId());

        return reviewMapper.toResponseDto(updatedReview);
    }

    @Transactional
    public void deleteReview(String userEmail, UUID reviewId) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", userEmail));

        Review review = reviewRepository.findByIdWithDetails(reviewId)
                .orElseThrow(() -> new ResourceNotFoundException("Review", "id", reviewId));

        if (user.getRole() != Role.ADMIN && !review.getUser().getId().equals(user.getId())) {
            throw new BadRequestException("You do not have permission to delete this review.");
        }

        UUID restaurantId = review.getRestaurant().getId();
        reviewRepository.delete(review);
        updateRestaurantRating(restaurantId);
    }

    private void updateRestaurantRating(UUID restaurantId) {
        Double avgRating = reviewRepository.calculateAverageRatingByRestaurantId(restaurantId);
        int reviewCount = reviewRepository.countByRestaurantId(restaurantId);

        restaurantRepository.findById(restaurantId).ifPresent(restaurant -> {
            restaurant.setReviewCount(reviewCount);
            if (avgRating != null && reviewCount > 0) {
                restaurant.setRating(BigDecimal.valueOf(avgRating).setScale(1, RoundingMode.HALF_UP));
            } else {
                restaurant.setRating(BigDecimal.ZERO);
            }
            restaurantRepository.save(restaurant);
        });
    }
}
