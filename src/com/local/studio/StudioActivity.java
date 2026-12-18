package com.local.studio;

import android.app.Activity;
import android.app.ActivityManager;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.ConnectivityManager;
import android.net.LinkAddress;
import android.net.LinkProperties;
import android.net.Network;
import android.net.Uri;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.os.StatFs;
import android.provider.Settings;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.Base64;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;
import org.json.JSONTokener;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.security.MessageDigest;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Blueprint (was Studio): a design and build handbook plus pocket tools for a product designer and a product engineer.
 * Design: screen facts, contrast checker, colour scale, grid overlay.
 * Build: web preview (with Chrome DevTools), API tester, text tools, device info.
 * Everything runs on the phone; nothing is sent anywhere except the requests you make yourself.
 */
public class StudioActivity extends Activity {

    private static final int BG = Color.BLACK;
    private static final int CARD = Color.parseColor("#161616");
    private static final int FG = Color.WHITE;
    private static final int DIM = Color.parseColor("#9A9A9A");
    private int ACCENT; // the phone's accent colour, set in onCreate
    private static final int GOOD = Color.parseColor("#7FD8A8");
    private static final int BAD = Color.parseColor("#FF6B6B");

    private final ExecutorService pool = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());

    private float dp;
    private LinearLayout page;
    private TextView title;
    private TextView back;
    private ScrollView scroll;
    private LinearLayout content;
    private FrameLayout body;
    private LinearLayout tabs;
    private int tab;
    private String tool;           // open tool, or null for the list
    private WebView web;           // the web preview, while open
    private Handbook hb;           // guides, in the phone's language

    private SharedPreferences prefs() {
        return getSharedPreferences("studio", MODE_PRIVATE);
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        ACCENT = getColor(android.R.color.system_accent1_200);
        dp = getResources().getDisplayMetrics().density;
        // Edge to edge, as Android 15+ requires for apps targeting it: the app draws behind the status
        // and navigation bars and pads itself by their size (and the keyboard's) below.
        if (Build.VERSION.SDK_INT >= 30) getWindow().setDecorFitsSystemWindows(false);
        else {
            getWindow().setStatusBarColor(BG);
            getWindow().setNavigationBarColor(Color.parseColor("#0D0D0D"));
        }
        // The web preview can be inspected from a computer: chrome://inspect in Chrome.
        WebView.setWebContentsDebuggingEnabled(true);

        page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setBackgroundColor(BG);
        if (Build.VERSION.SDK_INT < 30) page.setFitsSystemWindows(true);

        // iOS-style: "‹ Previous screen" in the accent colour above a large bold title.
        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.VERTICAL);
        head.setPaddingRelative(px(8), px(8), px(20), px(6));
        back = text("‹  " + getString(R.string.app_name), 16, ACCENT);
        back.setTextDirection(View.TEXT_DIRECTION_LOCALE);   // the chevron mirrors in right-to-left languages
        back.setGravity(Gravity.CENTER_VERTICAL);
        back.setMinHeight(px(44));
        back.setPaddingRelative(px(8), 0, px(12), 0);
        back.setContentDescription(getString(R.string.back));
        back.setOnClickListener(v -> onBackPressed());
        back.setVisibility(View.GONE);
        head.addView(back, new LinearLayout.LayoutParams(-2, -2));
        title = text(getString(R.string.app_name), 30, FG);
        title.setTextDirection(View.TEXT_DIRECTION_LOCALE);   // a Latin app name still lines up with the language
        title.setAccessibilityHeading(true);
        title.setPaddingRelative(px(12), px(8), 0, 0);
        title.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        head.addView(title, new LinearLayout.LayoutParams(-1, -2));
        page.addView(head);

        body = new FrameLayout(this);
        scroll = new ScrollView(this);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPaddingRelative(px(20), px(4), px(20), px(28));
        scroll.addView(content);
        body.addView(scroll, new FrameLayout.LayoutParams(-1, -1));
        page.addView(body, new LinearLayout.LayoutParams(-1, 0, 1));

        tabs = new LinearLayout(this);
        tabs.setBackgroundColor(Color.parseColor("#0D0D0D"));
        tabs.setPaddingRelative(0, px(6), 0, px(6));
        page.addView(tabs, new LinearLayout.LayoutParams(-1, -2));

        setContentView(page);
        if (Build.VERSION.SDK_INT >= 30) {
            int tabsTop = tabs.getPaddingTop(), tabsBottom = tabs.getPaddingBottom();
            page.setOnApplyWindowInsetsListener((v, in) -> {
                android.graphics.Insets bars = in.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                android.graphics.Insets ime = in.getInsets(WindowInsets.Type.ime());
                boolean typing = ime.bottom > bars.bottom;
                // the tab bar's own colour runs under the navigation bar; with the keyboard up, it moves above it
                page.setPadding(bars.left, bars.top, bars.right, typing ? ime.bottom : 0);
                tabs.setPaddingRelative(0, tabsTop, 0, tabsBottom + (typing ? 0 : bars.bottom));
                return WindowInsets.CONSUMED;
            });
        }

        A11y.watch(this);
        hb = new Handbook(getResources());
        loadTools();
        migrateTicks();
        tab = prefs().getInt("tab", 0);
        showList();
    }

    // ---- helpers ---------------------------------------------------------------------------------

    private int px(float v) {
        return Math.round(v * dp);
    }

    private TextView text(String s, float size, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        return t;
    }

    private GradientDrawable round(int color, float r) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(r);
        return d;
    }

    private TextView lastLabel;

    private TextView label(String s) {
        TextView t = text(s, 14, DIM);
        lastLabel = t;
        t.setPaddingRelative(0, px(14), 0, px(6));
        content.addView(t);
        return t;
    }

    private TextView note(String s) {
        TextView t = text(s, 13, DIM);
        t.setLineSpacing(0, 1.2f);
        t.setPaddingRelative(0, px(14), 0, 0);
        content.addView(t);
        return t;
    }

    private EditText input(String hint, String value, boolean multi) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setText(value);
        e.setTextColor(FG);
        e.setHintTextColor(Color.parseColor("#9A9A9A"));
        e.setTextSize(15);
        e.setBackground(round(CARD, px(14)));
        e.setPaddingRelative(px(14), px(10), px(14), px(10));
        e.setMinHeight(px(48));
        if (multi) {
            e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                    | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
            e.setMinLines(3);
            e.setGravity(Gravity.TOP | Gravity.START);
            e.setTypeface(Typeface.MONOSPACE);
            e.setTextSize(13);
        } else {
            e.setSingleLine(true);
            e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        }
        return e;
    }

    private TextView button(String s, boolean primary) {
        TextView t = text(s, 14, primary ? Color.BLACK : FG);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setGravity(Gravity.CENTER);
        t.setPaddingRelative(px(16), px(11), px(16), px(11));
        t.setBackground(round(primary ? FG : Color.parseColor("#222222"), px(20)));
        t.setMinHeight(px(44));
        return t;
    }

    /** A wrapping row of buttons. */
    private LinearLayout buttonRow(TextView... bs) {
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout r = new LinearLayout(this);
        for (TextView b : bs) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.setMargins(0, px(8), 0, 0);
            lp.setMarginEnd(px(8));
            r.addView(b, lp);
        }
        hs.addView(r);
        content.addView(hs);
        return r;
    }

    private void add(View v) {
        if (v instanceof EditText && lastLabel != null) {
            // the field is announced with its label (WCAG 1.3.1, 3.3.2)
            if (v.getId() == View.NO_ID) v.setId(View.generateViewId());
            lastLabel.setLabelFor(v.getId());
            lastLabel = null;
        }
        content.addView(v, new LinearLayout.LayoutParams(-1, -2));
    }

    private void copy(String what, String s) {
        ClipboardManager cm = getSystemService(ClipboardManager.class);
        cm.setPrimaryClip(ClipData.newPlainText(what, s));
        Toast.makeText(this, getString(R.string.copied, what), Toast.LENGTH_SHORT).show();
    }

    private void hideKeyboard() {
        View f = getCurrentFocus();
        if (f != null) getSystemService(InputMethodManager.class).hideSoftInputFromWindow(f.getWindowToken(), 0);
    }

    /** A two-column fact row. */
    private void fact(LinearLayout box, String k, String v) {
        LinearLayout r = new LinearLayout(this);
        r.setPaddingRelative(0, px(7), 0, px(7));
        TextView kt = text(k, 14, DIM);
        r.addView(kt, new LinearLayout.LayoutParams(0, -2, 1));
        TextView vt = text(v, 14, FG);
        vt.setGravity(Gravity.END);
        vt.setTextIsSelectable(true);
        r.addView(vt, new LinearLayout.LayoutParams(0, -2, 1.3f));
        box.addView(r);
    }

    private LinearLayout box() {
        LinearLayout b = new LinearLayout(this);
        b.setOrientation(LinearLayout.VERTICAL);
        b.setBackground(round(CARD, px(18)));
        b.setPaddingRelative(px(16), px(8), px(16), px(8));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, px(6), 0, 0);
        content.addView(b, lp);
        return b;
    }

    // ---- list and tabs ---------------------------------------------------------------------------

    // {key, name, description}; filled from resources in onCreate so they follow the phone's language
    private String[][] DESIGN, BUILD;

    private void loadTools() {
        DESIGN = new String[][]{
                toolRow("screen", R.string.tool_screen, R.string.tool_screen_desc),
                toolRow("contrast", R.string.tool_contrast, R.string.tool_contrast_desc),
                toolRow("palette", R.string.tool_palette, R.string.tool_palette_desc),
                toolRow("grid", R.string.tool_grid, R.string.tool_grid_desc),
                toolRow("type", R.string.tool_type, R.string.tool_type_desc),
                toolRow("checklist", R.string.tool_checklist, R.string.tool_checklist_desc),
        };
        BUILD = new String[][]{
                toolRow("web", R.string.tool_web, R.string.tool_web_desc),
                toolRow("api", R.string.tool_api, R.string.tool_api_desc),
                toolRow("text", R.string.tool_text, R.string.tool_text_desc),
                toolRow("device", R.string.tool_device, R.string.tool_device_desc),
        };
    }

    private String[] toolRow(String key, int name, int desc) {
        return new String[]{key, getString(name), getString(desc)};
    }

    /** The localized name of a tool, for the title bar. */
    private String toolName(String key) {
        String[] t = findTool(key);
        return t == null ? "" : t[1];
    }

    private void showTabs() {
        tabs.removeAllViews();
        String[] names = {getString(R.string.tab_design), getString(R.string.tab_build)};
        for (int i = 0; i < names.length; i++) {
            final int idx = i;
            TextView b = text(names[i], 15, i == tab ? FG : DIM);
            b.setGravity(Gravity.CENTER);
            b.setPaddingRelative(0, px(10), 0, px(10));
            if (i == tab) b.setTypeface(Typeface.DEFAULT_BOLD);
            View bar = new View(this);
            bar.setBackground(round(i == tab ? ACCENT : Color.TRANSPARENT, px(2)));
            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setGravity(Gravity.CENTER_HORIZONTAL);
            col.addView(b, new LinearLayout.LayoutParams(-1, -2));
            col.addView(bar, new LinearLayout.LayoutParams(px(24), px(3)));
            TabIcons.apply(col, new String[]{"design", "code"}[i], ACCENT);
            col.setContentDescription(names[i]);
            col.setSelected(i == tab);
            col.setStateDescription(i == tab ? getString(R.string.state_selected) : null);
            col.setOnClickListener(v -> {
                tab = idx;
                prefs().edit().putInt("tab", idx).apply();
                showList();
            });
            tabs.addView(col, new LinearLayout.LayoutParams(0, -2, 1));
        }
    }

    private void showList() {
        closeWeb();
        tool = null;
        hideKeyboard();
        back.setVisibility(View.GONE);
        title.setText(R.string.app_name);
        tabs.setVisibility(View.VISIBLE);
        showTabs();
        content.removeAllViews();
        scroll.scrollTo(0, 0);
        TextView sub = text(getString(tab == 0 ? R.string.list_sub_design : R.string.list_sub_build), 14, DIM);
        sub.setLineSpacing(0, 1.2f);
        sub.setPaddingRelative(px(4), 0, 0, px(10));
        content.addView(sub);
        EditText q = input(getString(R.string.search_hint), query, false);
        q.setContentDescription(getString(R.string.search_hint));
        q.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        content.addView(q, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        content.addView(list);
        q.addTextChangedListener(new Watcher(() -> {
            query = q.getText().toString();
            drawList(list);
        }));
        drawList(list);
    }

    private String query = "";

    private void drawList(LinearLayout list) {
        list.removeAllViews();
        String f = query.trim().toLowerCase(Locale.ROOT);
        int found = 0;
        boolean head = false;
        String lastGroup = "";
        if (f.isEmpty()) {
            // a picture banner at the top of the tab
            LinearLayout ban = new LinearLayout(this);
            ban.setOrientation(LinearLayout.VERTICAL);
            ban.setBackground(round(CARD, px(20)));
            ban.setClipToOutline(true);
            ban.addView(Art.illustration(this, "home", ACCENT), new LinearLayout.LayoutParams(-1, -2));
            int gc = (tab == 0 ? hb.design : hb.build).length, tc = (tab == 0 ? DESIGN : BUILD).length;
            TextView bt = text(getString(tab == 0 ? R.string.banner_design : R.string.banner_build), 17, FG);
            bt.setTypeface(Typeface.DEFAULT_BOLD);
            bt.setPaddingRelative(px(18), px(12), px(18), 0);
            ban.addView(bt);
            TextView bc = text(getString(R.string.banner_counts, gc, tc), 14, DIM);
            bc.setPaddingRelative(px(18), px(2), px(18), px(16));
            ban.addView(bc);
            LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(-1, -2);
            bl.setMargins(0, px(14), 0, 0);
            list.addView(ban, bl);
        }
        for (Handbook.Guide g : tab == 0 ? hb.design : hb.build) {
            if (!f.isEmpty() && !matches(g, f)) continue;
            if (!head && !f.isEmpty()) list.addView(sectionTitle(getString(R.string.section_guides)));
            head = true;
            if (f.isEmpty() && !getString(Handbook.group(g.id)).equals(lastGroup)) {
                lastGroup = getString(Handbook.group(g.id));
                list.addView(sectionTitle(lastGroup));
            }
            list.addView(listRow(g.id, g.title, g.blurb, null, () -> open("guide:" + g.id, g.title)));
            found++;
        }
        head = false;
        for (String[] t : tab == 0 ? DESIGN : BUILD) {
            if (!f.isEmpty() && !(t[1] + " " + t[2]).toLowerCase(Locale.ROOT).contains(f)) continue;
            if (!head) {
                list.addView(sectionTitle(getString(R.string.section_tools)));
                head = true;
            }
            list.addView(listRow(t[0], t[1], t[2], "grid".equals(t[0]) && GridService.running ? getString(R.string.badge_on) : null, () -> open(t[0], t[1])));
            found++;
        }
        if (found == 0) {
            TextView none = text(getString(R.string.no_matches, query.trim()), 14, DIM);
            none.setPaddingRelative(px(4), px(18), 0, 0);
            list.addView(none);
        }
        list.setContentDescription(f.isEmpty() ? null : getString(R.string.n_results, found));
        list.setAccessibilityLiveRegion(f.isEmpty() ? View.ACCESSIBILITY_LIVE_REGION_NONE : View.ACCESSIBILITY_LIVE_REGION_POLITE);
    }

    private static boolean matches(Handbook.Guide g, String f) {
        if ((g.title + " " + g.blurb).toLowerCase(Locale.ROOT).contains(f)) return true;
        for (String[] sec : g.sections) for (String l : sec) if (l.toLowerCase(Locale.ROOT).contains(f)) return true;
        return false;
    }

    private TextView sectionTitle(String s) {
        TextView t = text(s, 20, FG);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setAccessibilityHeading(true);
        t.setPaddingRelative(px(4), px(24), 0, px(2));
        return t;
    }

    /** A card row with a title, description and chevron; opens something. */
    private View listRow(String key, String name, String desc, String badge, Runnable go) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPaddingRelative(px(14), px(16), px(8), px(16));
        TextView n = text(name, 17, FG);
        n.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        c.addView(n);
        TextView d = text(desc, 14, DIM);
        d.setLineSpacing(0, 1.15f);
        d.setPaddingRelative(0, px(4), 0, 0);
        c.addView(d);
        if (badge != null) {
            TextView on = text(badge, 13, ACCENT);
            on.setPaddingRelative(0, px(4), 0, 0);
            c.addView(on);
        }
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackground(round(CARD, px(18)));
        row.setPaddingRelative(0, 0, px(14), 0);
        row.setMinimumHeight(px(64));
        // icon tile: the icon in the accent colour on a soft tint of it
        View tile = new View(this);
        tile.setBackground(round(Color.argb(46, Color.red(ACCENT), Color.green(ACCENT), Color.blue(ACCENT)), px(14)));
        tile.setForeground(new android.graphics.drawable.InsetDrawable(Art.icon(key, ACCENT), px(11)));
        tile.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(px(46), px(46));
        tl.setMarginStart(px(14));
        row.addView(tile, tl);
        row.addView(c, new LinearLayout.LayoutParams(0, -2, 1));
        TextView ch = text("›", 22, DIM);
        ch.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        row.addView(ch);
        row.setClickable(true);
        row.setFocusable(true);
        row.setForeground(getDrawable(android.R.drawable.list_selector_background));
        row.setContentDescription(badge != null ? getString(R.string.row_description_badge, name, desc, badge)
                : getString(R.string.row_description, name, desc));
        row.setOnClickListener(v -> go.run());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, px(10), 0, 0);
        row.setLayoutParams(lp);
        return row;
    }

    private void open(String id, String name) {
        tool = id;
        back.setText("‹  " + getString(R.string.app_name));
        back.setContentDescription(getString(R.string.back_to, getString(R.string.app_name)));
        back.setVisibility(View.VISIBLE);
        title.setText(name);
        tabs.setVisibility(View.GONE);
        content.removeAllViews();
        scroll.scrollTo(0, 0);
        if (id.startsWith("guide:")) {
            for (Handbook.Guide g : hb.design) if (id.equals("guide:" + g.id)) guide(g);
            for (Handbook.Guide g : hb.build) if (id.equals("guide:" + g.id)) guide(g);
            return;
        }
        switch (id) {
            case "type": typeScale(); break;
            case "checklist": checklist(); break;
            case "screen": screen(); break;
            case "contrast": contrast(); break;
            case "palette": palette(); break;
            case "grid": grid(); break;
            case "web": webPreview(); break;
            case "api": api(); break;
            case "text": textTools(); break;
            case "device": device(); break;
        }
    }

    @Override
    public void onBackPressed() {
        goBack();
    }

    /** Back: the web preview's history first, then from a tool or guide to the list, then out. */
    private void goBack() {
        if (web != null && web.canGoBack()) {
            web.goBack();
        } else if (tool != null) {
            showList();
        } else {
            finish();
        }
    }

    @Override
    public void onConfigurationChanged(Configuration c) {
        super.onConfigurationChanged(c);
        if ("screen".equals(tool)) open("screen", toolName("screen"));
    }

    @Override
    protected void onDestroy() {
        closeWeb();
        pool.shutdownNow();
        super.onDestroy();
    }

    // ---- Guides ----------------------------------------------------------------------------------

    private void guide(Handbook.Guide g) {
        LinearLayout pic = new LinearLayout(this);
        pic.setBackground(round(CARD, px(20)));
        pic.setPaddingRelative(px(10), px(14), px(10), px(10));
        pic.addView(Art.illustration(this, g.id, ACCENT), new LinearLayout.LayoutParams(-1, -2));
        LinearLayout.LayoutParams pl = new LinearLayout.LayoutParams(-1, -2);
        pl.setMargins(0, px(4), 0, px(16));
        content.addView(pic, pl);
        TextView blurb = text(g.blurb, 16, Color.parseColor("#DEDEDE"));
        blurb.setLineSpacing(0, 1.3f);
        blurb.setPaddingRelative(px(4), 0, px(4), px(4));
        content.addView(blurb);
        int n = 0;
        for (String[] sec : g.sections) {
            content.addView(sectionTitle(sec[0]));
            LinearLayout b = box();
            for (int i = 1; i < sec.length; i++) {
                if (i > 1) {
                    View d = new View(this);
                    d.setBackgroundColor(Color.parseColor("#262626"));
                    b.addView(d, new LinearLayout.LayoutParams(-1, 1));
                }
                b.addView(point(sec[i]));
                n++;
            }
        }
        String[] tool = findTool(g.tool);
        if (tool != null) {
            content.addView(sectionTitle(getString(R.string.try_it)));
            content.addView(listRow(tool[0], tool[1], tool[2], null, () -> open(tool[0], tool[1])));
        }
        note(getString(R.string.guide_footer, n));
    }

    private String[] findTool(String id) {
        if (id == null) return null;
        for (String[] t : DESIGN) if (t[0].equals(id)) return t;
        for (String[] t : BUILD) if (t[0].equals(id)) return t;
        return null;
    }

    /** One point of a guide; rule, do and avoid lines get a labelled tag (text, not just colour). */
    private View point(String line) {
        String tag = null, spoken = null;
        int tc = 0;
        if (line.startsWith(Handbook.RULE)) {
            tag = getString(R.string.tag_rule);
            spoken = getString(R.string.tag_rule_spoken);
            tc = ACCENT;
        } else if (line.startsWith(Handbook.DO)) {
            tag = getString(R.string.tag_do);
            spoken = getString(R.string.tag_do_spoken);
            tc = GOOD;
        } else if (line.startsWith(Handbook.AVOID)) {
            tag = getString(R.string.tag_avoid);
            spoken = getString(R.string.tag_avoid_spoken);
            tc = BAD;
        }
        if (tag != null) line = line.substring(Handbook.RULE.length());
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.VERTICAL);
        r.setPaddingRelative(0, px(12), 0, px(12));
        if (tag != null) {
            TextView t = text(tag, 12, Color.BLACK);
            t.setTypeface(Typeface.DEFAULT_BOLD);
            t.setLetterSpacing(0.08f);
            t.setPaddingRelative(px(8), px(2), px(8), px(2));
            t.setBackground(round(tc, px(6)));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.setMargins(0, 0, 0, px(6));
            r.addView(t, lp);
        }
        TextView body = text(line, 15, FG);
        body.setLineSpacing(0, 1.3f);
        body.setTextIsSelectable(true);
        r.addView(body);
        r.setFocusable(true);
        r.setContentDescription(tag == null ? line : getString(R.string.tag_spoken, spoken, line));
        return r;
    }

    // ---- Design: type scale ----------------------------------------------------------------------

    private void typeScale() {
        float base = prefs().getFloat("t_base", 16f);
        int ri = prefs().getInt("t_ratio", 1);
        float[] ratios = {1.2f, 1.25f, 1.333f, 1.5f};
        label(getString(R.string.ts_base_label));
        EditText in = input("16", trim(base), false);
        in.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        add(in);
        label(getString(R.string.ts_ratio_label));
        chooser(new String[]{getString(R.string.ts_ratio_calm), "1.25", "1.333", getString(R.string.ts_ratio_bold)}, ri, i -> {
            prefs().edit().putInt("t_ratio", i).apply();
            open("type", toolName("type"));
        });
        LinearLayout out = box();
        TextView copyCss = button(getString(R.string.copy_as_css), false), copyXml = button(getString(R.string.copy_as_xml), false);
        buttonRow(copyCss, copyXml);
        StringBuilder css = new StringBuilder(), xml = new StringBuilder();
        // {CSS / XML name, power of the ratio}; the shown names come from resources
        String[][] steps = {{"display", "4"}, {"title-1", "3"}, {"title-2", "2"}, {"title-3", "1"}, {"body", "0"}, {"small", "-1"}, {"caption", "-2"}};
        int[] stepNames = {R.string.ts_display, R.string.ts_title1, R.string.ts_title2, R.string.ts_title3, R.string.ts_body, R.string.ts_small, R.string.ts_caption};
        Runnable draw = () -> {
            out.removeAllViews();
            css.setLength(0);
            xml.setLength(0);
            float b;
            try {
                b = Float.parseFloat(in.getText().toString());
            } catch (Exception e) {
                return;
            }
            if (b < 8 || b > 40) return;
            prefs().edit().putFloat("t_base", b).apply();
            float r = ratios[ri];
            for (int si = 0; si < steps.length; si++) {
                String[] st = steps[si];
                int k = Integer.parseInt(st[1]);
                float size = Math.round(b * (float) Math.pow(r, k));
                float lh = Math.round(size * (k >= 2 ? 1.2f : k >= 0 ? 1.45f : 1.35f));
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.VERTICAL);
                row.setPaddingRelative(0, px(10), 0, px(10));
                TextView sample = text(getString(stepNames[si]), size, FG);
                if (k >= 1) sample.setTypeface(Typeface.DEFAULT_BOLD);
                row.addView(sample);
                TextView meta = text(getString(size < 12 ? R.string.ts_meta_small : R.string.ts_meta, trim(size), trim(lh)), 13, size < 12 ? BAD : DIM);
                row.addView(meta);
                out.addView(row);
                String key = st[0];
                css.append("  --font-").append(key).append(": ").append(trim(size / 16f)).append("rem; /* ").append(trim(size)).append("px, line ")
                        .append(trim(lh)).append(" */\n");
                xml.append("<dimen name=\"text_").append(key.replace("-", "_")).append("\">").append(trim(size)).append("sp</dimen>\n");
            }
        };
        in.addTextChangedListener(new Watcher(draw));
        copyCss.setOnClickListener(v -> copy(getString(R.string.clip_type_scale), ":root {\n" + css + "}"));
        copyXml.setOnClickListener(v -> copy(getString(R.string.clip_type_scale), xml.toString()));
        draw.run();
        note(getString(R.string.ts_note));
    }

    // ---- Design: review checklist ----------------------------------------------------------------

    private void checklist() {
        TextView score = text("", 17, FG);
        score.setTypeface(Typeface.DEFAULT_BOLD);
        score.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        score.setPaddingRelative(px(4), 0, 0, px(4));
        content.addView(score);
        TextView how = text(getString(R.string.ck_how), 14, DIM);
        how.setLineSpacing(0, 1.2f);
        how.setPaddingRelative(px(4), 0, px(4), 0);
        content.addView(how);
        int total = 0;
        for (int[] g : Handbook.CHECKLIST) total += g.length - 1;
        final int all = total;
        Runnable count = () -> {
            int done = 0;
            for (int[] g : Handbook.CHECKLIST)
                for (int i = 1; i < g.length; i++) if (prefs().getBoolean(ckKey(g[i]), false)) done++;
            score.setText(getString(done == all ? R.string.ck_score_ready : R.string.ck_score, done, all));
        };
        for (int[] g : Handbook.CHECKLIST) {
            content.addView(sectionTitle(getString(g[0])));
            LinearLayout b = box();
            for (int i = 1; i < g.length; i++) {
                String item = ckKey(g[i]);
                android.widget.CheckBox cb = new android.widget.CheckBox(this);
                cb.setText(g[i]);
                cb.setTextSize(15);
                cb.setTextColor(FG);
                cb.setButtonTintList(android.content.res.ColorStateList.valueOf(ACCENT));
                cb.setMinHeight(px(48));
                cb.setPaddingRelative(px(6), px(8), 0, px(8));
                cb.setChecked(prefs().getBoolean(item, false));
                cb.setOnCheckedChangeListener((v, on) -> {
                    prefs().edit().putBoolean(item, on).apply();
                    count.run();
                });
                b.addView(cb);
            }
        }
        TextView clear = button(getString(R.string.ck_clear), false);
        clear.setOnClickListener(v -> {
            SharedPreferences.Editor e = prefs().edit();
            for (int[] g : Handbook.CHECKLIST) for (int i = 1; i < g.length; i++) e.remove(ckKey(g[i]));
            e.apply();
            open("checklist", toolName("checklist"));
        });
        buttonRow(clear);
        count.run();
        note(getString(R.string.ck_note));
    }

    /** Ticks are saved under the item's resource name, so they survive a change of language. */
    private String ckKey(int id) {
        return "ck:" + getResources().getResourceEntryName(id);
    }

    /** Ticks used to be saved under the English text of the item; move them to the new keys once. */
    private void migrateTicks() {
        SharedPreferences p = prefs();
        if (p.getBoolean("ck_keys_v2", false)) return;
        Configuration cfg = new Configuration(getResources().getConfiguration());
        cfg.setLocale(Locale.ENGLISH);
        android.content.res.Resources en = createConfigurationContext(cfg).getResources();
        SharedPreferences.Editor e = p.edit();
        for (int[] g : Handbook.CHECKLIST)
            for (int i = 1; i < g.length; i++) {
                String old = "ck:" + en.getString(g[i]);
                if (p.contains(old)) {
                    e.putBoolean(ckKey(g[i]), p.getBoolean(old, false));
                    e.remove(old);
                }
            }
        e.putBoolean("ck_keys_v2", true).apply();
    }

    // ---- Design: screen --------------------------------------------------------------------------

    private void screen() {
        android.util.DisplayMetrics m = getResources().getDisplayMetrics();
        Rect bounds = getWindowManager().getCurrentWindowMetrics().getBounds();
        WindowInsets ins = getWindowManager().getCurrentWindowMetrics().getWindowInsets();
        android.graphics.Insets bars = ins.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
        Configuration c = getResources().getConfiguration();
        int wdp = Math.round(bounds.width() / m.density), hdp = Math.round(bounds.height() / m.density);
        String cls = getString(c.smallestScreenWidthDp < 600 ? R.string.sc_compact : c.smallestScreenWidthDp < 840 ? R.string.sc_medium : R.string.sc_expanded);

        label(getString(R.string.sc_this_screen));
        LinearLayout b = box();
        fact(b, getString(R.string.sc_size), wdp + " × " + hdp + " dp");
        fact(b, getString(R.string.sc_pixels), bounds.width() + " × " + bounds.height() + " px");
        fact(b, getString(R.string.sc_density), m.densityDpi + " dpi · " + trim(m.density) + "x");
        fact(b, getString(R.string.sc_smallest_width), c.smallestScreenWidthDp + " dp · " + cls);
        fact(b, getString(R.string.sc_status_bar), Math.round(bars.top / m.density) + " dp");
        fact(b, getString(R.string.sc_bottom_bar), Math.round(bars.bottom / m.density) + " dp");
        fact(b, getString(R.string.sc_text_scale), c.fontScale == 1f ? getString(R.string.sc_text_scale_default, trim(c.fontScale)) : trim(c.fontScale) + "x");
        fact(b, getString(R.string.sc_refresh_rate), Math.round(getDisplay().getRefreshRate()) + " Hz");
        fact(b, getString(R.string.sc_dark_mode), getString((c.uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES ? R.string.on : R.string.off));
        fact(b, getString(R.string.sc_orientation), getString(c.orientation == Configuration.ORIENTATION_LANDSCAPE ? R.string.sc_landscape : R.string.sc_portrait));

        label("dp ↔ px");
        EditText val = input(getString(R.string.sc_number_hint), "16", false);
        val.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        add(val);
        TextView out = text("", 15, FG);
        out.setPaddingRelative(px(4), px(10), 0, 0);
        out.setTextIsSelectable(true);
        content.addView(out);
        TextWatcher w = new Watcher(() -> {
            try {
                float v = Float.parseFloat(val.getText().toString());
                out.setText(trim(v) + " dp = " + trim(v * m.density) + " px\n"
                        + trim(v) + " px = " + trim(v / m.density) + " dp\n"
                        + getString(R.string.sc_sp_line, trim(v), trim(v * m.density * c.fontScale)));
            } catch (Exception e) {
                out.setText("");
            }
        });
        val.addTextChangedListener(w);
        w.afterTextChanged(null);

        label(getString(R.string.sc_touch_label));
        View t48 = new View(this);
        t48.setBackground(round(ACCENT, px(8)));
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.addView(t48, new LinearLayout.LayoutParams(px(48), px(48)));
        TextView tl = text(getString(R.string.sc_touch_text), 13, DIM);
        tl.setPaddingRelative(px(8), 0, 0, 0);
        row.addView(tl, new LinearLayout.LayoutParams(0, -2, 1));
        add(row);
        note(getString(R.string.sc_note));
    }

    private static String trim(float f) {
        if (f == Math.round(f)) return String.valueOf(Math.round(f));
        return String.format(Locale.US, "%.2f", f).replaceAll("0+$", "");
    }

    /** Small helper so lambdas can be text watchers. */
    private static final class Watcher implements TextWatcher {
        private final Runnable r;

        Watcher(Runnable r) {
            this.r = r;
        }

        public void beforeTextChanged(CharSequence s, int a, int b, int c) { }

        public void onTextChanged(CharSequence s, int a, int b, int c) { }

        public void afterTextChanged(Editable e) {
            r.run();
        }
    }

    // ---- Design: contrast ------------------------------------------------------------------------

    private static Integer parseHex(String s) {
        s = s.trim().replace("#", "");
        if (s.length() == 3) s = "" + s.charAt(0) + s.charAt(0) + s.charAt(1) + s.charAt(1) + s.charAt(2) + s.charAt(2);
        if (!s.matches("[0-9a-fA-F]{6}")) return null;
        return 0xFF000000 | Integer.parseInt(s, 16);
    }

    private static double lum(int c) {
        double[] ch = {Color.red(c) / 255.0, Color.green(c) / 255.0, Color.blue(c) / 255.0};
        for (int i = 0; i < 3; i++) ch[i] = ch[i] <= 0.03928 ? ch[i] / 12.92 : Math.pow((ch[i] + 0.055) / 1.055, 2.4);
        return 0.2126 * ch[0] + 0.7152 * ch[1] + 0.0722 * ch[2];
    }

    static double ratio(int a, int b) {
        double la = lum(a), lb = lum(b);
        return (Math.max(la, lb) + 0.05) / (Math.min(la, lb) + 0.05);
    }

    private static String hex(int c) {
        return String.format(Locale.US, "#%06X", c & 0xFFFFFF);
    }

    private void contrast() {
        label(getString(R.string.ct_text_colour));
        EditText fgIn = input("#FFFFFF", prefs().getString("c_fg", "#FFFFFF"), false);
        add(fgIn);
        label(getString(R.string.ct_background_colour));
        EditText bgIn = input("#D71921", prefs().getString("c_bg", "#D71921"), false);
        add(bgIn);
        TextView swap = button(getString(R.string.ct_swap), false);
        buttonRow(swap);

        LinearLayout preview = new LinearLayout(this);
        preview.setOrientation(LinearLayout.VERTICAL);
        preview.setPaddingRelative(px(18), px(16), px(18), px(16));
        TextView big = text(getString(R.string.ct_large_sample), 24, FG);
        big.setTypeface(Typeface.DEFAULT_BOLD);
        TextView small = text(getString(R.string.ct_body_sample), 14, FG);
        preview.addView(big);
        preview.addView(small);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(-1, -2);
        plp.setMargins(0, px(16), 0, 0);
        content.addView(preview, plp);

        TextView ratioT = text("", 34, FG);
        ratioT.setTypeface(Typeface.DEFAULT_BOLD);
        ratioT.setPaddingRelative(0, px(14), 0, 0);
        content.addView(ratioT);
        LinearLayout res = box();

        Runnable update = () -> {
            Integer f = parseHex(fgIn.getText().toString()), g = parseHex(bgIn.getText().toString());
            res.removeAllViews();
            if (f == null || g == null) {
                ratioT.setText(R.string.ct_enter_two);
                ratioT.setTextSize(15);
                return;
            }
            prefs().edit().putString("c_fg", hex(f)).putString("c_bg", hex(g)).apply();
            preview.setBackground(round(g, px(18)));
            big.setTextColor(f);
            small.setTextColor(f);
            double r = ratio(f, g);
            ratioT.setTextSize(34);
            ratioT.setText(String.format(Locale.US, "%.2f : 1", Math.floor(r * 100) / 100));   // WCAG: never round up
            check(res, getString(R.string.ct_body_aa), r >= 4.5);
            check(res, getString(R.string.ct_large_aa), r >= 3);
            check(res, getString(R.string.ct_body_aaa), r >= 7);
            check(res, getString(R.string.ct_large_aaa), r >= 4.5);
            check(res, getString(R.string.ct_icons), r >= 3);
        };
        fgIn.addTextChangedListener(new Watcher(update));
        bgIn.addTextChangedListener(new Watcher(update));
        swap.setOnClickListener(v -> {
            String a = fgIn.getText().toString();
            fgIn.setText(bgIn.getText());
            bgIn.setText(a);
        });
        update.run();
        res.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        note(getString(R.string.ct_note));
    }

    private void check(LinearLayout box, String what, boolean pass) {
        LinearLayout r = new LinearLayout(this);
        r.setPaddingRelative(0, px(7), 0, px(7));
        r.addView(text(what, 14, FG), new LinearLayout.LayoutParams(0, -2, 1));
        TextView v = text(getString(pass ? R.string.ct_pass : R.string.ct_fail), 14, pass ? GOOD : BAD);
        v.setTypeface(Typeface.DEFAULT_BOLD);
        r.addView(v);
        box.addView(r);
    }

    // ---- Design: colour scale --------------------------------------------------------------------

    private void palette() {
        label(getString(R.string.pl_base));
        EditText in = input("#8B7CFF", prefs().getString("p_base", "#1E6FE8"), false);
        add(in);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setBackground(round(CARD, px(14)));
        list.setClipToOutline(true);
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(-1, -2);
        llp.setMargins(0, px(12), 0, 0);
        content.addView(list, llp);
        TextView copyAll = button(getString(R.string.pl_copy_all), false);
        buttonRow(copyAll);
        final StringBuilder css = new StringBuilder();
        Runnable update = () -> {
            list.removeAllViews();
            css.setLength(0);
            Integer base = parseHex(in.getText().toString());
            if (base == null) return;
            prefs().edit().putString("p_base", hex(base)).apply();
            float[] hsl = new float[3];
            androidx_hsl(base, hsl);
            int[] steps = {50, 100, 200, 300, 400, 500, 600, 700, 800, 900};
            float[] light = {0.97f, 0.93f, 0.85f, 0.75f, 0.64f, hsl[2], 0.42f, 0.34f, 0.26f, 0.18f};
            for (int i = 0; i < steps.length; i++) {
                int c = i == 5 ? base : hslToColor(hsl[0], Math.min(1f, hsl[1] * (i < 5 ? 0.9f + i * 0.02f : 1f)),
                        i < 5 ? Math.max(light[i], hsl[2]) : Math.min(light[i], hsl[2]));
                String hx = hex(c);
                css.append("  --color-").append(steps[i]).append(": ").append(hx).append(";\n");
                LinearLayout row = new LinearLayout(this);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPaddingRelative(px(16), 0, px(16), 0);
                row.setBackgroundColor(c);
                int on = ratio(Color.WHITE, c) >= ratio(Color.BLACK, c) ? Color.WHITE : Color.BLACK;
                TextView n = text(String.valueOf(steps[i]), 14, on);
                n.setTypeface(Typeface.DEFAULT_BOLD);
                row.addView(n, new LinearLayout.LayoutParams(0, -2, 1));
                row.addView(text(hx, 14, on));
                TextView rt = text(String.format(Locale.US, "   %.1f", ratio(on, c)), 12, on);
                row.addView(rt);
                row.setOnClickListener(v -> copy(hx, hx));
                list.addView(row, new LinearLayout.LayoutParams(-1, px(48)));
            }
        };
        in.addTextChangedListener(new Watcher(update));
        copyAll.setOnClickListener(v -> copy(getString(R.string.clip_css_variables), ":root {\n" + css + "}"));
        update.run();
        note(getString(R.string.pl_note));
    }

    private static void androidx_hsl(int c, float[] out) {
        float r = Color.red(c) / 255f, g = Color.green(c) / 255f, b = Color.blue(c) / 255f;
        float max = Math.max(r, Math.max(g, b)), min = Math.min(r, Math.min(g, b)), l = (max + min) / 2f;
        float h = 0, s = 0, d = max - min;
        if (d != 0) {
            s = d / (1 - Math.abs(2 * l - 1));
            if (max == r) h = ((g - b) / d) % 6;
            else if (max == g) h = (b - r) / d + 2;
            else h = (r - g) / d + 4;
            h *= 60;
            if (h < 0) h += 360;
        }
        out[0] = h;
        out[1] = s;
        out[2] = l;
    }

    private static int hslToColor(float h, float s, float l) {
        float c = (1 - Math.abs(2 * l - 1)) * s, x = c * (1 - Math.abs((h / 60f) % 2 - 1)), m = l - c / 2;
        float r, g, b;
        if (h < 60) { r = c; g = x; b = 0; } else if (h < 120) { r = x; g = c; b = 0; }
        else if (h < 180) { r = 0; g = c; b = x; } else if (h < 240) { r = 0; g = x; b = c; }
        else if (h < 300) { r = x; g = 0; b = c; } else { r = c; g = 0; b = x; }
        return Color.rgb(Math.round((r + m) * 255), Math.round((g + m) * 255), Math.round((b + m) * 255));
    }

    // ---- Design: grid ----------------------------------------------------------------------------

    private void grid() {
        if (!Settings.canDrawOverlays(this)) {
            label(getString(R.string.gr_permission));
            add(text(getString(R.string.gr_permission_text), 14, FG));
            TextView go = button(getString(R.string.gr_allow), true);
            go.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName()))));
            buttonRow(go);
            return;
        }
        int step = prefs().getInt("g_step", 8), cols = prefs().getInt("g_cols", 4), alpha = prefs().getInt("g_alpha", 90);
        label(getString(R.string.gr_step));
        chooser(new String[]{"4 dp", "8 dp"}, step == 4 ? 0 : 1, i -> {
            prefs().edit().putInt("g_step", i == 0 ? 4 : 8).apply();
            restartGrid();
        });
        label(getString(R.string.gr_columns));
        chooser(new String[]{getString(R.string.gr_none), "4", "6", "12"}, cols == 0 ? 0 : cols == 4 ? 1 : cols == 6 ? 2 : 3, i -> {
            prefs().edit().putInt("g_cols", new int[]{0, 4, 6, 12}[i]).apply();
            restartGrid();
        });
        label(getString(R.string.gr_strength));
        chooser(new String[]{getString(R.string.gr_light), getString(R.string.gr_medium), getString(R.string.gr_strong)}, alpha < 80 ? 0 : alpha < 140 ? 1 : 2, i -> {
            prefs().edit().putInt("g_alpha", new int[]{60, 110, 200}[i]).apply();
            restartGrid();
        });
        TextView toggle = button(getString(GridService.running ? R.string.gr_turn_off : R.string.gr_turn_on), true);
        toggle.setOnClickListener(v -> {
            if (GridService.running) stopService(new Intent(this, GridService.class));
            else startGrid();
            main.postDelayed(() -> open("grid", toolName("grid")), 150);
        });
        buttonRow(toggle);
        note(getString(R.string.gr_note));
    }

    interface Pick {
        void on(int i);
    }

    private void chooser(String[] opts, int sel, Pick p) {
        LinearLayout r = new LinearLayout(this);
        for (int i = 0; i < opts.length; i++) {
            final int idx = i;
            TextView t = text(opts[i], 14, i == sel ? Color.BLACK : FG);
            t.setGravity(Gravity.CENTER);
            t.setPaddingRelative(px(14), px(9), px(14), px(9));
            t.setBackground(round(i == sel ? FG : Color.parseColor("#222222"), px(18)));
            t.setSelected(i == sel);
            t.setStateDescription(i == sel ? getString(R.string.state_selected) : null);
            t.setMinHeight(px(44));
            t.setGravity(Gravity.CENTER);
            t.setOnClickListener(v -> {
                p.on(idx);
                open(tool, title.getText().toString());
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.setMarginEnd(px(8));
            r.addView(t, lp);
        }
        content.addView(r);
    }

    private void startGrid() {
        // Android 13+: allow the notification, which is where you stop the grid from another app
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != 0)
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 41);
        startForegroundService(new Intent(this, GridService.class)
                .putExtra(GridService.EXTRA_STEP, prefs().getInt("g_step", 8))
                .putExtra(GridService.EXTRA_COLUMNS, prefs().getInt("g_cols", 4))
                .putExtra(GridService.EXTRA_ALPHA, prefs().getInt("g_alpha", 90)));
    }

    private void restartGrid() {
        if (GridService.running) startGrid();
    }

    // ---- Build: web preview ----------------------------------------------------------------------

    private void webPreview() {
        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        EditText url = input("http://localhost:3000", prefs().getString("w_url", "http://localhost:3000"), false);
        url.setInputType(InputType.TYPE_TEXT_VARIATION_URI);
        url.setImeOptions(EditorInfo.IME_ACTION_GO);
        bar.addView(url, new LinearLayout.LayoutParams(0, -2, 1));
        TextView go = button(getString(R.string.wb_open), true);
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(-2, -2);
        glp.setMarginStart(px(8));
        bar.addView(go, glp);
        add(bar);

        label(getString(R.string.wb_how));
        add(text(getString(R.string.wb_steps), 13, FG));
        Runnable open = () -> {
            String u = url.getText().toString().trim();
            if (u.isEmpty()) return;
            if (!u.matches("(?i)^https?://.*")) u = "http://" + u;
            prefs().edit().putString("w_url", u).apply();
            hideKeyboard();
            showWeb(u);
        };
        go.setOnClickListener(v -> open.run());
        url.setOnEditorActionListener((v, id, ev) -> {
            open.run();
            return true;
        });
    }

    private void showWeb(String u) {
        closeWeb();
        content.removeAllViews();
        title.setText(Uri.parse(u).getHost() + (Uri.parse(u).getPort() > 0 ? ":" + Uri.parse(u).getPort() : ""));
        scroll.setVisibility(View.GONE);
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        LinearLayout tools = new LinearLayout(this);
        tools.setPaddingRelative(px(12), 0, px(12), px(6));
        TextView reload = button(getString(R.string.wb_reload), false), hard = button(getString(R.string.wb_clear_reload), false), info = text("", 12, DIM);
        tools.addView(reload);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(-2, -2);
        hlp.setMargins(px(8), 0, px(8), 0);
        tools.addView(hard, hlp);
        info.setGravity(Gravity.CENTER_VERTICAL | Gravity.END);
        tools.addView(info, new LinearLayout.LayoutParams(0, -1, 1));
        wrap.addView(tools);
        web = new WebView(this);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setCacheMode(WebSettings.LOAD_NO_CACHE);   // always see your latest build
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setAllowFileAccess(false);
        web.setWebViewClient(new WebViewClient() {
            @Override
            public void onReceivedError(WebView v, android.webkit.WebResourceRequest r, android.webkit.WebResourceError e) {
                if (r.isForMainFrame()) {
                    info.setText(getString(R.string.wb_cant_reach, e.getDescription()));
                    info.setTextColor(BAD);
                }
            }

            @Override
            public void onPageFinished(WebView v, String url) {
                info.setTextColor(DIM);
                info.setText(getString(R.string.wb_width, Math.round(v.getWidth() / dp)));
            }
        });
        web.setWebChromeClient(new WebChromeClient());
        wrap.addView(web, new LinearLayout.LayoutParams(-1, 0, 1));
        body.addView(wrap, new FrameLayout.LayoutParams(-1, -1));
        reload.setOnClickListener(v -> web.reload());
        hard.setOnClickListener(v -> {
            web.clearCache(true);
            android.webkit.WebStorage.getInstance().deleteAllData();
            android.webkit.CookieManager.getInstance().removeAllCookies(x -> web.reload());
        });
        web.loadUrl(u);
    }

    private void closeWeb() {
        if (web != null) {
            ViewGroup wrap = (ViewGroup) web.getParent();
            wrap.removeView(web);
            body.removeView(wrap);
            web.destroy();
            web = null;
        }
        scroll.setVisibility(View.VISIBLE);
    }

    // ---- Build: API tester -----------------------------------------------------------------------

    private void api() {
        String[] methods = {"GET", "POST", "PUT", "PATCH", "DELETE"};
        final String[] method = {prefs().getString("a_method", "GET")};
        label(getString(R.string.ap_method));
        LinearLayout mr = new LinearLayout(this);
        HorizontalScrollView mhs = new HorizontalScrollView(this);
        mhs.setHorizontalScrollBarEnabled(false);
        mhs.addView(mr);
        content.addView(mhs);
        Runnable[] drawMethods = new Runnable[1];
        drawMethods[0] = () -> {
            mr.removeAllViews();
            for (String m : methods) {
                boolean on = m.equals(method[0]);
                TextView t = text(m, 13, on ? Color.BLACK : FG);
                t.setTypeface(Typeface.DEFAULT_BOLD);
                t.setPaddingRelative(px(14), px(9), px(14), px(9));
                t.setBackground(round(on ? FG : Color.parseColor("#222222"), px(18)));
                t.setOnClickListener(v -> {
                    method[0] = m;
                    drawMethods[0].run();
                });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
                lp.setMarginEnd(px(8));
                mr.addView(t, lp);
            }
        };
        drawMethods[0].run();
        label(getString(R.string.ap_url));
        EditText url = input("https://api.example.com/items", prefs().getString("a_url", "https://httpbin.org/get"), false);
        url.setInputType(InputType.TYPE_TEXT_VARIATION_URI);
        add(url);
        label(getString(R.string.ap_headers));
        EditText headers = input("Authorization: Bearer …\nContent-Type: application/json",
                prefs().getString("a_headers", "Accept: application/json"), true);
        add(headers);
        label(getString(R.string.ap_body));
        EditText bodyIn = input("{\"name\": \"value\"}", prefs().getString("a_body", ""), true);
        add(bodyIn);
        TextView send = button(getString(R.string.ap_send), true);
        TextView copyOut = button(getString(R.string.ap_copy_reply), false);
        buttonRow(send, copyOut);
        TextView status = text("", 16, FG);
        status.setTypeface(Typeface.DEFAULT_BOLD);
        status.setPaddingRelative(0, px(16), 0, px(4));
        content.addView(status);
        TextView respHeaders = text("", 12, DIM);
        respHeaders.setTypeface(Typeface.MONOSPACE);
        respHeaders.setTextIsSelectable(true);
        content.addView(respHeaders);
        TextView respBody = text("", 12, FG);
        respBody.setTypeface(Typeface.MONOSPACE);
        respBody.setTextIsSelectable(true);
        respBody.setBackground(round(CARD, px(14)));
        respBody.setPaddingRelative(px(12), px(10), px(12), px(10));
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, -2);
        rlp.setMargins(0, px(10), 0, 0);
        content.addView(respBody, rlp);
        respBody.setVisibility(View.GONE);
        copyOut.setOnClickListener(v -> copy(getString(R.string.clip_reply), respBody.getText().toString()));
        send.setOnClickListener(v -> {
            hideKeyboard();
            String u = url.getText().toString().trim(), h = headers.getText().toString(), bd = bodyIn.getText().toString();
            String m = method[0];
            prefs().edit().putString("a_method", m).putString("a_url", u).putString("a_headers", h)
                    .putString("a_body", bd).apply();
            status.setTextColor(DIM);
            status.setText(R.string.ap_sending);
            respHeaders.setText("");
            respBody.setVisibility(View.GONE);
            pool.execute(() -> {
                String st, hd = "", out;
                int color;
                long t0 = System.currentTimeMillis();
                try {
                    HttpURLConnection c = (HttpURLConnection) new URL(u).openConnection();
                    c.setConnectTimeout(15000);
                    c.setReadTimeout(30000);
                    c.setInstanceFollowRedirects(true);
                    c.setRequestMethod(m);
                    for (String line : h.split("\n")) {
                        int i = line.indexOf(':');
                        if (i > 0) c.setRequestProperty(line.substring(0, i).trim(), line.substring(i + 1).trim());
                    }
                    boolean hasBody = !bd.isEmpty() && !"GET".equals(m) && !"DELETE".equals(m);
                    if (hasBody) {
                        c.setDoOutput(true);
                        byte[] data = bd.getBytes("UTF-8");
                        c.getOutputStream().write(data);
                    }
                    int code = c.getResponseCode();
                    InputStream in = code >= 400 ? c.getErrorStream() : c.getInputStream();
                    byte[] raw = in == null ? new byte[0] : readAll(in);
                    long ms = System.currentTimeMillis() - t0;
                    StringBuilder sb = new StringBuilder();
                    for (Map.Entry<String, List<String>> e : c.getHeaderFields().entrySet()) {
                        if (e.getKey() == null || e.getKey().startsWith("X-Android-")) continue;
                        sb.append(e.getKey()).append(": ").append(String.join(", ", e.getValue())).append('\n');
                    }
                    hd = sb.toString().trim();
                    String txt = new String(raw, "UTF-8");
                    out = pretty(txt);
                    st = code + " " + (c.getResponseMessage() == null ? "" : c.getResponseMessage())
                            + " · " + ms + " ms · " + size(raw.length);
                    color = code < 300 ? GOOD : code < 400 ? ACCENT : BAD;
                    c.disconnect();
                } catch (Exception e) {
                    st = getString(R.string.ap_failed, e.getClass().getSimpleName());
                    out = String.valueOf(e.getMessage());
                    color = BAD;
                }
                final String fst = st, fhd = hd, fout = out.length() > 200_000 ? out.substring(0, 200_000) + "\n" + getString(R.string.ap_cut) : out;
                final int fc = color;
                main.post(() -> {
                    status.setTextColor(fc);
                    status.setText(fst);
                    respHeaders.setText(fhd);
                    respBody.setText(fout);
                    respBody.setVisibility(fout.isEmpty() ? View.GONE : View.VISIBLE);
                });
            });
        });
        note(getString(R.string.ap_note));
    }

    private static byte[] readAll(InputStream in) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[16384];
        int n;
        while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
        in.close();
        return out.toByteArray();
    }

    private static String size(long n) {
        if (n < 1024) return n + " B";
        if (n < 1024 * 1024) return String.format(Locale.US, "%.1f KB", n / 1024.0);
        if (n < 1024L * 1024 * 1024) return String.format(Locale.US, "%.1f MB", n / 1048576.0);
        return String.format(Locale.US, "%.1f GB", n / 1073741824.0);
    }

    /** JSON gets indented; anything else is returned as is. */
    static String pretty(String s) {
        String t = s.trim();
        try {
            if (t.startsWith("{")) return unslash(new JSONObject(t).toString(2));
            if (t.startsWith("[")) return unslash(new JSONArray(t).toString(2));
        } catch (Exception ignored) { }
        return s;
    }

    /** Android's JSON writer escapes "/" as "\\/"; undo that for reading. */
    private static String unslash(String s) {
        return s.replace("\\/", "/");
    }

    // ---- Build: text tools -----------------------------------------------------------------------

    private void textTools() {
        label(getString(R.string.tx_input));
        EditText in = input(getString(R.string.tx_input_hint), "", true);
        in.setMinLines(5);
        add(in);
        TextView[] bs = {button(getString(R.string.tx_format_json), false), button(getString(R.string.tx_minify_json), false),
                button(getString(R.string.tx_decode_jwt), false), button("Base64 →", false), button("← Base64", false),
                button(getString(R.string.tx_url_encode), false), button(getString(R.string.tx_url_decode), false),
                button("SHA-256", false), button(getString(R.string.tx_timestamp), false), button(getString(R.string.tx_new_uuid), false)};
        // Two rows so every tool is visible without much scrolling.
        buttonRow(bs[0], bs[1], bs[2], bs[3], bs[4]);
        buttonRow(bs[5], bs[6], bs[7], bs[8], bs[9]);
        label(getString(R.string.tx_result));
        TextView out = text("", 13, FG);
        out.setTypeface(Typeface.MONOSPACE);
        out.setTextIsSelectable(true);
        out.setBackground(round(CARD, px(14)));
        out.setPaddingRelative(px(12), px(10), px(12), px(10));
        out.setMinHeight(px(80));
        add(out);
        TextView cp = button(getString(R.string.tx_copy_result), false), use = button(getString(R.string.tx_use_as_input), false);
        buttonRow(cp, use);
        cp.setOnClickListener(v -> copy(getString(R.string.clip_result), out.getText().toString()));
        use.setOnClickListener(v -> in.setText(out.getText()));

        Transform[] fs = {
                s -> {
                    Object o = new JSONTokener(s.trim()).nextValue();
                    if (o instanceof JSONObject) return unslash(((JSONObject) o).toString(2));
                    if (o instanceof JSONArray) return unslash(((JSONArray) o).toString(2));
                    return err(getString(R.string.tx_not_json));
                },
                s -> {
                    Object o = new JSONTokener(s.trim()).nextValue();
                    if (!(o instanceof JSONObject) && !(o instanceof JSONArray)) return err(getString(R.string.tx_not_json));
                    return unslash(o.toString());
                },
                this::jwt,
                s -> Base64.encodeToString(s.getBytes("UTF-8"), Base64.NO_WRAP),
                s -> new String(Base64.decode(s.trim().replace('-', '+').replace('_', '/'), Base64.DEFAULT), "UTF-8"),
                s -> URLEncoder.encode(s, "UTF-8"),
                s -> URLDecoder.decode(s, "UTF-8"),
                s -> {
                    byte[] h = MessageDigest.getInstance("SHA-256").digest(s.getBytes("UTF-8"));
                    StringBuilder sb = new StringBuilder();
                    for (byte x : h) sb.append(String.format("%02x", x));
                    return sb.toString();
                },
                this::timestamp,
                s -> UUID.randomUUID().toString(),
        };
        for (int i = 0; i < bs.length; i++) {
            final Transform f = fs[i];
            bs[i].setOnClickListener(v -> {
                try {
                    out.setTextColor(FG);
                    out.setText(f.apply(in.getText().toString()));
                } catch (Exception e) {
                    out.setTextColor(BAD);
                    out.setText(getString(R.string.tx_failed, e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage()));
                }
            });
        }
        note(getString(R.string.tx_note));
    }

    interface Transform {
        String apply(String s) throws Exception;
    }

    private static String err(String m) throws Exception {
        throw new Exception(m);
    }

    String jwt(String s) throws Exception {
        String[] p = s.trim().split("\\.");
        if (p.length < 2) return err(getString(R.string.jwt_three_parts));
        String h = new String(Base64.decode(p[0], Base64.URL_SAFE | Base64.NO_PADDING | Base64.NO_WRAP), "UTF-8");
        String b = new String(Base64.decode(p[1], Base64.URL_SAFE | Base64.NO_PADDING | Base64.NO_WRAP), "UTF-8");
        StringBuilder out = new StringBuilder(getString(R.string.jwt_header)).append("\n").append(pretty(h))
                .append("\n\n").append(getString(R.string.jwt_payload)).append("\n").append(pretty(b));
        try {
            JSONObject j = new JSONObject(b);
            SimpleDateFormat f = new SimpleDateFormat("d MMM yyyy, HH:mm:ss", Locale.getDefault());
            for (String k : new String[]{"iat", "nbf", "exp"}) {
                if (j.has(k)) {
                    long t = j.getLong(k) * 1000;
                    out.append("\n").append(k).append(": ").append(f.format(new Date(t)));
                    if ("exp".equals(k)) out.append("  ").append(getString(t < System.currentTimeMillis() ? R.string.jwt_expired : R.string.jwt_valid));
                }
            }
        } catch (Exception ignored) { }
        out.append("\n\n").append(getString(R.string.jwt_unchecked));
        return out.toString();
    }

    String timestamp(String s) throws Exception {
        String t = s.trim();
        SimpleDateFormat local = new SimpleDateFormat("EEE d MMM yyyy, HH:mm:ss zzz", Locale.getDefault());
        SimpleDateFormat iso = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US);
        iso.setTimeZone(java.util.TimeZone.getTimeZone("UTC"));
        if (t.isEmpty()) {
            long now = System.currentTimeMillis();
            return getString(R.string.ts_now) + "\n" + getString(R.string.ts_seconds, now / 1000) + "\n" + getString(R.string.ts_ms, now) + "\n"
                    + iso.format(new Date(now)) + "\n" + local.format(new Date(now));
        }
        if (t.matches("\\d{9,13}")) {
            long v = Long.parseLong(t);
            if (t.length() <= 10) v *= 1000;
            return iso.format(new Date(v)) + "\n" + local.format(new Date(v));
        }
        for (String p : new String[]{"yyyy-MM-dd'T'HH:mm:ss'Z'", "yyyy-MM-dd'T'HH:mm:ssXXX", "yyyy-MM-dd HH:mm:ss", "yyyy-MM-dd"}) {
            try {
                SimpleDateFormat f = new SimpleDateFormat(p, Locale.US);
                if (p.endsWith("'Z'")) f.setTimeZone(java.util.TimeZone.getTimeZone("UTC"));
                Date d = f.parse(t);
                return getString(R.string.ts_seconds, d.getTime() / 1000) + "\n" + getString(R.string.ts_ms, d.getTime());
            } catch (Exception ignored) { }
        }
        return err(getString(R.string.ts_help));
    }

    // ---- Build: device info ----------------------------------------------------------------------

    private void device() {
        label(getString(R.string.dv_phone));
        LinearLayout b = box();
        fact(b, getString(R.string.dv_model), Build.MANUFACTURER + " " + Build.MODEL);
        fact(b, "Android", Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")");
        fact(b, getString(R.string.dv_security_patch), Build.VERSION.SECURITY_PATCH);
        fact(b, getString(R.string.dv_chip), getString(R.string.dv_cores, Build.HARDWARE, Runtime.getRuntime().availableProcessors()));
        fact(b, "ABI", String.join(", ", Build.SUPPORTED_ABIS));
        PackageInfo wv = WebView.getCurrentWebViewPackage();
        fact(b, "WebView", wv == null ? "-" : wv.versionName);

        label(getString(R.string.dv_memory_storage));
        LinearLayout m = box();
        ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
        getSystemService(ActivityManager.class).getMemoryInfo(mi);
        fact(m, getString(R.string.dv_memory), getString(R.string.dv_free_of, size(mi.availMem), size(mi.totalMem)));
        StatFs fs = new StatFs(Environment.getDataDirectory().getPath());
        fact(m, getString(R.string.dv_storage), getString(R.string.dv_free_of, size(fs.getAvailableBytes()), size(fs.getTotalBytes())));
        BatteryManager bm = getSystemService(BatteryManager.class);
        String level = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) + " %";
        fact(m, getString(R.string.dv_battery), bm.isCharging() ? getString(R.string.dv_charging, level) : level);

        label(getString(R.string.dv_network));
        LinearLayout n = box();
        ConnectivityManager cm = getSystemService(ConnectivityManager.class);
        Network net = cm.getActiveNetwork();
        LinkProperties lp = net == null ? null : cm.getLinkProperties(net);
        String ip = "-";
        if (lp != null) {
            for (LinkAddress a : lp.getLinkAddresses()) {
                if (a.getAddress() instanceof java.net.Inet4Address) ip = a.getAddress().getHostAddress();
            }
        }
        fact(n, getString(R.string.dv_connected), net == null ? getString(R.string.dv_no) : getString(R.string.dv_yes) + (lp != null && lp.getInterfaceName() != null ? " · " + lp.getInterfaceName() : ""));
        fact(n, getString(R.string.dv_ip), ip);
        fact(n, getString(R.string.dv_dev_options), getString(Settings.Global.getInt(getContentResolver(), Settings.Global.DEVELOPMENT_SETTINGS_ENABLED, 0) == 1 ? R.string.on : R.string.off));
        fact(n, getString(R.string.dv_usb_debugging), getString(Settings.Global.getInt(getContentResolver(), Settings.Global.ADB_ENABLED, 0) == 1 ? R.string.on : R.string.off));

        TextView dev = button(getString(R.string.dv_open_dev_options), false);
        dev.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)));
        TextView cp = button(getString(R.string.dv_copy_all), false);
        buttonRow(dev, cp);
        cp.setOnClickListener(v -> {
            StringBuilder sb = new StringBuilder();
            for (LinearLayout bx : new LinearLayout[]{b, m, n}) {
                for (int i = 0; i < bx.getChildCount(); i++) {
                    LinearLayout r = (LinearLayout) bx.getChildAt(i);
                    sb.append(((TextView) r.getChildAt(0)).getText()).append(": ")
                            .append(((TextView) r.getChildAt(1)).getText()).append('\n');
                }
            }
            copy(getString(R.string.clip_device_info), sb.toString().trim());
        });
        note(getString(R.string.dv_note));
    }
}
