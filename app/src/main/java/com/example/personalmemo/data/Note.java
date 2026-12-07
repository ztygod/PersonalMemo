package com.example.personalmemo.data;

/** 一条备忘录的数据，与界面和数据库操作分开。 */
public final class Note {
    public static final long NEW_NOTE_ID = -1L;

    private final long id;
    private final String title;
    private final String content;
    private final String date;
    private final long createdAt;
    private final long updatedAt;

    public Note(long id, String title, String content, String date,
                long createdAt, long updatedAt) {
        this.id = id;
        this.title = title;
        this.content = content;
        this.date = date;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public static Note draft(String date) {
        return new Note(NEW_NOTE_ID, "", "", date, 0L, 0L);
    }

    public long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getContent() {
        return content;
    }

    public String getDate() {
        return date;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public long getUpdatedAt() {
        return updatedAt;
    }

    public boolean isNew() {
        return id == NEW_NOTE_ID;
    }

    public boolean hasSameContent(String title, String content, String date) {
        return this.title.equals(title)
                && this.content.equals(content)
                && this.date.equals(date);
    }

    public Note withContent(String title, String content, String date) {
        return new Note(id, title, content, date, createdAt, updatedAt);
    }
}
