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
import com.upheadmanagment.millmitra.enums.Gender;
import com.upheadmanagment.millmitra.enums.Roles;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.exception.MissingHeaderException;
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
    private ModelMapper mapper;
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


    public List<UserDTO> findAllUser() {
        return userRepository.findAll().stream().map(user -> {
            // Map User to UserDTO
            UserDTO userDTO = mapper.map(user, UserDTO.class);

            // Apply LanguageDetect for dynamic multilingual field handling
            userDTO.setFirstName(LanguageDetect.getFieldValue(userDTO, "firstName"));
            userDTO.setLastName(LanguageDetect.getFieldValue(userDTO, "lastName"));
            userDTO.setEmail(LanguageDetect.getFieldValue(userDTO, "email"));
            userDTO.setPhoneNo(LanguageDetect.getFieldValue(userDTO, "phoneNo"));

            // Map and process mill details
            userDTO.setMill(userMillRepo.findByUserId(user.getId()).flatMap(userMill -> millRepo.findById(userMill.getMillId())
                            .map(mill -> {
                                MillDTO millDTO = mapper.map(mill, MillDTO.class);
                                millDTO.setMillName(LanguageDetect.getFieldValue(millDTO, "millName"));
                                millDTO.setMillAddress(LanguageDetect.getFieldValue(millDTO, "millAddress"));
                                millDTO.setMillCity(LanguageDetect.getFieldValue(millDTO, "millCity"));
                                return millDTO;
                            }))
                    .orElse(MillDTO.builder().build()));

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
            UserDTO userDTO = mapper.map(user, UserDTO.class);

            // Apply LanguageDetect for dynamic multilingual field handling
            userDTO.setFirstName(LanguageDetect.getFieldValue(userDTO, "firstName"));
            userDTO.setLastName(LanguageDetect.getFieldValue(userDTO, "lastName"));
            userDTO.setEmail(LanguageDetect.getFieldValue(userDTO, "email"));
            userDTO.setPhoneNo(LanguageDetect.getFieldValue(userDTO, "phoneNo"));

            // Set access token
            userDTO.setAccessToken(authProvider.createToken(user.getUsername()));

            // Set user roles
            userDTO.setRole(collectRoleBase(user));

            return userDTO;
        }
        throw new InvalidArgumentException(massagesUtil.languageProcess("UserService.invalidPassword.InvalidArgumentException.message", null));
    }


    public UserDTO register(SignUpDTO signUpDto) throws InvalidArgumentException, EntityNotFoundException {
        User user = mapper.map(signUpDto, User.class);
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

        UserDTO userDTO = mapper.map(user, UserDTO.class);
        userDTO.setMill(userMillRepo.findByUserId(savedUser.getId()).flatMap(userMill -> millRepo.findById(userMill.getMillId())
                        .map(mill -> {
                            MillDTO millDTO = mapper.map(mill, MillDTO.class);
                            millDTO.setMillName(LanguageDetect.getFieldValue(millDTO, "millName"));
                            millDTO.setMillAddress(LanguageDetect.getFieldValue(millDTO, "millAddress"));
                            millDTO.setMillCity(LanguageDetect.getFieldValue(millDTO, "millCity"));
                            return millDTO;
                        }))
                .orElse(MillDTO.builder().build()));
        userDTO.setFirstName(LanguageDetect.getFieldValue(userDTO, "firstName"));
        userDTO.setLastName(LanguageDetect.getFieldValue(userDTO, "lastName"));
        userDTO.setEmail(LanguageDetect.getFieldValue(userDTO, "email"));
        userDTO.setPhoneNo(LanguageDetect.getFieldValue(userDTO, "phoneNo"));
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
            UserDTO userDTO = mapper.map(savedUser, UserDTO.class);
            userDTO.setAccessToken(authProvider.createToken(savedUser.getUsername()));
            userDTO.setFirstName(LanguageDetect.getFieldValue(userDTO, "firstName"));
            userDTO.setLastName(LanguageDetect.getFieldValue(userDTO, "lastName"));
            userDTO.setEmail(LanguageDetect.getFieldValue(userDTO, "email"));
            userDTO.setPhoneNo(LanguageDetect.getFieldValue(userDTO, "phoneNo"));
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
            return mapper.map(updatedUser, UserDTO.class);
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
            UserMill userMill = userMillRepo.findByUserId(updatedUser.getId()).orElse(UserMill.builder()
                    .userId(updatedUser.getId())
                    .build());
            userMill.setMillId(signUpDTO.getMillId());
            userMillRepo.save(userMill);
        } else {
            throw new EntityNotFoundException(massagesUtil.languageProcess("UserService.register.EntityNotFoundException.message", null));
        }

        // Prepare the response DTO
        UserDTO responseDTO = mapper.map(updatedUser, UserDTO.class);

        // Dynamically process user fields for multilingual support using LanguageDetect
        responseDTO.setFirstName(LanguageDetect.getFieldValue(responseDTO, "firstName"));
        responseDTO.setLastName(LanguageDetect.getFieldValue(responseDTO, "lastName"));
        responseDTO.setEmail(LanguageDetect.getFieldValue(responseDTO, "email"));
        responseDTO.setPhoneNo(LanguageDetect.getFieldValue(responseDTO, "phoneNo"));

        // Map associated mill details
        responseDTO.setMill(userMillRepo.findByUserId(updatedUser.getId())
                .flatMap(userMill -> millRepo.findById(userMill.getMillId())
                        .map(mill -> {
                            MillDTO millDTO = mapper.map(mill, MillDTO.class);
                            millDTO.setMillName(LanguageDetect.getFieldValue(millDTO, "millName"));
                            millDTO.setMillAddress(LanguageDetect.getFieldValue(millDTO, "millAddress"));
                            millDTO.setMillCity(LanguageDetect.getFieldValue(millDTO, "millCity"));
                            return millDTO;
                        }))
                .orElse(MillDTO.builder().build()));

        // Map associated roles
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

    private Gender genderConverter(String gender) {
        if (gender.equalsIgnoreCase("M"))
            return Gender.MALE;
        else if (gender.equalsIgnoreCase("F")) {
            return Gender.FEMALE;
        } else {
            return Gender.OTHER;
        }
    }

    private String collectRoleBase(User user) {
        return userRolesRepo.findByUserId(user.getId())
                .flatMap(userRoles -> roleRepo.findById(userRoles.getRoleId())
                        .map(role -> role.getRoleName().name()))
                .orElse(null);

    }
}
