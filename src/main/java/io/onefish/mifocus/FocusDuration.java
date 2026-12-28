package io.onefish.mifocus;

import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.AbsoluteSizeSpan;
import android.widget.TextView;

import java.util.regex.Pattern;

final class FocusDuration {
    private static final int MIN_MINUTES = 1;
    private static final int MAX_MINUTES = 180;
    // The native dialog's numeric field accepts up to three digits.
    private static final Pattern MINUTES = Pattern.compile("[0-9]{1,3}");

    private FocusDuration() {}

    static boolean accepts(String text) {
        if (!MINUTES.matcher(text).matches()) {
            return false;
        }
        int minutes = Integer.parseInt(text);
        return minutes >= MIN_MINUTES && minutes <= MAX_MINUTES;
    }

    static void updateRange(TextView input, TextView error, String format, boolean expanded) {
        String range = String.format(format, expanded ? MIN_MINUTES : 20, MAX_MINUTES);
        CharSequence previous = input.getHint();
        if (previous instanceof Spanned spans) {
            // Preserve the native dialog's locale-specific hint sizing.
            SpannableString styled = new SpannableString(range);
            for (AbsoluteSizeSpan size : spans.getSpans(0, spans.length(), AbsoluteSizeSpan.class)) {
                styled.setSpan(size, 0, styled.length(), spans.getSpanFlags(size));
            }
            input.setHint(styled);
        } else {
            input.setHint(range);
        }
        error.setText(range);
    }
}
