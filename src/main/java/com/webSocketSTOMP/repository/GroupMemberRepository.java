package com.webSocketSTOMP.repository;

import com.webSocketSTOMP.entity.GroupMember;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface GroupMemberRepository extends JpaRepository<GroupMember, Long> {
    List<GroupMember> findByGroup_GroupName(String groupName);
    boolean existsByGroup_GroupNameAndMemberUserId(String groupName, String memberUserId);
    void deleteByGroup_GroupNameAndMemberUserId(String groupName, String memberUserId);
    long countByGroup_GroupName(String groupName);
}

