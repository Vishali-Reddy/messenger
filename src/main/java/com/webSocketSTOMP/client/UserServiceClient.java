package com.webSocketSTOMP.client;


import com.webSocketSTOMP.dto.ApiResponse;
import com.webSocketSTOMP.dto.UserDetailsDto;
import com.webSocketSTOMP.dto.UserDto;
import org.springframework.cloud.openfeign.FeignClient;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;


@FeignClient(name="user",
        url = "${user.microservice.url}",
        configuration = FeignClientConfiguration.class)
public interface UserServiceClient {

//    @GetMapping("/api/users/mulyaUsers")
//    ApiResponse<List<UserDto>> getAllUsers();

    @GetMapping("/users/allUsers")
    ApiResponse<List<UserDto>> getAllUsers();

    @GetMapping("/users/user/{userId}")
    ApiResponse<UserDto> getUserByUserID(@PathVariable String userId);

    @GetMapping("/users/username/{username}")
    ApiResponse<UserDetailsDto> getUserByUsername(@PathVariable("username") String username);
}