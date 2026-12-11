package com.go.go_ecommerce.identity.address;

import com.go.go_ecommerce.identity.address.dto.AddressRequest;
import com.go.go_ecommerce.identity.address.dto.AddressResponse;
import com.go.go_ecommerce.identity.entity.Governorate;
import com.go.go_ecommerce.identity.entity.User;
import com.go.go_ecommerce.identity.entity.UserAddress;
import com.go.go_ecommerce.identity.repository.GovernorateRepository;
import com.go.go_ecommerce.identity.repository.UserAddressRepository;
import com.go.go_ecommerce.identity.repository.UserRepository;
import com.go.go_ecommerce.shared.exception.BusinessRuleException;
import com.go.go_ecommerce.shared.exception.ResourceNotFoundException;
import com.go.go_ecommerce.shared.util.EgyptianPhoneNormalizer;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserAddressService {

    private final UserAddressRepository userAddressRepository;
    private final UserRepository userRepository;
    private final GovernorateRepository governorateRepository;

    @Transactional(readOnly = true)
    public List<AddressResponse> listAddresses(Long userId) {
        return userAddressRepository.findAllByUserIdOrderByDefaultAddressDescIdAsc(userId).stream()
                .map(AddressResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public AddressResponse getAddress(Long userId, Long addressId) {
        UserAddress address = findOwnedAddress(userId, addressId);
        return AddressResponse.from(address);
    }

    @Transactional
    public AddressResponse createAddress(Long userId, AddressRequest request) {
        User user = userRepository
                .findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));
        Governorate governorate = resolveGovernorate(request.governorateCode());

        boolean makeDefault = request.isDefaultAddress();
        if (makeDefault) {
            userAddressRepository.clearDefaultForUser(userId);
        }

        UserAddress address = UserAddress.builder()
                .user(user)
                .label(trimToNull(request.label()))
                .recipientName(request.recipientName().trim())
                .phone(EgyptianPhoneNormalizer.normalize(request.phone()))
                .governorate(governorate)
                .city(request.city().trim())
                .district(trimToNull(request.district()))
                .street(request.street().trim())
                .building(request.building().trim())
                .floor(trimToNull(request.floor()))
                .apartment(trimToNull(request.apartment()))
                .landmark(trimToNull(request.landmark()))
                .postalCode(trimToNull(request.postalCode()))
                .defaultAddress(makeDefault)
                .build();

        address = userAddressRepository.saveAndFlush(address);
        return AddressResponse.from(address);
    }

    @Transactional
    public AddressResponse updateAddress(Long userId, Long addressId, AddressRequest request) {
        UserAddress address = findOwnedAddress(userId, addressId);
        Governorate governorate = resolveGovernorate(request.governorateCode());

        boolean makeDefault = request.isDefaultAddress();
        if (makeDefault && !address.isDefaultAddress()) {
            userAddressRepository.clearDefaultForUser(userId);
        }

        address.setLabel(trimToNull(request.label()));
        address.setRecipientName(request.recipientName().trim());
        address.setPhone(EgyptianPhoneNormalizer.normalize(request.phone()));
        address.setGovernorate(governorate);
        address.setCity(request.city().trim());
        address.setDistrict(trimToNull(request.district()));
        address.setStreet(request.street().trim());
        address.setBuilding(request.building().trim());
        address.setFloor(trimToNull(request.floor()));
        address.setApartment(trimToNull(request.apartment()));
        address.setLandmark(trimToNull(request.landmark()));
        address.setPostalCode(trimToNull(request.postalCode()));
        address.setDefaultAddress(makeDefault);

        address = userAddressRepository.saveAndFlush(address);
        return AddressResponse.from(address);
    }

    @Transactional
    public AddressResponse setDefaultAddress(Long userId, Long addressId) {
        UserAddress address = findOwnedAddress(userId, addressId);
        if (!address.isDefaultAddress()) {
            userAddressRepository.clearDefaultForUser(userId);
            address.setDefaultAddress(true);
            address = userAddressRepository.saveAndFlush(address);
        }
        return AddressResponse.from(address);
    }

    @Transactional
    public void deleteAddress(Long userId, Long addressId) {
        UserAddress address = findOwnedAddress(userId, addressId);
        userAddressRepository.delete(address);
        userAddressRepository.flush();
    }

    private UserAddress findOwnedAddress(Long userId, Long addressId) {
        return userAddressRepository
                .findByIdAndUserId(addressId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Address", addressId));
    }

    private Governorate resolveGovernorate(String governorateCode) {
        return governorateRepository
                .findById(governorateCode)
                .orElseThrow(() -> new BusinessRuleException("Unknown governorate code: " + governorateCode));
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
