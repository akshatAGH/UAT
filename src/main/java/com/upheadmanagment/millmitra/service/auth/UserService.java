/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.auth;

import com.upheadmanagment.millmitra.dto.request_response.auth.ChangePasswordDTO;
import com.upheadmanagment.millmitra.dto.request_response.auth.CredentialsDTO;
import com.upheadmanagment.millmitra.dto.request_response.auth.SignUpDTO;
import com.upheadmanagment.millmitra.dto.request_response.auth.UserDTO;
import com.upheadmanagment.millmitra.entity.auth.Role;
import com.upheadmanagment.millmitra.entity.auth.User;
import com.upheadmanagment.millmitra.entity.auth.UserMill;
import com.upheadmanagment.millmitra.entity.auth.UserRoles;
import com.upheadmanagment.millmitra.enums.auth.Roles;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.exception.UserNotAllowException;
import com.upheadmanagment.millmitra.repository.auth.RoleRepo;
import com.upheadmanagment.millmitra.repository.auth.UserMillRepo;
import com.upheadmanagment.millmitra.repository.auth.UserRepo;
import com.upheadmanagment.millmitra.repository.auth.UserRolesRepo;
import com.upheadmanagment.millmitra.repository.auth.spec.UserSpecification;
import com.upheadmanagment.millmitra.repository.setting.MillRepo;
import com.upheadmanagment.millmitra.security.auth.UserAuthProvider;
import com.upheadmanagment.millmitra.service.BaseService;
import com.upheadmanagment.millmitra.service.setting.MillService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.CacheManager;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.nio.CharBuffer;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
public class UserService extends BaseService {
    @Value("${system.username-sequence}")
    private String usernameSequence;
    @Autowired
    private UserRepo userRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private ModelMapper modelMapper;
    @Autowired
    private UserAuthProvider userAuthProvider;
    @Autowired
    private UserRolesRepo userRolesRepo;
    @Autowired
    private RoleRepo roleRepo;
    @Autowired
    private MassagesUtil massagesUtil;
    @Autowired
    private MillRepo millRepo;
    @Autowired
    private UserMillRepo userMillRepo;
    @Autowired
    private MillService millService;
    @Autowired
    private CacheManager cacheManager;

    /**
     * Collects roles from the user and maps them to a list of strings.
     *
     * @param role Optional role to filter users by
     * @return A list of role names.
     * @implNote This method retrieves all users from the repository, maps each user entity to a UserDTO,
     * @author SUNIT MAL
     * @since 09-12-25
     */
    public List<UserDTO> findAllUser(Roles role) {
        return userRepository.findAll(UserSpecification.withFilters(role)).stream().map(user -> {
            // Map User to UserDTO
            UserDTO userDTO = modelMapper.map(user, UserDTO.class);
            // Map and process mill details
            userDTO.setMill(millRepo.findAllById(userMillRepo.findAllByUserIdAndDeletedFalse(user.getId()).stream().map(UserMill::getMillId).toList()).stream().map(
                    millService::mapFromMillEntity
            ).toList());
            // Set user roles
            userDTO.setRole(collectRoleBase(user));
            if (userDTO.getRole().contains(Roles.SALE_MANAGER.name()))
                userDTO.getBroker_role().add(Roles.SALE_MANAGER.name());
            if (userDTO.getRole().contains(Roles.SALE_HEAD.name()))
                userDTO.getBroker_role().add(Roles.SALE_HEAD.name());
            return userDTO;
        }).toList();
    }

    /**
     * Collects roles from the user and maps them to a list of strings.
     *
     * @return A list of role names.
     * @implNote This method retrieves the currently authenticated user's profile,
     * @author SUNIT MAL
     * @since 09-12-25
     */
    public UserDTO getUserProfile() throws InvalidArgumentException, EntityNotFoundException, AppException {
        return Optional.ofNullable(userAuthProvider.getUser())
                .map(
                        user -> {
                            UserDTO userDTO = modelMapper.map(user, UserDTO.class);
                            userDTO.setMill(millRepo.findAllByIdAndDeletedFalse(userMillRepo.findAllByUserIdAndDeletedFalse(user.getId()).stream().map(UserMill::getMillId).toList()).stream().map(
                                    millService::mapFromMillEntity
                            ).toList());
                            userDTO.setRole(collectRoleBase(user));
                            if (userDTO.getRole().contains(Roles.SALE_MANAGER.name()))
                                userDTO.getBroker_role().add(Roles.SALE_MANAGER.name());
                            if (userDTO.getRole().contains(Roles.SALE_HEAD.name()))
                                userDTO.getBroker_role().add(Roles.SALE_HEAD.name());
                            return userDTO;
                        }
                )
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("UserService.user.EntityNotFoundException.message", null)));
    }

    /**
     * Collects roles from the user and maps them to a list of strings.
     *
     * @param credentialsDto The user entity.
     * @return A list of role names.
     */
    public UserDTO userLogin(CredentialsDTO credentialsDto, String fcmToken) throws InvalidArgumentException, EntityNotFoundException {
        User user = userRepository.findByUsernameAndDeletedFalse(credentialsDto.getUsername())
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("UserService.user.EntityNotFoundException.message", null)));
        if (passwordEncoder.matches(CharBuffer.wrap(credentialsDto.getPassword()), user.getPassword())) {
            PartialUpdateUtil.updateIfNotNull(fcmToken, user::setFcmToken);
            user.setUpdated(false);
            User updatedUser = userRepository.save(user);
            Objects.requireNonNull(cacheManager.getCache("userCache"))
                    .put(updatedUser.getUsername(), updatedUser);
            UserDTO userDTO = modelMapper.map(user, UserDTO.class);
            // Set access token
            userDTO.setAccessToken(userAuthProvider.createToken(user.getUsername()));
            // Set user roles
            userDTO.setRole(collectRoleBase(user));
            if (userDTO.getRole().contains(Roles.SALE_MANAGER.name()))
                userDTO.getBroker_role().add(Roles.SALE_MANAGER.name());
            if (userDTO.getRole().contains(Roles.SALE_HEAD.name()))
                userDTO.getBroker_role().add(Roles.SALE_HEAD.name());
            userDTO.setMill(millRepo.findAllByIdAndDeletedFalse(
                            userMillRepo.findAllByUserIdAndDeletedFalse(
                                            user.getId())
                                    .stream().map(UserMill::getMillId).toList())
                    .stream().map(millService::mapFromMillEntity).toList());
            return userDTO;
        }
        throw new InvalidArgumentException(massagesUtil.languageProcess("UserService.invalidPassword.InvalidArgumentException.message", null));
    }

    /**
     * Collects roles from the user and maps them to a list of strings.
     *
     * @param fcmToken and activeRole The user entity.
     */
    @SneakyThrows
    public void fcmTokenCollect(String fcmToken, Roles activeRole) {
        User user = userRepository.findByUsernameAndDeletedFalse(userAuthProvider.getUser().getUsername()).orElseThrow(() -> new UserNotAllowException(massagesUtil.languageProcess("global.not.allowed.message")));
        PartialUpdateUtil.updateIfNotNull(fcmToken, user::setFcmToken);
        PartialUpdateUtil.updateIfNotNull(activeRole, user::setActiveRole);
        if (user.isUpdated())
            throw new UserNotAllowException(massagesUtil.languageProcess("global.re-login.message"));
        user.setUpdated(false);
        userRepository.save(user);
    }

    /**
     * Collects roles from the user and maps them to a list of strings.
     *
     * @param signUpDto The user entity.
     * @return A list of role names.
     */
    public UserDTO register(SignUpDTO signUpDto) {
        String baseUrl = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
        User user = modelMapper.map(signUpDto, User.class);
        user.setPassword(passwordEncoder.encode(CharBuffer.wrap(signUpDto.getPassword())));
        user.setUsername(usernameGenerator(signUpDto));

        if (!StringUtils.hasLength(signUpDto.getProfilePic())) {
            user.setProfilePic(baseUrl + "/media/profilepic.png");
        }

        User savedUser = userRepository.save(user);
        Objects.requireNonNull(cacheManager.getCache("userCache")).put(savedUser.getUsername(), savedUser);
        for (Long millId : signUpDto.getMillId()) {
            if (millRepo.existsById(millId)) {
                userMillRepo.save(UserMill.builder()
                        .userId(savedUser.getId())
                        .millId(millId)
                        .build());
            }
        }
        for (String role : signUpDto.getRole()) {
            if (StringUtils.hasLength(role)) {
                Roles newRole = Roles.valueOf(role);
                Optional<Role> userRole = roleRepo.findByRoleName(newRole);
                if (userRole.isPresent()) {
                    if (userRolesRepo.existsByUserIdAndRoleId(savedUser.getId(), userRole.get().getId())) {
                        continue;
                    }
                    userRolesRepo.save(UserRoles.builder()
                            .userId(savedUser.getId())
                            .roleId(userRole.get().getId())
                            .build());
                }
            }
        }

        UserDTO userDTO = modelMapper.map(user, UserDTO.class);
        userDTO.setMill(millRepo.findAllById(userMillRepo.findAllByUserIdAndDeletedFalse(user.getId()).stream().map(UserMill::getMillId).toList()).stream().map(
                millService::mapFromMillEntity
        ).toList());
        userDTO.setRole(collectRoleBase(savedUser));
        if (userDTO.getRole().contains(Roles.SALE_MANAGER.name()))
            userDTO.getBroker_role().add(Roles.SALE_MANAGER.name());
        if (userDTO.getRole().contains(Roles.SALE_HEAD.name()))
            userDTO.getBroker_role().add(Roles.SALE_HEAD.name());
        return userDTO;
    }

    /**
     * Collects roles from the user and maps them to a list of strings.
     *
     * @param passwordDto The user entity.
     * @return A list of role names.
     */
    public UserDTO changePassword(ChangePasswordDTO passwordDto) throws InvalidArgumentException, AppException {

        User user = userAuthProvider.getUser();
        if (!passwordEncoder.matches(CharBuffer.wrap(passwordDto.getOldPassword()), user.getPassword())) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("UserService.resetPassword.InvalidArgumentException.message", null));
        }
        if (passwordDto.getOldPassword().equals(passwordDto.getNewPassword())) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("UserService.oldAndNewCannotSame.InvalidArgumentException.message", null));
        }
        if (!passwordDto.getNewPassword().equals(passwordDto.getConfirmPassword())) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("UserService.global.passwordWrong.InvalidArgumentException.message", null));
        }
        try {
            PartialUpdateUtil.updateIfNotNull(passwordEncoder.encode(CharBuffer.wrap(passwordDto.getNewPassword())), user::setPassword);
            User savedUser = userRepository.save(user);
            UserDTO userDTO = modelMapper.map(savedUser, UserDTO.class);
            userDTO.setRole(collectRoleBase(savedUser));
            userDTO.setMill(millRepo.findAllById(userMillRepo.findAllByUserIdAndDeletedFalse(user.getId()).stream().map(UserMill::getMillId).toList()).stream().map(
                    millService::mapFromMillEntity
            ).toList());
            return userDTO;
        } catch (Exception e) {
            log.error("Password change failed: ", e);
            throw new AppException(massagesUtil.languageProcess("UserService.changePassword.AppException.message", null));
        }
    }

    /**
     * Collects roles from the user and maps them to a list of strings.
     *
     * @param changePasswordDTO The user entity.
     * @return A list of role names.
     */
    public UserDTO resetPassword(ChangePasswordDTO changePasswordDTO) throws InvalidArgumentException, EntityNotFoundException, AppException {
        User checkUser = userRepository.findByUsernameAndDeletedFalse(changePasswordDTO.getUsername()).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("UserService.user.EntityNotFoundException.message", null)));

        if (!changePasswordDTO.getNewPassword().equals(changePasswordDTO.getConfirmPassword())) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("UserService.global.passwordWrong.InvalidArgumentException.message", null));
        }

        try {
            PartialUpdateUtil.updateIfNotNull(passwordEncoder.encode(CharBuffer.wrap(changePasswordDTO.getNewPassword())), checkUser::setPassword);
            User updatedUser = userRepository.save(checkUser);
            UserDTO userDTO = modelMapper.map(updatedUser, UserDTO.class);
            userDTO.setMill(millRepo.findAllById(userMillRepo.findAllByUserIdAndDeletedFalse(updatedUser.getId()).stream().map(UserMill::getMillId).toList()).stream().map(
                    millService::mapFromMillEntity
            ).toList());
            userDTO.setRole(collectRoleBase(updatedUser));
            if (userDTO.getRole().contains(Roles.SALE_MANAGER.name()))
                userDTO.getBroker_role().add(Roles.SALE_MANAGER.name());
            if (userDTO.getRole().contains(Roles.SALE_HEAD.name()))
                userDTO.getBroker_role().add(Roles.SALE_HEAD.name());
            return userDTO;
        } catch (Exception e) {
            throw new AppException(massagesUtil.languageProcess("UserService.forgetPassword.AppException.message", null));
        }
    }

    /**
     * Collects roles from the user and maps them to a list of strings.
     *
     * @param signUpDTO The user entity.
     * @return A list of role names.
     */
    public UserDTO editUserDetails(SignUpDTO signUpDTO) throws EntityNotFoundException {
        User user = userRepository.findById(signUpDTO.id)
                .orElseThrow(() -> new EntityNotFoundException(
                        massagesUtil.languageProcess("UserService.user.EntityNotFoundException.message", null)));

        PartialUpdateUtil.updateIfNotNull(signUpDTO.getPhoneNo(), user::setPhoneNo);
        PartialUpdateUtil.updateIfNotNull(signUpDTO.getEmail(), user::setEmail);
        PartialUpdateUtil.updateIfNotNull(signUpDTO.getFirstName(), user::setFirstName);
        PartialUpdateUtil.updateIfNotNull(signUpDTO.getLastName(), user::setLastName);
        PartialUpdateUtil.updateIfNotNull(signUpDTO.getProfilePic(), user::setProfilePic);

        List<UserRoles> existingUserRoles = userRolesRepo.findAllByUserIdAndDeletedFalse(user.getId());
        Set<Long> existingRoleIds = existingUserRoles.stream()
                .map(UserRoles::getRoleId)
                .collect(Collectors.toSet());

        Set<Long> newRoleIds = new HashSet<>();

        if (signUpDTO.getRole() != null) {
            for (String role : signUpDTO.getRole()) {
                if (StringUtils.hasLength(role)) {
                    Roles newRole = Roles.valueOf(role);
                    Optional<Role> userRole = roleRepo.findByRoleName(newRole);
                    if (userRole.isPresent()) {
                        Long roleId = userRole.get().getId();
                        newRoleIds.add(roleId);

                        if (!existingRoleIds.contains(roleId)) {
                            userRolesRepo.save(UserRoles.builder()
                                    .userId(user.getId())
                                    .roleId(roleId)
                                    .build());
                        }
                    }
                }
            }
        }

        List<UserRoles> rolesToRemove = existingUserRoles.stream()
                .filter(userRole -> !newRoleIds.contains(userRole.getRoleId()))
                .toList();

        if (!rolesToRemove.isEmpty()) {
            userRolesRepo.deleteAll(rolesToRemove);
        }

        Set<Long> existingMillAssociationIds = new HashSet<>();
        if (signUpDTO.getMillId() != null && !signUpDTO.getMillId().isEmpty()) {
            for (Long millId : signUpDTO.getMillId()) {
                if (millRepo.existsById(millId)) {
                    if (!userMillRepo.existsByUserIdAndMillId(user.getId(), millId)) {
                        UserMill userMill = userMillRepo.save(UserMill.builder()
                                .userId(user.getId())
                                .millId(millId)
                                .build());
                        existingMillAssociationIds.add(userMill.getId());
                    } else {
                        userMillRepo.findByUserIdAndMillIdAndDeletedFalse(user.getId(), millId).ifPresent(userMill -> existingMillAssociationIds.add(userMill.getId()));
                    }
                }
            }
        }

        List<UserMill> millAssociationRemove = userMillRepo.findAllByUserIdAndDeletedFalse(user.getId()).stream()
                .filter(userMill -> !existingMillAssociationIds.contains(userMill.getId()))
                .toList();

        if (!millAssociationRemove.isEmpty()) {
            userMillRepo.deleteAll(millAssociationRemove);
        }

        user.setUpdated(true);
        User updatedUser = userRepository.save(user);
        Objects.requireNonNull(cacheManager.getCache("userCache"))
                .put(updatedUser.getUsername(), updatedUser);
        UserDTO responseDTO = modelMapper.map(updatedUser, UserDTO.class);

        responseDTO.setMill(
                millRepo.findAllById(
                        userMillRepo.findAllByUserIdAndDeletedFalse(user.getId()).stream()
                                .map(UserMill::getMillId)
                                .toList()
                ).stream().map(millService::mapFromMillEntity).toList()
        );

        responseDTO.setRole(collectRoleBase(updatedUser));
        if (responseDTO.getRole().contains(Roles.SALE_MANAGER.name()))
            responseDTO.getBroker_role().add(Roles.SALE_MANAGER.name());
        if (responseDTO.getRole().contains(Roles.SALE_HEAD.name()))
            responseDTO.getBroker_role().add(Roles.SALE_HEAD.name());
        return responseDTO;
    }

    /**
     * Collects roles from the user and maps them to a list of strings.
     *
     * @param userId The user entity.
     * @return A list of role names.
     */
    public UserDTO blockUser(Long userId) throws EntityNotFoundException {
        User user = userRepository.findById(userId).orElseThrow(
                () -> new EntityNotFoundException(massagesUtil.languageProcess("UserService.user.EntityNotFoundException.message", null))
        );
        user.setDeleted(true);
        User updatedUser = userRepository.save(user);
        Objects.requireNonNull(cacheManager.getCache("userCache")).evict(updatedUser.getUsername());
        UserDTO responseDTO = modelMapper.map(updatedUser, UserDTO.class);
        responseDTO.setMill(millRepo.findAllById(userMillRepo.findAllByUserIdAndDeletedFalse(user.getId()).stream().map(UserMill::getMillId).toList()).stream().map(
                millService::mapFromMillEntity
        ).toList());
        responseDTO.setRole(collectRoleBase(updatedUser));
        if (responseDTO.getRole().contains(Roles.SALE_MANAGER.name()))
            responseDTO.getBroker_role().add(Roles.SALE_MANAGER.name());
        if (responseDTO.getRole().contains(Roles.SALE_HEAD.name()))
            responseDTO.getBroker_role().add(Roles.SALE_HEAD.name());
        return responseDTO;
    }

    /**
     * Collects roles from the user and maps them to a list of strings.
     *
     * @return A list of role names.
     */
    public List<UserDTO> findAllBlockUser() {
        return userRepository.findAllByDeletedTrue().stream().map(user -> {
            // Map User to UserDTO
            UserDTO userDTO = modelMapper.map(user, UserDTO.class);
            // Map and process mill details
            userDTO.setMill(millRepo.findAllById(userMillRepo.findAllByUserIdAndDeletedFalse(user.getId()).stream().map(UserMill::getMillId).toList()).stream().map(
                    millService::mapFromMillEntity
            ).toList());
            // Set user roles
            userDTO.setRole(collectRoleBase(user));
            if (userDTO.getRole().contains(Roles.SALE_MANAGER.name()))
                userDTO.getBroker_role().add(Roles.SALE_MANAGER.name());
            if (userDTO.getRole().contains(Roles.SALE_HEAD.name()))
                userDTO.getBroker_role().add(Roles.SALE_HEAD.name());
            return userDTO;
        }).toList();
    }

    /**
     * Collects roles from the user and maps them to a list of strings.
     *
     * @param userId The user entity.
     * @return A list of role names.
     */
    public UserDTO unblockUser(Long userId) throws EntityNotFoundException {
        User user = userRepository.findById(userId).orElseThrow(
                () -> new EntityNotFoundException(massagesUtil.languageProcess("UserService.user.EntityNotFoundException.message", null))
        );
        user.setDeleted(false);
        User updatedUser = userRepository.save(user);
        Objects.requireNonNull(cacheManager.getCache("userCache")).evict(updatedUser.getUsername());
        UserDTO responseDTO = modelMapper.map(updatedUser, UserDTO.class);
        responseDTO.setMill(millRepo.findAllById(userMillRepo.findAllByUserIdAndDeletedFalse(user.getId()).stream().map(UserMill::getMillId).toList()).stream().map(
                millService::mapFromMillEntity
        ).toList());
        responseDTO.setRole(collectRoleBase(updatedUser));
        if (responseDTO.getRole().contains(Roles.SALE_MANAGER.name()))
            responseDTO.getBroker_role().add(Roles.SALE_MANAGER.name());
        if (responseDTO.getRole().contains(Roles.SALE_HEAD.name()))
            responseDTO.getBroker_role().add(Roles.SALE_HEAD.name());
        return responseDTO;
    }

    /**
     * Collects roles from the user and maps them to a list of strings.
     *
     * @return A list of role names.
     */
    public UserDTO logoutFcmToken() throws AppException, InvalidArgumentException, EntityNotFoundException {
        User user = userAuthProvider.getUser();
        User existingUser = userRepository.findById(user.getId()).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("UserService.user.EntityNotFoundException.message", null)));
        existingUser.setFcmToken(null);
        existingUser = userRepository.save(existingUser);
        return mapFromUserEntity(existingUser);
    }

    /**
     * Collects roles from the user and maps them to a list of strings.
     *
     * @param signUpDto The user entity.
     * @return A list of role names.
     */
    private String usernameGenerator(SignUpDTO signUpDto) {
        int randomNum = (int) (Math.random() * 99999);
        String username = usernameSequence + signUpDto.getFirstName().toLowerCase() + signUpDto.getLastName().toLowerCase() + randomNum;
        if (userRepository.findByUsernameAndDeletedFalse(username).isPresent()) {
            return usernameGenerator(signUpDto);
        }
        return username;
    }

}