package com.example.android.notepad;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public final class NoteUtils {

    private static final String TIMESTAMP_PATTERN = "yyyy-MM-dd HH:mm";
    private static final String FULL_TIMESTAMP_PATTERN = "yyyy-MM-dd HH:mm:ss";

    private NoteUtils() {
    }

    public static String formatTimestamp(long millis) {
        return format(millis, TIMESTAMP_PATTERN);
    }

    public static String formatFullTimestamp(long millis) {
        return format(millis, FULL_TIMESTAMP_PATTERN);
    }

    private static String format(long millis, String pattern) {
        return new SimpleDateFormat(pattern, Locale.getDefault()).format(new Date(millis));
    }

    public static String categoryOrDefault(Context context, String category) {
        return TextUtils.isEmpty(category)
                ? context.getString(R.string.category_default) : category;
    }

    public static GradientDrawable createCategoryDrawable(Context context, String category) {
        int color = context.getColor(R.color.category_default);
        if (context.getString(R.string.category_work).equals(category)) {
            color = context.getColor(R.color.category_work);
        } else if (context.getString(R.string.category_study).equals(category)) {
            color = context.getColor(R.color.category_study);
        } else if (context.getString(R.string.category_life).equals(category)) {
            color = context.getColor(R.color.category_life);
        } else if (context.getString(R.string.category_idea).equals(category)) {
            color = context.getColor(R.color.category_idea);
        }

        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.RECTANGLE);
        drawable.setColor(color);
        drawable.setCornerRadius(20f * context.getResources().getDisplayMetrics().density);
        return drawable;
    }

    public static String createSnippet(String note) {
        if (TextUtils.isEmpty(note)) {
            return "";
        }
        String snippet = note.trim().replace('\n', ' ').replace('\r', ' ');
        return snippet.length() > 80 ? snippet.substring(0, 80) : snippet;
    }

    public static String escapeLike(String value) {
        return value.replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
    }
}
