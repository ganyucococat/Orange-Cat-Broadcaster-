package com.orangecat.broadcaster.test;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Renders the live chat (from {@link ChatStore}) into a destination rectangle
 * on a Canvas, e.g. as a scene layer in the composited 1080p output.
 *
 * <p>Each message is drawn as: platform icon (🟣 Twitch / 🔴 YouTube),
 * the username in its own colour (bold), then the message text wrapped to
 * the width of {@code dest}. Drawing is clipped to {@code dest} and only
 * messages that fully fit are shown (except a single message taller than
 * the box, whose fitting lines are shown).
 *
 * <p>Settings (all optional, see {@link #defaults()}):
 * <ul>
 *   <li>{@code font} – "Default" | "Sans" | "Serif" | "Monospace" | "Cursive"</li>
 *   <li>{@code size} – font size in px at 1080p (default 36). The drawn size is
 *       {@code size * clamp(dest.height() / 600, 0.3, 2.5)}, itself clamped
 *       to 10..160 px, so text scales with the chat box height.</li>
 *   <li>{@code newTop} – true: newest message first at the top;
 *       false: newest at the bottom, older messages above it.</li>
 *   <li>{@code textColor} – message text colour as an ARGB int.</li>
 *   <li>{@code shadow} – enable drop shadow; {@code shadowOpacity} 0..100,
 *       {@code shadowDistance} px offset (x and y), {@code shadowSize} px blur.
 *       Distance/size scale with the same factor as the font size.</li>
 *   <li>{@code outlineColor} – ARGB int; {@code outlineThickness} px stroke
 *       drawn under the fill (0 = no outline). Scales like the font size.</li>
 *   <li>{@code placeholder} – when true and there are no messages, a faint
 *       "Chat Box" label is drawn centred in {@code dest}.</li>
 * </ul>
 *
 * <p>{@link ChatStore#snapshot()} is assumed to return messages oldest-first.
 * The {@code opacity} argument (0..1) multiplies the alpha of every colour,
 * including shadow and outline. Safe to call from any thread: no shared
 * mutable state is kept between calls.
 */
public final class ChatRenderer {

    private ChatRenderer() {
    }

    /** A fresh settings object with every key set to its default value. */
    public static JSONObject defaults() {
        JSONObject s = new JSONObject();
        try {
            s.put("font", "Default");
            s.put("size", 36);
            s.put("newTop", false);
            s.put("textColor", 0xFFFFFFFF);
            s.put("shadow", true);
            s.put("shadowOpacity", 60);
            s.put("shadowDistance", 3);
            s.put("shadowSize", 4);
            s.put("outlineColor", 0xFF000000);
            s.put("outlineThickness", 2);
            s.put("placeholder", true);
        } catch (Exception ignored) {
            // JSONObject.put only throws on a null key; cannot happen here.
        }
        return s;
    }

    /**
     * Draws the current chat messages inside {@code dest} (clipped to it).
     *
     * @param c        canvas to draw on
     * @param dest     chat box bounds in canvas coordinates
     * @param settings settings object as described above; null = defaults
     * @param opacity  overall layer opacity, 0..1
     */
    public static void draw(Canvas c, RectF dest, JSONObject settings, float opacity) {
        if (c == null || dest == null || dest.width() <= 0 || dest.height() <= 0) {
            return;
        }
        float alpha = clamp(opacity, 0f, 1f);
        if (alpha <= 0f) {
            return;
        }
        JSONObject s = settings != null ? settings : new JSONObject();
        Style st = new Style(s, dest, alpha);

        List<ChatStore.Message> msgs = null;
        try {
            // Mock cat-talk messages while placing/testing (scene setup/prep).
            // MainActivity sets "mock" false when live so real chat only on stream.
            msgs = s.optBoolean("mock", false) ? mockMessages() : ChatStore.snapshot();
        } catch (Exception ignored) {
            // Treat a failing store as empty rather than breaking compositing.
        }

        int save = c.save();
        try {
            c.clipRect(dest);
            if (msgs == null || msgs.isEmpty()) {
                if (s.optBoolean("placeholder", true)) {
                    drawPlaceholder(c, dest, st);
                }
                return;
            }

            float pad = Math.max(4f, st.textSize * 0.3f);
            float maxWidth = dest.width() - pad * 2f;
            float availHeight = dest.height() - pad * 2f;
            if (maxWidth <= 0 || availHeight <= 0) {
                return;
            }

            // Lay out every message (oldest-first, as delivered).
            List<LaidOut> laid = new ArrayList<>(msgs.size());
            for (ChatStore.Message m : msgs) {
                if (m != null) {
                    laid.add(layout(m, st, maxWidth));
                }
            }
            if (laid.isEmpty()) {
                if (s.optBoolean("placeholder", true)) {
                    drawPlaceholder(c, dest, st);
                }
                return;
            }

            float gap = st.textSize * 0.35f;
            if (s.optBoolean("newTop", false)) {
                drawNewestTop(c, dest, laid, st, pad, availHeight, gap);
            } else {
                drawNewestBottom(c, dest, laid, st, pad, availHeight, gap);
            }
        } finally {
            c.restoreToCount(save);
        }
    }

    // Mock chat: a new randomised cat-talk message every second.
    private static final java.util.ArrayList<ChatStore.Message> MOCK = new java.util.ArrayList<>();
    private static long lastMockAt = 0;
    private static final java.util.Random MOCK_RND = new java.util.Random();
    private static synchronized List<ChatStore.Message> mockMessages() {
        long now = System.currentTimeMillis();
        if (MOCK.isEmpty() || now - lastMockAt >= 1000) {
            lastMockAt = now;
            String[] users = {"Chat A", "Chat B", "Chat C"};
            String[] words = {"Meow", "NYA", "Meow"};
            int u = MOCK_RND.nextInt(3);
            int n = 1 + MOCK_RND.nextInt(6);
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < n; i++) {
                if (i > 0) sb.append(' ');
                String w = words[u];
                if (i == 0 && u != 1 && MOCK_RND.nextInt(4) == 0) w = w + "?";
                else if (i > 0 && u == 0) w = "meow";
                else if (i > 0 && u == 2) w = "meow";
                sb.append(w);
            }
            if (u == 2 && MOCK_RND.nextInt(3) == 0) sb.append('?');
            // Cat Twitch emotes sprinkled into the cat talk.
            String[] emotes = {"CoolCat", "GlitchCat", "CatBag", "Kappa", "PogChamp", "LUL"};
            if (MOCK_RND.nextInt(3) != 0) {
                sb.append(' ').append(emotes[MOCK_RND.nextInt(emotes.length)]);
                if (MOCK_RND.nextInt(4) == 0)
                    sb.append(' ').append(emotes[MOCK_RND.nextInt(emotes.length)]);
            }
            String[] cols = {"#FFB066", "#FF8FAB", "#8FE3FF"};
            MOCK.add(new ChatStore.Message("Mock", users[u], sb.toString(), cols[u], now));
            while (MOCK.size() > 30) MOCK.remove(0);
        }
        return new java.util.ArrayList<>(MOCK);
    }

    // ---------------------------------------------------------------- layout

    /** Newest first at the top, older messages below; only fitting ones. */
    private static void drawNewestTop(Canvas c, RectF dest, List<LaidOut> laid,
                                      Style st, float pad, float availHeight, float gap) {
        float y = dest.top + pad;
        float remaining = availHeight;
        for (int i = laid.size() - 1; i >= 0; i--) {
            LaidOut msg = laid.get(i);
            float h = msg.height(st);
            if (h <= remaining) {
                drawMessage(c, msg, st, dest.left + pad, y, 0, msg.lines.size());
                y += h + gap;
                remaining -= h + gap;
            } else if (i == laid.size() - 1) {
                // Newest message alone is taller than the box: show its first lines.
                int n = fittingLines(availHeight, st);
                drawMessage(c, msg, st, dest.left + pad, y, 0, Math.min(n, msg.lines.size()));
                return;
            } else {
                break;
            }
        }
    }

    /** Newest at the bottom, older messages above; only fitting ones. */
    private static void drawNewestBottom(Canvas c, RectF dest, List<LaidOut> laid,
                                         Style st, float pad, float availHeight, float gap) {
        // Collect the most recent messages that fit, newest first.
        List<LaidOut> selected = new ArrayList<>();
        float total = 0f;
        for (int i = laid.size() - 1; i >= 0; i--) {
            LaidOut msg = laid.get(i);
            float h = msg.height(st) + (selected.isEmpty() ? 0f : gap);
            if (total + h <= availHeight) {
                selected.add(msg);
                total += h;
            } else if (selected.isEmpty()) {
                // Newest message alone is taller than the box: show its last lines,
                // bottom-aligned.
                int n = Math.min(fittingLines(availHeight, st), msg.lines.size());
                float y = dest.bottom - pad - n * st.lineHeight;
                drawMessage(c, msg, st, dest.left + pad, y, msg.lines.size() - n, msg.lines.size());
                return;
            } else {
                break;
            }
        }
        // Draw oldest-to-newest so the newest ends up at the bottom.
        float y = dest.bottom - pad - total;
        for (int i = selected.size() - 1; i >= 0; i--) {
            LaidOut msg = selected.get(i);
            drawMessage(c, msg, st, dest.left + pad, y, 0, msg.lines.size());
            y += msg.height(st) + gap;
        }
    }

    private static int fittingLines(float availHeight, Style st) {
        return Math.max(1, (int) Math.floor(availHeight / st.lineHeight));
    }

    /** Wraps one message into visual lines of coloured runs. */
    private static LaidOut layout(ChatStore.Message m, Style st, float maxWidth) {
        List<Token> tokens = new ArrayList<>();

        String platform = m.platform != null ? m.platform.trim().toLowerCase(Locale.ROOT) : "";
        String icon = null;
        int platformColor = st.textColor;
        if (platform.contains("twitch")) {
            icon = "🟣";
            platformColor = 0xFF9146FF;
        } else if (platform.contains("youtube") || platform.equals("yt")) {
            icon = "🔴";
            platformColor = 0xFFFF0000;
        } else if (!platform.isEmpty()) {
            icon = "⚪";
        }
        if (icon != null) {
            tokens.add(new Token(icon, st.textColor, false, true));
        }
        if (m.highlight) {
            tokens.add(new Token("⭐", 0xFFFFC400, true, true));
        }

        String user = m.user != null ? m.user.trim() : "";
        if (user.isEmpty()) {
            user = "Unknown";
        }
        int userColor = parseColor(m.colorHex, platformColor);
        tokens.add(new Token(user + ":", userColor, true, false));

        String text = m.text != null ? m.text : "";
        String[] segments = text.split("\n", -1);
        for (int i = 0; i < segments.length; i++) {
            if (i > 0) {
                tokens.add(Token.LINE_BREAK);
            }
            for (String word : segments[i].split("\\s+")) {
                if (!word.isEmpty()) {
                    tokens.add(new Token(word,
                            m.highlight ? 0xFFFFE082 : st.textColor,
                            m.highlight, false));
                }
            }
        }

        LaidOut out = new LaidOut();
        out.highlight = m.highlight;
        out.maxWidth = maxWidth;
        Line line = new Line();
        float lineWidth = 0f;
        float spaceWidth = st.measure(" ", false, false);

        for (Token tok : tokens) {
            if (tok == Token.LINE_BREAK) {
                out.lines.add(line);
                line = new Line();
                lineWidth = 0f;
                continue;
            }
            float w = st.measure(tok.text, tok.bold, tok.icon);
            if (w > maxWidth) {
                // Single token wider than the box: hard-break it by characters.
                if (!line.runs.isEmpty()) {
                    out.lines.add(line);
                    line = new Line();
                    lineWidth = 0f;
                }
                String rest = tok.text;
                while (!rest.isEmpty()) {
                    int count = st.breakText(rest, tok.bold, tok.icon, maxWidth);
                    if (count <= 0) {
                        count = 1;
                    }
                    if (count < rest.length()
                            && Character.isHighSurrogate(rest.charAt(count - 1))) {
                        count = count > 1 ? count - 1 : count + 1;
                    }
                    count = Math.min(count, rest.length());
                    String chunk = rest.substring(0, count);
                    rest = rest.substring(count);
                    if (rest.isEmpty()) {
                        line.runs.add(new Run(chunk, tok.color, tok.bold, tok.icon));
                        lineWidth = st.measure(chunk, tok.bold, tok.icon);
                    } else {
                        Line full = new Line();
                        full.runs.add(new Run(chunk, tok.color, tok.bold, tok.icon));
                        out.lines.add(full);
                    }
                }
                continue;
            }
            float needed = line.runs.isEmpty() ? w : lineWidth + spaceWidth + w;
            if (needed > maxWidth && !line.runs.isEmpty()) {
                out.lines.add(line);
                line = new Line();
                lineWidth = 0f;
                needed = w;
            }
            if (!line.runs.isEmpty()) {
                line.runs.add(new Run(" ", tok.color, tok.bold, tok.icon));
            }
            line.runs.add(new Run(tok.text, tok.color, tok.bold, tok.icon));
            lineWidth = needed;
        }
        if (!line.runs.isEmpty() || out.lines.isEmpty()) {
            out.lines.add(line);
        }
        return out;
    }

    // ---------------------------------------------------------------- drawing

    private static void drawMessage(Canvas c, LaidOut msg, Style st,
                                    float x, float top, int fromLine, int toLine) {
        if (msg.highlight) {
            // Orange highlight band behind follow/sub/member/superchat.
            float padX = st.textSize * 0.22f;
            float h = (toLine - fromLine) * st.lineHeight;
            Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
            bg.setColor(withAlpha(0xFFFF7900, st.alpha * 0.38f));
            c.drawRoundRect(x - padX, top - st.textSize * 0.12f,
                    x + msg.maxWidth + padX, top + h - st.textSize * 0.05f,
                    st.textSize * 0.28f, st.textSize * 0.28f, bg);
            bg.setColor(withAlpha(0xFFFF7900, st.alpha));
            c.drawRoundRect(x - padX, top - st.textSize * 0.12f,
                    x - padX + Math.max(3f, st.textSize * 0.14f),
                    top + h - st.textSize * 0.05f,
                    st.textSize * 0.14f, st.textSize * 0.14f, bg);
        }
        float baseline = top - st.ascent;
        for (int i = fromLine; i < toLine; i++) {
            Line line = msg.lines.get(i);
            // Outline pass (stroke under fill); carries the shadow when present
            // so the shadow follows the outlined silhouette, not drawn twice.
            if (st.outlineThickness > 0f) {
                drawLine(c, line, st, st.strokePaint, x, baseline, st.outlineColor, true);
                drawLine(c, line, st, st.fillPaint, x, baseline, 0, false);
            } else {
                drawLine(c, line, st, st.fillPaint, x, baseline, 0, false);
            }
            baseline += st.lineHeight;
        }
    }

    /**
     * Draws one line of runs. If {@code fixedColor} is true every run uses
     * {@code color} (the outline); otherwise each run uses its own colour.
     */
    private static void drawLine(Canvas c, Line line, Style st, Paint paint,
                                 float x, float baseline, int color, boolean fixedColor) {
        float cx = x;
        for (Run run : line.runs) {
            paint.setTypeface(st.typeface(run.bold, run.icon));
            paint.setColor(withAlpha(fixedColor ? color : run.color, st.alpha));
            c.drawText(run.text, cx, baseline, paint);
            cx += paint.measureText(run.text);
        }
    }

    private static void drawPlaceholder(Canvas c, RectF dest, Style st) {
        String label = "Chat Box";
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setTypeface(st.typeface(false, false));
        float size = st.textSize;
        p.setTextSize(size);
        float w = p.measureText(label);
        float maxWidth = dest.width() * 0.9f;
        if (w > maxWidth && w > 0) {
            size *= maxWidth / w;
            p.setTextSize(size);
            w = p.measureText(label);
        }
        p.setColor(withAlpha(st.textColor, st.alpha * 0.35f));
        Paint.FontMetrics fm = p.getFontMetrics();
        float x = dest.centerX() - w / 2f;
        float baseline = dest.centerY() - (fm.ascent + fm.descent) / 2f;
        c.drawText(label, x, baseline, p);
    }

    // ---------------------------------------------------------------- helpers

    private static float clamp(float v, float lo, float hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    private static int withAlpha(int color, float alpha) {
        int a = Math.round(Color.alpha(color) * clamp(alpha, 0f, 1f));
        return Color.argb(a, Color.red(color), Color.green(color), Color.blue(color));
    }

    /** Parses "#RRGGBB" / "#AARRGGBB" / "RRGGBB" / "0xAARRGGBB"; fallback on failure. */
    private static int parseColor(String hex, int fallback) {
        if (hex == null) {
            return fallback;
        }
        String h = hex.trim();
        if (h.isEmpty()) {
            return fallback;
        }
        try {
            if (h.startsWith("#")) {
                return Color.parseColor(h);
            }
            if (h.startsWith("0x") || h.startsWith("0X")) {
                h = h.substring(2);
            }
            if (h.length() == 6) {
                h = "FF" + h;
            }
            return (int) Long.parseLong(h, 16);
        } catch (Exception e) {
            return fallback;
        }
    }

    /** Reads a colour setting stored as an ARGB int (a hex string also works). */
    private static int colorSetting(JSONObject s, String key, int fallback) {
        Object v = s.opt(key);
        if (v instanceof Number) {
            return ((Number) v).intValue();
        }
        if (v instanceof String) {
            return parseColor((String) v, fallback);
        }
        return fallback;
    }

    private static Typeface baseTypeface(String font) {
        if (font == null) {
            return Typeface.DEFAULT;
        }
        switch (font.trim().toLowerCase(Locale.ROOT)) {
            case "sans":
            case "sans-serif":
            case "sansserif":
                return Typeface.SANS_SERIF;
            case "serif":
                return Typeface.SERIF;
            case "monospace":
            case "mono":
                return Typeface.MONOSPACE;
            case "cursive": {
                Typeface cursive = Typeface.create("cursive", Typeface.NORMAL);
                return cursive != null ? cursive : Typeface.DEFAULT;
            }
            case "default":
            default:
                return Typeface.DEFAULT;
        }
    }

    // ---------------------------------------------------------------- types

    /** Resolved style for one draw call, with its own paints. */
    private static final class Style {
        final float alpha;
        final float textSize;
        final float lineHeight;
        final float ascent;
        final int textColor;
        final int outlineColor;
        final float outlineThickness;
        final Typeface base;
        final Typeface baseBold;
        final Paint fillPaint;
        final Paint strokePaint;
        private final Paint measurePaint;

        Style(JSONObject s, RectF dest, float alpha) {
            this.alpha = alpha;

            double sizeSetting = s.optDouble("size", 36);
            if (!(sizeSetting > 0)) {
                sizeSetting = 36;
            }
            sizeSetting = Math.max(8, Math.min(120, sizeSetting));
            float scale = clamp(dest.height() / 600f, 0.3f, 2.5f);
            this.textSize = clamp((float) sizeSetting * scale, 10f, 160f);

            this.base = baseTypeface(s.optString("font", "Default"));
            this.baseBold = Typeface.create(base, Typeface.BOLD);

            this.textColor = colorSetting(s, "textColor", 0xFFFFFFFF);
            this.outlineColor = colorSetting(s, "outlineColor", 0xFF000000);
            double outline = s.optDouble("outlineThickness", 2);
            this.outlineThickness = outline > 0
                    ? Math.max(1f, (float) outline * scale)
                    : 0f;

            boolean shadow = s.optBoolean("shadow", true);
            float shadowOpacity = clamp((float) s.optDouble("shadowOpacity", 60), 0f, 100f);
            float shadowDistance = Math.max(0f, (float) s.optDouble("shadowDistance", 3)) * scale;
            float shadowSize = Math.max(0f, (float) s.optDouble("shadowSize", 4)) * scale;
            int shadowColor = Color.argb(
                    Math.round(255f * (shadowOpacity / 100f) * alpha), 0, 0, 0);
            boolean shadowOn = shadow && shadowOpacity > 0f
                    && (shadowDistance > 0f || shadowSize > 0f);

            fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            fillPaint.setTextSize(textSize);
            fillPaint.setStyle(Paint.Style.FILL);

            strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            strokePaint.setTextSize(textSize);
            strokePaint.setStyle(Paint.Style.STROKE);
            strokePaint.setStrokeWidth(outlineThickness);
            strokePaint.setStrokeJoin(Paint.Join.ROUND);

            if (shadowOn) {
                // Shadow rides on the outline when there is one (so it is not
                // drawn twice), otherwise on the fill itself.
                Paint shadowPaint = outlineThickness > 0f ? strokePaint : fillPaint;
                shadowPaint.setShadowLayer(shadowSize, shadowDistance, shadowDistance, shadowColor);
            }

            measurePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            measurePaint.setTextSize(textSize);

            Paint.FontMetrics fm = fillPaint.getFontMetrics();
            this.ascent = fm.ascent;
            this.lineHeight = Math.max(textSize * 1.3f, (fm.descent - fm.ascent) * 1.15f);
        }

        Typeface typeface(boolean bold, boolean icon) {
            if (icon) {
                // Keep emoji on the default font so colour emoji render
                // regardless of the chosen chat font.
                return Typeface.DEFAULT;
            }
            return bold ? baseBold : base;
        }

        float measure(String text, boolean bold, boolean icon) {
            measurePaint.setTypeface(typeface(bold, icon));
            return measurePaint.measureText(text);
        }

        int breakText(String text, boolean bold, boolean icon, float maxWidth) {
            measurePaint.setTypeface(typeface(bold, icon));
            return measurePaint.breakText(text, true, maxWidth, null);
        }
    }

    private static final class Token {
        static final Token LINE_BREAK = new Token(null, 0, false, false);

        final String text;
        final int color;
        final boolean bold;
        final boolean icon;

        Token(String text, int color, boolean bold, boolean icon) {
            this.text = text;
            this.color = color;
            this.bold = bold;
            this.icon = icon;
        }
    }

    private static final class Run {
        final String text;
        final int color;
        final boolean bold;
        final boolean icon;

        Run(String text, int color, boolean bold, boolean icon) {
            this.text = text;
            this.color = color;
            this.bold = bold;
            this.icon = icon;
        }
    }

    private static final class Line {
        final List<Run> runs = new ArrayList<>();
    }

    private static final class LaidOut {
        final List<Line> lines = new ArrayList<>();
        boolean highlight;
        float maxWidth;

        float height(Style st) {
            return lines.size() * st.lineHeight;
        }
    }
}
