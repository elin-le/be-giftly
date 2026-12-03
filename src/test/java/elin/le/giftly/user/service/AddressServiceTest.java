package elin.le.giftly.user.service;

import elin.le.giftly.user.dto.AddressResponse;
import elin.le.giftly.user.dto.CreateAddressRequest;
import elin.le.giftly.user.entity.Address;
import elin.le.giftly.user.entity.User;
import elin.le.giftly.user.repository.AddressRepository;
import elin.le.giftly.user.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AddressServiceTest {

    @Mock
    private AddressRepository addressRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private AdministrativeLocationService administrativeLocationService;
    @InjectMocks
    private AddressService addressService;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void createsAddressUsingValidatedPostMergeAdministrativeCodes() {
        UUID userId = UUID.randomUUID();
        UUID addressId = UUID.randomUUID();
        String email = "buyer@example.test";
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(email, "password"));
        when(userRepository.findByEmail(email)).thenReturn(Optional.of(
                User.builder().id(userId).email(email).build()));
        when(administrativeLocationService.requireProvince("79")).thenReturn(
                new AdministrativeLocationService.ProvinceDetails(
                        "79", "TP. Hồ Chí Minh", "Thành phố Hồ Chí Minh", "Thành phố"));
        when(administrativeLocationService.requireCommune("79", "25747")).thenReturn(
                new AdministrativeLocationService.CommuneDetails(
                        "25747", "79", "Phường Thủ Dầu Một", "Phường"));
        when(addressRepository.save(any(Address.class))).thenAnswer(invocation -> {
            Address address = invocation.getArgument(0);
            address.setId(addressId);
            return address;
        });

        AddressResponse response = addressService.createAddress(new CreateAddressRequest(
                "Nguyễn An", "0901234567", "12 Nguyễn Huệ", null, null, null, false, "79", "25747"));

        assertEquals("79", response.provinceCode());
        assertEquals("25747", response.communeCode());
        assertEquals("TP. Hồ Chí Minh", response.provinceName());
        assertEquals("Phường Thủ Dầu Một", response.communeName());
        verify(addressRepository).save(any(Address.class));
    }
}