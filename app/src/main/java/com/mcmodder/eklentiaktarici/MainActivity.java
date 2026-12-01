package com.mcmodder.eklentiaktarici;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.ContentResolver;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Locale;

/**
 * MC Eklenti Aktarıcı: Seçilen .mcaddon / .mcpack / .mcworld / .mctemplate dosyasını
 * Minecraft Bedrock'un kabul ettiği biçimde Minecraft'a gönderir.
 */
public class MainActivity extends Activity {

    private static final int PICK_FILE = 42;
    private static final String MINECRAFT = "com.mojang.minecraftpe";
    private static final String[] EXTENSIONS = {".mcaddon", ".mcpack", ".mcworld", ".mctemplate"};

    private boolean tr;
    private TextView status;
    private Button pickButton;

    private String t(String turkish, String english) {
        return tr ? turkish : english;
    }

    private int dp(int v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics());
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        tr = "tr".equals(Locale.getDefault().getLanguage());
        buildUi();
        handleIncoming(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleIncoming(intent);
    }

    // ---------------- Arayüz ----------------

    private void buildUi() {
        int bg = Color.parseColor("#0F1418");
        int card = Color.parseColor("#1B242C");
        int text = Color.parseColor("#E7EDF1");
        int muted = Color.parseColor("#9AA9B4");
        int accent = Color.parseColor("#7BC950");

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(bg);
        scroll.setFillViewport(true);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(24), dp(40), dp(24), dp(24));
        scroll.addView(root);

        TextView title = new TextView(this);
        title.setText(t("MC Eklenti Aktarıcı", "MC Add-on Importer"));
        title.setTextColor(text);
        title.setTextSize(26);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        root.addView(title);

        TextView sub = new TextView(this);
        sub.setText(t("Bedrock eklentilerini Minecraft'a tek dokunuşla aktarır.",
                "Imports Bedrock add-ons into Minecraft with one tap."));
        sub.setTextColor(muted);
        sub.setTextSize(15);
        sub.setPadding(0, dp(6), 0, dp(20));
        root.addView(sub);

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18), dp(16), dp(18), dp(16));
        GradientDrawable boxBg = new GradientDrawable();
        boxBg.setColor(card);
        boxBg.setCornerRadius(dp(12));
        box.setBackground(boxBg);
        root.addView(box);

        TextView stepsTitle = new TextView(this);
        stepsTitle.setText(t("Nasıl kullanılır?", "How to use"));
        stepsTitle.setTextColor(text);
        stepsTitle.setTextSize(17);
        stepsTitle.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(stepsTitle);

        TextView steps = new TextView(this);
        steps.setText(t(
                "1. Aşağıdaki \"Dosya seç\" düğmesine dokun.\n"
                        + "2. Adı .mcaddon, .mcpack veya .mcworld ile biten dosyayı seç "
                        + "(genelde İndirilenler klasöründedir).\n"
                        + "3. Minecraft açılır ve dosyayı içe aktarır; \"İçe aktarma başarılı\" yazısını bekle.\n"
                        + "4. Eklentiyse: dünya ayarları → Davranış Paketleri → eklentiyi Etkinleştir.\n\n"
                        + "İpucu: Dosyayı başka bir uygulamadan \"Paylaş\" ile de bu uygulamaya gönderebilirsin.",
                "1. Tap \"Choose file\" below.\n"
                        + "2. Pick the file whose name ends with .mcaddon, .mcpack or .mcworld "
                        + "(usually in Downloads).\n"
                        + "3. Minecraft opens and imports it; wait for \"Import successful\".\n"
                        + "4. For add-ons: world settings → Behavior Packs → Activate.\n\n"
                        + "Tip: you can also \"Share\" a file to this app from any other app."));
        steps.setTextColor(muted);
        steps.setTextSize(15);
        steps.setLineSpacing(0, 1.25f);
        steps.setPadding(0, dp(8), 0, 0);
        box.addView(steps);

        pickButton = new Button(this);
        pickButton.setText(t("Dosya seç", "Choose file"));
        pickButton.setAllCaps(false);
        pickButton.setTextColor(Color.parseColor("#0D1A07"));
        pickButton.setTextSize(17);
        pickButton.setTypeface(Typeface.DEFAULT_BOLD);
        GradientDrawable btnBg = new GradientDrawable();
        btnBg.setColor(accent);
        btnBg.setCornerRadius(dp(10));
        pickButton.setBackground(btnBg);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(56));
        lp.topMargin = dp(24);
        pickButton.setLayoutParams(lp);
        pickButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openPicker();
            }
        });
        root.addView(pickButton);

        status = new TextView(this);
        status.setTextColor(text);
        status.setTextSize(15);
        status.setGravity(Gravity.CENTER_HORIZONTAL);
        status.setPadding(0, dp(18), 0, 0);
        root.addView(status);

        TextView footer = new TextView(this);
        footer.setText("McModder");
        footer.setTextColor(muted);
        footer.setTextSize(12);
        footer.setGravity(Gravity.CENTER_HORIZONTAL);
        footer.setPadding(0, dp(40), 0, 0);
        root.addView(footer);

        setContentView(scroll);
    }

    private void setStatus(final String msg, final boolean error) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                status.setText(msg);
                status.setTextColor(Color.parseColor(error ? "#FF7A6B" : "#E7EDF1"));
                pickButton.setEnabled(true);
            }
        });
    }

    // ---------------- Dosya alma ----------------

    private void openPicker() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        try {
            startActivityForResult(i, PICK_FILE);
        } catch (ActivityNotFoundException e) {
            Intent g = new Intent(Intent.ACTION_GET_CONTENT);
            g.addCategory(Intent.CATEGORY_OPENABLE);
            g.setType("*/*");
            startActivityForResult(g, PICK_FILE);
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_FILE && resultCode == RESULT_OK && data != null && data.getData() != null) {
            process(data.getData());
        }
    }

    @SuppressWarnings("deprecation")
    private void handleIncoming(Intent intent) {
        if (intent == null) return;
        Uri uri = null;
        if (Intent.ACTION_SEND.equals(intent.getAction())) {
            Object extra = intent.getParcelableExtra(Intent.EXTRA_STREAM);
            if (extra instanceof Uri) uri = (Uri) extra;
        } else if (Intent.ACTION_VIEW.equals(intent.getAction())) {
            uri = intent.getData();
        }
        if (uri != null) {
            intent.setAction(Intent.ACTION_MAIN); // döndürünce tekrar işlemesin
            process(uri);
        }
    }

    // ---------------- İşleme ----------------

    private void process(final Uri uri) {
        pickButton.setEnabled(false);
        status.setTextColor(Color.parseColor("#E7EDF1"));
        status.setText(t("Hazırlanıyor...", "Preparing..."));

        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    String name = fixName(displayName(uri));
                    if (name == null) {
                        setStatus(t("Bu bir Minecraft dosyası değil.\nAdı .mcaddon, .mcpack veya .mcworld ile biten bir dosya seç.",
                                "This isn't a Minecraft file.\nPick a file ending with .mcaddon, .mcpack or .mcworld."), true);
                        return;
                    }
                    File dir = new File(getCacheDir(), AddonProvider.DIR);
                    if (dir.exists()) {
                        File[] old = dir.listFiles();
                        if (old != null) for (File f : old) f.delete();
                    } else {
                        dir.mkdirs();
                    }
                    File out = new File(dir, name);
                    copy(uri, out);
                    sendToMinecraft(name);
                } catch (Exception e) {
                    setStatus(t("Dosya okunamadı: ", "Could not read the file: ") + e.getMessage(), true);
                }
            }
        }).start();
    }

    private String displayName(Uri uri) {
        String name = null;
        if (ContentResolver.SCHEME_CONTENT.equals(uri.getScheme())) {
            Cursor c = null;
            try {
                c = getContentResolver().query(uri, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null);
                if (c != null && c.moveToFirst()) {
                    int idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                    if (idx >= 0) name = c.getString(idx);
                }
            } catch (Exception ignored) {
            } finally {
                if (c != null) c.close();
            }
        }
        if (name == null) name = uri.getLastPathSegment();
        return name;
    }

    /**
     * Uzantıyı kontrol eder ve adı güvenli hale getirir. "X.mcaddon.zip" gibi,
     * mesajlaşma uygulamalarının bozduğu adları da düzeltir. Uygun değilse null döner.
     */
    static String fixName(String raw) {
        if (raw == null) return null;
        String name = raw.trim();
        int slash = name.lastIndexOf('/');
        if (slash >= 0) name = name.substring(slash + 1);
        String lower = name.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".zip")) {
            String inner = lower.substring(0, lower.length() - 4);
            for (String ext : EXTENSIONS) {
                if (inner.endsWith(ext)) {
                    name = name.substring(0, name.length() - 4);
                    lower = inner;
                    break;
                }
            }
        }
        String ext = null;
        for (String e : EXTENSIONS) {
            if (lower.endsWith(e)) {
                ext = e;
                break;
            }
        }
        if (ext == null) return null;
        String base = name.substring(0, name.length() - ext.length());
        base = base.replaceAll("[^A-Za-z0-9_-]", "_");
        if (base.isEmpty()) base = "eklenti";
        return base + ext;
    }

    private void copy(Uri uri, File out) throws Exception {
        InputStream in = getContentResolver().openInputStream(uri);
        if (in == null) throw new Exception("null");
        try {
            OutputStream os = new FileOutputStream(out);
            try {
                byte[] buf = new byte[64 * 1024];
                int n;
                while ((n = in.read(buf)) > 0) os.write(buf, 0, n);
            } finally {
                os.close();
            }
        } finally {
            in.close();
        }
    }

    private void sendToMinecraft(final String name) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                Uri u = Uri.parse("content://" + AddonProvider.AUTHORITY + "/" + Uri.encode(name));
                Intent i = new Intent(Intent.ACTION_VIEW);
                i.setDataAndType(u, "application/octet-stream");
                i.setPackage(MINECRAFT);
                i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
                try {
                    startActivity(i);
                    setStatus(t("Minecraft'a gönderildi: ", "Sent to Minecraft: ") + name
                            + t("\n\nMinecraft'ta \"İçe aktarma başarılı\" yazısını bekle.",
                            "\n\nWait for \"Import successful\" in Minecraft."), false);
                } catch (ActivityNotFoundException e) {
                    setStatus(t("Minecraft bulunamadı. Bu cihazda Minecraft (Bedrock) yüklü mü?",
                            "Minecraft not found. Is Minecraft (Bedrock) installed on this device?"), true);
                } catch (SecurityException e) {
                    setStatus(t("Minecraft dosyayı açamadı: ", "Minecraft couldn't open the file: ") + e.getMessage(), true);
                }
            }
        });
    }
}
