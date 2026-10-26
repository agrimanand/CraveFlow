package com.craveflow.dto;

public record CatalogSeedResultDto(
        int restaurantsInserted,
        int restaurantsExisting,
        int itemsInserted,
        int itemsExisting,
        String message
) {
}
