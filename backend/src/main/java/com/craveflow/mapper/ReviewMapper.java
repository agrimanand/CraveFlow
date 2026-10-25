package com.craveflow.mapper;

import com.craveflow.dto.ReviewResponseDto;
import com.craveflow.entity.Review;
import org.springframework.stereotype.Component;

@Component
public class ReviewMapper {

    public ReviewResponseDto toResponseDto(Review review) {
        if (review == null) {
            return null;
        }

        return new ReviewResponseDto(
                review.getId(),
                review.getOrder() != null ? review.getOrder().getId() : null,
                review.getUser() != null ? review.getUser().getId() : null,
                review.getUser() != null ? review.getUser().getName() : null,
                review.getRestaurant() != null ? review.getRestaurant().getId() : null,
                review.getRestaurant() != null ? review.getRestaurant().getName() : null,
                review.getRating(),
                review.getComment(),
                review.getCreatedAt(),
                review.getUpdatedAt()
        );
    }
}
