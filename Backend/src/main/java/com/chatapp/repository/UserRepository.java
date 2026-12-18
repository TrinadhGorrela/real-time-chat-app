package com.chatapp.repository;

import com.chatapp.entity.User;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    
    User findByEmail(String email);

    @Query("SELECT u FROM User u WHERE u.email IN :emails")
    List<User> findByEmailIn(@Param("emails") List<String> emails);

    @Modifying
    @Transactional
    @Query("UPDATE User u SET u.isOnline = false WHERE u.isOnline = true")
    int markAllUsersOffline();
}