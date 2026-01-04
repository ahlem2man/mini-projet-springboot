package com.example.agentiaservice.repository;

import com.example.agentiaservice.model.ChatMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {
    
    @Query("SELECT c FROM ChatMessage c WHERE c.conversationId = :conversationId ORDER BY c.timestamp ASC LIMIT :limit")
    List<ChatMessage> findLastNMessagesByConversationId(
            @Param("conversationId") String conversationId,
            @Param("limit") int limit
    );

    List<ChatMessage> findByConversationIdOrderByTimestampAsc(String conversationId);

    void deleteByConversationIdAndIdNotIn(String conversationId, List<Long> ids);
}
