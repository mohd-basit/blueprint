package com.local.studio;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.view.View;

/**
 * Blueprint's pictures, drawn in code so they stay sharp and follow the phone's accent colour:
 * line icons for every guide and tool, and a small illustration for every guide.
 */
final class Art {
    private Art() {
    }

    static final int GOOD = Color.parseColor("#7FD8A8"), BAD = Color.parseColor("#FF6B6B"),
            INK = Color.parseColor("#DEDEDE"), MUTE = Color.parseColor("#5A5A5E"), PANEL = Color.parseColor("#2A2A2C");

    // ---- icons ------------------------------------------------------------------------------------

    /** A 24-unit line icon. */
    static Drawable icon(String key, int color) {
        return new Drawable() {
            final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG), f = new Paint(Paint.ANTI_ALIAS_FLAG);

            @Override
            public void draw(Canvas c) {
                float u = getBounds().width() / 24f;
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeCap(Paint.Cap.ROUND);
                p.setStrokeJoin(Paint.Join.ROUND);
                p.setStrokeWidth(1.8f);
                p.setColor(color);
                f.setColor(color);
                c.save();
                c.translate(getBounds().left, getBounds().top);
                c.scale(u, u);
                drawIcon(c, key, p, f);
                c.restore();
            }

            public void setAlpha(int a) {
            }

            public void setColorFilter(ColorFilter cf) {
            }

            public int getOpacity() {
                return PixelFormat.TRANSLUCENT;
            }
        };
    }

    private static void drawIcon(Canvas c, String k, Paint p, Paint f) {
        Path h = new Path();
        switch (k) {
            case "principles": // light bulb
                c.drawCircle(12, 10, 6, p);
                c.drawLine(9.5f, 18, 14.5f, 18, p);
                c.drawLine(10.5f, 21, 13.5f, 21, p);
                c.drawLine(10, 15.5f, 10, 18, p);
                c.drawLine(14, 15.5f, 14, 18, p);
                break;
            case "heuristics": case "checklist": // list with ticks
                for (int i = 0; i < 3; i++) {
                    float y = 6 + i * 6;
                    h.reset();
                    h.moveTo(3.5f, y);
                    h.lineTo(5, y + 1.5f);
                    h.lineTo(7.5f, y - 1.5f);
                    c.drawPath(h, p);
                    c.drawLine(10.5f, y, 20.5f, y, p);
                }
                break;
            case "hierarchy": // layout blocks
                c.drawRoundRect(new RectF(3, 3, 21, 9), 2, 2, p);
                c.drawRoundRect(new RectF(3, 12, 10, 21), 2, 2, p);
                c.drawLine(13, 13.5f, 21, 13.5f, p);
                c.drawLine(13, 17, 19, 17, p);
                c.drawLine(13, 20.5f, 17, 20.5f, p);
                break;
            case "type": // Aa
                f.setTextSize(13);
                f.setTypeface(Typeface.DEFAULT_BOLD);
                c.drawText("A", 2.5f, 18, f);
                f.setTextSize(10);
                f.setTypeface(Typeface.DEFAULT);
                c.drawText("a", 13.5f, 18, f);
                c.drawLine(3, 21, 21, 21, p);
                break;
            case "colour": case "palette": // three swatches
                c.drawCircle(8, 9, 4.5f, p);
                c.drawCircle(16, 9, 4.5f, p);
                c.drawCircle(12, 16, 4.5f, p);
                break;
            case "mobile": case "screen": // phone
                c.drawRoundRect(new RectF(6.5f, 2.5f, 17.5f, 21.5f), 2.5f, 2.5f, p);
                c.drawLine(10.5f, 18.5f, 13.5f, 18.5f, p);
                break;
            case "motion": // easing curve with a dot
                h.moveTo(3, 20);
                h.cubicTo(11, 20, 12, 4, 21, 4);
                c.drawPath(h, p);
                c.drawCircle(14.5f, 9, 2.2f, f);
                break;
            case "states": // stacked screens
                c.drawRoundRect(new RectF(8, 3, 20, 17), 2, 2, p);
                h.moveTo(4, 7);
                h.lineTo(4, 19);
                h.quadTo(4, 21, 6, 21);
                h.lineTo(16, 21);
                c.drawPath(h, p);
                break;
            case "writing": // pen
                h.moveTo(4, 20);
                h.lineTo(5, 15.5f);
                h.lineTo(15.5f, 5);
                h.lineTo(19, 8.5f);
                h.lineTo(8.5f, 19);
                h.close();
                c.drawPath(h, p);
                c.drawLine(13, 7.5f, 16.5f, 11, p);
                break;
            case "laws": // target
                c.drawCircle(12, 12, 9, p);
                c.drawCircle(12, 12, 5, p);
                c.drawCircle(12, 12, 1.6f, f);
                break;
            case "wcag": case "a11y-code": // person in a circle
                c.drawCircle(12, 12, 9.5f, p);
                c.drawCircle(12, 7.3f, 1.5f, f);
                c.drawLine(7.5f, 10, 16.5f, 10, p);
                c.drawLine(12, 10, 12, 14, p);
                c.drawLine(12, 14, 9.5f, 18, p);
                c.drawLine(12, 14, 14.5f, 18, p);
                break;
            case "review": // two speech bubbles
                c.drawRoundRect(new RectF(3, 4, 15, 12), 3, 3, p);
                c.drawRoundRect(new RectF(9, 12, 21, 20), 3, 3, p);
                c.drawLine(6, 12, 5, 15, p);
                break;
            case "performance": // gauge
                c.drawArc(new RectF(3, 5, 21, 23), 180, 180, false, p);
                c.drawLine(12, 14, 16.5f, 9, p);
                c.drawCircle(12, 14, 1.6f, f);
                break;
            case "responsive": // phone and tablet
                c.drawRoundRect(new RectF(2.5f, 5, 15, 19), 2, 2, p);
                c.drawRoundRect(new RectF(16.5f, 8, 21.5f, 19), 1.5f, 1.5f, p);
                break;
            case "api": // two arrows
                c.drawLine(4, 8.5f, 19, 8.5f, p);
                c.drawLine(15.5f, 5, 19, 8.5f, p);
                c.drawLine(15.5f, 12, 19, 8.5f, p);
                c.drawLine(20, 15.5f, 5, 15.5f, p);
                c.drawLine(8.5f, 12, 5, 15.5f, p);
                c.drawLine(8.5f, 19, 5, 15.5f, p);
                break;
            case "tokens": // tag
                h.moveTo(3.5f, 4);
                h.lineTo(11.5f, 4);
                h.lineTo(20.5f, 13);
                h.lineTo(13, 20.5f);
                h.lineTo(3.5f, 11.5f);
                h.close();
                c.drawPath(h, p);
                c.drawCircle(8, 8.5f, 1.5f, f);
                break;
            case "release": // paper plane
                h.moveTo(3, 11);
                h.lineTo(21, 3.5f);
                h.lineTo(15, 20.5f);
                h.lineTo(11, 13.5f);
                h.close();
                c.drawPath(h, p);
                c.drawLine(11, 13.5f, 21, 3.5f, p);
                break;
            case "contrast": // half-filled circle
                c.drawCircle(12, 12, 9, p);
                h.addArc(new RectF(3, 3, 21, 21), 90, 180);
                h.close();
                c.drawPath(h, f);
                break;
            case "grid":
                c.drawRoundRect(new RectF(3, 3, 21, 21), 2, 2, p);
                c.drawLine(9, 3, 9, 21, p);
                c.drawLine(15, 3, 15, 21, p);
                c.drawLine(3, 9, 21, 9, p);
                c.drawLine(3, 15, 21, 15, p);
                break;
            case "web": // globe
                c.drawCircle(12, 12, 9, p);
                c.drawOval(new RectF(8, 3, 16, 21), p);
                c.drawLine(3, 12, 21, 12, p);
                break;
            case "text": // { }
                h.moveTo(9, 3.5f);
                h.quadTo(6, 3.5f, 6, 6.5f);
                h.lineTo(6, 10);
                h.quadTo(6, 12, 4, 12);
                h.quadTo(6, 12, 6, 14);
                h.lineTo(6, 17.5f);
                h.quadTo(6, 20.5f, 9, 20.5f);
                c.drawPath(h, p);
                c.save();
                c.scale(-1, 1, 12, 12);
                c.drawPath(h, p);
                c.restore();
                break;
            case "device": // chip
                c.drawRoundRect(new RectF(6, 6, 18, 18), 2, 2, p);
                for (int i = 0; i < 3; i++) {
                    float x = 9 + i * 3;
                    c.drawLine(x, 3, x, 6, p);
                    c.drawLine(x, 18, x, 21, p);
                    c.drawLine(3, x, 6, x, p);
                    c.drawLine(18, x, 21, x, p);
                }
                break;
            case "become": // steps up
                h.moveTo(3, 20);
                h.lineTo(9, 20);
                h.lineTo(9, 14);
                h.lineTo(15, 14);
                h.lineTo(15, 8);
                h.lineTo(21, 8);
                c.drawPath(h, p);
                c.drawCircle(18, 4.5f, 1.8f, f);
                break;
            case "process": // double diamond
                h.moveTo(2, 12);
                h.lineTo(7, 6);
                h.lineTo(12, 12);
                h.lineTo(7, 18);
                h.close();
                h.moveTo(12, 12);
                h.lineTo(17, 6);
                h.lineTo(22, 12);
                h.lineTo(17, 18);
                h.close();
                c.drawPath(h, p);
                break;
            case "masters": // star
                for (int i = 0; i < 5; i++) {
                    double a1 = Math.toRadians(-90 + i * 72), a2 = Math.toRadians(-90 + i * 72 + 36);
                    float x1 = (float) (12 + 9 * Math.cos(a1)), y1 = (float) (12.5 + 9 * Math.sin(a1));
                    float x2 = (float) (12 + 4 * Math.cos(a2)), y2 = (float) (12.5 + 4 * Math.sin(a2));
                    if (i == 0) h.moveTo(x1, y1);
                    else h.lineTo(x1, y1);
                    h.lineTo(x2, y2);
                }
                h.close();
                c.drawPath(h, p);
                break;
            case "rams": // 10 dots
                for (int i = 0; i < 10; i++) c.drawCircle(4.5f + (i % 5) * 3.75f, i < 5 ? 9 : 15, 1.3f, f);
                break;
            case "apply": // pencil on a screen
                c.drawRoundRect(new RectF(3, 4, 17, 20), 2, 2, p);
                c.drawLine(6, 9, 13, 9, p);
                c.drawLine(6, 13, 11, 13, p);
                c.drawLine(14, 21, 21, 14, p);
                break;
            case "research": // magnifier
                c.drawCircle(10.5f, 10.5f, 6.5f, p);
                c.drawLine(15.5f, 15.5f, 21, 21, p);
                break;
            case "interviews": // person and bubble
                c.drawCircle(8, 9, 3, p);
                h.moveTo(3, 20);
                h.quadTo(8, 13, 13, 20);
                c.drawPath(h, p);
                c.drawRoundRect(new RectF(13, 3, 22, 10), 2.5f, 2.5f, p);
                break;
            case "usability": // eye
                h.moveTo(2.5f, 12);
                h.quadTo(12, 3, 21.5f, 12);
                h.quadTo(12, 21, 2.5f, 12);
                c.drawPath(h, p);
                c.drawCircle(12, 12, 3, p);
                break;
            case "synthesis": // sticky notes
                c.drawRoundRect(new RectF(3, 3, 11, 11), 1.5f, 1.5f, p);
                c.drawRoundRect(new RectF(13, 3, 21, 11), 1.5f, 1.5f, p);
                c.drawRoundRect(new RectF(8, 13, 16, 21), 1.5f, 1.5f, f);
                break;
            case "metrics": // bar chart
                c.drawLine(3, 21, 21, 21, p);
                c.drawLine(6, 21, 6, 13, p);
                c.drawLine(11, 21, 11, 8, p);
                c.drawLine(16, 21, 16, 11, p);
                c.drawLine(21, 21, 21, 4, p);
                break;
            default:
                c.drawCircle(12, 12, 8, p);
        }
    }

    // ---- illustrations ----------------------------------------------------------------------------

    /** What each illustration shows, for screen readers (a string resource, or 0 for none). */
    static int describe(String key) {
        switch (key) {
            case "principles": return R.string.art_desc_principles;
            case "heuristics": return R.string.art_desc_heuristics;
            case "hierarchy": return R.string.art_desc_hierarchy;
            case "type": return R.string.art_desc_type;
            case "colour": return R.string.art_desc_colour;
            case "mobile": return R.string.art_desc_mobile;
            case "motion": return R.string.art_desc_motion;
            case "states": return R.string.art_desc_states;
            case "writing": return R.string.art_desc_writing;
            case "laws": return R.string.art_desc_laws;
            case "wcag": return R.string.art_desc_wcag;
            case "review": return R.string.art_desc_review;
            case "a11y-code": return R.string.art_desc_a11y_code;
            case "performance": return R.string.art_desc_performance;
            case "responsive": return R.string.art_desc_responsive;
            case "api": return R.string.art_desc_api;
            case "tokens": return R.string.art_desc_tokens;
            case "release": return R.string.art_desc_release;
            case "become": return R.string.art_desc_become;
            case "process": return R.string.art_desc_process;
            case "masters": return R.string.art_desc_masters;
            case "rams": return R.string.art_desc_rams;
            case "apply": return R.string.art_desc_apply;
            case "research": return R.string.art_desc_research;
            case "interviews": return R.string.art_desc_interviews;
            case "usability": return R.string.art_desc_usability;
            case "synthesis": return R.string.art_desc_synthesis;
            case "metrics": return R.string.art_desc_metrics;
            default: return 0;
        }
    }

    /** A 320 × 140 scene for a guide, scaled to the width it's given. */
    static View illustration(Context ctx, String key, int accent) {
        View v = new View(ctx) {
            final Paint s = new Paint(Paint.ANTI_ALIAS_FLAG), f = new Paint(Paint.ANTI_ALIAS_FLAG), t = new Paint(Paint.ANTI_ALIAS_FLAG);

            @Override
            protected void onMeasure(int w, int h) {
                int width = MeasureSpec.getSize(w);
                setMeasuredDimension(width, Math.round(width * 140f / 320f));
            }

            @Override
            protected void onDraw(Canvas c) {
                float u = getWidth() / 320f;
                c.save();
                c.scale(u, u);
                s.setStyle(Paint.Style.STROKE);
                s.setStrokeWidth(2);
                s.setStrokeCap(Paint.Cap.ROUND);
                s.setStrokeJoin(Paint.Join.ROUND);
                t.setTypeface(Typeface.DEFAULT_BOLD);
                scene(getContext(), c, key, accent, s, f, t);
                c.restore();
            }
        };
        int d = describe(key);
        if (d != 0) v.setContentDescription(ctx.getString(d));
        else v.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return v;
    }

    private static void box(Canvas c, Paint f, float l, float t, float r, float b, float rad, int col) {
        f.setColor(col);
        c.drawRoundRect(new RectF(l, t, r, b), rad, rad, f);
    }

    private static void label(Canvas c, Paint t, String s, float x, float y, float size, int col, Paint.Align a) {
        t.setColor(col);
        t.setTextSize(size);
        t.setTextAlign(a);
        c.drawText(s, x, y, t);
    }

    private static void bar(Canvas c, Paint f, float x, float y, float w, int col) {
        box(c, f, x, y, x + w, y + 6, 3, col);
    }

    private static void tick(Canvas c, Paint s, float x, float y, int col) {
        s.setColor(col);
        Path p = new Path();
        p.moveTo(x - 5, y);
        p.lineTo(x - 1.5f, y + 4);
        p.lineTo(x + 6, y - 5);
        c.drawPath(p, s);
    }

    private static void cross(Canvas c, Paint s, float x, float y, int col) {
        s.setColor(col);
        c.drawLine(x - 5, y - 5, x + 5, y + 5, s);
        c.drawLine(x + 5, y - 5, x - 5, y + 5, s);
    }

    private static void phone(Canvas c, Paint s, Paint f, float l, float t, float w, float h) {
        box(c, f, l, t, l + w, t + h, 14, PANEL);
        s.setColor(MUTE);
        c.drawRoundRect(new RectF(l, t, l + w, t + h), 14, 14, s);
    }

    private static void scene(Context ctx, Canvas c, String k, int a, Paint s, Paint f, Paint t) {
        Paint.Align L = Paint.Align.LEFT, C = Paint.Align.CENTER;
        switch (k) {
            case "principles": {
                // button (signifier), pointer (action), ripple + tick (feedback)
                box(c, f, 40, 50, 150, 90, 20, a);
                label(c, t, ctx.getString(R.string.art_save), 95, 76, 16, Color.BLACK, C);
                s.setColor(a);
                c.drawCircle(140, 86, 14, s);
                c.drawCircle(140, 86, 24, s);
                f.setColor(Color.WHITE);
                Path hand = new Path();
                hand.moveTo(140, 86);
                hand.lineTo(140, 112);
                hand.lineTo(147, 105);
                hand.lineTo(153, 118);
                hand.lineTo(158, 116);
                hand.lineTo(152, 103);
                hand.lineTo(161, 103);
                hand.close();
                c.drawPath(hand, f);
                box(c, f, 195, 54, 295, 86, 16, PANEL);
                tick(c, s, 214, 70, Art.GOOD);
                label(c, t, ctx.getString(R.string.art_saved), 228, 75, 14, INK, L);
                label(c, t, ctx.getString(R.string.art_signifier), 95, 36, 11, MUTE, C);
                label(c, t, ctx.getString(R.string.art_feedback_caps), 245, 36, 11, MUTE, C);
                break;
            }
            case "heuristics": {
                phone(c, s, f, 110, 12, 100, 120);
                label(c, t, ctx.getString(R.string.art_back), 120, 36, 11, a, L);
                bar(c, f, 120, 48, 60, INK);
                bar(c, f, 120, 62, 75, MUTE);
                bar(c, f, 120, 74, 55, MUTE);
                box(c, f, 120, 94, 200, 116, 11, a);
                label(c, t, ctx.getString(R.string.art_saved_undo), 160, 109, 11, Color.BLACK, C);
                label(c, t, ctx.getString(R.string.art_h1_status), 60, 40, 12, INK, C);
                label(c, t, ctx.getString(R.string.art_h3_way_back), 60, 80, 12, INK, C);
                label(c, t, ctx.getString(R.string.art_h5_safe_mistakes), 262, 60, 12, INK, C);
                label(c, t, ctx.getString(R.string.art_h9_clear_errors), 262, 100, 12, INK, C);
                break;
            }
            case "hierarchy": {
                // before: everything loud
                box(c, f, 20, 20, 150, 120, 12, PANEL);
                for (int i = 0; i < 4; i++) bar(c, f, 32, 34 + i * 14, 100 - i * 8, INK);
                box(c, f, 32, 94, 82, 110, 8, a);
                box(c, f, 88, 94, 138, 110, 8, a);
                cross(c, s, 140, 30, Art.BAD);
                // after: one title, quiet body, one action
                box(c, f, 170, 20, 300, 120, 12, PANEL);
                box(c, f, 182, 34, 262, 44, 5, Color.WHITE);
                bar(c, f, 182, 56, 100, MUTE);
                bar(c, f, 182, 68, 80, MUTE);
                box(c, f, 182, 94, 248, 110, 8, a);
                tick(c, s, 290, 30, Art.GOOD);
                label(c, t, ctx.getString(R.string.art_before), 85, 136, 11, MUTE, C);
                label(c, t, ctx.getString(R.string.art_after), 235, 136, 11, MUTE, C);
                break;
            }
            case "type": {
                String[] n = {ctx.getString(R.string.art_title), ctx.getString(R.string.art_heading), ctx.getString(R.string.art_body_text), ctx.getString(R.string.art_caption)};
                float[] z = {34, 22, 15, 11};
                float y = 44;
                for (int i = 0; i < n.length; i++) {
                    label(c, t, n[i], 30, y, z[i], i == 0 ? Color.WHITE : i == 3 ? MUTE : INK, L);
                    label(c, t, Math.round(z[i]) + " sp", 290, y, 11, a, Paint.Align.RIGHT);
                    y += z[i] + 14;
                }
                break;
            }
            case "colour": {
                for (int i = 0; i < 10; i++) {
                    float l = 0.95f - i * 0.085f;
                    int col = Color.HSVToColor(new float[]{250, 0.15f + i * 0.07f, Math.max(0.15f, l)});
                    box(c, f, 20 + i * 28, 24, 44 + i * 28, 64, 6, col);
                }
                label(c, t, "50", 32, 80, 10, MUTE, C);
                label(c, t, "900", 284, 80, 10, MUTE, C);
                box(c, f, 20, 92, 150, 124, 10, Color.parseColor("#1E1E5A"));
                label(c, t, "Aa  4.5 : 1", 85, 113, 14, Color.WHITE, C);
                tick(c, s, 170, 108, Art.GOOD);
                box(c, f, 190, 92, 290, 124, 10, Color.parseColor("#9A9A9A"));
                label(c, t, "Aa  2.6", 240, 113, 14, Color.WHITE, C);
                cross(c, s, 300, 108, Art.BAD);
                break;
            }
            case "mobile": {
                phone(c, s, f, 100, 8, 72, 128);
                // thumb zone
                f.setColor(Color.argb(70, Color.red(a), Color.green(a), Color.blue(a)));
                c.drawCircle(172, 136, 62, f);
                box(c, f, 140, 102, 156, 118, 4, a);
                label(c, t, ctx.getString(R.string.art_easy_reach), 250, 100, 12, INK, C);
                label(c, t, ctx.getString(R.string.art_hard_reach), 250, 36, 12, MUTE, C);
                box(c, f, 30, 50, 66, 86, 6, a);
                label(c, t, "48 dp", 48, 104, 11, INK, C);
                label(c, t, ctx.getString(R.string.art_minimum), 48, 118, 10, MUTE, C);
                break;
            }
            case "motion": {
                s.setColor(MUTE);
                c.drawLine(40, 120, 290, 120, s);
                c.drawLine(40, 120, 40, 20, s);
                Path p = new Path();
                p.moveTo(40, 120);
                p.cubicTo(90, 20, 160, 22, 290, 22);
                s.setColor(a);
                s.setStrokeWidth(3);
                c.drawPath(p, s);
                s.setStrokeWidth(2);
                f.setColor(Color.WHITE);
                float[][] dots = {{40, 120}, {62, 80}, {92, 52}, {140, 34}, {210, 25}, {290, 22}};
                for (float[] d : dots) c.drawCircle(d[0], d[1], 5, f);
                label(c, t, ctx.getString(R.string.art_fast_start), 165, 80, 12, INK, C);
                label(c, t, "200–300 ms", 290, 138, 10, MUTE, Paint.Align.RIGHT);
                break;
            }
            case "states": {
                String[] n = {ctx.getString(R.string.art_empty), ctx.getString(R.string.art_loading), ctx.getString(R.string.art_error), ctx.getString(R.string.art_done)};
                for (int i = 0; i < 4; i++) {
                    float l = 16 + i * 76;
                    phone(c, s, f, l, 14, 60, 100);
                    float cx = l + 30;
                    if (i == 0) {
                        s.setColor(MUTE);
                        c.drawRoundRect(new RectF(cx - 12, 46, cx + 12, 70), 4, 4, s);
                        box(c, f, cx - 16, 82, cx + 16, 92, 5, a);
                    } else if (i == 1) {
                        for (int j = 0; j < 4; j++) bar(c, f, l + 10, 34 + j * 16, 40 - j * 5, MUTE);
                    } else if (i == 2) {
                        s.setColor(Art.BAD);
                        c.drawCircle(cx, 56, 12, s);
                        label(c, t, "!", cx, 61, 14, Art.BAD, C);
                        box(c, f, cx - 16, 82, cx + 16, 92, 5, a);
                    } else {
                        s.setColor(Art.GOOD);
                        c.drawCircle(cx, 60, 14, s);
                        tick(c, s, cx, 60, Art.GOOD);
                    }
                    label(c, t, n[i], cx, 132, 11, INK, C);
                }
                break;
            }
            case "writing": {
                box(c, f, 40, 40, 140, 80, 20, PANEL);
                label(c, t, "OK", 90, 66, 15, INK, C);
                cross(c, s, 155, 44, Art.BAD);
                box(c, f, 180, 40, 290, 80, 20, a);
                label(c, t, ctx.getString(R.string.art_save_draft), 235, 66, 15, Color.BLACK, C);
                tick(c, s, 300, 44, Art.GOOD);
                label(c, t, ctx.getString(R.string.art_says_nothing), 90, 106, 12, MUTE, C);
                label(c, t, ctx.getString(R.string.art_says_what), 235, 106, 12, INK, C);
                break;
            }
            case "laws": {
                f.setColor(Color.WHITE);
                c.drawCircle(40, 100, 6, f);
                s.setColor(MUTE);
                s.setPathEffect(new DashPathEffect(new float[]{6, 6}, 0));
                c.drawLine(48, 96, 268, 32, s);
                c.drawLine(48, 104, 140, 100, s);
                s.setPathEffect(null);
                box(c, f, 140, 78, 200, 122, 12, a);
                label(c, t, ctx.getString(R.string.art_fast), 170, 104, 13, Color.BLACK, C);
                box(c, f, 268, 24, 284, 40, 4, MUTE);
                label(c, t, ctx.getString(R.string.art_slow), 276, 58, 12, MUTE, C);
                label(c, t, ctx.getString(R.string.art_bigger_closer), 30, 30, 13, INK, L);
                break;
            }
            case "wcag": {
                String[] n = {ctx.getString(R.string.art_see_it), ctx.getString(R.string.art_use_it), ctx.getString(R.string.art_understand), ctx.getString(R.string.art_assistive)};
                String[] ic = {"contrast", "mobile", "principles", "wcag"};
                for (int i = 0; i < 4; i++) {
                    float l = 14 + i * 76;
                    box(c, f, l, 22, l + 66, 112, 14, PANEL);
                    Drawable d = icon(ic[i], a);
                    d.setBounds(Math.round(l + 17), 40, Math.round(l + 49), 72);
                    d.draw(c);
                    label(c, t, n[i], l + 33, 96, 10, INK, C);
                }
                label(c, t, ctx.getString(R.string.art_aa_level), 160, 134, 11, MUTE, C);
                break;
            }
            case "review": {
                phone(c, s, f, 120, 14, 80, 116);
                bar(c, f, 132, 36, 50, INK);
                box(c, f, 132, 96, 188, 112, 8, a);
                box(c, f, 14, 30, 108, 70, 14, PANEL);
                label(c, t, ctx.getString(R.string.art_missed_save), 61, 55, 11, INK, C);
                box(c, f, 212, 74, 306, 114, 14, PANEL);
                label(c, t, ctx.getString(R.string.art_goal_one_action), 259, 99, 11, INK, C);
                s.setColor(MUTE);
                c.drawLine(108, 60, 130, 100, s);
                break;
            }
            case "a11y-code": {
                f.setColor(a);
                c.drawCircle(70, 70, 34, f);
                Path p = new Path();
                p.moveTo(62, 54);
                p.lineTo(62, 86);
                p.lineTo(88, 70);
                p.close();
                f.setColor(Color.BLACK);
                c.drawPath(p, f);
                box(c, f, 130, 44, 300, 96, 14, PANEL);
                label(c, t, ctx.getString(R.string.art_play_button), 215, 68, 15, INK, C);
                label(c, t, "contentDescription", 215, 86, 10, MUTE, C);
                s.setColor(MUTE);
                c.drawLine(106, 70, 128, 70, s);
                break;
            }
            case "performance": {
                s.setColor(Art.BAD);
                s.setPathEffect(new DashPathEffect(new float[]{6, 5}, 0));
                c.drawLine(20, 56, 300, 56, s);
                s.setPathEffect(null);
                label(c, t, "16 ms", 300, 50, 11, Art.BAD, Paint.Align.RIGHT);
                float[] hgt = {40, 46, 38, 52, 90, 44, 40, 48, 42, 46, 38, 44};
                for (int i = 0; i < hgt.length; i++) {
                    float x = 24 + i * 23;
                    box(c, f, x, 124 - hgt[i], x + 14, 124, 3, hgt[i] > 68 ? Art.BAD : a);
                }
                break;
            }
            case "responsive": {
                phone(c, s, f, 40, 16, 60, 108);
                for (int i = 0; i < 3; i++) box(c, f, 50, 30 + i * 30, 90, 52 + i * 30, 5, i == 0 ? a : MUTE);
                box(c, f, 150, 26, 290, 124, 12, PANEL);
                s.setColor(MUTE);
                c.drawRoundRect(new RectF(150, 26, 290, 124), 12, 12, s);
                box(c, f, 162, 40, 216, 70, 5, a);
                box(c, f, 224, 40, 278, 70, 5, MUTE);
                box(c, f, 162, 80, 216, 110, 5, MUTE);
                box(c, f, 224, 80, 278, 110, 5, MUTE);
                label(c, t, ctx.getString(R.string.art_one_column), 70, 138, 10, MUTE, C);
                label(c, t, ctx.getString(R.string.art_two_columns), 220, 138, 10, MUTE, C);
                break;
            }
            case "api": {
                phone(c, s, f, 30, 20, 56, 100);
                box(c, f, 230, 30, 296, 110, 10, PANEL);
                for (int i = 0; i < 3; i++) bar(c, f, 242, 46 + i * 20, 42, MUTE);
                s.setColor(a);
                c.drawLine(96, 54, 220, 54, s);
                c.drawLine(212, 48, 220, 54, s);
                c.drawLine(212, 60, 220, 54, s);
                s.setColor(Art.GOOD);
                c.drawLine(220, 90, 96, 90, s);
                c.drawLine(104, 84, 96, 90, s);
                c.drawLine(104, 96, 96, 90, s);
                label(c, t, "GET /recordings", 158, 46, 11, INK, C);
                label(c, t, "200 OK", 158, 108, 12, Art.GOOD, C);
                break;
            }
            case "tokens": {
                String[] n = {"color.primary", "space.16", "radius.pill"};
                for (int i = 0; i < 3; i++) {
                    box(c, f, 16, 22 + i * 36, 136, 48 + i * 36, 13, PANEL);
                    label(c, t, n[i], 76, 40 + i * 36, 11, INK, C);
                }
                s.setColor(MUTE);
                c.drawLine(146, 70, 190, 70, s);
                c.drawLine(182, 64, 190, 70, s);
                c.drawLine(182, 76, 190, 70, s);
                box(c, f, 204, 50, 300, 90, 20, a);
                label(c, t, ctx.getString(R.string.art_button), 252, 76, 14, Color.BLACK, C);
                break;
            }
            case "release": {
                String[] n = {ctx.getString(R.string.art_rel_small_phone), ctx.getString(R.string.art_rel_talkback), ctx.getString(R.string.art_rel_no_surprise), ctx.getString(R.string.art_rel_version)};
                for (int i = 0; i < n.length; i++) {
                    float y = 30 + i * 28;
                    s.setColor(Art.GOOD);
                    c.drawRoundRect(new RectF(40, y - 10, 58, y + 8), 4, 4, s);
                    tick(c, s, 49, y - 1, Art.GOOD);
                    label(c, t, n[i], 70, y + 4, 13, INK, L);
                }
                break;
            }
            case "become": {
                String[] n = {ctx.getString(R.string.art_beginner), ctx.getString(R.string.art_junior), ctx.getString(R.string.art_mid), ctx.getString(R.string.art_senior)};
                for (int i = 0; i < 4; i++) {
                    float l = 20 + i * 72, top = 106 - i * 24;
                    box(c, f, l, top, l + 64, 124, 8, i == 3 ? a : PANEL);
                    label(c, t, n[i], l + 32, top + 18, 11, i == 3 ? Color.BLACK : INK, C);
                }
                f.setColor(Color.WHITE);
                c.drawCircle(276, 20, 8, f);
                label(c, t, ctx.getString(R.string.art_practise), 20, 24, 12, MUTE, L);
                break;
            }
            case "process": {
                String[] n = {ctx.getString(R.string.art_discover), ctx.getString(R.string.art_define), ctx.getString(R.string.art_develop), ctx.getString(R.string.art_deliver)};
                Path p = new Path();
                p.moveTo(14, 66);
                p.lineTo(84, 18);
                p.lineTo(154, 66);
                p.lineTo(84, 114);
                p.close();
                p.moveTo(166, 66);
                p.lineTo(236, 18);
                p.lineTo(306, 66);
                p.lineTo(236, 114);
                p.close();
                s.setColor(a);
                c.drawPath(p, s);
                label(c, t, n[0], 56, 70, 11, INK, C);
                label(c, t, n[1], 120, 70, 11, INK, C);
                label(c, t, n[2], 208, 70, 11, INK, C);
                label(c, t, n[3], 272, 70, 11, INK, C);
                label(c, t, ctx.getString(R.string.art_problem), 84, 134, 10, MUTE, C);
                label(c, t, ctx.getString(R.string.art_solution), 236, 134, 10, MUTE, C);
                break;
            }
            case "masters": {
                String[][] n = {{"Rams", ctx.getString(R.string.art_m_less)}, {"Norman", ctx.getString(R.string.art_m_feedback)}, {"Nielsen", ctx.getString(R.string.art_m_heuristics)}, {"Krug", ctx.getString(R.string.art_m_no_thinking)}, {"Tufte", ctx.getString(R.string.art_m_data_first)}, {"Kare", ctx.getString(R.string.art_m_clear_icons)}};
                for (int i = 0; i < 6; i++) {
                    float l = 16 + (i % 3) * 100, tp = 16 + (i / 3) * 62;
                    box(c, f, l, tp, l + 90, tp + 52, 12, PANEL);
                    label(c, t, n[i][0], l + 45, tp + 23, 13, Color.WHITE, C);
                    label(c, t, n[i][1], l + 45, tp + 40, 10, a, C);
                }
                break;
            }
            case "rams": {
                for (int i = 0; i < 10; i++) {
                    float x = 24 + i * 30;
                    s.setColor(i == 9 ? a : MUTE);
                    c.drawCircle(x, 56, 11, s);
                    label(c, t, String.valueOf(i + 1), x, 61, 11, i == 9 ? a : INK, C);
                }
                label(c, t, ctx.getString(R.string.art_rams_line1), 160, 100, 11, INK, C);
                label(c, t, ctx.getString(R.string.art_rams_line2), 160, 120, 11, a, C);
                break;
            }
            case "apply": {
                for (int i = 0; i < 4; i++) {
                    float l = 14 + i * 77;
                    phone(c, s, f, l, 14, 58, 100);
                    float x = l + 8;
                    if (i == 0) {
                        for (int j = 0; j < 4; j++) box(c, f, x, 26 + j * 20, x + 42, 40 + j * 20, 3, MUTE);
                    } else {
                        box(c, f, x, 28, x + (i >= 2 ? 30 : 42), 36, 3, i >= 2 ? Color.WHITE : MUTE);
                        bar(c, f, x, 46, 40, MUTE);
                        bar(c, f, x, 56, 30, MUTE);
                        box(c, f, x, 92, x + 42, 104, 6, i >= 3 ? a : MUTE);
                        if (i >= 2) bar(c, f, x, 70, 36, i == 3 ? INK : MUTE);
                    }
                    if (i < 3) label(c, t, "›", l + 68, 66, 16, MUTE, C);
                }
                label(c, t, ctx.getString(R.string.art_boxes), 43, 132, 10, MUTE, C);
                label(c, t, ctx.getString(R.string.art_space), 120, 132, 10, MUTE, C);
                label(c, t, ctx.getString(R.string.art_hierarchy), 197, 132, 10, MUTE, C);
                label(c, t, ctx.getString(R.string.art_colour), 274, 132, 10, MUTE, C);
                break;
            }
            case "research": {
                s.setColor(MUTE);
                c.drawLine(160, 14, 160, 126, s);
                c.drawLine(40, 70, 280, 70, s);
                label(c, t, ctx.getString(R.string.art_what_do), 160, 12, 10, MUTE, C);
                label(c, t, ctx.getString(R.string.art_what_say), 160, 138, 10, MUTE, C);
                label(c, t, ctx.getString(R.string.art_why), 4, 74, 10, MUTE, L);
                label(c, t, ctx.getString(R.string.art_how_many), 316, 74, 10, MUTE, Paint.Align.RIGHT);
                String[][] m = {{ctx.getString(R.string.art_usability_test), "110", "40"}, {ctx.getString(R.string.art_analytics), "232", "38"}, {ctx.getString(R.string.art_interviews), "100", "104"}, {ctx.getString(R.string.art_survey), "232", "104"}, {ctx.getString(R.string.art_ab_test), "232", "62"}};
                for (String[] q : m) {
                    float x = Float.parseFloat(q[1]), y = Float.parseFloat(q[2]);
                    f.setColor(a);
                    c.drawCircle(x - 34, y - 4, 4, f);
                    label(c, t, q[0], x - 26, y, 11, INK, L);
                }
                break;
            }
            case "interviews": {
                f.setColor(a);
                c.drawCircle(60, 70, 16, f);
                c.drawRoundRect(new RectF(36, 92, 84, 128), 20, 20, f);
                f.setColor(INK);
                c.drawCircle(260, 70, 16, f);
                c.drawRoundRect(new RectF(236, 92, 284, 128), 20, 20, f);
                box(c, f, 82, 16, 232, 50, 14, PANEL);
                label(c, t, ctx.getString(R.string.art_tell_me), 157, 38, 11, INK, C);
                label(c, t, ctx.getString(R.string.art_past_specific), 160, 80, 11, MUTE, C);
                break;
            }
            case "usability": {
                for (int i = 0; i < 5; i++) {
                    float x = 40 + i * 30;
                    f.setColor(a);
                    c.drawCircle(x, 50, 9, f);
                    c.drawRoundRect(new RectF(x - 11, 62, x + 11, 82), 10, 10, f);
                }
                label(c, t, ctx.getString(R.string.art_five_people), 100, 106, 12, INK, C);
                box(c, f, 200, 30, 300, 50, 6, PANEL);
                box(c, f, 200, 30, 285, 50, 6, Art.GOOD);
                label(c, t, ctx.getString(R.string.art_most_found), 250, 72, 11, INK, C);
                label(c, t, ctx.getString(R.string.art_test_fix), 250, 92, 11, MUTE, C);
                break;
            }
            case "synthesis": {
                int[] cols = {Color.parseColor("#F5D76E"), Color.parseColor("#9FD8FF"), Color.parseColor("#C5B3FF")};
                for (int g = 0; g < 3; g++) {
                    float l = 18 + g * 100;
                    s.setColor(MUTE);
                    c.drawRoundRect(new RectF(l, 14, l + 88, 120), 10, 10, s);
                    for (int i = 0; i < 4; i++) box(c, f, l + 8 + (i % 2) * 38, 24 + (i / 2) * 36, l + 42 + (i % 2) * 38, 54 + (i / 2) * 36, 3, cols[g]);
                    label(c, t, ctx.getString(R.string.art_finding, g + 1), l + 44, 136, 10, INK, C);
                }
                break;
            }
            case "metrics": {
                String[] n = {"H", "E", "A", "R", "T"};
                String[] w = {ctx.getString(R.string.art_happy), ctx.getString(R.string.art_engaged), ctx.getString(R.string.art_adopt), ctx.getString(R.string.art_return), ctx.getString(R.string.art_task)};
                float[] hv = {70, 54, 40, 62, 84};
                for (int i = 0; i < 5; i++) {
                    float x = 30 + i * 58;
                    box(c, f, x, 112 - hv[i], x + 34, 112, 6, i == 4 ? a : PANEL);
                    label(c, t, n[i], x + 17, 104, 14, i == 4 ? Color.BLACK : INK, C);
                    label(c, t, w[i], x + 17, 130, 10, MUTE, C);
                }
                break;
            }
            default: {
                // Blueprint home: a drafting grid with a screen sketched on it
                s.setColor(Color.argb(60, Color.red(a), Color.green(a), Color.blue(a)));
                s.setStrokeWidth(1);
                for (int x = 0; x <= 320; x += 16) c.drawLine(x, 0, x, 140, s);
                for (int y = 0; y <= 140; y += 16) c.drawLine(0, y, 320, y, s);
                s.setStrokeWidth(2);
                s.setColor(a);
                c.drawRoundRect(new RectF(200, 14, 262, 128), 12, 12, s);
                c.drawLine(210, 34, 250, 34, s);
                c.drawRoundRect(new RectF(210, 44, 252, 72), 4, 4, s);
                c.drawLine(210, 84, 244, 84, s);
                c.drawLine(210, 94, 236, 94, s);
                c.drawRoundRect(new RectF(210, 106, 252, 118), 6, 6, s);
                s.setPathEffect(new DashPathEffect(new float[]{4, 4}, 0));
                c.drawLine(190, 14, 190, 128, s);
                c.drawLine(272, 44, 272, 72, s);
                s.setPathEffect(null);
                label(c, t, "48", 280, 62, 10, a, L);
            }
        }
    }
}
