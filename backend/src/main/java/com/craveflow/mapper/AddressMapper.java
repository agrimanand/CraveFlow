package com.craveflow.mapper;

import com.craveflow.dto.AddressResponseDto;
import com.craveflow.entity.Address;
import org.springframework.stereotype.Component;

@Component
public class AddressMapper {

    public AddressResponseDto toResponseDto(Address address) {
        if (address == null) {
            return null;
        }

        return new AddressResponseDto(
                address.getId(),
                address.getLabel(),
                address.getAddressLine1(),
                address.getAddressLine2(),
                address.getCity(),
                address.getState(),
                address.getPostalCode(),
                address.getLatitude(),
                address.getLongitude(),
                address.isDefault()
        );
    }
}
