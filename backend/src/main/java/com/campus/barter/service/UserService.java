package com.campus.barter.service;

import com.campus.barter.common.BusinessException;
import com.campus.barter.common.CreditLevelUtils;
import com.campus.barter.dto.UserDtos.*;
import com.campus.barter.entity.Enums.CertStatus;
import com.campus.barter.entity.User;
import com.campus.barter.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public User getByIdOrThrow(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new BusinessException(404, "用户不存在"));
    }

    public UserProfileResponse getProfile(Long userId) {
        return toProfile(getByIdOrThrow(userId));
    }

    public PublicUserResponse getPublicProfile(Long userId) {
        return toPublic(getByIdOrThrow(userId));
    }

    @Transactional
    public UserProfileResponse updateProfile(Long userId, UpdateProfileRequest req) {
        User user = getByIdOrThrow(userId);
        user.setNickname(req.nickname().trim());
        if (req.avatar() != null) {
            user.setAvatar(req.avatar().trim());
        }
        user.setPhone(req.phone() == null ? null : req.phone().trim());
        user.setContactInfo(req.contactInfo() == null ? null : req.contactInfo().trim());
        user.setCampus(req.campus() == null ? null : req.campus().trim());
        user.setBio(req.bio() == null ? null : req.bio().trim());
        return toProfile(userRepository.save(user));
    }

    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest req) {
        User user = getByIdOrThrow(userId);
        if (!passwordEncoder.matches(req.oldPassword(), user.getPasswordHash())) {
            throw new BusinessException("原密码不正确");
        }
        if (req.oldPassword().equals(req.newPassword())) {
            throw new BusinessException("新密码不能与原密码相同");
        }
        user.setPasswordHash(passwordEncoder.encode(req.newPassword()));
        userRepository.save(user);
    }

    @Transactional
    public UserProfileResponse submitCertification(Long userId, SubmitCertRequest req) {
        User user = getByIdOrThrow(userId);
        if (user.getCertStatus() == CertStatus.VERIFIED) {
            throw new BusinessException("您已通过学号实名认证，无需重复提交");
        }
        user.setRealName(req.realName().trim());
        user.setCollege(req.college().trim());
        user.setCertImage(req.certImage().trim());
        user.setCertStatus(CertStatus.PENDING);
        user.setCertRejectReason(null);
        return toProfile(userRepository.save(user));
    }

    public UserProfileResponse toProfile(User u) {
        int score = u.getCreditScore() == null ? 100 : u.getCreditScore();
        return new UserProfileResponse(
                u.getId(),
                u.getStudentNo(),
                u.getNickname(),
                u.getAvatar(),
                u.getPhone(),
                u.getContactInfo(),
                u.getCampus(),
                u.getBio(),
                u.getRole(),
                u.getStatus(),
                u.getDisableReason(),
                u.getCertStatus(),
                u.getCertStatus().getLabel(),
                u.getRealName(),
                u.getCollege(),
                u.getCertImage(),
                u.getCertRejectReason(),
                score,
                CreditLevelUtils.resolve(score),
                u.getCompletedExchanges(),
                u.getCreatedAt()
        );
    }

    public PublicUserResponse toPublic(User u) {
        int score = u.getCreditScore() == null ? 100 : u.getCreditScore();
        return new PublicUserResponse(
                u.getId(),
                u.getNickname(),
                u.getAvatar(),
                u.getCampus(),
                u.getBio(),
                u.getCertStatus(),
                u.getCertStatus().getLabel(),
                score,
                CreditLevelUtils.resolve(score),
                u.getCompletedExchanges(),
                u.getCreatedAt()
        );
    }
}
