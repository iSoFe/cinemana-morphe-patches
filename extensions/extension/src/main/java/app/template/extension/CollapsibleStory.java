package app.template.extension;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Shader;
import android.text.Layout;
import android.view.View;
import android.widget.TextView;

/** Three full lines for short stories; fade the third only when more lines exist. The mask affects the letters, not the hero underneath. */
final class CollapsibleStory extends TextView {
    private final Paint mask = new Paint();
    private boolean expanded;
    private boolean overflow;
    private String story = "";

    CollapsibleStory(Context context) {
        super(context);
        setIncludeFontPadding(false);
        setMaxLines(Integer.MAX_VALUE);
        setEllipsize(null);
        setGravity(android.view.Gravity.TOP | android.view.Gravity.START);
        mask.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
        setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) {
                if (!overflow) return;
                expanded = !expanded;
                requestLayout();
                invalidate();
            }
        });
        setClickable(false);
        setFocusable(false);
    }

    void setStory(String value) {
        String next = value == null ? "" : value;
        if (next.equals(story)) return;
        story = next;
        setText(story);
        requestLayout();
    }

    void collapse() {
        if (!expanded) return;
        expanded = false;
        requestLayout();
        invalidate();
    }

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        // Measure the COMPLETE text first so exactly three lines remain fully readable,
        // including natural wraps, Arabic/BiDi text and explicit newlines.
        super.onMeasure(widthSpec, MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
        Layout layout = getLayout();
        overflow = layout != null && layout.getLineCount() > 3 && !story.isEmpty();
        if (!overflow) expanded = false;
        if (isClickable() != overflow) setClickable(overflow);
        if (isFocusable() != overflow) setFocusable(overflow);
        if (!expanded) {
            // Always reserve the same collapsed slot, even for blank or one-line descriptions.
            // Changes in text or TMDb artwork must never expand this slot.
            int height = getCompoundPaddingTop() + getCompoundPaddingBottom()
                    + Math.round(getLineHeight() * 3f);
            // Use actual line bounds when fallback fonts make the three lines taller.
            if (layout != null) height = Math.max(height, getCompoundPaddingTop()
                    + getCompoundPaddingBottom() + layout.getLineTop(Math.min(3, layout.getLineCount())));
            setMeasuredDimension(getMeasuredWidth(), resolveSize(height, heightSpec));
        } else {
            setMeasuredDimension(getMeasuredWidth(), resolveSize(getMeasuredHeight(), heightSpec));
        }
    }

    @Override protected void onDraw(Canvas canvas) {
        if (expanded || !overflow || getLayout() == null) {
            super.onDraw(canvas);
            return;
        }
        float bottom = getHeight() - getCompoundPaddingBottom();
        float start = getCompoundPaddingTop() + getLayout().getLineTop(2);
        if (bottom <= start || getWidth() == 0) {
            super.onDraw(canvas);
            return;
        }
        // Mask only our text. A background-colour gradient would paint a solid stripe across
        // the backdrop, which is why this uses a transparent alpha mask instead.
        int saved = canvas.saveLayer(0, 0, getWidth(), getHeight(), null);
        try {
            super.onDraw(canvas);
            mask.setShader(new LinearGradient(0, start, 0, bottom,
                    0xFFFFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
            canvas.drawRect(0, 0, getWidth(), getHeight(), mask);
        } finally {
            canvas.restoreToCount(saved);
        }
    }
}
