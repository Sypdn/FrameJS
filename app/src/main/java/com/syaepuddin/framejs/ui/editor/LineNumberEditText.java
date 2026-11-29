package com.syaepuddin.framejs.ui.editor;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.text.Editable;

import android.text.TextWatcher;
import android.text.style.ForegroundColorSpan;
import android.util.AttributeSet;
import androidx.appcompat.widget.AppCompatEditText;
import java.util.Stack;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Custom EditText untuk editor kode JS dengan nomor baris, syntax highlighting, dan undo/redo.
 */
public class LineNumberEditText extends AppCompatEditText {

    private final Paint linePaint;
    private final Rect rect;

    private boolean isHighlighting = false;
    private boolean isUndoRedoOperation = false;

    private final Stack<String> undoStack = new Stack<>();
    private final Stack<String> redoStack = new Stack<>();

    private static final Pattern KEYWORD_PATTERN = Pattern.compile(
            "\\b(const|let|var|function|return|if|else|for|while|do|switch|case|break|continue|new|try|catch|finally|throw|class|import|export|default|null|true|false|undefined)\\b"
    );
    private static final Pattern STRING_PATTERN = Pattern.compile(
            "(['\"])(?:(?=(\\\\?))\\2.)*?\\1|`[\\s\\S]*?`"
    );
    private static final Pattern NUMBER_PATTERN = Pattern.compile(
            "\\b\\d+(\\.\\d+)?\\b"
    );
    private static final Pattern COMMENT_PATTERN = Pattern.compile(
            "//.*|/\\*[\\s\\S]*?\\*/"
    );

    public LineNumberEditText(Context context) {
        this(context, null);
    }

    public LineNumberEditText(Context context, AttributeSet attrs) {
        super(context, attrs);
        rect = new Rect();
        linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        linePaint.setStyle(Paint.Style.FILL);
        linePaint.setColor(Color.parseColor("#64748B"));
        linePaint.setTextSize(getTextSize() * 0.85f);
        linePaint.setTypeface(Typeface.MONOSPACE);

        setTypeface(Typeface.MONOSPACE);
        setBackgroundColor(Color.TRANSPARENT);
        setTextColor(Color.parseColor("#E2E8F0"));

        initTextWatcher();
    }

    private void initTextWatcher() {
        addTextChangedListener(new TextWatcher() {
            private String beforeText = "";

            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                if (!isUndoRedoOperation) {
                    beforeText = s.toString();
                }
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                if (isUndoRedoOperation || isHighlighting) return;

                if (!beforeText.equals(s.toString())) {
                    undoStack.push(beforeText);
                    redoStack.clear();
                }

                highlightSyntax(s);
            }
        });
    }

    private void highlightSyntax(Editable editable) {
        isHighlighting = true;

        // Reset existing spans
        ForegroundColorSpan[] spans = editable.getSpans(0, editable.length(), ForegroundColorSpan.class);
        for (ForegroundColorSpan span : spans) {
            editable.removeSpan(span);
        }

        String code = editable.toString();

        // 1. Highlight Numbers
        Matcher numMatcher = NUMBER_PATTERN.matcher(code);
        while (numMatcher.find()) {
            editable.setSpan(new ForegroundColorSpan(Color.parseColor("#F59E0B")),
                    numMatcher.start(), numMatcher.end(), Editable.SPAN_EXCLUSIVE_EXCLUSIVE);
        }

        // 2. Highlight Keywords
        Matcher kwMatcher = KEYWORD_PATTERN.matcher(code);
        while (kwMatcher.find()) {
            editable.setSpan(new ForegroundColorSpan(Color.parseColor("#F43F5E")),
                    kwMatcher.start(), kwMatcher.end(), Editable.SPAN_EXCLUSIVE_EXCLUSIVE);
        }

        // 3. Highlight Strings
        Matcher strMatcher = STRING_PATTERN.matcher(code);
        while (strMatcher.find()) {
            editable.setSpan(new ForegroundColorSpan(Color.parseColor("#10B981")),
                    strMatcher.start(), strMatcher.end(), Editable.SPAN_EXCLUSIVE_EXCLUSIVE);
        }

        // 4. Highlight Comments
        Matcher commentMatcher = COMMENT_PATTERN.matcher(code);
        while (commentMatcher.find()) {
            editable.setSpan(new ForegroundColorSpan(Color.parseColor("#64748B")),
                    commentMatcher.start(), commentMatcher.end(), Editable.SPAN_EXCLUSIVE_EXCLUSIVE);
        }

        isHighlighting = false;
    }

    public boolean canUndo() {
        return !undoStack.isEmpty();
    }

    public boolean canRedo() {
        return !redoStack.isEmpty();
    }

    public void undo() {
        if (canUndo()) {
            isUndoRedoOperation = true;
            String current = getText() != null ? getText().toString() : "";
            redoStack.push(current);
            String previous = undoStack.pop();
            setText(previous);
            setSelection(getText() != null ? getText().length() : 0);
            isUndoRedoOperation = false;
        }
    }

    public void redo() {
        if (canRedo()) {
            isUndoRedoOperation = true;
            String current = getText() != null ? getText().toString() : "";
            undoStack.push(current);
            String next = redoStack.pop();
            setText(next);
            setSelection(getText() != null ? getText().length() : 0);
            isUndoRedoOperation = false;
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int lineCount = getLineCount();
        int digits = String.valueOf(lineCount).length();
        int paddingNeeded = (int) ((digits + 2) * linePaint.getTextSize() * 0.7f);

        if (getPaddingLeft() != paddingNeeded) {
            setPadding(paddingNeeded, getPaddingTop(), getPaddingRight(), getPaddingBottom());
        }

        int baseline = getBaseline();
        for (int i = 0; i < lineCount; i++) {
            int lineNum = i + 1;
            canvas.drawText(String.valueOf(lineNum), 12, baseline, linePaint);
            baseline += getLineHeight();
        }

        // Vertical separator line
        linePaint.setColor(Color.parseColor("#1E293B"));
        canvas.drawLine(paddingNeeded - 12, 0, paddingNeeded - 12, getHeight(), linePaint);
        linePaint.setColor(Color.parseColor("#64748B"));

        super.onDraw(canvas);
    }
}
