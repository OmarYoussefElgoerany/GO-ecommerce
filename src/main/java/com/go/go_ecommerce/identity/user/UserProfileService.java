package com.go.go_ecommerce.identity.user;

import com.go.go_ecommerce.identity.entity.User;
import com.go.go_ecommerce.identity.repository.UserRepository;
import com.go.go_ecommerce.identity.user.dto.UpdateProfileRequest;
import com.go.go_ecommerce.identity.user.dto.UserProfileResponse;
import com.go.go_ecommerce.shared.dto.PageResponse;
import com.go.go_ecommerce.shared.exception.ConflictException;
import com.go.go_ecommerce.shared.exception.ResourceNotFoundException;
import com.go.go_ecommerce.shared.util.EgyptianPhoneNormalizer;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserProfileService {

    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public UserProfileResponse getProfile(Long userId) {
        User user = userRepository
                .findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));
        return UserProfileResponse.from(user);
    }

    @Transactional
    public UserProfileResponse updateProfile(Long userId, UpdateProfileRequest request) {
        User user = userRepository
                .findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));

        if (request.firstName() != null) {
            user.setFirstName(request.firstName().trim());
        }
        if (request.lastName() != null) {
            user.setLastName(request.lastName().trim());
        }
        if (request.phone() != null) {
            String normalizedPhone = EgyptianPhoneNormalizer.normalize(request.phone());
            if (!normalizedPhone.equals(user.getPhone())) {
                if (userRepository.existsByPhoneAndIdNot(normalizedPhone, userId)) {
                    throw new ConflictException("An account with this phone number already exists.");
                }
                user.changePhone(normalizedPhone);
            }
        }

        user = userRepository.saveAndFlush(user);
        return UserProfileResponse.from(user);
    }

    @Transactional(readOnly = true)
    public PageResponse<UserProfileResponse> listUsers(Pageable pageable) {
        return PageResponse.from(userRepository.findAll(pageable).map(UserProfileResponse::from));
    }
}
