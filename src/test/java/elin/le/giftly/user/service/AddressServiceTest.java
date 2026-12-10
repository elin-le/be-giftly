package elin.le.giftly.user.service;

import elin.le.giftly.user.dto.AddressResponse;
import elin.le.giftly.user.dto.CreateAddressRequest;
import elin.le.giftly.user.dto.UpdateAddressRequest;
import elin.le.giftly.user.entity.Address;
import elin.le.giftly.user.entity.User;
import elin.le.giftly.user.repository.AddressRepository;
import elin.le.giftly.user.repository.UserRepository;
import elin.le.giftly.exception.model.BadRequestException;
import elin.le.giftly.exception.model.ResourceNotFoundException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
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

    @Test
    void createsDefaultLegacyAddressAndUnsetsExistingDefault() {
        UUID userId = UUID.randomUUID();
        authenticate(userId);
        Address previousDefault = Address.builder().id(UUID.randomUUID()).userId(userId).isDefault(true).build();
        when(addressRepository.findByUserIdAndIsDefault(userId, true)).thenReturn(previousDefault);
        when(addressRepository.save(any(Address.class))).thenAnswer(invocation -> invocation.getArgument(0));

        AddressResponse response = addressService.createAddress(new CreateAddressRequest(
                "Customer", "0900000000", "House 1", "Ward", "District", "City", true));

        assertEquals(false, previousDefault.getIsDefault());
        assertEquals(true, response.isDefault());
        assertEquals("City", response.city());
        verify(addressRepository, times(2)).save(any(Address.class));
    }

    @Test
    void rejectsBlankLegacyCityAndIncompleteAdministrativeCodes() {
        authenticate(UUID.randomUUID());

        assertThrows(BadRequestException.class, () -> addressService.createAddress(new CreateAddressRequest(
                "Customer", "0900000000", "House 1", null, null, " ", false)));
        assertThrows(BadRequestException.class, () -> addressService.createAddress(new CreateAddressRequest(
                "Customer", "0900000000", "House 1", null, null, "City", false, "79", null)));
        verify(administrativeLocationService, never()).requireProvince(any());
    }

    @Test
    void updatesOwnedAddressAndResolvesTheCurrentAdministrativeLocation() {
        UUID userId = UUID.randomUUID();
        UUID addressId = UUID.randomUUID();
        authenticate(userId);
        Address address = Address.builder().id(addressId).userId(userId).recipientName("Old")
                .phone("0900000000").addressLine("Old line").build();
        when(addressRepository.findById(addressId)).thenReturn(Optional.of(address));
        when(administrativeLocationService.requireProvince("01")).thenReturn(
                new AdministrativeLocationService.ProvinceDetails("01", "Hà Nội", "Thành phố Hà Nội", "Thành phố"));
        when(administrativeLocationService.requireCommune("01", "00001")).thenReturn(
                new AdministrativeLocationService.CommuneDetails("00001", "01", "Ba Đình", "Phường"));
        when(addressRepository.save(address)).thenReturn(address);

        AddressResponse response = addressService.updateAddress(addressId,
                new UpdateAddressRequest("New", "0911111111", "New line", null, null, null, "01", "00001"));

        assertEquals("New", address.getRecipientName());
        assertEquals("0911111111", response.phone());
        assertEquals("01", response.provinceCode());
        assertEquals("00001", response.communeCode());
        assertEquals("Ba Đình", response.ward());
    }

    @Test
    void enforcesAddressOwnershipForUpdateDefaultDeleteAndGet() {
        UUID ownerId = UUID.randomUUID();
        UUID currentUserId = UUID.randomUUID();
        UUID addressId = UUID.randomUUID();
        authenticate(currentUserId);
        Address foreignAddress = Address.builder().id(addressId).userId(ownerId).isDefault(false).build();
        when(addressRepository.findById(addressId)).thenReturn(Optional.of(foreignAddress));

        assertThrows(BadRequestException.class, () -> addressService.updateAddress(addressId,
                new UpdateAddressRequest("Name", "0900000000", "Line", null, null, "City")));
        assertThrows(BadRequestException.class, () -> addressService.setAddressAsDefault(addressId));
        assertThrows(BadRequestException.class, () -> addressService.deleteAddress(addressId));
        assertThrows(BadRequestException.class, () -> addressService.getMyAddressById(addressId));
        assertThrows(ResourceNotFoundException.class, () -> addressService.getMyAddressById(UUID.randomUUID()));
    }

    @Test
    void changesDefaultOnlyWhenAnotherAddressIsCurrentlyDefaultAndListsOwnedAddresses() {
        UUID userId = UUID.randomUUID();
        UUID addressId = UUID.randomUUID();
        authenticate(userId);
        Address selected = Address.builder().id(addressId).userId(userId).isDefault(false).build();
        Address oldDefault = Address.builder().id(UUID.randomUUID()).userId(userId).isDefault(true).build();
        when(addressRepository.findById(addressId)).thenReturn(Optional.of(selected));
        when(addressRepository.findByUserIdAndIsDefault(userId, true)).thenReturn(oldDefault);
        when(addressRepository.save(any(Address.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(addressRepository.findByUserId(userId)).thenReturn(List.of(selected, oldDefault));

        AddressResponse response = addressService.setAddressAsDefault(addressId);
        List<AddressResponse> addresses = addressService.getMyAddresses();

        assertEquals(true, response.isDefault());
        assertEquals(false, oldDefault.getIsDefault());
        assertEquals(2, addresses.size());
        verify(addressRepository, times(2)).save(any(Address.class));

        when(addressRepository.findByUserIdAndIsDefault(userId, true)).thenReturn(selected);
        addressService.setAddressAsDefault(addressId);
        verify(addressRepository, never()).delete(any(Address.class));
    }

    private void authenticate(UUID userId) {
        String email = "buyer@example.test";
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(email, "password"));
        when(userRepository.findByEmail(email)).thenReturn(Optional.of(User.builder().id(userId).email(email).build()));
    }
}