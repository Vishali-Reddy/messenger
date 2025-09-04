package com.webSocketSTOMP.repository;

import com.webSocketSTOMP.entity.ChatGroup;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ChatGroupRepository extends JpaRepository<ChatGroup, Long> {
    Optional<ChatGroup> findByGroupName(String groupName);
    boolean existsByGroupName(String groupName);
    void deleteByGroupName(String groupName);
}

