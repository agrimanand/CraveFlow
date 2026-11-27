package com.craveflow.repository;

import com.craveflow.entity.Address;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface AddressRepository extends JpaRepository<Address, UUID> {

    List<Address> findByUserId(UUID userId);

    List<Address> findByUserIdAndIsDeletedFalse(UUID userId);

    Optional<Address> findByUserIdAndIsDefaultTrue(UUID userId);

    Optional<Address> findByUserIdAndIsDefaultTrueAndIsDeletedFalse(UUID userId);

    Optional<Address> findByIdAndUserId(UUID id, UUID userId);

    Optional<Address> findByIdAndUserIdAndIsDeletedFalse(UUID id, UUID userId);
}
