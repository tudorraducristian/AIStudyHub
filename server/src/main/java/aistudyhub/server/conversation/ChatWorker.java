package aistudyhub.server.conversation;

import aistudyhub.server.ai.AiClient;
import aistudyhub.server.ai.ChatRole;
import aistudyhub.server.ai.ChatTurn;
import aistudyhub.server.ai.TextLimiter;
import aistudyhub.server.config.AppProperties;
import aistudyhub.server.notification.NotificationService;
import aistudyhub.server.notification.NotificationType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Raspunsul AI din chat, pe un fir din fundal. Primeste id-ul intrebarii (D46): istoricul sunt mesajele
 * de dinaintea ei, asa ca doua intrebari trimise repede primesc fiecare raspunsul ei.
 * Raspunsul nu se salveaza ca notificare (D28); pleaca doar pe WebSocket, cu mesajul intreg.
 */
@Component
public class ChatWorker {
    private static final Logger log = LoggerFactory.getLogger(ChatWorker.class);

    private final ConversationRepository conversationRepository;
    private final ChatMessageRepository chatMessageRepository;
    private final AiClient aiClient;
    private final TextLimiter textLimiter;
    private final NotificationService notificationService;
    private final AppProperties appProperties;
    private final Clock clock;

    public ChatWorker(ConversationRepository conversationRepository, ChatMessageRepository chatMessageRepository,
                      AiClient aiClient, TextLimiter textLimiter, NotificationService notificationService,
                      AppProperties appProperties, Clock clock) {
        this.conversationRepository = conversationRepository;
        this.chatMessageRepository = chatMessageRepository;
        this.aiClient = aiClient;
        this.textLimiter = textLimiter;
        this.notificationService = notificationService;
        this.appProperties = appProperties;
        this.clock = clock;
    }

    @Async
    public void reply(Long conversationId, Long userMessageId) {
        Optional<Conversation> found = conversationRepository.findById(conversationId);
        if (found.isEmpty()) {
            return;
        }
        Conversation conversation = found.get();
        Long userId = conversation.getUser().getId();
        ChatMessage saved;
        try {
            List<ChatMessage> all = chatMessageRepository.findByConversationIdOrderByIdAsc(conversationId);
            Optional<ChatMessage> question = all.stream().filter(m -> m.getId().equals(userMessageId)).findFirst();
            if (question.isEmpty()) {
                return;
            }
            String text = textLimiter.limit(conversation.getDocument().getExtractedText()).text();
            String answer = aiClient.answer(text, history(all, userMessageId), question.get().getContent());

            ChatMessage message = new ChatMessage();
            message.setConversation(conversation);
            message.setRole(ChatRole.AI);
            message.setContent(answer);
            message.setCreatedAt(LocalDateTime.now(clock));
            saved = chatMessageRepository.save(message);
        } catch (Exception e) {
            log.warn("Raspunsul pentru conversatia {} a esuat: {}", conversationId, e.getMessage());
            notificationService.notify(userId, NotificationType.CHAT_FAILED, "AI-ul n-a răspuns, scrie din nou.",
                    Map.of("conversationId", conversationId));
            return;
        }
        notificationService.notify(userId, NotificationType.CHAT_REPLY, "AI-ul a răspuns.",
                Map.of("conversationId", conversationId, "message", ChatMessageDto.from(saved)));
    }

    /** Ultimele chatHistory mesaje cu id mai mic decat intrebarea, in ordinea in care au fost scrise. */
    private List<ChatTurn> history(List<ChatMessage> all, Long userMessageId) {
        List<ChatMessage> before = all.stream().filter(m -> m.getId() < userMessageId).toList();
        int from = Math.max(0, before.size() - appProperties.ai().chatHistory());
        return before.subList(from, before.size()).stream()
                .map(m -> new ChatTurn(m.getRole(), m.getContent()))
                .toList();
    }
}
