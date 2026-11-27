package aistudyhub.server.conversation;

import aistudyhub.server.ai.ChatRole;
import aistudyhub.server.common.ApiException;
import aistudyhub.server.document.Document;
import aistudyhub.server.document.DocumentService;
import aistudyhub.server.user.UserRepository;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** Regulile conversatiilor. Mesajele si raspunsul AI vin in Task 11 (ask si ChatWorker). */
@Service
public class ConversationService {
    private static final DateTimeFormatter DEFAULT_TITLE = DateTimeFormatter.ofPattern("dd.MM, HH:mm");

    private final ConversationRepository conversationRepository;
    private final ChatMessageRepository chatMessageRepository;
    private final DocumentService documentService;
    private final UserRepository userRepository;
    private final Clock clock;

    public ConversationService(ConversationRepository conversationRepository,
                               ChatMessageRepository chatMessageRepository, DocumentService documentService,
                               UserRepository userRepository, Clock clock) {
        this.conversationRepository = conversationRepository;
        this.chatMessageRepository = chatMessageRepository;
        this.documentService = documentService;
        this.userRepository = userRepository;
        this.clock = clock;
    }

    /** Documentul trebuie sa fie READY (409 altfel): fara text extras, AI-ul n-ar avea despre ce vorbi. */
    public ConversationDto create(Long userId, Long documentId, CreateConversationRequest request) {
        Document document = documentService.getReady(userId, documentId);
        LocalDateTime now = LocalDateTime.now(clock);
        String title = request == null || request.title() == null || request.title().isBlank()
                ? "Conversație din " + DEFAULT_TITLE.format(now)
                : request.title().strip();

        Conversation conversation = new Conversation();
        conversation.setUser(userRepository.getReferenceById(userId));
        conversation.setDocument(document);
        conversation.setTitle(title);
        conversation.setCreatedAt(now);
        return ConversationDto.from(conversationRepository.save(conversation));
    }

    public List<ConversationDto> list(Long userId, Long documentId) {
        List<Conversation> conversations = documentId == null
                ? conversationRepository.findByUserIdOrderByCreatedAtDescIdDesc(userId)
                : conversationRepository.findByUserIdAndDocumentIdOrderByCreatedAtDescIdDesc(userId, documentId);
        return conversations.stream().map(ConversationDto::from).toList();
    }

    public ConversationDetailDto get(Long userId, Long id) {
        Conversation c = getOwned(userId, id);
        List<ChatMessageDto> messages = chatMessageRepository.findByConversationIdOrderByIdAsc(c.getId()).stream()
                .map(ChatMessageDto::from)
                .toList();
        return new ConversationDetailDto(c.getId(), c.getDocument().getId(), c.getDocument().getTitle(),
                c.getTitle(), c.getCreatedAt(), messages);
    }

    /**
     * Complex 3, pasul 1: salveaza intrebarea si se termina. Controller-ul porneste apoi ChatWorker,
     * iar raspunsul AI vine pe WebSocket, ca CHAT_REPLY.
     */
    public ChatMessageDto ask(Long userId, Long conversationId, AskRequest request) {
        Conversation conversation = getOwned(userId, conversationId);
        ChatMessage message = new ChatMessage();
        message.setConversation(conversation);
        message.setRole(ChatRole.USER);
        message.setContent(request.content().strip());
        message.setCreatedAt(LocalDateTime.now(clock));
        return ChatMessageDto.from(chatMessageRepository.save(message));
    }

    /** Mesajele le sterge MySQL, prin cascada (D39). */
    public void delete(Long userId, Long id) {
        conversationRepository.delete(getOwned(userId, id));
    }

    public Conversation getOwned(Long userId, Long id) {
        return conversationRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> ApiException.notFound("Conversația nu există"));
    }
}
