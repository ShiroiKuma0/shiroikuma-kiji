package ru.yanus171.feedexfork.sk;

import android.content.Context;
import android.util.AttributeSet;

import androidx.annotation.Keep;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatViewInflater;
import androidx.appcompat.widget.AppCompatButton;
import androidx.appcompat.widget.AppCompatCheckBox;
import androidx.appcompat.widget.AppCompatEditText;
import androidx.appcompat.widget.AppCompatRadioButton;
import androidx.appcompat.widget.AppCompatSeekBar;

/**
 * 白い熊: the theme's {@code viewInflaterClass}. Every Button, CheckBox, RadioButton, EditText and
 * SeekBar a layout inflates — in an activity, a fragment, a preference row or a stock dialog's
 * button bar — passes through here and is dressed by {@link SkWidgets}, so that screens nobody
 * remembered are covered too.
 */
@Keep
public class SkViewInflater extends AppCompatViewInflater {
    @NonNull @Override
    protected AppCompatButton createButton(Context context, AttributeSet attrs) {
        final AppCompatButton v = super.createButton(context, attrs);
        SkWidgets.style(v);
        return v;
    }

    @NonNull @Override
    protected AppCompatCheckBox createCheckBox(Context context, AttributeSet attrs) {
        final AppCompatCheckBox v = super.createCheckBox(context, attrs);
        SkWidgets.style(v);
        return v;
    }

    @NonNull @Override
    protected AppCompatRadioButton createRadioButton(Context context, AttributeSet attrs) {
        final AppCompatRadioButton v = super.createRadioButton(context, attrs);
        SkWidgets.style(v);
        return v;
    }

    @NonNull @Override
    protected AppCompatEditText createEditText(Context context, AttributeSet attrs) {
        final AppCompatEditText v = super.createEditText(context, attrs);
        SkWidgets.style(v);
        return v;
    }

    @NonNull @Override
    protected AppCompatSeekBar createSeekBar(Context context, AttributeSet attrs) {
        final AppCompatSeekBar v = super.createSeekBar(context, attrs);
        SkWidgets.style(v);
        return v;
    }
}
