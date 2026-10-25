package com.craveflow.controller;

import com.craveflow.dto.AddressResponseDto;
import com.craveflow.dto.CreateAddressRequest;
import com.craveflow.dto.UpdateAddressRequest;
import com.craveflow.exception.ResourceNotFoundException;
import com.craveflow.service.AddressService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AddressControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private AddressService addressService;

    private AddressResponseDto sampleAddress(UUID id) {
        return new AddressResponseDto(
                id, "Home", "123 Main St", null, "Springfield", "IL", "62701", null, null, true
        );
    }

    @Test
    @WithMockUser(username = "alice@test.com", roles = {"CUSTOMER"})
    void addAddress_returns201() throws Exception {
        UUID id = UUID.randomUUID();
        CreateAddressRequest req = new CreateAddressRequest("Home", "123 Main St", null, "Springfield", "IL", "62701", null, null, true);
        when(addressService.addAddress(eq("alice@test.com"), any(CreateAddressRequest.class))).thenReturn(sampleAddress(id));

        mockMvc.perform(post("/addresses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(id.toString()));
    }

    @Test
    @WithMockUser(username = "alice@test.com", roles = {"CUSTOMER"})
    void addAddress_invalid_returns400() throws Exception {
        CreateAddressRequest req = new CreateAddressRequest("", "", null, "", "", "", null, null, true);

        mockMvc.perform(post("/addresses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(username = "alice@test.com", roles = {"CUSTOMER"})
    void getUserAddresses_returns200() throws Exception {
        when(addressService.getUserAddresses("alice@test.com")).thenReturn(List.of(sampleAddress(UUID.randomUUID())));

        mockMvc.perform(get("/addresses"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    @WithMockUser(username = "alice@test.com", roles = {"CUSTOMER"})
    void getAddressById_returns200() throws Exception {
        UUID id = UUID.randomUUID();
        when(addressService.getAddressById("alice@test.com", id)).thenReturn(sampleAddress(id));

        mockMvc.perform(get("/addresses/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.toString()));
    }

    @Test
    @WithMockUser(username = "alice@test.com", roles = {"CUSTOMER"})
    void getAddressById_notFound_returns404() throws Exception {
        UUID id = UUID.randomUUID();
        when(addressService.getAddressById("alice@test.com", id)).thenThrow(new ResourceNotFoundException("Address", "id", id));

        mockMvc.perform(get("/addresses/{id}", id))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = "alice@test.com", roles = {"CUSTOMER"})
    void updateAddress_returns200() throws Exception {
        UUID id = UUID.randomUUID();
        UpdateAddressRequest req = new UpdateAddressRequest("Work", null, null, null, null, null, null, null, null);
        when(addressService.updateAddress(eq("alice@test.com"), eq(id), any(UpdateAddressRequest.class))).thenReturn(sampleAddress(id));

        mockMvc.perform(patch("/addresses/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = "alice@test.com", roles = {"CUSTOMER"})
    void deleteAddress_returns204() throws Exception {
        UUID id = UUID.randomUUID();
        doNothing().when(addressService).deleteAddress("alice@test.com", id);

        mockMvc.perform(delete("/addresses/{id}", id))
                .andExpect(status().isNoContent());
    }

    @Test
    @WithMockUser(username = "alice@test.com", roles = {"CUSTOMER"})
    void setDefaultAddress_returns200() throws Exception {
        UUID id = UUID.randomUUID();
        when(addressService.setDefaultAddress("alice@test.com", id)).thenReturn(sampleAddress(id));

        mockMvc.perform(post("/addresses/{id}/default", id))
                .andExpect(status().isOk());
    }
}
