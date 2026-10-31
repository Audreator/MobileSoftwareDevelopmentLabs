package com.example.android.notepad;

import android.app.ActionBar;
import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ComponentName;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.util.Log;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;

public class NoteEditor extends Activity {
    private static final String TAG = "NoteEditor";

    private static final String[] PROJECTION = new String[] {
            NotePad.Notes._ID,
            NotePad.Notes.COLUMN_NAME_TITLE,
            NotePad.Notes.COLUMN_NAME_NOTE,
            NotePad.Notes.COLUMN_NAME_CATEGORY,
            NotePad.Notes.COLUMN_NAME_MODIFICATION_DATE
    };

    private static final String ORIGINAL_CONTENT = "origContent";

    private static final int STATE_EDIT = 0;
    private static final int STATE_INSERT = 1;

    private int mState;
    private Uri mUri;
    private Cursor mCursor;
    private EditText mText;
    private Spinner mCategorySpinner;
    private TextView mModifiedView;
    private String mOriginalContent;
    private String mCurrentCategory;
    private String[] mCategories;
    private long mModified;
    private boolean mLoadingCategory;
    private boolean mPendingPaste;

    public static class LinedEditText extends EditText {
        private final Rect mRect = new Rect();
        private final Paint mPaint = new Paint();

        public LinedEditText(Context context, AttributeSet attrs) {
            super(context, attrs);
            mPaint.setStyle(Paint.Style.STROKE);
            mPaint.setColor(context.getColor(R.color.divider));
        }

        @Override
        protected void onDraw(Canvas canvas) {
            int count = getLineCount();
            Rect rect = mRect;
            Paint paint = mPaint;

            for (int i = 0; i < count; i++) {
                int baseline = getLineBounds(i, rect);
                canvas.drawLine(rect.left, baseline + 1, rect.right, baseline + 1, paint);
            }

            super.onDraw(canvas);
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        final Intent intent = getIntent();
        final String action = intent.getAction();

        if (Intent.ACTION_EDIT.equals(action)) {
            mState = STATE_EDIT;
            mUri = intent.getData();
        } else if (Intent.ACTION_INSERT.equals(action) || Intent.ACTION_PASTE.equals(action)) {
            mState = STATE_INSERT;
            mUri = getContentResolver().insert(intent.getData(), null);

            if (mUri == null) {
                Log.e(TAG, "Failed to insert new note into " + intent.getData());
                finish();
                return;
            }

            setResult(RESULT_OK, new Intent().setAction(mUri.toString()));
            mPendingPaste = Intent.ACTION_PASTE.equals(action);
        } else {
            Log.e(TAG, "Unknown action, exiting");
            finish();
            return;
        }

        setContentView(R.layout.note_editor);

        mText = (EditText) findViewById(R.id.note);
        mCategorySpinner = (Spinner) findViewById(R.id.editor_category);
        mModifiedView = (TextView) findViewById(R.id.editor_modified);

        mCategories = getResources().getStringArray(R.array.note_categories);
        ArrayAdapter<String> categoryAdapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, mCategories);
        categoryAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        mCategorySpinner.setAdapter(categoryAdapter);
        mCategorySpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (mLoadingCategory || mCursor == null) {
                    return;
                }
                String selected = mCategories[position];
                if (!TextUtils.equals(selected, mCurrentCategory)) {
                    updateCategory(selected);
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        if (savedInstanceState != null) {
            mOriginalContent = savedInstanceState.getString(ORIGINAL_CONTENT);
        }

        loadNote();

        if (mPendingPaste) {
            performPaste();
            mState = STATE_EDIT;
            mPendingPaste = false;
        }
    }

    private void loadNote() {
        if (mCursor != null) {
            mCursor.close();
        }

        mCursor = getContentResolver().query(
                mUri, PROJECTION, null, null, null);
        if (mCursor == null || !mCursor.moveToFirst()) {
            setTitle(getText(R.string.error_title));
            mText.setText(getText(R.string.error_message));
            return;
        }

        String title = mCursor.getString(mCursor.getColumnIndexOrThrow(
                NotePad.Notes.COLUMN_NAME_TITLE));
        String note = mCursor.getString(mCursor.getColumnIndexOrThrow(
                NotePad.Notes.COLUMN_NAME_NOTE));
        String category = NoteUtils.categoryOrDefault(this, mCursor.getString(
                mCursor.getColumnIndexOrThrow(NotePad.Notes.COLUMN_NAME_CATEGORY)));
        mModified = mCursor.getLong(mCursor.getColumnIndexOrThrow(
                NotePad.Notes.COLUMN_NAME_MODIFICATION_DATE));

        mText.setTextKeepState(note);
        if (mOriginalContent == null) {
            mOriginalContent = note;
        }

        mCurrentCategory = category;
        mLoadingCategory = true;
        mCategorySpinner.setSelection(indexOfCategory(category), false);
        mLoadingCategory = false;

        updateModifiedView();
        updateTitle(title);
    }

    private int indexOfCategory(String category) {
        for (int i = 0; i < mCategories.length; i++) {
            if (mCategories[i].equals(category)) {
                return i;
            }
        }
        return 0;
    }

    private void updateTitle(String title) {
        ActionBar actionBar = getActionBar();
        if (actionBar == null) {
            return;
        }
        if (mState == STATE_INSERT) {
            actionBar.setTitle(R.string.editor_title_new);
        } else if (TextUtils.isEmpty(title)) {
            actionBar.setTitle(R.string.editor_title_edit);
        } else {
            actionBar.setTitle(title);
        }
    }

    private void updateModifiedView() {
        if (mModifiedView == null || mModified <= 0) {
            return;
        }
        mModifiedView.setText(getString(
                R.string.editor_modified, NoteUtils.formatTimestamp(mModified)));
    }

    private void updateCategory(String category) {
        long now = System.currentTimeMillis();
        ContentValues values = new ContentValues();
        values.put(NotePad.Notes.COLUMN_NAME_CATEGORY, category);
        values.put(NotePad.Notes.COLUMN_NAME_MODIFICATION_DATE, now);
        getContentResolver().update(mUri, values, null, null);
        mCurrentCategory = category;
        mModified = now;
        updateModifiedView();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (mText != null && mUri != null) {
            loadNote();
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(ORIGINAL_CONTENT, mOriginalContent);
    }

    @Override
    protected void onPause() {
        super.onPause();

        if (mCursor == null || mText == null) {
            return;
        }

        String text = mText.getText().toString();
        if (isFinishing() && text.length() == 0) {
            setResult(RESULT_CANCELED);
            deleteNote();
        } else if (mState == STATE_EDIT) {
            updateNote(text, null);
        } else if (mState == STATE_INSERT) {
            updateNote(text, null);
            mState = STATE_EDIT;
        }
    }

    @Override
    protected void onDestroy() {
        if (mCursor != null) {
            mCursor.close();
            mCursor = null;
        }
        super.onDestroy();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        MenuInflater inflater = getMenuInflater();
        inflater.inflate(R.menu.editor_options_menu, menu);

        if (mState == STATE_EDIT) {
            Intent intent = new Intent(null, mUri);
            intent.addCategory(Intent.CATEGORY_ALTERNATIVE);
            menu.addIntentOptions(Menu.CATEGORY_ALTERNATIVE, 0, 0,
                    new ComponentName(this, NoteEditor.class), null, intent, 0, null);
        }

        return super.onCreateOptionsMenu(menu);
    }

    @Override
    public boolean onPrepareOptionsMenu(Menu menu) {
        MenuItem revert = menu.findItem(R.id.menu_revert);
        if (revert != null) {
            boolean changed = false;
            if (mCursor != null && mText != null && mCursor.moveToFirst()) {
                String savedNote = mCursor.getString(mCursor.getColumnIndexOrThrow(
                        NotePad.Notes.COLUMN_NAME_NOTE));
                changed = !TextUtils.equals(savedNote, mText.getText().toString());
            }
            revert.setVisible(changed);
        }
        return super.onPrepareOptionsMenu(menu);
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.menu_save) {
            updateNote(mText.getText().toString(), null);
            finish();
        } else if (id == R.id.menu_delete) {
            deleteNote();
            finish();
        } else if (id == R.id.menu_revert) {
            cancelNote();
        }
        return super.onOptionsItemSelected(item);
    }

    private void performPaste() {
        ClipboardManager clipboard = (ClipboardManager)
                getSystemService(Context.CLIPBOARD_SERVICE);
        ContentResolver resolver = getContentResolver();

        ClipData clip = clipboard.getPrimaryClip();
        if (clip == null) {
            return;
        }

        String text = null;
        String title = null;
        ClipData.Item item = clip.getItemAt(0);
        Uri uri = item.getUri();

        if (uri != null && NotePad.Notes.CONTENT_ITEM_TYPE.equals(resolver.getType(uri))) {
            Cursor orig = resolver.query(uri, PROJECTION, null, null, null);
            if (orig != null) {
                if (orig.moveToFirst()) {
                    text = orig.getString(orig.getColumnIndexOrThrow(
                            NotePad.Notes.COLUMN_NAME_NOTE));
                    title = orig.getString(orig.getColumnIndexOrThrow(
                            NotePad.Notes.COLUMN_NAME_TITLE));
                }
                orig.close();
            }
        }

        if (text == null) {
            text = item.coerceToText(this).toString();
        }

        mText.setText(text);
        mText.setSelection(text.length());
        updateNote(text, title);
    }

    private void updateNote(String text, String title) {
        ContentValues values = new ContentValues();
        long now = System.currentTimeMillis();
        values.put(NotePad.Notes.COLUMN_NAME_MODIFICATION_DATE, now);

        if (mState == STATE_INSERT) {
            if (title == null) {
                int length = text.length();
                title = text.substring(0, Math.min(30, length));
                if (length > 30) {
                    int lastSpace = title.lastIndexOf(' ');
                    if (lastSpace > 0) {
                        title = title.substring(0, lastSpace);
                    }
                }
            }
            if (title.trim().isEmpty()) {
                title = getString(R.string.untitled);
            }
            values.put(NotePad.Notes.COLUMN_NAME_TITLE, title);
        } else if (title != null) {
            values.put(NotePad.Notes.COLUMN_NAME_TITLE, title);
        }

        values.put(NotePad.Notes.COLUMN_NAME_NOTE, text);
        getContentResolver().update(mUri, values, null, null);
        mModified = now;
        updateModifiedView();
    }

    private void cancelNote() {
        if (mCursor != null) {
            if (mState == STATE_EDIT) {
                mCursor.close();
                mCursor = null;
                ContentValues values = new ContentValues();
                values.put(NotePad.Notes.COLUMN_NAME_NOTE, mOriginalContent);
                values.put(NotePad.Notes.COLUMN_NAME_MODIFICATION_DATE,
                        System.currentTimeMillis());
                getContentResolver().update(mUri, values, null, null);
            } else if (mState == STATE_INSERT) {
                deleteNote();
            }
        }
        setResult(RESULT_CANCELED);
        finish();
    }

    private void deleteNote() {
        if (mCursor != null) {
            mCursor.close();
            mCursor = null;
        }
        getContentResolver().delete(mUri, null, null);
        if (mText != null) {
            mText.setText("");
        }
    }
}
