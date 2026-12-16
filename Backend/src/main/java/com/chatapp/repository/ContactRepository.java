package com.chatapp.repository;

import com.chatapp.entity.Contact;
import com.chatapp.entity.ContactStatus;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ContactRepository extends JpaRepository<Contact, Long> {

    List<Contact> findByUserEmailAndStatus(String userEmail, ContactStatus status);

    List<Contact> findByUserEmailAndFriendEmail(String userEmail, String friendEmail);

    boolean existsByUserEmailAndFriendEmailAndStatus(String userEmail, String friendEmail, ContactStatus status);
}
