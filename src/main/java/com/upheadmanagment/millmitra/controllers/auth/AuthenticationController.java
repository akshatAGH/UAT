/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.auth;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.request_response.auth.ChangePasswordDTO;
import com.upheadmanagment.millmitra.dto.request_response.auth.CredentialsDTO;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.dto.request_response.auth.SignUpDTO;
import com.upheadmanagment.millmitra.enums.auth.Roles;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.auth.UserService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping(BaseController.BASE_URL)
public class AuthenticationController {

    @Autowired
    private UserService userService;
    @Autowired
    private MassagesUtil massagesUtil;

    /**
     * Fetches all users from the system.

     * @apiNote {@code GET /api/v1/mill-mitra/user/get-all}
     * @return ResponseEntity containing a GlobalResponse with the list of users
     * @implNote This method is used to fetch all users, which can be useful for administrative purposes or user management.
     * @author SUNIT MAL
     * @since 24-10-2024
     * @throws InvalidArgumentException if there is an issue with the request parameters
     */
    @GetMapping("/user/get-all")
    public ResponseEntity<Object> getAllUsers() throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(userService.findAllUser());
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Fetches the profile of the currently authenticated user.
     *
     * @apiNote {@code GET /api/v1/mill-mitra/user/get/profile}
     * @return ResponseEntity containing a GlobalResponse with the user's profile data
     * @implNote This method retrieves the profile information of the currently authenticated user, which can be used to display user-specific details.
     * @author SUNIT MAL
     * @since 24-10-2024
     * @throws InvalidArgumentException if there is an issue with the request parameters
     * @throws EntityNotFoundException if the user profile is not found
     * @throws AppException if there is an application-specific error
     */
    @GetMapping("/user/get/profile")
    public ResponseEntity<Object> getUserProfile() throws InvalidArgumentException, EntityNotFoundException, AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(userService.getUserProfile());
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Logs in a user with the provided credentials.
     *
     * @param credentialsDto the credentials for login
     * @param fcmToken       optional FCM token for push notifications
     * @return ResponseEntity containing a GlobalResponse with the login data
     * @implNote This method is used to authenticate a user and initiate a session.
     * @apiNote {@code POST /api/v1/mill-mitra/auth/login}
     * @author SUNIT MAL
     * @since 24-10-2024
     * @throws InvalidArgumentException if the provided credentials are invalid
     * @throws EntityNotFoundException  if the user is not found
     */
    @PostMapping("/auth/login")
    public ResponseEntity<Object> userLogin(@RequestBody CredentialsDTO credentialsDto, @RequestHeader(name = "FCM-Token", required = false) String fcmToken) throws InvalidArgumentException, EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(userService.userLogin(credentialsDto, fcmToken));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Handles the splash screen request for user login.
     *
     * @param splashScreenRequest the request containing username, FCM token, and active role
     * @return ResponseEntity containing a GlobalResponse with the status of the operation
     * @implNote This method is used to collect FCM tokens and active roles during the splash screen phase of user login.
     * @apiNote {@code POST /api/v1/mill-mitra/user/splash-screen}
     * @author SUNIT MAL
     * @since 24-10-2024
     */
    @PostMapping("/user/splash-screen")
    public ResponseEntity<Object> userLogin(@RequestBody SplashScreenRequest splashScreenRequest) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        userService.fcmTokenCollect(splashScreenRequest.fcmToken, splashScreenRequest.activeRole);
        response.setData(Map.of());
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Registers a new user in the system.
     *
     * @param signUpDto the details of the user to be registered
     * @return ResponseEntity containing a GlobalResponse with the registration data
     * @implNote This method is used to create a new user account in the system.
     * @apiNote {@code POST /api/v1/mill-mitra/user/register}
     * @author SUNIT MAL
     * @since 24-10-2024
     * @throws InvalidArgumentException if the provided data is invalid
     * @throws EntityNotFoundException  if there is an issue with the registration process
     */
    @PostMapping("/user/register")
    public ResponseEntity<Object> userRegister(@RequestBody @Valid SignUpDTO signUpDto) throws InvalidArgumentException, EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(userService.register(signUpDto));
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    /**
     * Logs out the user and clears the FCM token.
     *
     * @return ResponseEntity containing a GlobalResponse with the logout status
     * @implNote This method is used to log out the user and clear their FCM token.
     * @apiNote {@code GET /api/v1/mill-mitra/logout/fcm-token}
     * @author SUNIT MAL
     * @since 24-10-2024
     * @throws InvalidArgumentException if there is an issue with the request parameters
     * @throws EntityNotFoundException  if the user is not found
     * @throws AppException             if there is an application-specific error
     */
    @GetMapping("/logout/fcm-token")
    public ResponseEntity<Object> logoutFcmToken() throws InvalidArgumentException, EntityNotFoundException, AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(userService.logoutFcmToken());
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Changes the password of the user.
     *
     * @param passwordDto the details for changing the password
     * @return ResponseEntity containing a GlobalResponse with the status of the password change
     * @implNote This method is used to change the user's password.
     * @apiNote {@code PUT /api/v1/mill-mitra/user/change-password}
     * @author SUNIT MAL
     * @since 24-10-2024
     * @throws AppException             if there is an application-specific error
     * @throws InvalidArgumentException if the provided data is invalid
     */
    @PutMapping("/user/change-password")
    public ResponseEntity<Object> changePassword(@RequestBody ChangePasswordDTO passwordDto) throws AppException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(userService.changePassword(passwordDto));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Edits the details of the user.
     *
     * @param signUpDTO the details to be updated
     * @return ResponseEntity containing a GlobalResponse with the updated user data
     * @implNote This method is used to update the user's profile information.
     * @apiNote {@code PUT /api/v1/mill-mitra/user/editUser}
     * @author SUNIT MAL
     * @since 24-10-2024
     * @throws InvalidArgumentException if the provided data is invalid
     * @throws EntityNotFoundException  if the user is not found
     */
    @PutMapping("/user/editUser")
    public ResponseEntity<GlobalResponse<Object>> editUserDetails(@RequestBody SignUpDTO signUpDTO) throws InvalidArgumentException, EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(userService.editUserDetails(signUpDTO));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Resets the user's password.
     *
     * @param changePasswordDTO the details for resetting the password
     * @return ResponseEntity containing a GlobalResponse with the status of the password reset
     * @implNote This method is used to reset the user's password, typically used in case of forgotten passwords.
     * @apiNote {@code PUT /api/v1/mill-mitra/user/forget-password}
     * @author SUNIT MAL
     * @since 24-10-2024
     * @throws InvalidArgumentException if the provided data is invalid
     * @throws EntityNotFoundException  if the user is not found
     * @throws AppException             if there is an application-specific error
     */
    @PutMapping("/user/forget-password")
    public ResponseEntity<GlobalResponse<Object>> forgetPassword(@RequestBody @Valid ChangePasswordDTO changePasswordDTO) throws InvalidArgumentException, EntityNotFoundException, AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(userService.resetPassword(changePasswordDTO));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Blocks a user by their ID.
     *
     * @param userId the ID of the user to be blocked
     * @return ResponseEntity containing a GlobalResponse with the status of the block operation
     * @implNote This method is used to block a user, preventing them from accessing the system.
     * @apiNote {@code DELETE /api/v1/mill-mitra/user/block-user?userId={userId}}
     * @author SUNIT MAL
     * @since 24-10-2024
     * @throws InvalidArgumentException if the provided user ID is invalid
     * @throws EntityNotFoundException  if the user is not found
     */
    @DeleteMapping("/user/block-user")
    public ResponseEntity<Object> blockUser(@RequestParam(name = "userId") Long userId) throws InvalidArgumentException, EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(userService.blockUser(userId));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Unblocks a user by their ID.
     *
     * @param userId the ID of the user to be unblocked
     * @return ResponseEntity containing a GlobalResponse with the status of the unblock operation
     * @implNote This method is used to unblock a user, allowing them to access the system again.
     * @apiNote {@code PUT /api/v1/mill-mitra/user/unblock-user?userId={userId}}
     * @author SUNIT MAL
     * @since 24-10-2024
     * @throws InvalidArgumentException if the provided user ID is invalid
     * @throws EntityNotFoundException  if the user is not found
     */
    @PutMapping("/user/unblock-user")
    public ResponseEntity<Object> unblockUser(@RequestParam(name = "userId") Long userId) throws InvalidArgumentException, EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(userService.unblockUser(userId));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Retrieves all blocked users.
     *
     * @return ResponseEntity containing a GlobalResponse with the list of blocked users
     * @implNote This method is used to fetch all users who are currently blocked in the system.
     * @apiNote {@code GET /api/v1/mill-mitra/user/get-all-block-user}
     * @author SUNIT MAL
     * @since 24-10-2024
     * @throws InvalidArgumentException if there is an issue with the request parameters
     */
    @GetMapping("/user/get-all-block-user")
    public ResponseEntity<Object> getAllBlockUsers() throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(userService.findAllBlockUser());
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    public record SplashScreenRequest(String username, String fcmToken, Roles activeRole) {
    }
}
