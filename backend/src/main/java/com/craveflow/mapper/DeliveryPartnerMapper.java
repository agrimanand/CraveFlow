package com.craveflow.mapper;

import com.craveflow.dto.DeliveryPartnerResponseDto;
import com.craveflow.entity.DeliveryPartner;
import org.springframework.stereotype.Component;

@Component
public class DeliveryPartnerMapper {

    public DeliveryPartnerResponseDto toResponseDto(DeliveryPartner partner) {
        if (partner == null) {
            return null;
        }

        return new DeliveryPartnerResponseDto(
                partner.getId(),
                partner.getUser() != null ? partner.getUser().getId() : null,
                partner.getUser() != null ? partner.getUser().getName() : null,
                partner.getUser() != null ? partner.getUser().getEmail() : null,
                partner.getUser() != null ? partner.getUser().getPhone() : null,
                partner.getVehicleType(),
                partner.getVehicleNumber(),
                partner.isOnline(),
                partner.isAvailable(),
                partner.getCurrentLatitude(),
                partner.getCurrentLongitude(),
                partner.getRating(),
                partner.getTotalDeliveries()
        );
    }
}
