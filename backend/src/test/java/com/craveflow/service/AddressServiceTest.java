package com.craveflow.service;

import com.craveflow.dto.AddressResponseDto;
import com.craveflow.dto.CreateAddressRequest;
import com.craveflow.dto.UpdateAddressRequest;
import com.craveflow.entity.Address;
import com.craveflow.entity.User;
import com.craveflow.enums.Role;
import com.craveflow.exception.BadRequestException;
import com.craveflow.exception.ResourceNotFoundException;
import com.craveflow.mapper.AddressMapper;
import com.craveflow.repository.AddressRepository;
import com.craveflow.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AddressServiceTest {

    @Mock
    private AddressRepository addressRepository;

    @Mock
    private UserRepository userRepository;

    @Spy
    private AddressMapper addressMapper = new AddressMapper();

    @InjectMocks
    private AddressService addressService;

    private User customer;
    private Address address1;
    private Address address2;

    @BeforeEach
    void setUp() {
        customer = User.builder()
                .name("Alice")
                .email("alice@test.com")
                .role(Role.CUSTOMER)
                .build();
        customer.setId(UUID.randomUUID());

        address1 = Address.builder()
                .user(customer)
                .label("Home")
                .addressLine1("123 Main St")
                .city("Shahbad Markanda")
                .state("Haryana")
                .postalCode("136135")
                .isDefault(true)
                .isDeleted(false)
                .build();
        address1.setId(UUID.randomUUID());

        address2 = Address.builder()
                .user(customer)
                .label("Work")
                .addressLine1("456 Office Blvd")
                .city("Shahbad Markanda")
                .state("Haryana")
                .postalCode("136135")
                .isDefault(false)
                .isDeleted(false)
                .build();
        address2.setId(UUID.randomUUID());
    }

    @Nested
    @DisplayName("Add Address")
    class AddAddressTests {
        @Test
        @DisplayName("Success - adds first address as default automatically")
        void addAddress_first_isDefault() {
            CreateAddressRequest req = new CreateAddressRequest("Home", "123 Main St", null, "Shahbad Markanda", "Haryana", "136135", null, null, false);
            when(userRepository.findByEmail("alice@test.com")).thenReturn(Optional.of(customer));
            when(addressRepository.findByUserIdAndIsDeletedFalse(customer.getId())).thenReturn(List.of());
            when(addressRepository.save(any(Address.class))).thenAnswer(i -> {
                Address a = i.getArgument(0);
                a.setId(UUID.randomUUID());
                return a;
            });

            AddressResponseDto res = addressService.addAddress("alice@test.com", req);
            assertThat(res.isDefault()).isTrue();
            verify(addressRepository, never()).findByUserIdAndIsDefaultTrueAndIsDeletedFalse(customer.getId());
        }

        @Test
        @DisplayName("Success - adds new default address and unsets old")
        void addAddress_newDefault_unsetsOld() {
            CreateAddressRequest req = new CreateAddressRequest("Work", "456 Office", null, "Shahbad Markanda", "Haryana", "136135", null, null, true);
            when(userRepository.findByEmail("alice@test.com")).thenReturn(Optional.of(customer));
            when(addressRepository.findByUserIdAndIsDeletedFalse(customer.getId())).thenReturn(List.of(address1));
            when(addressRepository.findByUserIdAndIsDefaultTrueAndIsDeletedFalse(customer.getId())).thenReturn(Optional.of(address1));
            when(addressRepository.save(any(Address.class))).thenAnswer(i -> {
                Address a = i.getArgument(0);
                if (a.getId() == null) a.setId(UUID.randomUUID());
                return a;
            });

            AddressResponseDto res = addressService.addAddress("alice@test.com", req);
            assertThat(res.isDefault()).isTrue();
            assertThat(address1.isDefault()).isFalse();
            verify(addressRepository, times(2)).save(any(Address.class));
        }
    }

    @Nested
    @DisplayName("Get User Addresses")
    class GetUserAddressesTests {
        @Test
        void getAddresses() {
            when(userRepository.findByEmail("alice@test.com")).thenReturn(Optional.of(customer));
            when(addressRepository.findByUserIdAndIsDeletedFalse(customer.getId())).thenReturn(List.of(address1, address2));
            List<AddressResponseDto> res = addressService.getUserAddresses("alice@test.com");
            assertThat(res).hasSize(2);
        }
    }

    @Nested
    @DisplayName("Get Address By Id")
    class GetAddressByIdTests {
        @Test
        void getAddressById_success() {
            when(userRepository.findByEmail("alice@test.com")).thenReturn(Optional.of(customer));
            when(addressRepository.findByIdAndUserIdAndIsDeletedFalse(address1.getId(), customer.getId())).thenReturn(Optional.of(address1));
            AddressResponseDto res = addressService.getAddressById("alice@test.com", address1.getId());
            assertThat(res.id()).isEqualTo(address1.getId());
        }

        @Test
        void getAddressById_notFound() {
            when(userRepository.findByEmail("alice@test.com")).thenReturn(Optional.of(customer));
            when(addressRepository.findByIdAndUserIdAndIsDeletedFalse(any(), any())).thenReturn(Optional.empty());
            assertThatThrownBy(() -> addressService.getAddressById("alice@test.com", UUID.randomUUID()))
                    .isInstanceOf(ResourceNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("Update Address")
    class UpdateAddressTests {
        @Test
        void updateAddress_success_partial() {
            UpdateAddressRequest req = new UpdateAddressRequest("New Home", null, null, null, null, null, null, null, null);
            when(userRepository.findByEmail("alice@test.com")).thenReturn(Optional.of(customer));
            when(addressRepository.findByIdAndUserIdAndIsDeletedFalse(address1.getId(), customer.getId())).thenReturn(Optional.of(address1));
            when(addressRepository.save(any(Address.class))).thenReturn(address1);

            AddressResponseDto res = addressService.updateAddress("alice@test.com", address1.getId(), req);
            assertThat(res.label()).isEqualTo("New Home");
            assertThat(res.city()).isEqualTo("Shahbad Markanda");
        }

        @Test
        void updateAddress_makeDefault() {
            UpdateAddressRequest req = new UpdateAddressRequest(null, null, null, null, null, null, null, null, true);
            when(userRepository.findByEmail("alice@test.com")).thenReturn(Optional.of(customer));
            when(addressRepository.findByIdAndUserIdAndIsDeletedFalse(address2.getId(), customer.getId())).thenReturn(Optional.of(address2));
            when(addressRepository.findByUserIdAndIsDefaultTrueAndIsDeletedFalse(customer.getId())).thenReturn(Optional.of(address1));
            when(addressRepository.save(any(Address.class))).thenAnswer(i -> i.getArgument(0));

            AddressResponseDto res = addressService.updateAddress("alice@test.com", address2.getId(), req);
            assertThat(res.isDefault()).isTrue();
            assertThat(address1.isDefault()).isFalse();
        }
    }

    @Nested
    @DisplayName("Delete Address")
    class DeleteAddressTests {
        @Test
        void deleteAddress_singleAddress_failsWithClearMessage() {
            when(userRepository.findByEmail("alice@test.com")).thenReturn(Optional.of(customer));
            when(addressRepository.findByIdAndUserIdAndIsDeletedFalse(address1.getId(), customer.getId())).thenReturn(Optional.of(address1));
            when(addressRepository.findByUserIdAndIsDeletedFalse(customer.getId())).thenReturn(List.of(address1));

            assertThatThrownBy(() -> addressService.deleteAddress("alice@test.com", address1.getId()))
                    .isInstanceOf(BadRequestException.class)
                    .hasMessageContaining("Cannot delete your only saved address");
        }

        @Test
        void deleteAddress_multipleAddresses_softDeletes() {
            when(userRepository.findByEmail("alice@test.com")).thenReturn(Optional.of(customer));
            when(addressRepository.findByIdAndUserIdAndIsDeletedFalse(address2.getId(), customer.getId())).thenReturn(Optional.of(address2));
            when(addressRepository.findByUserIdAndIsDeletedFalse(customer.getId())).thenReturn(List.of(address1, address2));

            addressService.deleteAddress("alice@test.com", address2.getId());
            assertThat(address2.isDeleted()).isTrue();
            assertThat(address2.isDefault()).isFalse();
            verify(addressRepository).save(address2);
            verify(addressRepository, never()).delete(any());
        }

        @Test
        void deleteAddress_wasDefault_promotesAnother() {
            when(userRepository.findByEmail("alice@test.com")).thenReturn(Optional.of(customer));
            when(addressRepository.findByIdAndUserIdAndIsDeletedFalse(address1.getId(), customer.getId())).thenReturn(Optional.of(address1));
            when(addressRepository.findByUserIdAndIsDeletedFalse(customer.getId())).thenReturn(List.of(address1, address2));
            when(addressRepository.save(any())).thenAnswer(i -> i.getArgument(0));

            addressService.deleteAddress("alice@test.com", address1.getId());
            assertThat(address1.isDeleted()).isTrue();
            assertThat(address1.isDefault()).isFalse();
            assertThat(address2.isDefault()).isTrue();
            verify(addressRepository).save(address1);
            verify(addressRepository).save(address2);
            verify(addressRepository, never()).delete(any());
        }
    }

    @Nested
    @DisplayName("Set Default Address")
    class SetDefaultAddressTests {
        @Test
        void setDefaultAddress_success() {
            when(userRepository.findByEmail("alice@test.com")).thenReturn(Optional.of(customer));
            when(addressRepository.findByIdAndUserIdAndIsDeletedFalse(address2.getId(), customer.getId())).thenReturn(Optional.of(address2));
            when(addressRepository.findByUserIdAndIsDefaultTrueAndIsDeletedFalse(customer.getId())).thenReturn(Optional.of(address1));
            when(addressRepository.save(any())).thenAnswer(i -> i.getArgument(0));

            AddressResponseDto res = addressService.setDefaultAddress("alice@test.com", address2.getId());
            assertThat(res.isDefault()).isTrue();
            assertThat(address1.isDefault()).isFalse();
        }
    }
}
