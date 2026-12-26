package com.prsocialbot.app;

import android.app.*;
import android.os.*;
import android.content.*;
import android.graphics.Typeface;
import android.net.Uri;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.net.*;
import java.io.*;
import java.nio.charset.StandardCharsets;

public class MainActivity extends Activity {
    private static final String API = "https://api.pr.social/api/v1";
    private EditText tokenInput;
    private TextView status, taskInfo;
    private String token = "";
    private JSONObject pending;
    private final String account = "kerakvespa";
    private android.content.SharedPreferences prefs;

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = getSharedPreferences("settings", MODE_PRIVATE);
        token = prefs.getString("api_token", "");
        pending = readPending();
        buildUi();
        refreshPending();
    }

    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(28, 28, 28, 28);
        root.setBackgroundColor(0xFFF4F6FA);
        scroll.addView(root);

        TextView title = new TextView(this);
        title.setText("PR SOCIAL BOT");
        title.setTextSize(25);
        title.setTypeface(null, Typeface.BOLD);
        title.setTextColor(0xFF13264A);
        root.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("Akun PR.SOCIAL: " + account + "\\nPengelola tugas — tindakan Instagram tetap dilakukan dan diverifikasi oleh pengguna.");
        subtitle.setTextSize(14);
        subtitle.setPadding(0, 8, 0, 18);
        root.addView(subtitle);

        tokenInput = new EditText(this);
        tokenInput.setSingleLine(true);
        tokenInput.setHint("Tempel API Token PR.SOCIAL (prsa_...)");
        tokenInput.setInputType( android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        tokenInput.setText(token);
        root.addView(tokenInput);

        addButton(root, "Simpan token", v -> {
            token = tokenInput.getText().toString().trim();
            if (token.isEmpty()) { show("Masukkan API Token terlebih dahulu."); return; }
            prefs.edit().putString("api_token", token).apply();
            show("Token disimpan di perangkat ini. Jangan bagikan token.");
        });

        status = new TextView(this);
        status.setText("Status: siap");
        status.setTextSize(14);
        status.setPadding(0, 18, 0, 8);
        root.addView(status);

        addButton(root, "Ambil tugas Follow", v -> getOrder(1));
        addButton(root, "Ambil tugas Like", v -> getOrder(2));
        addButton(root, "Buka link tugas di Instagram", v -> openPending());
        addButton(root, "Konfirmasi & laporkan tugas selesai", v -> reportPending());
        addButton(root, "Cancel link rusak/tidak tersedia", v -> releasePending("/cancel", "Cancel hanya untuk link rusak/tidak tersedia."));
        addButton(root, "Ignore tugas yang tidak ingin dikerjakan", v -> releasePending("/ignore", "Ignore tugas yang valid tetapi tidak ingin dikerjakan."));
        addButton(root, "Lihat layanan PR.SOCIAL", v -> services());

        taskInfo = new TextView(this);
        taskInfo.setTextSize(14);
        taskInfo.setTextColor(0xFF26344A);
        taskInfo.setPadding(0, 18, 0, 12);
        root.addView(taskInfo);

        TextView note = new TextView(this);
        note.setText("Catatan: aplikasi ini tidak melakukan Follow/Like otomatis. Jangan laporkan tugas sebelum tindakan benar-benar berhasil. API token disimpan lokal pada preferensi aplikasi; gunakan perangkat pribadi dan jangan membagikannya.");
        note.setTextSize(12);
        note.setTextColor(0xFF596579);
        note.setPadding(0, 18, 0, 10);
        root.addView(note);

        setContentView(scroll);
    }

    private void addButton(LinearLayout root, String label, View.OnClickListener listener) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setOnClickListener(listener);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, 6, 0, 6);
        root.addView(b, lp);
    }

    private void show(String s) {
        status.setText("Status: " + s);
        Toast.makeText(this, s, Toast.LENGTH_LONG).show();
    }

    private interface Result { void done(JSONObject obj); }

    private void request(String endpoint, String method, JSONObject body, Result callback) {
        if (token == null || token.trim().isEmpty()) { show("Masukkan dan simpan API Token."); return; }
        status.setText("Status: menghubungi PR.SOCIAL...");
        new Thread(() -> {
            JSONObject result;
            HttpURLConnection c = null;
            try {
                String url = API + endpoint;
                if ("GET".equals(method)) {
                    String sep = endpoint.contains("?") ? "&" : "?";
                    url += sep + "api_token=" + URLEncoder.encode(token, "UTF-8");
                    if (endpoint.equals("/getOrder")) {
                        // getOrder parameters are appended by caller using endpoint query.
                    }
                } else {
                    url += "?api_token=" + URLEncoder.encode(token, "UTF-8");
                }
                c = (HttpURLConnection) new URL(url).openConnection();
                c.setRequestMethod(method);
                c.setConnectTimeout(20000);
                c.setReadTimeout(20000);
                if (body != null) {
                    c.setDoOutput(true);
                    c.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                    try (OutputStream os = c.getOutputStream()) {
                        os.write(body.toString().getBytes(StandardCharsets.UTF_8));
                    }
                }
                InputStream is = (c.getResponseCode() >= 200 && c.getResponseCode() < 400) ? c.getInputStream() : c.getErrorStream();
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] buf = new byte[4096]; int n;
                while ((n = is.read(buf)) > 0) out.write(buf, 0, n);
                result = new JSONObject(out.toString("UTF-8"));
            } catch (Exception e) {
                result = new JSONObject();
                try { result.put("error", e.getMessage()); } catch (Exception ignored) {}
            } finally { if (c != null) c.disconnect(); }
            JSONObject finalResult = result;
            runOnUiThread(() -> callback.done(finalResult));
        }).start();
    }

    private void getOrder(int serviceId) {
        if (pending != null) { show("Masih ada tugas aktif. Selesaikan, cancel, atau ignore dulu."); return; }
        String endpoint = "/getOrder?service_id=" + serviceId + "&account_identity=" + Uri.encode(account);
        request(endpoint, "GET", null, obj -> {
            try {
                JSONObject order = obj.optJSONObject("response");
                if (order == null) order = obj;
                String id = order.optString("order_id", order.optString("id", ""));
                if (id.isEmpty()) { show("Tidak ada tugas / respons API: " + obj); return; }
                order.put("order_id", id);
                pending = order;
                savePending(order);
                refreshPending();
                show("Tugas diterima. Periksa link dan kerjakan secara manual.");
            } catch (Exception e) { show("Gagal membaca tugas: " + e.getMessage()); }
        });
    }

    

private void openPending() {
    if (pending == null) {
        show("Tidak ada tugas aktif.");
        return;
    }

    String url = pending.optString("url", "");

    if (url.isEmpty()) {
        show("Tugas tidak memiliki URL.");
        return;
    }

    try {
        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
        intent.setPackage("com.instagram.android");

        try {
            startActivity(intent);
        } catch (Exception e) {
            Intent browser = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            startActivity(browser);
        }

    } catch (Exception e) {
        show("Gagal membuka tautan: " + e.getMessage());
    }
}



    private void reportPending() {
        if (pending == null) { show("Tidak ada tugas aktif."); return; }
        new AlertDialog.Builder(this)
            .setTitle("Konfirmasi tugas selesai")
            .setMessage("Pastikan Follow/Like benar-benar sudah berhasil dilakukan sendiri. Kirim laporan sekarang?")
            .setNegativeButton("Belum", (d,w) -> {})
            .setPositiveButton("Ya, laporkan", (d,w) -> {
                try {
                    JSONObject item = new JSONObject();
                    item.put("order_id", pending.get("order_id"));
                    item.put("account", account);
                    JSONArray reports = new JSONArray(); reports.put(item);
                    JSONObject body = new JSONObject(); body.put("reports", reports);
                    request("/report", "POST", body, obj -> {
                        show("Respons laporan: " + obj);
                        if (obj.optBoolean("ok", false)) { pending = null; clearPending(); refreshPending(); }
                    });
                } catch (Exception e) { show("Gagal menyiapkan laporan."); }
            }).show();
    }

    private void releasePending(String endpoint, String explanation) {
        if (pending == null) { show("Tidak ada tugas aktif."); return; }
        new AlertDialog.Builder(this)
            .setTitle(endpoint.equals("/cancel") ? "Cancel tugas" : "Ignore tugas")
            .setMessage(explanation + "\\nID: " + pending.optString("order_id"))
            .setNegativeButton("Kembali", (d,w) -> {})
            .setPositiveButton("Lanjutkan", (d,w) -> {
                String ep = endpoint + "?order_id=" + Uri.encode(pending.optString("order_id"))
                    + "&account_identity=" + Uri.encode(account);
                request(ep, "GET", null, obj -> {
                    show("Respons: " + obj);
                    if (obj.optBoolean("ok", false)) { pending = null; clearPending(); refreshPending(); }
                });
            }).show();
    }

    private void services() {
        request("/services", "GET", null, obj -> show("Layanan: " + obj));
    }

    private void refreshPending() {
        if (taskInfo == null) return;
        if (pending == null) taskInfo.setText("Tugas aktif: tidak ada");
        else taskInfo.setText("TUGAS AKTIF\\nID: " + pending.optString("order_id") +
                "\\nPlatform: " + pending.optString("platform", "-") +
                "\\nAksi: " + pending.optString("action", "-") +
                "\\nURL: " + pending.optString("url", "-"));
    }

    private void savePending(JSONObject obj) {
        prefs.edit().putString("pending", obj.toString()).apply();
    }
    private JSONObject readPending() {
        String s = prefs == null ? null : prefs.getString("pending", null);
        if (s == null) return null;
        try { return new JSONObject(s); } catch (Exception e) { return null; }
    }
    private void clearPending() { prefs.edit().remove("pending").apply(); }
}
