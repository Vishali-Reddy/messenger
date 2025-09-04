package com.webSocketSTOMP.controller;

import com.webSocketSTOMP.client.UserServiceClient;
import com.webSocketSTOMP.dto.ApiResponse;
import com.webSocketSTOMP.dto.UserDetailsDto;
import com.webSocketSTOMP.dto.UserDto;
import com.webSocketSTOMP.exception.FeignClientException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Collections;
import java.util.List;

@RestController
//@RequestMapping("/users")
public class UserController {

    private final UserServiceClient userServiceClient;

//    private final UserService userService;

    public UserController(UserServiceClient userServiceClient) {
        this.userServiceClient = userServiceClient;
//        this.userService = userService;
    }

    @GetMapping("/mulyaUsers")
    public ApiResponse<List<UserDto>> getAllUsers() {
        return userServiceClient.getAllUsers();
    }

    @GetMapping("/username/{username}")
    public ResponseEntity<ApiResponse<UserDetailsDto>> getUserByUsername(@PathVariable String username) {
        ApiResponse<UserDetailsDto> userResponse = userServiceClient.getUserByUsername(username);

        ApiResponse<UserDetailsDto> apiResponse = new ApiResponse<>(
                true,
                "User fetched successfully",
                userResponse.getData(),
                null
        );

        return new ResponseEntity<>(apiResponse, HttpStatus.OK);
    }
}



