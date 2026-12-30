package com.example.personalmemo.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** SQLite 只保存本机账号的用户名、随机盐和密码派生值。 */
public final class LocalAccountStore {
    private static final String TABLE = "local_account";
    private static final String USERNAME = "username";
    private static final String SALT = "salt";
    private static final String PASSWORD_HASH = "password_hash";
    private static final int ITERATIONS = 600_000;
    private static final int HASH_BITS = 256;

    private final Context context;

    public LocalAccountStore(Context context) {
        this.context = context.getApplicationContext();
    }

    static void createTable(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE local_account ("
                + "_id INTEGER PRIMARY KEY CHECK(_id = 1), "
                + "username TEXT NOT NULL CHECK(length(username) BETWEEN 1 AND 40), "
                + "salt BLOB NOT NULL CHECK(length(salt) = 16), "
                + "password_hash BLOB NOT NULL CHECK(length(password_hash) = 32))");
    }

    public boolean hasAccount() {
        try (NoteDatabaseHelper helper = new NoteDatabaseHelper(context);
             Cursor cursor = helper.getReadableDatabase().query(TABLE, new String[]{"_id"},
                     null, null, null, null, null)) {
            return cursor.moveToFirst();
        }
    }

    public boolean register(String username, char[] password) throws GeneralSecurityException {
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        ContentValues values = new ContentValues();
        values.put("_id", 1);
        values.put(USERNAME, username);
        values.put(SALT, salt);
        values.put(PASSWORD_HASH, derivePassword(password, salt));
        try (NoteDatabaseHelper helper = new NoteDatabaseHelper(context)) {
            return helper.getWritableDatabase().insertWithOnConflict(
                    TABLE, null, values, SQLiteDatabase.CONFLICT_IGNORE) != -1;
        }
    }

    public boolean authenticate(String username, char[] password) throws GeneralSecurityException {
        try (NoteDatabaseHelper helper = new NoteDatabaseHelper(context);
             Cursor cursor = helper.getReadableDatabase().query(TABLE,
                     new String[]{SALT, PASSWORD_HASH}, USERNAME + " = ?",
                     new String[]{username}, null, null, null)) {
            if (!cursor.moveToFirst()) {
                return false;
            }
            byte[] actualHash = derivePassword(password, cursor.getBlob(0));
            return MessageDigest.isEqual(cursor.getBlob(1), actualHash);
        }
    }

    private byte[] derivePassword(char[] password, byte[] salt) throws GeneralSecurityException {
        PBEKeySpec spec = new PBEKeySpec(password, salt, ITERATIONS, HASH_BITS);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(spec).getEncoded();
        } finally {
            spec.clearPassword();
        }
    }
}
