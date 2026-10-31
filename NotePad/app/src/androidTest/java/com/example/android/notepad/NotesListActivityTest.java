package com.example.android.notepad;

import static androidx.test.espresso.Espresso.onData;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.Espresso.openActionBarOverflowOrOptionsMenu;
import static androidx.test.espresso.action.ViewActions.clearText;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.closeSoftKeyboard;
import static androidx.test.espresso.action.ViewActions.longClick;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.assertion.ViewAssertions.doesNotExist;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.instanceOf;
import static org.hamcrest.Matchers.is;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;

import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.uiautomator.By;
import androidx.test.uiautomator.UiDevice;
import androidx.test.uiautomator.UiObject2;
import androidx.test.uiautomator.Until;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.regex.Pattern;

@RunWith(AndroidJUnit4.class)
public class NotesListActivityTest {

    private static final long TIME_1 = 1793000000000L;
    private static final long TIME_2 = 1793003600000L;
    private static final long TIME_3 = 1793007200000L;

    private Context context;
    private ContentResolver resolver;
    private ActivityScenario<NotesList> scenario;

    @Before
    public void setUp() {
        context = ApplicationProvider.getApplicationContext();
        resolver = context.getContentResolver();
        resolver.delete(NotePad.Notes.CONTENT_URI, null, null);
        context.getSharedPreferences(context.getString(R.string.prefs_name), Context.MODE_PRIVATE)
                .edit().clear().commit();
    }

    @After
    public void tearDown() {
        if (scenario != null) {
            scenario.close();
        }
    }

    private Uri insertNote(String title, String note, String category, long modified) {
        ContentValues values = new ContentValues();
        values.put(NotePad.Notes.COLUMN_NAME_TITLE, title);
        values.put(NotePad.Notes.COLUMN_NAME_NOTE, note);
        values.put(NotePad.Notes.COLUMN_NAME_CATEGORY, category);
        values.put(NotePad.Notes.COLUMN_NAME_CREATE_DATE, modified - 1000L);
        values.put(NotePad.Notes.COLUMN_NAME_MODIFICATION_DATE, modified);
        Uri uri = resolver.insert(NotePad.Notes.CONTENT_URI, values);
        assertNotNull(uri);
        return uri;
    }

    private void seedThreeNotes() {
        insertNote("工作周报", "本周完成登录模块，准备会议材料", "工作", TIME_1);
        insertNote("购物清单", "牛奶 鸡蛋 面包", "生活", TIME_2);
        insertNote("读书笔记", "Android SQLite 数据库复习", "学习", TIME_3);
    }

    private void launch() {
        scenario = ActivityScenario.launch(NotesList.class);
    }

    private String firstTitle() {
        final String[] title = new String[1];
        scenario.onActivity(activity -> {
            Cursor cursor = (Cursor) activity.getListAdapter().getItem(0);
            title[0] = cursor == null ? null : cursor.getString(cursor.getColumnIndexOrThrow(
                    NotePad.Notes.COLUMN_NAME_TITLE));
        });
        return title[0];
    }

    @Test
    public void listShowsTitleSnippetCategoryAndFormattedTimestamp() {
        seedThreeNotes();
        launch();

        onView(allOf(withId(R.id.item_title), withText("工作周报")))
                .check(matches(isDisplayed()));
        onView(allOf(withId(R.id.item_snippet), withText("本周完成登录模块，准备会议材料")))
                .check(matches(isDisplayed()));
        onView(allOf(withId(R.id.item_category), withText("工作")))
                .check(matches(isDisplayed()));
        onView(allOf(withId(R.id.item_time), withText(NoteUtils.formatTimestamp(TIME_1))))
                .check(matches(isDisplayed()));
        onView(allOf(withId(R.id.item_time), withText(NoteUtils.formatTimestamp(TIME_2))))
                .check(matches(isDisplayed()));
        onView(allOf(withId(R.id.item_time), withText(NoteUtils.formatTimestamp(TIME_3))))
                .check(matches(isDisplayed()));

        assertEquals("读书笔记", firstTitle());
    }

    @Test
    public void searchByTitleAndContentAndEmptyState() {
        seedThreeNotes();
        launch();

        onView(withId(R.id.search_input)).perform(replaceText("购物"), closeSoftKeyboard());
        onView(allOf(withId(R.id.item_title), withText("购物清单")))
                .check(matches(isDisplayed()));
        onView(allOf(withId(R.id.item_title), withText("工作周报")))
                .check(doesNotExist());

        onView(withId(R.id.search_input)).perform(clearText(), replaceText("登录模块"),
                closeSoftKeyboard());
        onView(allOf(withId(R.id.item_title), withText("工作周报")))
                .check(matches(isDisplayed()));
        onView(allOf(withId(R.id.item_title), withText("购物清单")))
                .check(doesNotExist());

        onView(withId(R.id.search_input)).perform(clearText(), replaceText("不存在的关键字"),
                closeSoftKeyboard());
        onView(withText(R.string.empty_search)).check(matches(isDisplayed()));
    }

    @Test
    public void categoryFilterAndEditorCategoryWork() {
        seedThreeNotes();
        launch();

        onView(withId(R.id.category_filter)).perform(click());
        onData(allOf(is(instanceOf(String.class)), is("工作"))).perform(click());

        onView(allOf(withId(R.id.item_title), withText("工作周报")))
                .check(matches(isDisplayed()));
        onView(allOf(withId(R.id.item_title), withText("购物清单")))
                .check(doesNotExist());

        onView(allOf(withId(R.id.item_title), withText("工作周报"))).perform(click());
        onView(withId(R.id.editor_category)).perform(click());
        onData(allOf(is(instanceOf(String.class)), is("学习"))).perform(click());
        onView(withId(R.id.menu_save)).perform(click());

        Cursor cursor = resolver.query(NotePad.Notes.CONTENT_URI,
                new String[] {NotePad.Notes.COLUMN_NAME_CATEGORY},
                NotePad.Notes.COLUMN_NAME_TITLE + " = ?",
                new String[] {"工作周报"}, null);
        assertNotNull(cursor);
        assertEquals(1, cursor.getCount());
        cursor.moveToFirst();
        assertEquals("学习", cursor.getString(0));
        cursor.close();
    }

    @Test
    public void newNoteIsSavedAndCanBeDeleted() {
        launch();

        onView(withText(R.string.empty_notes)).check(matches(isDisplayed()));
        onView(withId(R.id.menu_add)).perform(click());
        onView(withId(R.id.note)).perform(replaceText("新的会议记录"), closeSoftKeyboard());
        onView(withId(R.id.menu_save)).perform(click());

        onView(allOf(withId(R.id.item_title), withText("新的会议记录")))
                .check(matches(isDisplayed()));
        onView(allOf(withId(R.id.item_category), withText("未分类")))
                .check(matches(isDisplayed()));

        onView(allOf(withId(R.id.item_title), withText("新的会议记录"))).perform(longClick());
        onView(withText(R.string.menu_delete)).perform(click());
        onView(allOf(withId(R.id.item_title), withText("新的会议记录")))
                .check(doesNotExist());
        onView(withText(R.string.empty_notes)).check(matches(isDisplayed()));
    }

    @Test
    public void searchAndCategorySurviveRecreation() {
        seedThreeNotes();
        launch();

        onView(withId(R.id.category_filter)).perform(click());
        onData(allOf(is(instanceOf(String.class)), is("工作"))).perform(click());
        onView(withId(R.id.search_input)).perform(replaceText("周报"), closeSoftKeyboard());
        onView(allOf(withId(R.id.item_title), withText("工作周报")))
                .check(matches(isDisplayed()));

        scenario.recreate();

        onView(withId(R.id.search_input)).check(matches(withText("周报")));
        onView(allOf(withId(R.id.item_title), withText("工作周报")))
                .check(matches(isDisplayed()));
        onView(allOf(withId(R.id.item_title), withText("购物清单")))
                .check(doesNotExist());
    }

    @Test
    public void longNoteTitleIsTruncatedToThirtyCharacters() {
        String content = "abcdefghijklmnopqrstuvwxyz0123456789ABCD";
        launch();

        onView(withId(R.id.menu_add)).perform(click());
        onView(withId(R.id.note)).perform(replaceText(content), closeSoftKeyboard());
        onView(withId(R.id.menu_save)).perform(click());

        Cursor cursor = resolver.query(NotePad.Notes.CONTENT_URI,
                new String[] {NotePad.Notes.COLUMN_NAME_TITLE, NotePad.Notes.COLUMN_NAME_NOTE},
                null, null, null);
        assertNotNull(cursor);
        assertEquals(1, cursor.getCount());
        cursor.moveToFirst();
        String title = cursor.getString(0);
        String note = cursor.getString(1);
        cursor.close();
        assertEquals(content.substring(0, 30), title);
        assertEquals(content, note);
    }

    @Test
    public void exportWritesBackupFileToDownloads() throws Exception {
        UiDevice device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation());
        device.executeShellCommand("find /sdcard/Download -maxdepth 1 -name 'notes_backup_*.txt' -delete");
        insertNote("ExportTitle", "export body", "工作", TIME_1);
        launch();

        openActionBarOverflowOrOptionsMenu(context);
        onView(withText(R.string.menu_export)).perform(click());

        assertTrue(device.wait(Until.hasObject(By.pkg("com.android.documentsui")), 10000));
        UiObject2 save = device.wait(Until.findObject(
                By.text(Pattern.compile("(?i)SAVE|保存"))), 10000);
        assertNotNull("文件选择器应提供保存按钮", save);
        save.click();

        assertTrue(device.wait(Until.hasObject(By.text("ExportTitle")), 10000));
        Thread.sleep(1000);

        String path = null;
        for (int i = 0; i < 20; i++) {
            String output = device.executeShellCommand("ls -t /sdcard/Download");
            if (output != null) {
                for (String line : output.split("\n")) {
                    if (line.startsWith("notes_backup_") && line.endsWith(".txt")) {
                        path = "/sdcard/Download/" + line.trim();
                        break;
                    }
                }
            }
            if (path != null) {
                break;
            }
            Thread.sleep(250);
        }
        assertNotNull("导出文件应存在", path);
        String content = device.executeShellCommand("cat " + path);
        assertTrue(content.contains("ExportTitle"));
        assertTrue(content.contains("export body"));
        device.executeShellCommand("rm -f " + path);
    }

    @Test
    public void sortByTitlePersistsAcrossRecreation() {
        insertNote("Beta", "b", "工作", TIME_1);
        insertNote("Alpha", "a", "工作", TIME_2);
        insertNote("Gamma", "c", "工作", TIME_3);
        launch();

        assertEquals("Gamma", firstTitle());

        openActionBarOverflowOrOptionsMenu(context);
        onView(withText(R.string.menu_sort)).perform(click());
        onView(withText(R.string.menu_sort_title)).perform(click());

        assertEquals("Alpha", firstTitle());
        assertEquals("title", context.getSharedPreferences(
                context.getString(R.string.prefs_name), Context.MODE_PRIVATE)
                .getString(context.getString(R.string.prefs_sort_key), null));

        scenario.close();
        scenario = ActivityScenario.launch(NotesList.class);
        assertEquals("Alpha", firstTitle());
    }
}
