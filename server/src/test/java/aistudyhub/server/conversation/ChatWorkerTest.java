package aistudyhub.server.conversation;

import aistudyhub.server.Fixtures;
import aistudyhub.server.TestProperties;
import aistudyhub.server.ai.AiClient;
import aistudyhub.server.ai.AiException;
import aistudyhub.server.ai.ChatRole;
import aistudyhub.server.ai.ChatTurn;
import aistudyhub.server.ai.TextLimiter;
import aistudyhub.server.common.ProcessingStatus;
import aistudyhub.server.document.Document;
import aistudyhub.server.notification.NotificationService;
import aistudyhub.server.notification.NotificationType;
import aistudyhub.server.user.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ChatWorkerTest {
    Clock clock = Clock.fixed(Instant.parse("2026-11-02T10:00:00Z"), ZoneOffset.UTC);
    ConversationRepository conversations = mock(ConversationRepository.class);
    ChatMessageRepository messages = mock(ChatMessageRepository.class);
    AiClient ai = mock(AiClient.class);
    NotificationService notifications = mock(NotificationService.class);
    ChatWorker worker = new ChatWorker(conversations, messages, ai, new TextLimiter(TestProperties.defaults()),
            notifications, TestProperties.defaults(), clock);

    User user = Fixtures.user(5L);
    Document document = Fixtures.document(3L, Fixtures.course(2L, user), "Curs 3", ProcessingStatus.READY, "abc");
    Conversation conversation = Fixtures.conversation(4L, user, document);

    /** Mesajele 1-15 alterneaza USER/AI; 16 e intrebarea; 17 a fost trimis imediat dupa, inainte de raspuns. */
    @BeforeEach void conversationWith17Messages() {
        List<ChatMessage> all = new ArrayList<>();
        for (long id = 1; id <= 15; id++) {
            ChatRole role = id % 2 == 1 ? ChatRole.USER : ChatRole.AI;
            all.add(Fixtures.message(id, conversation, role, "mesajul " + id));
        }
        all.add(Fixtures.message(16L, conversation, ChatRole.USER, "Ce e un socket?"));
        all.add(Fixtures.message(17L, conversation, ChatRole.USER, "Altceva"));
        when(conversations.findById(4L)).thenReturn(Optional.of(conversation));
        when(messages.findByConversationIdOrderByIdAsc(4L)).thenReturn(all);
        when(messages.save(any())).thenAnswer(i -> {
            ChatMessage m = i.getArgument(0);
            m.setId(18L);
            return m;
        });
    }

    @Test void historyIsTheLast10MessagesBeforeTheQuestion() {
        when(ai.answer(eq("abc"), anyList(), eq("Ce e un socket?"))).thenReturn("Un socket e un capăt.");

        worker.reply(4L, 16L);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<ChatTurn>> turns = ArgumentCaptor.forClass(List.class);
        verify(ai).answer(eq("abc"), turns.capture(), eq("Ce e un socket?"));
        List<ChatTurn> expected = new ArrayList<>();
        for (long id = 6; id <= 15; id++) {
            expected.add(new ChatTurn(id % 2 == 1 ? ChatRole.USER : ChatRole.AI, "mesajul " + id));
        }
        assertThat(turns.getValue()).containsExactlyElementsOf(expected);
    }

    @Test void answerIsSavedAsAiMessageAndSentLive() {
        when(ai.answer(eq("abc"), anyList(), eq("Ce e un socket?"))).thenReturn("Un socket e un capăt.");

        worker.reply(4L, 16L);

        ArgumentCaptor<ChatMessage> saved = ArgumentCaptor.forClass(ChatMessage.class);
        verify(messages).save(saved.capture());
        assertThat(saved.getValue().getRole()).isEqualTo(ChatRole.AI);
        assertThat(saved.getValue().getContent()).isEqualTo("Un socket e un capăt.");
        assertThat(saved.getValue().getConversation()).isSameAs(conversation);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Map<String, Object>> data = ArgumentCaptor.forClass(Map.class);
        verify(notifications).notify(eq(5L), eq(NotificationType.CHAT_REPLY), eq("AI-ul a răspuns."), data.capture());
        assertThat(data.getValue().get("conversationId")).isEqualTo(4L);
        assertThat(data.getValue().get("message")).isInstanceOfSatisfying(ChatMessageDto.class, m -> {
            assertThat(m.role()).isEqualTo(ChatRole.AI);
            assertThat(m.content()).isEqualTo("Un socket e un capăt.");
        });
    }

    @Test void aiFailureSendsChatFailedAndSavesNothing() {
        when(ai.answer(anyString(), anyList(), anyString())).thenThrow(new AiException("model oprit"));

        worker.reply(4L, 16L);

        verify(messages, never()).save(any());
        verify(notifications).notify(5L, NotificationType.CHAT_FAILED, "AI-ul n-a răspuns, scrie din nou.",
                Map.of("conversationId", 4L));
    }

    @Test void deletedConversationIsIgnored() {
        when(conversations.findById(4L)).thenReturn(Optional.empty());

        worker.reply(4L, 16L);

        verify(messages, never()).save(any());
        verify(notifications, never()).notify(anyLong(), any(), anyString(), anyMap());
    }
}
