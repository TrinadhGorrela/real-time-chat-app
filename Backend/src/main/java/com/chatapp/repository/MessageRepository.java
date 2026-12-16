package com.chatapp.repository;

import com.chatapp.entity.Message;
import com.chatapp.entity.MessageStatus;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public interface MessageRepository extends JpaRepository<Message, Long> {

    @Query("SELECT m FROM Message m WHERE " +
            "(m.sender = :u1 AND m.receiver = :u2) OR " +
            "(m.sender = :u2 AND m.receiver = :u1) " +
            "ORDER BY m.timestamp ASC, m.id ASC")
    List<Message> findConversation(@Param("u1") String u1, @Param("u2") String u2);

    @Query("SELECT m FROM Message m WHERE " +
            "(m.sender = :u1 AND m.receiver = :u2) OR " +
            "(m.sender = :u2 AND m.receiver = :u1) " +
            "ORDER BY m.timestamp DESC, m.id DESC")
    Optional<Message> findLatestMessage(@Param("u1") String u1, @Param("u2") String u2);

    @Query("SELECT COUNT(m) FROM Message m WHERE m.sender = :sender AND m.receiver = :receiver AND m.status <> :readStatus")
    long countUnreadMessages(
            @Param("sender") String sender,
            @Param("receiver") String receiver,
            @Param("readStatus") MessageStatus readStatus);

    @Modifying
    @Transactional
    @Query("UPDATE Message m SET m.status = :readStatus WHERE m.sender = :originalSender AND m.receiver = :reader")
    void markMessagesAsRead(
            @Param("originalSender") String originalSender,
            @Param("reader") String reader,
            @Param("readStatus") MessageStatus readStatus);

    @Modifying
    @Transactional
    @Query("DELETE FROM Message m WHERE " +
            "(m.sender = :u1 AND m.receiver = :u2) OR " +
            "(m.sender = :u2 AND m.receiver = :u1)")
    void deleteConversation(@Param("u1") String u1, @Param("u2") String u2);

    @Query("SELECT COALESCE(SUM(m.fileSize), 0) FROM Message m WHERE m.sender = :sender")
    long sumFileSizeBySender(@Param("sender") String sender);

    @Query(value = "SELECT * FROM ("
            + "SELECT m.*, ROW_NUMBER() OVER ("
            + "PARTITION BY LEAST(m.sender, m.receiver), GREATEST(m.sender, m.receiver) "
            + "ORDER BY m.timestamp DESC, m.id DESC) AS rn "
            + "FROM messages m WHERE m.sender = :me OR m.receiver = :me"
            + ") ranked WHERE rn = 1", nativeQuery = true)
    List<Message> findLatestConversations(@Param("me") String me);

    @Query("SELECT m.sender, COUNT(m) FROM Message m "
            + "WHERE m.receiver = :me AND m.status <> :readStatus GROUP BY m.sender")
    List<Object[]> countUnreadBySender(
            @Param("me") String me,
            @Param("readStatus") MessageStatus readStatus);
}
