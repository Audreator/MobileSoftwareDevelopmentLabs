package com.example.android.notepad;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;

import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;

@RunWith(AndroidJUnit4.class)
public class NoteExporterTest {

    private static final String[] PROJECTION = new String[] {
            NotePad.Notes._ID,
            NotePad.Notes.COLUMN_NAME_TITLE,
            NotePad.Notes.COLUMN_NAME_NOTE,
            NotePad.Notes.COLUMN_NAME_CREATE_DATE,
            NotePad.Notes.COLUMN_NAME_MODIFICATION_DATE,
            NotePad.Notes.COLUMN_NAME_CATEGORY
    };

    private Context context;
    private ContentResolver resolver;

    @Before
    public void setUp() {
        context = ApplicationProvider.getApplicationContext();
        resolver = context.getContentResolver();
        resolver.delete(NotePad.Notes.CONTENT_URI, null, null);
    }

    private void insert(String title, String note, String category) {
        ContentValues values = new ContentValues();
        values.put(NotePad.Notes.COLUMN_NAME_TITLE, title);
        values.put(NotePad.Notes.COLUMN_NAME_NOTE, note);
        values.put(NotePad.Notes.COLUMN_NAME_CATEGORY, category);
        values.put(NotePad.Notes.COLUMN_NAME_CREATE_DATE, 1000L);
        values.put(NotePad.Notes.COLUMN_NAME_MODIFICATION_DATE, 2000L);
        resolver.insert(NotePad.Notes.CONTENT_URI, values);
    }

    @Test
    public void exportTextContainsAllNotesAndCanBeWritten() throws Exception {
        insert("会议记录", "讨论发布计划", "工作");
        insert("购物", "苹果", "生活");

        Cursor cursor = resolver.query(NotePad.Notes.CONTENT_URI, PROJECTION,
                null, null, NotePad.Notes.DEFAULT_SORT_ORDER);
        String text = NoteExporter.buildExportText(context, cursor);
        cursor.close();

        assertTrue(text.contains("共 2 条"));
        assertTrue(text.contains("会议记录"));
        assertTrue(text.contains("讨论发布计划"));
        assertTrue(text.contains("工作"));
        assertTrue(text.contains("购物"));
        assertTrue(text.contains("生活"));

        ByteArrayOutputStream output = new ByteArrayOutputStream();
        NoteExporter.write(output, text);
        assertEquals(text, new String(output.toByteArray(), StandardCharsets.UTF_8));
        assertTrue(NoteExporter.createFileName(context).endsWith(".txt"));
    }

    @Test
    public void escapeLikeHandlesWildcardCharacters() {
        assertEquals("50\\%\\_a\\\\b", NoteUtils.escapeLike("50%_a\\b"));
    }
}
