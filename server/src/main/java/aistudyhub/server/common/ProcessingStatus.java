package aistudyhub.server.common;

/** Starea unui lucru facut in fundal: procesarea unui PDF, un rezumat, un quiz, un raspuns de chat. */
public enum ProcessingStatus {
    PROCESSING,
    READY,
    FAILED
}
