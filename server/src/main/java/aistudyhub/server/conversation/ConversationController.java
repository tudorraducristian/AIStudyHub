package aistudyhub.server.conversation;

import aistudyhub.server.auth.AuthInterceptor;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** CRUD 9-12: conversatiile. */
@RestController
public class ConversationController {
    private final ConversationService conversationService;
    private final ChatWorker chatWorker;

    public ConversationController(ConversationService conversationService, ChatWorker chatWorker) {
        this.conversationService = conversationService;
        this.chatWorker = chatWorker;
    }

    /** Complex 3: intrebarea se salveaza, raspunsul AI se cere in fundal (D40). */
    @PostMapping("/api/conversations/{id}/messages")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public ChatMessageDto ask(@RequestAttribute(AuthInterceptor.USER_ID) Long userId, @PathVariable Long id,
                              @Valid @RequestBody AskRequest request) {
        ChatMessageDto question = conversationService.ask(userId, id, request);
        chatWorker.reply(id, question.id());
        return question;
    }

    /** Corpul e optional: fara el, conversatia primeste titlul implicit. */
    @PostMapping("/api/documents/{documentId}/conversations")
    @ResponseStatus(HttpStatus.CREATED)
    public ConversationDto create(@RequestAttribute(AuthInterceptor.USER_ID) Long userId,
                                  @PathVariable Long documentId,
                                  @Valid @RequestBody(required = false) CreateConversationRequest request) {
        return conversationService.create(userId, documentId, request);
    }

    @GetMapping("/api/conversations")
    public List<ConversationDto> list(@RequestAttribute(AuthInterceptor.USER_ID) Long userId,
                                      @RequestParam(required = false) Long documentId) {
        return conversationService.list(userId, documentId);
    }

    @GetMapping("/api/conversations/{id}")
    public ConversationDetailDto get(@RequestAttribute(AuthInterceptor.USER_ID) Long userId, @PathVariable Long id) {
        return conversationService.get(userId, id);
    }

    @DeleteMapping("/api/conversations/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@RequestAttribute(AuthInterceptor.USER_ID) Long userId, @PathVariable Long id) {
        conversationService.delete(userId, id);
    }
}
