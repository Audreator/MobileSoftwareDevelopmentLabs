package com.example.android.notepad;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;

import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class NotePadProviderTest {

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

    private Uri insertNote(String title, String note, String category, long created, long modified) {
        ContentValues values = new ContentValues();
        values.put(NotePad.Notes.COLUMN_NAME_TITLE, title);
        values.put(NotePad.Notes.COLUMN_NAME_NOTE, note);
        values.put(NotePad.Notes.COLUMN_NAME_CREATE_DATE, created);
        values.put(NotePad.Notes.COLUMN_NAME_MODIFICATION_DATE, modified);
        if (category != null) {
            values.put(NotePad.Notes.COLUMN_NAME_CATEGORY, category);
        }
        Uri uri = resolver.insert(NotePad.Notes.CONTENT_URI, values);
        assertNotNull(uri);
        return uri;
    }

    @Test
    public void insertWithoutCategoryUsesDefaultCategory() {
        insertNote("标题", "内容", null, 1000L, 2000L);

        Cursor cursor = resolver.query(NotePad.Notes.CONTENT_URI, PROJECTION,
                null, null, null);
        assertNotNull(cursor);
        assertEquals(1, cursor.getCount());
        assertTrue(cursor.moveToFirst());
        assertEquals(NotePad.Notes.DEFAULT_CATEGORY, cursor.getString(
                cursor.getColumnIndexOrThrow(NotePad.Notes.COLUMN_NAME_CATEGORY)));
        cursor.close();
    }

    @Test
    public void queryByTitleOrContentFindsExpectedNotes() {
        insertNote("项目会议", "讨论下周计划", "工作", 1000L, 3000L);
        insertNote("购物清单", "牛奶和鸡蛋", "生活", 1000L, 2000L);
        insertNote("读书笔记", "整理会议要点", "学习", 1000L, 1000L);

        String selection = "(" + NotePad.Notes.COLUMN_NAME_TITLE
                + " LIKE ? ESCAPE '\\' OR " + NotePad.Notes.COLUMN_NAME_NOTE
                + " LIKE ? ESCAPE '\\')";
        String[] args = new String[] {"%会议%", "%会议%"};

        Cursor cursor = resolver.query(NotePad.Notes.CONTENT_URI, PROJECTION,
                selection, args, NotePad.Notes.DEFAULT_SORT_ORDER);
        assertNotNull(cursor);
        assertEquals(2, cursor.getCount());

        boolean foundTitleMatch = false;
        boolean foundContentMatch = false;
        while (cursor.moveToNext()) {
            String title = cursor.getString(cursor.getColumnIndexOrThrow(
                    NotePad.Notes.COLUMN_NAME_TITLE));
            if ("项目会议".equals(title)) {
                foundTitleMatch = true;
            }
            if ("读书笔记".equals(title)) {
                foundContentMatch = true;
            }
        }
        cursor.close();
        assertTrue("应能按标题查询", foundTitleMatch);
        assertTrue("应能按内容查询", foundContentMatch);
    }

    @Test
    public void categoryFilterAndSortingWork() {
        insertNote("Beta", "b", "学习", 1000L, 3000L);
        insertNote("Alpha", "a", "工作", 1000L, 2000L);
        insertNote("Gamma", "c", "工作", 1000L, 1000L);

        Cursor categoryCursor = resolver.query(NotePad.Notes.CONTENT_URI, PROJECTION,
                NotePad.Notes.COLUMN_NAME_CATEGORY + " = ?",
                new String[] {"工作"}, NotePad.Notes.DEFAULT_SORT_ORDER);
        assertNotNull(categoryCursor);
        assertEquals(2, categoryCursor.getCount());
        categoryCursor.close();

        Cursor sortedCursor = resolver.query(NotePad.Notes.CONTENT_URI, PROJECTION,
                null, null, NotePad.Notes.SORT_ORDER_TITLE);
        assertNotNull(sortedCursor);
        assertTrue(sortedCursor.moveToFirst());
        assertEquals("Alpha", sortedCursor.getString(sortedCursor.getColumnIndexOrThrow(
                NotePad.Notes.COLUMN_NAME_TITLE)));
        assertTrue(sortedCursor.moveToNext());
        assertEquals("Beta", sortedCursor.getString(sortedCursor.getColumnIndexOrThrow(
                NotePad.Notes.COLUMN_NAME_TITLE)));
        assertTrue(sortedCursor.moveToNext());
        assertEquals("Gamma", sortedCursor.getString(sortedCursor.getColumnIndexOrThrow(
                NotePad.Notes.COLUMN_NAME_TITLE)));
        sortedCursor.close();
    }

    @Test
    public void updateAndDeleteNoteWork() {
        Uri uri = insertNote("待修改", "旧内容", "未分类", 1000L, 2000L);

        ContentValues values = new ContentValues();
        values.put(NotePad.Notes.COLUMN_NAME_TITLE, "已修改");
        values.put(NotePad.Notes.COLUMN_NAME_NOTE, "新内容");
        values.put(NotePad.Notes.COLUMN_NAME_CATEGORY, "工作");
        values.put(NotePad.Notes.COLUMN_NAME_MODIFICATION_DATE, 3000L);
        assertEquals(1, resolver.update(uri, values, null, null));

        Cursor cursor = resolver.query(uri, PROJECTION, null, null, null);
        assertNotNull(cursor);
        assertTrue(cursor.moveToFirst());
        assertEquals("已修改", cursor.getString(cursor.getColumnIndexOrThrow(
                NotePad.Notes.COLUMN_NAME_TITLE)));
        assertEquals("新内容", cursor.getString(cursor.getColumnIndexOrThrow(
                NotePad.Notes.COLUMN_NAME_NOTE)));
        assertEquals("工作", cursor.getString(cursor.getColumnIndexOrThrow(
                NotePad.Notes.COLUMN_NAME_CATEGORY)));
        assertEquals(3000L, cursor.getLong(cursor.getColumnIndexOrThrow(
                NotePad.Notes.COLUMN_NAME_MODIFICATION_DATE)));
        cursor.close();

        assertEquals(1, resolver.delete(uri, null, null));
        Cursor emptyCursor = resolver.query(NotePad.Notes.CONTENT_URI, PROJECTION,
                null, null, null);
        assertNotNull(emptyCursor);
        assertEquals(0, emptyCursor.getCount());
        emptyCursor.close();
    }
}
