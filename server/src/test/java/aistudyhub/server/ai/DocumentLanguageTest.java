package aistudyhub.server.ai;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** Limba documentului, ghicita dupa cuvintele uzuale si dupa diacritice. */
class DocumentLanguageTest {

    @Test
    void romanianWithDiacritics() {
        assertThat(DocumentLanguage.of("Capitolul descrie structura unei aplicații și modul în care se compilează."))
                .isEqualTo(DocumentLanguage.ROMANIAN);
    }

    @Test
    void romanianWithoutDiacritics() {
        assertThat(DocumentLanguage.of("Aplicatia este scrisa in C# si are o metoda Main care se executa la pornire."))
                .isEqualTo(DocumentLanguage.ROMANIAN);
    }

    @Test
    void english() {
        assertThat(DocumentLanguage.of("This manual describes the installation of the ABS system and the connection of the cables to the PC."))
                .isEqualTo(DocumentLanguage.ENGLISH);
    }

    @Test
    void englishWithAFewRomanianNamesStaysEnglish() {
        assertThat(DocumentLanguage.of("The board is installed in the PC and the drivers are copied to the folder Ștefan."))
                .isEqualTo(DocumentLanguage.ENGLISH);
    }

    @Test
    void noWordsIsUnknown() {
        assertThat(DocumentLanguage.of("123 456 --- x=5")).isEqualTo(DocumentLanguage.UNKNOWN);
    }

    @Test
    void namesUsedInPrompts() {
        assertThat(DocumentLanguage.ROMANIAN.inPrompt()).isEqualTo("română");
        assertThat(DocumentLanguage.ENGLISH.inPrompt()).isEqualTo("engleză");
        assertThat(DocumentLanguage.UNKNOWN.inPrompt()).isEqualTo("limba în care e scris documentul");
    }
}
