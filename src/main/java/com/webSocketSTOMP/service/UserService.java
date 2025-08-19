package com.webSocketSTOMP.service;

import com.webSocketSTOMP.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class UserService {

    @Autowired
    UserRepository userRepository;

    public boolean userExists(String userName){
        return userRepository.existsByUserName(userName);
    }

    public void setUserOnlineStatus(String userName, boolean online){
         userRepository.updateUserOnlineStatus(userName, online);
    }

}
