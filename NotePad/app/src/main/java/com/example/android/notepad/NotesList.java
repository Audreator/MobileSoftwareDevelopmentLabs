package com.example.android.notepad;

import android.app.ActionBar;
import android.app.ListActivity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ComponentName;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.widget.CursorAdapter;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.Log;
import android.view.ContextMenu;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;

public class NotesList extends ListActivity {

    private static final String TAG = "NotesList";

    private static final String STATE_QUERY = "state_query";
    private static final String STATE_CATEGORY = "state_category";

    private static final String PREF_SORT_KEY = "sort_order";
    private static final String PREF_SORT_MODIFIED = "modified";
    private static final String PREF_SORT_TITLE = "title";

    private static final int REQUEST_EXPORT = 1001;

    private static final String[] PROJECTION = new String[] {
            NotePad.Notes._ID,
            NotePad.Notes.COLUMN_NAME_TITLE,
            NotePad.Notes.COLUMN_NAME_NOTE,
            NotePad.Notes.COLUMN_NAME_MODIFICATION_DATE,
            NotePad.Notes.COLUMN_NAME_CATEGORY,
            NotePad.Notes.COLUMN_NAME_CREATE_DATE
    };

    private static final int COLUMN_INDEX_TITLE = 1;

    private NotesCursorAdapter mAdapter;
    private Uri mContentUri;
    private String[] mCategoryFilters;
    private String mQuery = "";
    private String mCategoryFilter;
    private String mSortOrder = NotePad.Notes.DEFAULT_SORT_ORDER;
    private String mPendingExportText;
    private Spinner mCategorySpinner;
    private TextView mEmptyView;
    private EditText mSearchInput;
    private boolean mRestoringState;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setDefaultKeyMode(DEFAULT_KEYS_SHORTCUT);
        setContentView(R.layout.notes_list);

        Intent intent = getIntent();
        mContentUri = intent.getData() == null ? NotePad.Notes.CONTENT_URI : intent.getData();

        getListView().setOnCreateContextMenuListener(this);
        mEmptyView = (TextView) findViewById(android.R.id.empty);
        getListView().setEmptyView(mEmptyView);

        SharedPreferences preferences = getSharedPreferences(
                getString(R.string.prefs_name), MODE_PRIVATE);
        mSortOrder = PREF_SORT_TITLE.equals(preferences.getString(
                PREF_SORT_KEY, PREF_SORT_MODIFIED))
                ? NotePad.Notes.SORT_ORDER_TITLE : NotePad.Notes.DEFAULT_SORT_ORDER;

        mAdapter = new NotesCursorAdapter(this);
        setListAdapter(mAdapter);

        mCategoryFilters = buildCategoryFilters();
        mCategorySpinner = (Spinner) findViewById(R.id.category_filter);
        ArrayAdapter<String> categoryAdapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, mCategoryFilters);
        categoryAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        mCategorySpinner.setAdapter(categoryAdapter);

        int savedCategory = 0;
        if (savedInstanceState != null) {
            mQuery = savedInstanceState.getString(STATE_QUERY, "");
            savedCategory = savedInstanceState.getInt(STATE_CATEGORY, 0);
            if (savedCategory < 0 || savedCategory >= mCategoryFilters.length) {
                savedCategory = 0;
            }
        }
        mCategoryFilter = savedCategory == 0 ? null : mCategoryFilters[savedCategory];
        mRestoringState = true;
        mCategorySpinner.setSelection(savedCategory);
        mRestoringState = false;

        mCategorySpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (mRestoringState) {
                    return;
                }
                mCategoryFilter = position == 0 ? null : mCategoryFilters[position];
                reloadNotes();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        mSearchInput = (EditText) findViewById(R.id.search_input);
        if (!TextUtils.isEmpty(mQuery)) {
            mSearchInput.setText(mQuery);
            mSearchInput.setSelection(mQuery.length());
        }
        mSearchInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                mQuery = s.toString().trim();
                reloadNotes();
            }
        });
        mSearchInput.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                hideKeyboard();
                return true;
            }
            return false;
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        reloadNotes();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_QUERY, mQuery);
        outState.putInt(STATE_CATEGORY,
                mCategorySpinner == null ? 0 : mCategorySpinner.getSelectedItemPosition());
    }

    @Override
    protected void onDestroy() {
        if (mAdapter != null) {
            mAdapter.changeCursor(null);
        }
        super.onDestroy();
    }

    private String[] buildCategoryFilters() {
        String[] categories = getResources().getStringArray(R.array.note_categories);
        String[] filters = new String[categories.length + 1];
        filters[0] = getString(R.string.category_all);
        System.arraycopy(categories, 0, filters, 1, categories.length);
        return filters;
    }

    private void reloadNotes() {
        if (mAdapter == null) {
            return;
        }

        Cursor cursor = null;
        try {
            cursor = getContentResolver().query(
                    mContentUri,
                    PROJECTION,
                    buildSelection(),
                    buildSelectionArgs(),
                    mSortOrder);
        } catch (Exception e) {
            Log.e(TAG, "Unable to load notes", e);
        }

        mAdapter.changeCursor(cursor);
        updateSummary(cursor == null ? 0 : cursor.getCount());
    }

    private String buildSelection() {
        List<String> parts = new ArrayList<>();
        if (mCategoryFilter != null) {
            parts.add(NotePad.Notes.COLUMN_NAME_CATEGORY + " = ?");
        }
        if (!TextUtils.isEmpty(mQuery)) {
            parts.add("(" + NotePad.Notes.COLUMN_NAME_TITLE + " LIKE ? ESCAPE '\\'"
                    + " OR " + NotePad.Notes.COLUMN_NAME_NOTE + " LIKE ? ESCAPE '\\')");
        }
        return parts.isEmpty() ? null : TextUtils.join(" AND ", parts);
    }

    private String[] buildSelectionArgs() {
        List<String> args = new ArrayList<>();
        if (mCategoryFilter != null) {
            args.add(mCategoryFilter);
        }
        if (!TextUtils.isEmpty(mQuery)) {
            String pattern = "%" + NoteUtils.escapeLike(mQuery) + "%";
            args.add(pattern);
            args.add(pattern);
        }
        return args.isEmpty() ? null : args.toArray(new String[0]);
    }

    private boolean isFiltering() {
        return !TextUtils.isEmpty(mQuery) || mCategoryFilter != null;
    }

    private void updateSummary(int count) {
        if (mEmptyView != null) {
            mEmptyView.setText(isFiltering() ? R.string.empty_search : R.string.empty_notes);
        }
        ActionBar actionBar = getActionBar();
        if (actionBar != null) {
            actionBar.setSubtitle(getString(
                    isFiltering() ? R.string.notes_search_count : R.string.notes_count, count));
        }
    }

    private void hideKeyboard() {
        InputMethodManager manager = (InputMethodManager)
                getSystemService(Context.INPUT_METHOD_SERVICE);
        if (manager != null && mSearchInput != null) {
            manager.hideSoftInputFromWindow(mSearchInput.getWindowToken(), 0);
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        MenuInflater inflater = getMenuInflater();
        inflater.inflate(R.menu.list_options_menu, menu);

        Intent intent = new Intent(null, mContentUri);
        intent.addCategory(Intent.CATEGORY_ALTERNATIVE);
        menu.addIntentOptions(Menu.CATEGORY_ALTERNATIVE, 0, 0,
                new ComponentName(this, NotesList.class), null, intent, 0, null);

        return super.onCreateOptionsMenu(menu);
    }

    @Override
    public boolean onPrepareOptionsMenu(Menu menu) {
        super.onPrepareOptionsMenu(menu);

        ClipboardManager clipboard = (ClipboardManager)
                getSystemService(Context.CLIPBOARD_SERVICE);
        MenuItem pasteItem = menu.findItem(R.id.menu_paste);
        if (pasteItem != null) {
            pasteItem.setEnabled(clipboard != null && clipboard.hasPrimaryClip());
        }

        MenuItem sortItem = menu.findItem(R.id.menu_sort);
        if (sortItem != null && sortItem.hasSubMenu()) {
            boolean sortByTitle = NotePad.Notes.SORT_ORDER_TITLE.equals(mSortOrder);
            Menu sub = sortItem.getSubMenu();
            MenuItem modified = sub.findItem(R.id.menu_sort_modified);
            MenuItem title = sub.findItem(R.id.menu_sort_title);
            sub.setGroupCheckable(0, true, true);
            if (modified != null && title != null) {
                if (sortByTitle) {
                    title.setChecked(true);
                } else {
                    modified.setChecked(true);
                }
            }
        }

        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.menu_add) {
            startActivity(new Intent(Intent.ACTION_INSERT, mContentUri));
            return true;
        } else if (id == R.id.menu_paste) {
            startActivity(new Intent(Intent.ACTION_PASTE, mContentUri));
            return true;
        } else if (id == R.id.menu_export) {
            exportAllNotes();
            return true;
        } else if (id == R.id.menu_sort_modified) {
            saveSortOrder(PREF_SORT_MODIFIED);
            return true;
        } else if (id == R.id.menu_sort_title) {
            saveSortOrder(PREF_SORT_TITLE);
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void saveSortOrder(String value) {
        getSharedPreferences(getString(R.string.prefs_name), MODE_PRIVATE)
                .edit()
                .putString(PREF_SORT_KEY, value)
                .apply();
        mSortOrder = PREF_SORT_TITLE.equals(value)
                ? NotePad.Notes.SORT_ORDER_TITLE : NotePad.Notes.DEFAULT_SORT_ORDER;
        reloadNotes();
        invalidateOptionsMenu();
    }

    private Cursor queryAllNotes() {
        return getContentResolver().query(
                NotePad.Notes.CONTENT_URI, PROJECTION, null, null, mSortOrder);
    }

    private void exportAllNotes() {
        Cursor cursor = queryAllNotes();
        if (cursor == null || cursor.getCount() == 0) {
            if (cursor != null) {
                cursor.close();
            }
            Toast.makeText(this, R.string.export_empty, Toast.LENGTH_SHORT).show();
            return;
        }

        mPendingExportText = NoteExporter.buildExportText(this, cursor);
        cursor.close();

        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_TITLE, NoteExporter.createFileName(this));
        try {
            startActivityForResult(intent, REQUEST_EXPORT);
        } catch (Exception e) {
            Log.e(TAG, "No document provider available", e);
            mPendingExportText = null;
            Toast.makeText(this, R.string.export_failed, Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQUEST_EXPORT) {
            return;
        }
        if (resultCode != RESULT_OK || data == null || data.getData() == null) {
            mPendingExportText = null;
            return;
        }

        String content = mPendingExportText;
        if (content == null) {
            Cursor cursor = queryAllNotes();
            content = NoteExporter.buildExportText(this, cursor);
            if (cursor != null) {
                cursor.close();
            }
        }

        try (OutputStream outputStream = getContentResolver().openOutputStream(data.getData())) {
            if (outputStream == null) {
                throw new IllegalStateException("Unable to open export file");
            }
            NoteExporter.write(outputStream, content);
            Toast.makeText(this, R.string.export_success, Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Log.e(TAG, "Unable to export notes", e);
            Toast.makeText(this, R.string.export_failed, Toast.LENGTH_SHORT).show();
        } finally {
            mPendingExportText = null;
        }
    }

    @Override
    public void onCreateContextMenu(ContextMenu menu, View view, ContextMenu.ContextMenuInfo menuInfo) {
        AdapterView.AdapterContextMenuInfo info;
        try {
            info = (AdapterView.AdapterContextMenuInfo) menuInfo;
        } catch (ClassCastException e) {
            Log.e(TAG, "bad menuInfo", e);
            return;
        }

        Cursor cursor = mAdapter == null ? null : mAdapter.getCursor();
        if (cursor == null || !cursor.moveToPosition(info.position)) {
            return;
        }

        MenuInflater inflater = getMenuInflater();
        inflater.inflate(R.menu.list_context_menu, menu);

        String title = cursor.getString(COLUMN_INDEX_TITLE);
        menu.setHeaderTitle(TextUtils.isEmpty(title) ? getString(R.string.untitled) : title);

        Intent intent = new Intent(null, Uri.withAppendedPath(
                mContentUri, Integer.toString((int) info.id)));
        intent.addCategory(Intent.CATEGORY_ALTERNATIVE);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        menu.addIntentOptions(Menu.CATEGORY_ALTERNATIVE, 0, 0,
                new ComponentName(this, NotesList.class), null, intent, 0, null);
    }

    @Override
    public boolean onContextItemSelected(MenuItem item) {
        AdapterView.AdapterContextMenuInfo info;
        try {
            info = (AdapterView.AdapterContextMenuInfo) item.getMenuInfo();
        } catch (ClassCastException e) {
            Log.e(TAG, "bad menuInfo", e);
            return false;
        }

        Uri noteUri = ContentUris.withAppendedId(mContentUri, info.id);
        int id = item.getItemId();
        if (id == R.id.context_open) {
            startActivity(new Intent(Intent.ACTION_EDIT, noteUri));
            return true;
        } else if (id == R.id.context_copy) {
            ClipboardManager clipboard = (ClipboardManager)
                    getSystemService(Context.CLIPBOARD_SERVICE);
            clipboard.setPrimaryClip(ClipData.newUri(
                    getContentResolver(), "Note", noteUri));
            return true;
        } else if (id == R.id.context_delete) {
            getContentResolver().delete(noteUri, null, null);
            reloadNotes();
            Toast.makeText(this, R.string.menu_delete, Toast.LENGTH_SHORT).show();
            return true;
        }
        return super.onContextItemSelected(item);
    }

    @Override
    protected void onListItemClick(ListView l, View v, int position, long id) {
        Uri uri = ContentUris.withAppendedId(mContentUri, id);
        String action = getIntent().getAction();

        if (Intent.ACTION_PICK.equals(action) || Intent.ACTION_GET_CONTENT.equals(action)) {
            setResult(RESULT_OK, new Intent().setData(uri));
        } else {
            startActivity(new Intent(Intent.ACTION_EDIT, uri));
        }
    }

    private static final class NotesCursorAdapter extends CursorAdapter {

        private final android.view.LayoutInflater mInflater;
        private final Context mContext;

        NotesCursorAdapter(Context context) {
            super(context, null, 0);
            mContext = context;
            mInflater = android.view.LayoutInflater.from(context);
        }

        @Override
        public View newView(Context context, Cursor cursor, ViewGroup parent) {
            return mInflater.inflate(R.layout.noteslist_item, parent, false);
        }

        @Override
        public void bindView(View view, Context context, Cursor cursor) {
            TextView titleView = (TextView) view.findViewById(R.id.item_title);
            TextView snippetView = (TextView) view.findViewById(R.id.item_snippet);
            TextView categoryView = (TextView) view.findViewById(R.id.item_category);
            TextView timeView = (TextView) view.findViewById(R.id.item_time);

            String title = cursor.getString(
                    cursor.getColumnIndexOrThrow(NotePad.Notes.COLUMN_NAME_TITLE));
            if (TextUtils.isEmpty(title)) {
                title = mContext.getString(R.string.untitled);
            }
            titleView.setText(title);

            String snippet = NoteUtils.createSnippet(cursor.getString(
                    cursor.getColumnIndexOrThrow(NotePad.Notes.COLUMN_NAME_NOTE)));
            snippetView.setText(snippet);
            snippetView.setVisibility(TextUtils.isEmpty(snippet) ? View.GONE : View.VISIBLE);

            String category = NoteUtils.categoryOrDefault(mContext, cursor.getString(
                    cursor.getColumnIndexOrThrow(NotePad.Notes.COLUMN_NAME_CATEGORY)));
            categoryView.setText(category);
            categoryView.setBackground(NoteUtils.createCategoryDrawable(mContext, category));

            long modified = cursor.getLong(cursor.getColumnIndexOrThrow(
                    NotePad.Notes.COLUMN_NAME_MODIFICATION_DATE));
            timeView.setText(NoteUtils.formatTimestamp(modified));
        }
    }
}
