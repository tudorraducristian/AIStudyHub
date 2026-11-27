package aistudyhub.server.common;

import static org.junit.jupiter.api.Assertions.assertTrue;

import aistudyhub.server.conversation.ChatMessage;
import aistudyhub.server.document.Document;
import aistudyhub.server.summary.Summary;
import jakarta.persistence.Column;
import org.hibernate.Length;
import org.junit.jupiter.api.Test;

/**
 * D41: textul extras, rezumatul si mesajele de chat sint LONGTEXT in MySQL.
 * Pe MySQL, Hibernate 7 face din @Lob String cu lungimea implicita (255) un TINYTEXT,
 * deci orice PDF real pica la salvare. Testele pe H2 nu vad asta, fiindca acolo @Lob e CLOB.
 */
class LongTextColumnsTest {

    @Test
    void longTextFieldsAskForLongtext() throws NoSuchFieldException {
        assertLongText(Document.class, "extractedText");
        assertLongText(Summary.class, "content");
        assertLongText(ChatMessage.class, "content");
    }

    private static void assertLongText(Class<?> entity, String field) throws NoSuchFieldException {
        Column column = entity.getDeclaredField(field).getAnnotation(Column.class);
        assertTrue(column.length() >= Length.LONG32,
                entity.getSimpleName() + "." + field + " are length=" + column.length() + ", deci nu e LONGTEXT");
    }
}
