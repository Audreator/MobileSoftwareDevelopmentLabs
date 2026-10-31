package com.example.android.notepad;

import android.content.Context;
import android.database.Cursor;

import java.io.IOException;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public final class NoteExporter {

    private NoteExporter() {
    }

    public static String buildExportText(Context context, Cursor cursor) {
        StringBuilder builder = new StringBuilder();
        builder.append("记事本笔记导出\n");
        builder.append("导出时间：")
                .append(NoteUtils.formatFullTimestamp(System.currentTimeMillis()))
                .append('\n');
        builder.append("共 ")
                .append(cursor == null ? 0 : cursor.getCount())
                .append(" 条\n\n");

        if (cursor != null) {
            int titleIndex = cursor.getColumnIndexOrThrow(NotePad.Notes.COLUMN_NAME_TITLE);
            int noteIndex = cursor.getColumnIndexOrThrow(NotePad.Notes.COLUMN_NAME_NOTE);
            int categoryIndex = cursor.getColumnIndexOrThrow(NotePad.Notes.COLUMN_NAME_CATEGORY);
            int createdIndex = cursor.getColumnIndex(NotePad.Notes.COLUMN_NAME_CREATE_DATE);
            int modifiedIndex = cursor.getColumnIndexOrThrow(
                    NotePad.Notes.COLUMN_NAME_MODIFICATION_DATE);

            while (cursor.moveToNext()) {
                String title = cursor.getString(titleIndex);
                if (title == null || title.trim().isEmpty()) {
                    title = context.getString(R.string.untitled);
                }
                String note = cursor.getString(noteIndex);
                String category = NoteUtils.categoryOrDefault(context,
                        cursor.getString(categoryIndex));

                builder.append("标题：").append(title).append('\n');
                builder.append("分类：").append(category).append('\n');
                builder.append("创建时间：")
                        .append(createdIndex < 0 ? "未知"
                                : NoteUtils.formatFullTimestamp(cursor.getLong(createdIndex)))
                        .append('\n');
                builder.append("修改时间：")
                        .append(NoteUtils.formatFullTimestamp(cursor.getLong(modifiedIndex)))
                        .append('\n');
                builder.append("内容：\n").append(note == null ? "" : note).append('\n');
                builder.append("----------------------------------------\n\n");
            }
        }

        return builder.toString();
    }

    public static void write(OutputStream outputStream, String content) throws IOException {
        outputStream.write(content.getBytes("UTF-8"));
        outputStream.flush();
    }

    public static String createFileName(Context context) {
        String stamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
        return context.getString(R.string.export_file_prefix) + stamp + ".txt";
    }
}
