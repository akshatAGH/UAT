/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.ChangePasswordDTO;
import com.upheadmanagment.millmitra.dto.CredentialsDTO;
import com.upheadmanagment.millmitra.dto.SignUpDTO;
import com.upheadmanagment.millmitra.dto.UserDTO;
import com.upheadmanagment.millmitra.entity.Role;
import com.upheadmanagment.millmitra.entity.User;
import com.upheadmanagment.millmitra.entity.UserMill;
import com.upheadmanagment.millmitra.entity.UserRoles;
import com.upheadmanagment.millmitra.enums.Roles;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.*;
import com.upheadmanagment.millmitra.security.UserAuthProvider;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.CacheManager;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.nio.CharBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Slf4j
@Service
public class UserService {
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

    public List<UserDTO> findAllUser() {
        return userRepository.findAllByDeletedFalse().stream().map(user -> {
            // Map User to UserDTO
            UserDTO userDTO = modelMapper.map(user, UserDTO.class);
            // Map and process mill details
            userDTO.setMill(millRepo.findAllById(userMillRepo.findAllByUserIdAndDeletedFalse(user.getId()).stream().map(UserMill::getMillId).toList()).stream().map(
                    millService::mapFromEntity
            ).toList());
            // Set user roles
            userDTO.setRole(collectRoleBase(user));

            return userDTO;
        }).toList();
    }

    public UserDTO getUserProfile() throws InvalidArgumentException, EntityNotFoundException, AppException {
        return Optional.ofNullable(userAuthProvider.getUser())
                .map(
                        user -> {
                            UserDTO userDTO = modelMapper.map(user, UserDTO.class);
                            userDTO.setMill(millRepo.findAllByIdAndDeletedFalse(userMillRepo.findAllByUserIdAndDeletedFalse(user.getId()).stream().map(UserMill::getMillId).toList()).stream().map(
                                    millService::mapFromEntity
                            ).toList());
                            ArrayList<String> roles = new ArrayList<>();
                            userDTO.setRole(collectRoleBase(user));
                            return userDTO;
                        }
                )
                .orElseThrow(() -> {
                    try {
                        return new EntityNotFoundException(massagesUtil.languageProcess("UserService.user.EntityNotFoundException.message", null));
                    } catch (InvalidArgumentException e) {
                        throw new RuntimeException(e);
                    }
                });
    }

    public UserDTO userLogin(CredentialsDTO credentialsDto, String fcmToken) throws InvalidArgumentException, EntityNotFoundException {
        User user = userRepository.findByUsernameAndDeletedFalse(credentialsDto.getUsername())
                .orElseThrow(() -> {
                    try {
                        return new EntityNotFoundException(massagesUtil.languageProcess("UserService.user.EntityNotFoundException.message", null));
                    } catch (InvalidArgumentException e) {
                        throw new RuntimeException(e);
                    }
                });
        if (passwordEncoder.matches(CharBuffer.wrap(credentialsDto.getPassword()), user.getPassword())) {

            PartialUpdateUtil.updateIfNotNull(fcmToken, user::setFcmToken);
            userRepository.save(user);
            UserDTO userDTO = modelMapper.map(user, UserDTO.class);
            // Set access token
            userDTO.setAccessToken(userAuthProvider.createToken(user.getUsername()));
            // Set user roles
            userDTO.setRole(collectRoleBase(user));
            userDTO.setMill(millRepo.findAllByIdAndDeletedFalse(
                            userMillRepo.findAllByUserIdAndDeletedFalse(
                                            user.getId())
                                    .stream().map(UserMill::getMillId).toList())
                    .stream().map(millService::mapFromEntity).toList());
            return userDTO;
        }
        throw new InvalidArgumentException(massagesUtil.languageProcess("UserService.invalidPassword.InvalidArgumentException.message", null));
    }

    public UserDTO register(SignUpDTO signUpDto) throws InvalidArgumentException, EntityNotFoundException {
        String baseUrl = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
        User user = modelMapper.map(signUpDto, User.class);
        user.setPassword(passwordEncoder.encode(CharBuffer.wrap(signUpDto.getPassword())));
        user.setUsername(usernameGenerator(signUpDto));

        if (!StringUtils.hasLength(signUpDto.getProfilePic())) {
            user.setProfilePic(baseUrl + "/media/profilepic.png");
        }

        User savedUser = userRepository.save(user);
        Objects.requireNonNull(cacheManager.getCache("userCache")).put(savedUser.getUsername(), savedUser);
        if (millRepo.existsById(signUpDto.getMillId())) {
            userMillRepo.save(UserMill.builder()
                    .userId(savedUser.getId())
                    .millId(signUpDto.getMillId())
                    .build());
        } else {
            userRepository.delete(savedUser); // Cleanup if a mill is invalid
            throw new EntityNotFoundException(massagesUtil.languageProcess("UserService.register.EntityNotFoundException.message", null));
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
                millService::mapFromEntity
        ).toList());
        userDTO.setRole(collectRoleBase(savedUser));
        return userDTO;
    }

    public UserDTO changePassword(ChangePasswordDTO passwordDto) throws InvalidArgumentException, AppException {

        User user = userAuthProvider.getUser();
        if (!passwordEncoder.matches(CharBuffer.wrap(passwordDto.getOldPassword()), user.getPassword())) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("UserService.invalidPassword.InvalidArgumentException.message", null));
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
                    millService::mapFromEntity
            ).toList());
            return userDTO;
        } catch (Exception e) {
            log.error("Password change failed: ", e);
            throw new AppException(massagesUtil.languageProcess("UserService.changePassword.AppException.message", null));
        }
    }

    public UserDTO resetPassword(ChangePasswordDTO changePasswordDTO) throws InvalidArgumentException, EntityNotFoundException, AppException {
        User checkUser = userRepository.findByUsernameAndDeletedFalse(changePasswordDTO.getUsername()).orElseThrow(() -> {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("UserService.user.EntityNotFoundException.message", null));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        });

        if (!changePasswordDTO.getNewPassword().equals(changePasswordDTO.getConfirmPassword())) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("UserService.global.passwordWrong.InvalidArgumentException.message", null));
        }

        try {
            PartialUpdateUtil.updateIfNotNull(passwordEncoder.encode(CharBuffer.wrap(changePasswordDTO.getNewPassword())), checkUser::setPassword);
            User updatedUser = userRepository.save(checkUser);
            UserDTO userDTO = modelMapper.map(updatedUser, UserDTO.class);
            userDTO.setMill(millRepo.findAllById(userMillRepo.findAllByUserIdAndDeletedFalse(updatedUser.getId()).stream().map(UserMill::getMillId).toList()).stream().map(
                    millService::mapFromEntity
            ).toList());
            userDTO.setRole(collectRoleBase(updatedUser));
            return userDTO;
        } catch (Exception e) {
            throw new AppException(massagesUtil.languageProcess("UserService.forgetPassword.AppException.message", null));
        }
    }

    public UserDTO editUserDetails(SignUpDTO signUpDTO) throws EntityNotFoundException, InvalidArgumentException {
        User user = userRepository.findById(signUpDTO.id).orElseThrow(() -> {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("UserService.user.EntityNotFoundException.message", null));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        });

        // Update basic user details
        PartialUpdateUtil.updateIfNotNull(signUpDTO.getPhoneNo(), user::setPhoneNo);
        PartialUpdateUtil.updateIfNotNull(signUpDTO.getEmail(), user::setEmail);
        PartialUpdateUtil.updateIfNotNull(signUpDTO.getFirstName(), user::setFirstName);
        PartialUpdateUtil.updateIfNotNull(signUpDTO.getLastName(), user::setLastName);
        PartialUpdateUtil.updateIfNotNull(signUpDTO.getProfilePic(), user::setProfilePic);

        // Role validation and update
        for (String role : signUpDTO.getRole()) {
            if (StringUtils.hasLength(role)) {
                Roles newRole = Roles.valueOf(role);
                Optional<Role> userRole = roleRepo.findByRoleName(newRole);
                if (userRole.isPresent()) {
                    Optional<UserRoles> existingUserRole = userRolesRepo.findByUserIdAndRoleId(user.getId(), userRole.get().getId());
                    if (existingUserRole.isEmpty()) {
                        // Save new Role if user doesn't have it otherwise skip
                        userRolesRepo.save(UserRoles.builder()
                                .userId(user.getId())
                                .roleId(userRole.get().getId())
                                .build());
                    }
                }
            }
        }

        User updatedUser = userRepository.save(user);
        Objects.requireNonNull(cacheManager.getCache("userCache")).put(updatedUser.getUsername(), updatedUser);

        // Mill association logic
        if (signUpDTO.getMillId() != null)
            if (millRepo.existsById(signUpDTO.getMillId())) {
                if (!userMillRepo.existsByUserIdAndMillId(user.getId(), signUpDTO.getMillId())) {
                    userMillRepo.save(UserMill.builder()
                            .userId(user.getId())
                            .millId(signUpDTO.getMillId())
                            .build());
                }
            } else {
                throw new EntityNotFoundException(massagesUtil.languageProcess("UserService.register.EntityNotFoundException.message", null));
            }

        UserDTO responseDTO = modelMapper.map(updatedUser, UserDTO.class);

        responseDTO.setMill(millRepo.findAllById(userMillRepo.findAllByUserIdAndDeletedFalse(user.getId()).stream().map(UserMill::getMillId).toList()).stream().map(
                millService::mapFromEntity
        ).toList());

        responseDTO.setRole(collectRoleBase(updatedUser));

        return responseDTO;
    }

    public UserDTO blockUser(Long userId) throws EntityNotFoundException {
        User user = userRepository.findById(userId).orElseThrow(
                () -> {
                    try {
                        return new EntityNotFoundException(massagesUtil.languageProcess("UserService.user.EntityNotFoundException.message", null));
                    } catch (InvalidArgumentException e) {
                        throw new RuntimeException(e);
                    }
                }
        );
        user.setDeleted(true);
        User updatedUser = userRepository.save(user);
        Objects.requireNonNull(cacheManager.getCache("userCache")).evict(updatedUser.getUsername());
        UserDTO responseDTO = modelMapper.map(updatedUser, UserDTO.class);
        responseDTO.setMill(millRepo.findAllById(userMillRepo.findAllByUserIdAndDeletedFalse(user.getId()).stream().map(UserMill::getMillId).toList()).stream().map(
                millService::mapFromEntity
        ).toList());
        responseDTO.setRole(collectRoleBase(updatedUser));
        return responseDTO;
    }

    public List<UserDTO> findAllBlockUser() {
        return userRepository.findAllByDeletedTrue().stream().map(user -> {
            // Map User to UserDTO
            UserDTO userDTO = modelMapper.map(user, UserDTO.class);
            // Map and process mill details
            userDTO.setMill(millRepo.findAllById(userMillRepo.findAllByUserIdAndDeletedFalse(user.getId()).stream().map(UserMill::getMillId).toList()).stream().map(
                    millService::mapFromEntity
            ).toList());
            // Set user roles
            userDTO.setRole(collectRoleBase(user));

            return userDTO;
        }).toList();
    }

    public UserDTO unblockUser(Long userId) throws EntityNotFoundException {
        User user = userRepository.findById(userId).orElseThrow(
                () -> {
                    try {
                        return new EntityNotFoundException(massagesUtil.languageProcess("UserService.user.EntityNotFoundException.message", null));
                    } catch (InvalidArgumentException e) {
                        throw new RuntimeException(e);
                    }
                }
        );
        user.setDeleted(false);
        User updatedUser = userRepository.save(user);
        Objects.requireNonNull(cacheManager.getCache("userCache")).evict(updatedUser.getUsername());
        UserDTO responseDTO = modelMapper.map(updatedUser, UserDTO.class);
        responseDTO.setMill(millRepo.findAllById(userMillRepo.findAllByUserIdAndDeletedFalse(user.getId()).stream().map(UserMill::getMillId).toList()).stream().map(
                millService::mapFromEntity
        ).toList());
        responseDTO.setRole(collectRoleBase(updatedUser));
        return responseDTO;
    }
    
    //    helper methods
    private String usernameGenerator(SignUpDTO signUpDto) {
        int randomNum = (int) (Math.random() * 99999);
        String username = signUpDto.getFirstName().toLowerCase() + signUpDto.getLastName().toLowerCase() + randomNum;
        if (userRepository.findByUsernameAndDeletedFalse(username).isPresent()) {
            return usernameGenerator(signUpDto);
        }
        return username;
    }

    public List<String> collectRoleBase(User user) {
        return userRolesRepo.findAllByUserId(user.getId()).stream().map(
                userRoles -> roleRepo.findById(userRoles.getRoleId()).map(
                        role -> role.getRoleName().name()
                ).orElse(null)
        ).toList();
    }

    public UserDTO mapFromEntity(User user) {
        UserDTO userDTO = modelMapper.map(user, UserDTO.class);
        userDTO.setMill(millRepo.findAllById(userMillRepo.findAllByUserIdAndDeletedFalse(user.getId()).stream().map(UserMill::getMillId).toList()).stream().map(
                millService::mapFromEntity
        ).toList());
        userDTO.setRole(collectRoleBase(user));
        return userDTO;
    }
}