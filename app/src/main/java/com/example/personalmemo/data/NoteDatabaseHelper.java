package com.example.personalmemo.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteException;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

/** 使用 Android 自带 SQLite，数据保存在应用内部目录。 */
public final class NoteDatabaseHelper extends SQLiteOpenHelper {
    private static final String DATABASE_NAME = "personal_memo.db";
    private static final int DATABASE_VERSION = 3;
    private static final String TABLE_NOTES = "notes";
    private static final String ID = "_id";
    private static final String TITLE = "title";
    private static final String CONTENT = "content";
    private static final String NOTE_DATE = "note_date";
    private static final String CREATED_AT = "created_at";
    private static final String UPDATED_AT = "updated_at";
    private static final String[] ALL_COLUMNS = {
            ID, TITLE, CONTENT, NOTE_DATE, CREATED_AT, UPDATED_AT
    };

    public NoteDatabaseHelper(Context context) {
        super(context.getApplicationContext(), DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        // 长度约束与输入校验相互配合，避免空标题等无效数据入库。
        db.execSQL("CREATE TABLE " + TABLE_NOTES + " ("
                + ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + TITLE + " TEXT NOT NULL CHECK(length(trim(title)) BETWEEN 1 AND 40), "
                + CONTENT + " TEXT NOT NULL DEFAULT '' CHECK(length(content) <= 2000), "
                + NOTE_DATE + " TEXT NOT NULL, "
                + CREATED_AT + " INTEGER NOT NULL, "
                + UPDATED_AT + " INTEGER NOT NULL)");
        db.execSQL("CREATE INDEX index_notes_date ON " + TABLE_NOTES
                + " (" + NOTE_DATE + " DESC, " + UPDATED_AT + " DESC, " + ID + " DESC)");
        LocalAccountStore.createTable(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if ((oldVersion == 1 || oldVersion == 2) && newVersion == DATABASE_VERSION) {
            LocalAccountStore.createTable(db);
            return;
        }
        // 不直接删表重建，以免丢失已保存的备忘录。
        throw new SQLiteException("Missing database migration from "
                + oldVersion + " to " + newVersion);
    }

    public List<Note> getAllNotes() {
        List<Note> notes = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        String orderBy = NOTE_DATE + " DESC, " + UPDATED_AT + " DESC, " + ID + " DESC";
        try (Cursor cursor = db.query(TABLE_NOTES, ALL_COLUMNS,
                null, null, null, null, orderBy)) {
            while (cursor.moveToNext()) {
                notes.add(readNote(cursor));
            }
        }
        return notes;
    }

    public Note getNote(long id) {
        if (id <= 0) {
            return null;
        }
        SQLiteDatabase db = getReadableDatabase();
        // 使用占位符传参，不把用户输入拼接到 SQL 语句中。
        try (Cursor cursor = db.query(TABLE_NOTES, ALL_COLUMNS,
                ID + " = ?", new String[]{String.valueOf(id)},
                null, null, null)) {
            return cursor.moveToFirst() ? readNote(cursor) : null;
        }
    }

    public long insertNote(Note note) {
        NoteValidator.requireValid(note);
        if (!note.isNew()) {
            throw new IllegalArgumentException("Only a new note can be inserted");
        }
        long now = System.currentTimeMillis();
        ContentValues values = contentValues(note);
        values.put(CREATED_AT, now);
        values.put(UPDATED_AT, now);
        return getWritableDatabase().insertOrThrow(TABLE_NOTES, null, values);
    }

    public boolean updateNote(Note note) {
        NoteValidator.requireValid(note);
        if (note.getId() <= 0) {
            throw new IllegalArgumentException("A saved note must have a valid id");
        }
        ContentValues values = contentValues(note);
        values.put(UPDATED_AT, System.currentTimeMillis());
        int changed = getWritableDatabase().update(TABLE_NOTES, values,
                ID + " = ?", new String[]{String.valueOf(note.getId())});
        return changed == 1;
    }

    public boolean deleteNote(long id) {
        if (id <= 0) {
            return false;
        }
        int changed = getWritableDatabase().delete(TABLE_NOTES,
                ID + " = ?", new String[]{String.valueOf(id)});
        return changed == 1;
    }

    private ContentValues contentValues(Note note) {
        ContentValues values = new ContentValues();
        values.put(TITLE, NoteValidator.normalize(note.getTitle()));
        values.put(CONTENT, NoteValidator.normalize(note.getContent()));
        values.put(NOTE_DATE, note.getDate());
        return values;
    }

    private Note readNote(Cursor cursor) {
        long id = cursor.getLong(cursor.getColumnIndexOrThrow(ID));
        String title = cursor.getString(cursor.getColumnIndexOrThrow(TITLE));
        String content = cursor.getString(cursor.getColumnIndexOrThrow(CONTENT));
        String date = cursor.getString(cursor.getColumnIndexOrThrow(NOTE_DATE));
        long createdAt = cursor.getLong(cursor.getColumnIndexOrThrow(CREATED_AT));
        long updatedAt = cursor.getLong(cursor.getColumnIndexOrThrow(UPDATED_AT));
        return new Note(id, title, content, date, createdAt, updatedAt);
    }
}
