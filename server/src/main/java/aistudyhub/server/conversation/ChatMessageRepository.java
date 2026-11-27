package aistudyhub.server.conversation;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {
    /** In ordinea in care au fost scrise: id-ul creste cu fiecare mesaj. */
    List<ChatMessage> findByConversationIdOrderByIdAsc(Long conversationId);
}
