package com.example.personalmemo;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import com.example.personalmemo.data.Note;

import java.util.ArrayList;

/** 把每条备忘录的标题、日期和内容摘要显示到列表中。 */
public final class NoteAdapter extends ArrayAdapter<Note> {
    public NoteAdapter(Context context) {
        super(context, 0, new ArrayList<>());
    }

    // 当 ListView 需要显示某个列表项时，就会调用这个方法
    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        View row = convertView;
        if (row == null) {
            row = LayoutInflater.from(getContext()).inflate(R.layout.item_note, parent, false);
        }
        Note note = getItem(position);
        TextView title = row.findViewById(R.id.note_title);
        TextView date = row.findViewById(R.id.note_date);
        TextView preview = row.findViewById(R.id.note_preview);
        title.setText(note.getTitle());
        date.setText(note.getDate());
        preview.setText(note.getContent().isEmpty()
                ? getContext().getString(R.string.no_content)
                : note.getContent().replace('\n', ' '));
        return row;
    }
}
