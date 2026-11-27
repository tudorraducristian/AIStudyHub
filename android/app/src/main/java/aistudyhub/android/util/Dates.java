package aistudyhub.android.util;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

/** Datele vin de la server ca text ISO ("2026-11-10T11:20:05.123"); pe ecran le aratam romaneste. */
public final class Dates {

    private static final DateTimeFormatter SHOWN = DateTimeFormatter.ofPattern("dd.MM.yyyy, HH:mm");

    private Dates() {
    }

    public static String format(String iso) {
        if (iso == null) {
            return "";
        }
        try {
            return LocalDateTime.parse(iso).format(SHOWN);
        } catch (DateTimeParseException e) {
            return iso;
        }
    }
}
