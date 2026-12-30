package com.example.personalmemo;

import android.app.Activity;
import android.content.Intent;
import android.database.sqlite.SQLiteException;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.ListView;
import android.widget.TextView;

import com.example.personalmemo.data.Note;
import com.example.personalmemo.data.NoteDatabaseHelper;

import java.util.List;

/** 主页面：查询全部记录，点击记录进入编辑页。 */
public final class MainActivity extends Activity {
    private NoteDatabaseHelper database;
    private NoteAdapter adapter;
    private ListView noteList;
    private TextView summary;
    private TextView emptyMessage;
    private View emptyContainer;
    private Button retryButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!LoginSession.isSignedIn()) {
            LoginSession.signOut(this);
            return;
        }
        setContentView(R.layout.activity_main);
        setTitle(R.string.main_title);
        database = new NoteDatabaseHelper(this);
        adapter = new NoteAdapter(this);
        noteList = findViewById(R.id.note_list);
        summary = findViewById(R.id.summary);
        emptyMessage = findViewById(R.id.empty_message);
        emptyContainer = findViewById(R.id.empty_container);
        retryButton = findViewById(R.id.retry_button);
        noteList.setAdapter(adapter);

        noteList.setOnItemClickListener((parent, view, position, id) -> {
            Note note = adapter.getItem(position);
            if (note != null) {
                openEditor(note.getId());
            }
        });
        findViewById(R.id.add_button).setOnClickListener(view -> openEditor(Note.NEW_NOTE_ID));
        retryButton.setOnClickListener(view -> loadNotes());
    }

    @Override
    protected void onResume() {
        super.onResume();
        // 从编辑页面返回时重新查询，确保新增、修改和删除立即反映到列表。
        if (database != null && LoginSession.isSignedIn()) {
            loadNotes();
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        if (!LoginSession.isSignedIn()) {
            return false;
        }
        menu.add(R.string.logout).setOnMenuItemClickListener(item -> {
            LoginSession.signOut(this);
            return true;
        }).setShowAsAction(MenuItem.SHOW_AS_ACTION_IF_ROOM);
        return true;
    }

    private void openEditor(long noteId) {
        Intent intent = new Intent(this, EditNoteActivity.class);
        if (noteId != Note.NEW_NOTE_ID) {
            intent.putExtra(EditNoteActivity.EXTRA_NOTE_ID, noteId);
        }
        startActivity(intent);
    }

    private void loadNotes() {
        try {
            List<Note> notes = database.getAllNotes();
            adapter.setNotifyOnChange(false);
            adapter.clear();
            adapter.addAll(notes);
            adapter.notifyDataSetChanged();
            summary.setText(getString(R.string.list_summary, notes.size()));
            boolean empty = notes.isEmpty();
            noteList.setVisibility(empty ? View.GONE : View.VISIBLE);
            emptyContainer.setVisibility(empty ? View.VISIBLE : View.GONE);
            emptyMessage.setText(R.string.empty_notes);
            retryButton.setVisibility(View.GONE);
        } catch (SQLiteException exception) {
            // 读取失败与“没有记录”分别提示，避免把故障误认为数据已丢失。
            noteList.setVisibility(View.GONE);
            summary.setText(R.string.error_load);
            emptyContainer.setVisibility(View.VISIBLE);
            emptyMessage.setText(R.string.error_load);
            retryButton.setVisibility(View.VISIBLE);
        }
    }

    @Override
    protected void onDestroy() {
        if (database != null) {
            database.close();
        }
        super.onDestroy();
    }
}
