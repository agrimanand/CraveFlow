package com.craveflow.repository;

import com.craveflow.entity.Restaurant;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface RestaurantRepository extends JpaRepository<Restaurant, UUID>, JpaSpecificationExecutor<Restaurant> {

    Optional<Restaurant> findByName(String name);

    boolean existsByName(String name);

    Page<Restaurant> findByIsActiveTrue(Pageable pageable);

    List<Restaurant> findByOwnerId(UUID ownerId);

    /** Single-query detail load; avoids a second round trip for the category set. */
    @Query("SELECT r FROM Restaurant r LEFT JOIN FETCH r.categories WHERE r.id = :id")
    Optional<Restaurant> findByIdWithCategories(@Param("id") UUID id);

    @Query("""
            SELECT DISTINCT r FROM Restaurant r
            LEFT JOIN r.categories c
            WHERE r.isActive = true
            AND (LOWER(r.name) LIKE LOWER(CONCAT('%', :query, '%'))
                 OR LOWER(r.description) LIKE LOWER(CONCAT('%', :query, '%'))
                 OR LOWER(c.name) LIKE LOWER(CONCAT('%', :query, '%')))
            """)
    Page<Restaurant> search(@Param("query") String query, Pageable pageable);

    Page<Restaurant> findByIsActiveTrueAndIsOpenTrue(Pageable pageable);
}
