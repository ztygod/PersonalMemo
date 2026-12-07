package com.example.personalmemo.data;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;

/** 输入规则集中放在这里，保存前和数据库写入前都检查。 */
public final class NoteValidator {
    public static final int MAX_TITLE_LENGTH = 40;
    public static final int MAX_CONTENT_LENGTH = 2000;

    public enum Error {
        NONE,
        EMPTY_TITLE,
        TITLE_TOO_LONG,
        CONTENT_TOO_LONG,
        INVALID_DATE
    }

    private NoteValidator() {
    }

    public static String normalize(String value) {
        return value == null ? "" : value.trim();
    }

    public static Error validate(String title, String content, String date) {
        String cleanTitle = normalize(title);
        String cleanContent = normalize(content);
        if (cleanTitle.isEmpty()) {
            return Error.EMPTY_TITLE;
        }
        if (cleanTitle.length() > MAX_TITLE_LENGTH) {
            return Error.TITLE_TOO_LONG;
        }
        if (cleanContent.length() > MAX_CONTENT_LENGTH) {
            return Error.CONTENT_TOO_LONG;
        }
        if (!isValidDate(date)) {
            return Error.INVALID_DATE;
        }
        return Error.NONE;
    }

    public static boolean isValidDate(String date) {
        if (date == null || !date.matches("\\d{4}-\\d{2}-\\d{2}")) {
            return false;
        }
        try {
            LocalDate.parse(date);
            return true;
        } catch (DateTimeParseException exception) {
            return false;
        }
    }

    public static void requireValid(Note note) {
        Error error = validate(note.getTitle(), note.getContent(), note.getDate());
        if (error != Error.NONE) {
            throw new IllegalArgumentException("Invalid note: " + error);
        }
    }
}
