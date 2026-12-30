package com.example.personalmemo;

import android.annotation.SuppressLint;
import android.app.ActionBar;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.database.sqlite.SQLiteException;
import android.os.Build;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;
import android.window.OnBackInvokedCallback;
import android.window.OnBackInvokedDispatcher;

import com.example.personalmemo.data.Note;
import com.example.personalmemo.data.NoteDatabaseHelper;
import com.example.personalmemo.data.NoteValidator;

import java.time.LocalDate;

/** 编辑页面：新增、修改和删除共用这个页面。 */
public final class EditNoteActivity extends Activity {
    public static final String EXTRA_NOTE_ID = "note_id";
    private static final String STATE_DATE = "selected_date";
    private static final String STATE_TITLE = "draft_title";
    private static final String STATE_CONTENT = "draft_content";
    private static final String STATE_ORIGINAL_DATE = "original_date";

    private NoteDatabaseHelper database;
    private Note originalNote;
    private EditText titleInput;
    private EditText contentInput;
    private Button dateButton;
    private String selectedDate;
    private AlertDialog discardDialog;
    private OnBackInvokedCallback backCallback;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!LoginSession.isSignedIn()) {
            LoginSession.signOut(this);
            return;
        }
        setContentView(R.layout.activity_edit_note);
        titleInput = findViewById(R.id.title_input);
        contentInput = findViewById(R.id.content_input);
        dateButton = findViewById(R.id.date_button);
        database = new NoteDatabaseHelper(this);
        ActionBar actionBar = getActionBar();
        if (actionBar != null) {
            actionBar.setDisplayHomeAsUpEnabled(true);
        }
        if (!loadOriginalNote(savedInstanceState)) {
            return;
        }
        setTitle(originalNote.isNew() ? R.string.add_note : R.string.edit_note);
        restoreForm(savedInstanceState);
        dateButton.setOnClickListener(view -> chooseDate());
        findViewById(R.id.save_button).setOnClickListener(view -> saveNote());
        Button deleteButton = findViewById(R.id.delete_button);
        deleteButton.setVisibility(originalNote.isNew() ? View.GONE : View.VISIBLE);
        deleteButton.setOnClickListener(view -> confirmDelete());
        registerBackCallback();
    }

    private boolean loadOriginalNote(Bundle state) {
        long id = getIntent().getLongExtra(EXTRA_NOTE_ID, Note.NEW_NOTE_ID);
        if (id == Note.NEW_NOTE_ID) {
            String initialDate = state == null ? LocalDate.now().toString()
                    : state.getString(STATE_ORIGINAL_DATE, LocalDate.now().toString());
            originalNote = Note.draft(initialDate);
            return true;
        }
        try {
            originalNote = database.getNote(id);
            if (originalNote == null) {
                showMessage(R.string.error_missing);
                finish();
                return false;
            }
            return true;
        } catch (SQLiteException exception) {
            showMessage(R.string.error_load);
            finish();
            return false;
        }
    }

    // 初始化编辑页面的表单，并在页面被重新创建时，恢复用户尚未保存的输入内容
    private void restoreForm(Bundle state) {
        String title = originalNote.getTitle();
        String content = originalNote.getContent();
        selectedDate = originalNote.getDate();
        if (state != null) {
            title = state.getString(STATE_TITLE, title);
            content = state.getString(STATE_CONTENT, content);
            selectedDate = state.getString(STATE_DATE, selectedDate);
        }
        titleInput.setText(title);
        contentInput.setText(content);
        dateButton.setText(selectedDate);
    }

    private void chooseDate() {
        LocalDate current = LocalDate.parse(selectedDate);
        DatePickerDialog picker = new DatePickerDialog(this,
                (view, year, month, day) -> {
                    selectedDate = LocalDate.of(year, month + 1, day).toString();
                    dateButton.setText(selectedDate);
                }, current.getYear(), current.getMonthValue() - 1, current.getDayOfMonth());
        picker.show();
    }

    private void saveNote() {
        String title = NoteValidator.normalize(titleInput.getText().toString());
        String content = NoteValidator.normalize(contentInput.getText().toString());
        if (!validateForm(title, content)) {
            return;
        }
        if (!originalNote.isNew() && originalNote.hasSameContent(title, content, selectedDate)) {
            showMessage(R.string.nothing_changed);
            finish();
            return;
        }
        Note editedNote = originalNote.withContent(title, content, selectedDate);
        try {
            if (originalNote.isNew()) {
                database.insertNote(editedNote);
            } else if (!database.updateNote(editedNote)) {
                showMessage(R.string.error_missing);
                finish();
                return;
            }
            showMessage(R.string.saved);
            finish();
        } catch (SQLiteException exception) {
            // 失败时留在当前页面，输入内容仍可继续编辑和重试。
            showMessage(R.string.error_save);
        }
    }

    private boolean validateForm(String title, String content) {
        titleInput.setError(null);
        contentInput.setError(null);
        NoteValidator.Error error = NoteValidator.validate(title, content, selectedDate);
        switch (error) {
            case EMPTY_TITLE:
                titleInput.setError(getString(R.string.error_title_required));
                titleInput.requestFocus();
                return false;
            case TITLE_TOO_LONG:
                titleInput.setError(getString(R.string.error_title_long));
                titleInput.requestFocus();
                return false;
            case CONTENT_TOO_LONG:
                contentInput.setError(getString(R.string.error_content_long));
                contentInput.requestFocus();
                return false;
            case INVALID_DATE:
                showMessage(R.string.error_date);
                return false;
            default:
                return true;
        }
    }

    private void confirmDelete() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.delete_title)
                .setMessage(getString(R.string.delete_message, originalNote.getTitle()))
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.confirm_delete, (dialog, which) -> deleteNote())
                .show();
    }

    private void deleteNote() {
        try {
            boolean deleted = database.deleteNote(originalNote.getId());
            showMessage(deleted ? R.string.deleted : R.string.error_missing);
            finish();
        } catch (SQLiteException exception) {
            showMessage(R.string.error_delete);
        }
    }

    private boolean hasUnsavedChanges() {
        String title = titleInput.getText().toString();
        String content = contentInput.getText().toString();
        return !originalNote.hasSameContent(title, content, selectedDate);
    }

    private void requestLeave() {
        if (originalNote == null || !hasUnsavedChanges()) {
            finish();
            return;
        }
        if (discardDialog != null && discardDialog.isShowing()) {
            return;
        }
        discardDialog = new AlertDialog.Builder(this)
                .setTitle(R.string.discard_title)
                .setMessage(R.string.discard_message)
                .setNegativeButton(R.string.keep_editing, null)
                .setPositiveButton(R.string.discard, (dialog, which) -> finish())
                .show();
    }

    private void registerBackCallback() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            backCallback = this::requestLeave;
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                    OnBackInvokedDispatcher.PRIORITY_DEFAULT, backCallback);
        }
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            requestLeave();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    @SuppressWarnings("deprecation")
    @SuppressLint("GestureBackNavigation") // API 33+ 已在 registerBackCallback 中注册原生回调。
    public void onBackPressed() {
        requestLeave();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        if (originalNote != null) {
            // 旋转屏幕、系统回收后恢复页面时，保留尚未保存的输入。
            outState.putString(STATE_TITLE, titleInput.getText().toString());
            outState.putString(STATE_CONTENT, contentInput.getText().toString());
            outState.putString(STATE_DATE, selectedDate);
            outState.putString(STATE_ORIGINAL_DATE, originalNote.getDate());
        }
    }

    private void showMessage(int message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onDestroy() {
        if (discardDialog != null) {
            discardDialog.dismiss();
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && backCallback != null) {
            getOnBackInvokedDispatcher().unregisterOnBackInvokedCallback(backCallback);
        }
        if (database != null) {
            database.close();
        }
        super.onDestroy();
    }
}
