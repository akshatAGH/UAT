/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.configration.UserAuthProvider;
import com.upheadmanagment.millmitra.dto.*;
import com.upheadmanagment.millmitra.entity.Role;
import com.upheadmanagment.millmitra.entity.User;
import com.upheadmanagment.millmitra.entity.UserMill;
import com.upheadmanagment.millmitra.entity.UserRoles;
import com.upheadmanagment.millmitra.enums.Roles;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.*;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.repository.UserRolesRepo;
import com.upheadmanagment.millmitra.utils.LanguageDetect;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.nio.CharBuffer;
import java.util.List;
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
    private UserAuthProvider authProvider;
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


    public List<UserDTO> findAllUser() {
        return userRepository.findAll().stream().map(user -> {
            // Map User to UserDTO
            UserDTO userDTO = modelMapper.map(user, UserDTO.class);
            // Map and process mill details
            userDTO.setMill(millRepo.findAllById(userMillRepo.findAllByUserId(user.getId()).stream().map(UserMill::getMillId).toList()).stream().map(
                    mill -> {
                        MillDTO millDTO = modelMapper.map(mill, MillDTO.class);
                        millDTO.setMillName(LanguageDetect.getFieldValue(millDTO, "millName"));
                        millDTO.setMillAddress(LanguageDetect.getFieldValue(millDTO, "millAddress"));
                        millDTO.setMillCity(LanguageDetect.getFieldValue(millDTO, "millCity"));
                        return millDTO;
                    }
            ).toList());
            // Set user roles
            userDTO.setRole(collectRoleBase(user));

            return userDTO;
        }).toList();
    }


    public UserDTO userLogin(CredentialsDTO credentialsDto) throws InvalidArgumentException, EntityNotFoundException {
        User user = userRepository.findByUsername(credentialsDto.getUsername())
                .orElseThrow(() -> {
                    try {
                        return new EntityNotFoundException(massagesUtil.languageProcess("UserService.user.EntityNotFoundException.message", null));
                    } catch (InvalidArgumentException e) {
                        throw new RuntimeException(e);
                    }
                });
        if (passwordEncoder.matches(CharBuffer.wrap(credentialsDto.getPassword()), user.getPassword())) {
            UserDTO userDTO = modelMapper.map(user, UserDTO.class);
            // Set access token
            userDTO.setAccessToken(authProvider.createToken(user.getUsername()));

            // Set user roles
            userDTO.setRole(collectRoleBase(user));

            return userDTO;
        }
        throw new InvalidArgumentException(massagesUtil.languageProcess("UserService.invalidPassword.InvalidArgumentException.message", null));
    }


    public UserDTO register(SignUpDTO signUpDto) throws InvalidArgumentException, EntityNotFoundException {
        User user = modelMapper.map(signUpDto, User.class);
        user.setPassword(passwordEncoder.encode(CharBuffer.wrap(signUpDto.getPassword())));
        user.setUsername(usernameGenerator(signUpDto));
        User savedUser = userRepository.save(user);

        if (millRepo.existsById(signUpDto.getMillId())) {
            userMillRepo.save(UserMill.builder()
                    .userId(savedUser.getId())
                    .millId(signUpDto.getMillId())
                    .build());
        } else {
            userRepository.delete(savedUser); // Cleanup if a mill is invalid
            throw new EntityNotFoundException(massagesUtil.languageProcess("UserService.register.EntityNotFoundException.message", null));
        }

        // Validate role
        if (!StringUtils.hasLength(signUpDto.getRole())) {
            userRepository.delete(savedUser); // Cleanup if a role is invalid
            throw new InvalidArgumentException(massagesUtil.languageProcess("UserService.register.InvalidArgumentException.message", null));
        }

        Optional<Role> userRole = roleRepo.findByRoleName(Roles.valueOf(signUpDto.getRole()));

        if (userRole.isPresent()) {
            userRolesRepo.save(UserRoles.builder()
                    .userId(savedUser.getId())
                    .roleId(userRole.get().getId())
                    .build());
        } else {
            userRepository.delete(savedUser);
            throw new EntityNotFoundException(massagesUtil.languageProcess("UserService.register.EntityNotFoundException.message", null));
        }

        UserDTO userDTO = modelMapper.map(user, UserDTO.class);
        userDTO.setMill(millRepo.findAllById(userMillRepo.findAllByUserId(user.getId()).stream().map(UserMill::getMillId).toList()).stream().map(
                mill -> {
                    MillDTO millDTO = modelMapper.map(mill, MillDTO.class);
                    millDTO.setMillName(LanguageDetect.getFieldValue(millDTO, "millName"));
                    millDTO.setMillAddress(LanguageDetect.getFieldValue(millDTO, "millAddress"));
                    millDTO.setMillCity(LanguageDetect.getFieldValue(millDTO, "millCity"));
                    return millDTO;
                }
        ).toList());
        userDTO.setRole(collectRoleBase(savedUser));
        return userDTO;
    }

    public UserDTO changePassword(ChangePasswordDTO passwordDto) throws InvalidArgumentException, AppException {

        User user = authProvider.getUser();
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
            userDTO.setMill(millRepo.findAllById(userMillRepo.findAllByUserId(user.getId()).stream().map(UserMill::getMillId).toList()).stream().map(
                    mill -> {
                        MillDTO millDTO = modelMapper.map(mill, MillDTO.class);
                        millDTO.setMillName(LanguageDetect.getFieldValue(millDTO, "millName"));
                        millDTO.setMillAddress(LanguageDetect.getFieldValue(millDTO, "millAddress"));
                        millDTO.setMillCity(LanguageDetect.getFieldValue(millDTO, "millCity"));
                        return millDTO;
                    }
            ).toList());
            return userDTO;
        } catch (Exception e) {
            log.error("Password change failed: ", e);
            throw new AppException(massagesUtil.languageProcess("UserService.changePassword.AppException.message", null));
        }
    }

    public UserDTO resetPassword(ChangePasswordDTO changePasswordDTO) throws InvalidArgumentException, EntityNotFoundException, AppException {
        User checkUser = userRepository.findByUsername(changePasswordDTO.getUsername()).orElseThrow(() -> {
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
            userDTO.setMill(millRepo.findAllById(userMillRepo.findAllByUserId(updatedUser.getId()).stream().map(UserMill::getMillId).toList()).stream().map(
                    mill -> {
                        MillDTO millDTO = modelMapper.map(mill, MillDTO.class);
                        millDTO.setMillName(LanguageDetect.getFieldValue(millDTO, "millName"));
                        millDTO.setMillAddress(LanguageDetect.getFieldValue(millDTO, "millAddress"));
                        millDTO.setMillCity(LanguageDetect.getFieldValue(millDTO, "millCity"));
                        return millDTO;
                    }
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

        // Role validation
        if (StringUtils.hasLength(signUpDTO.getRole())) {
            Optional<Role> userRole = roleRepo.findByRoleName(Roles.valueOf(signUpDTO.getRole()));
            if (userRole.isPresent()) {
                // Update role in `UserRoles` table
                userRolesRepo.findByUserId(user.getId())
                        .ifPresent(userRoleEntity -> userRoleEntity.setRoleId(userRole.get().getId()));
            } else {
                throw new InvalidArgumentException(massagesUtil.languageProcess("UserService.editUserDetails.InvalidArgumentException.message", null));
            }
        }
        User updatedUser = userRepository.save(user);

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

        responseDTO.setMill(millRepo.findAllById(userMillRepo.findAllByUserId(user.getId()).stream().map(UserMill::getMillId).toList()).stream().map(
                mill -> {
                    MillDTO millDTO = modelMapper.map(mill, MillDTO.class);
                    millDTO.setMillName(LanguageDetect.getFieldValue(millDTO, "millName"));
                    millDTO.setMillAddress(LanguageDetect.getFieldValue(millDTO, "millAddress"));
                    millDTO.setMillCity(LanguageDetect.getFieldValue(millDTO, "millCity"));
                    return millDTO;
                }
        ).toList());

        responseDTO.setRole(collectRoleBase(updatedUser));

        return responseDTO;
    }

    //    helper methods
    private String usernameGenerator(SignUpDTO signUpDto) {
        int randomNum = (int) (Math.random() * 99999);
        String username = signUpDto.getFirstName().toLowerCase() + signUpDto.getLastName().toLowerCase() + randomNum;
        if (userRepository.findByUsername(username).isPresent()) {
            return usernameGenerator(signUpDto);
        }
        return username;
    }

    public String collectRoleBase(User user) {
        return userRolesRepo.findByUserId(user.getId())
                .flatMap(userRoles -> roleRepo.findById(userRoles.getRoleId())
                        .map(role -> role.getRoleName().name()))
                .orElse(null);

    }

    public UserDTO mapFromEntity(User user) {
        UserDTO userDTO = modelMapper.map(user, UserDTO.class);
        userDTO.setMill(millRepo.findAllById(userMillRepo.findAllByUserId(user.getId()).stream().map(UserMill::getMillId).toList()).stream().map(
                millService::mapFromEntity
        ).toList());
        userDTO.setRole(collectRoleBase(user));
        return userDTO;
    }
}
