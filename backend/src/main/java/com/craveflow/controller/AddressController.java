package com.craveflow.controller;

import com.craveflow.dto.AddressResponseDto;
import com.craveflow.dto.CreateAddressRequest;
import com.craveflow.dto.UpdateAddressRequest;
import com.craveflow.service.AddressService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@Validated
@RestController
@RequestMapping("/addresses")
@Tag(name = "Addresses", description = "Customer address endpoints")
public class AddressController {

    private final AddressService addressService;

    public AddressController(AddressService addressService) {
        this.addressService = addressService;
    }

    @Operation(summary = "Add address", description = "Adds a new address for the authenticated customer")
    @ApiResponse(responseCode = "201", description = "Address created")
    @ApiResponse(responseCode = "400", description = "Validation failed")
    @PostMapping
    @PreAuthorize("hasRole('CUSTOMER') or hasRole('ADMIN')")
    public ResponseEntity<AddressResponseDto> addAddress(
            Authentication authentication,
            @Valid @RequestBody CreateAddressRequest request
    ) {
        AddressResponseDto response = addressService.addAddress(authentication.getName(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @Operation(summary = "Get user addresses", description = "Returns all addresses for the authenticated customer")
    @ApiResponse(responseCode = "200", description = "List of addresses")
    @GetMapping
    @PreAuthorize("hasRole('CUSTOMER') or hasRole('ADMIN')")
    public ResponseEntity<List<AddressResponseDto>> getUserAddresses(
            Authentication authentication
    ) {
        List<AddressResponseDto> response = addressService.getUserAddresses(authentication.getName());
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Get address by ID", description = "Returns a specific address of the authenticated customer")
    @ApiResponse(responseCode = "200", description = "Address details")
    @ApiResponse(responseCode = "404", description = "Address not found or doesn't belong to customer")
    @GetMapping("/{id}")
    @PreAuthorize("hasRole('CUSTOMER') or hasRole('ADMIN')")
    public ResponseEntity<AddressResponseDto> getAddressById(
            Authentication authentication,
            @Parameter(description = "Address UUID") @PathVariable UUID id
    ) {
        AddressResponseDto response = addressService.getAddressById(authentication.getName(), id);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Update address", description = "Updates an existing address")
    @ApiResponse(responseCode = "200", description = "Address updated")
    @ApiResponse(responseCode = "404", description = "Address not found")
    @RequestMapping(value = "/{id}", method = {RequestMethod.PATCH, RequestMethod.PUT})
    @PreAuthorize("hasRole('CUSTOMER') or hasRole('ADMIN')")
    public ResponseEntity<AddressResponseDto> updateAddress(
            Authentication authentication,
            @Parameter(description = "Address UUID") @PathVariable UUID id,
            @Valid @RequestBody UpdateAddressRequest request
    ) {
        AddressResponseDto response = addressService.updateAddress(authentication.getName(), id, request);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Delete address", description = "Deletes a specific address")
    @ApiResponse(responseCode = "204", description = "Address deleted")
    @ApiResponse(responseCode = "404", description = "Address not found")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('CUSTOMER') or hasRole('ADMIN')")
    public ResponseEntity<Void> deleteAddress(
            Authentication authentication,
            @Parameter(description = "Address UUID") @PathVariable UUID id
    ) {
        addressService.deleteAddress(authentication.getName(), id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Set default address", description = "Sets an existing address as the default")
    @ApiResponse(responseCode = "200", description = "Address set as default")
    @ApiResponse(responseCode = "404", description = "Address not found")
    @PostMapping("/{id}/default")
    @PreAuthorize("hasRole('CUSTOMER') or hasRole('ADMIN')")
    public ResponseEntity<AddressResponseDto> setDefaultAddress(
            Authentication authentication,
            @Parameter(description = "Address UUID") @PathVariable UUID id
    ) {
        AddressResponseDto response = addressService.setDefaultAddress(authentication.getName(), id);
        return ResponseEntity.ok(response);
    }
}
