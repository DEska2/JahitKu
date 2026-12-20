package com.example.jahitku;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Pengirim permintaan ke server PHP. Semua data dikirim dan diterima dalam format JSON. */
public class Api {
    public interface Hasil {
        void sukses(JSONObject data);
        void gagal(String pesan, int kode);
    }

    private static final ExecutorService POOL = Executors.newFixedThreadPool(3);
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    public static void get(Context c, String path, Hasil h) {
        jalankan(c, "GET", path, null, h);
    }

    public static void post(Context c, String path, JSONObject body, Hasil h) {
        jalankan(c, "POST", path, body == null ? new JSONObject() : body, h);
    }

    private static void jalankan(Context ctx, final String metode, final String path,
                                 final JSONObject body, final Hasil h) {
        if (Sesi.isLokal(ctx)) {          // mode tanpa server
            final Context app = ctx.getApplicationContext();
            MAIN.post(() -> ApiLokal.jalankan(app, metode, path, body, h));
            return;
        }
        final String base = Sesi.server(ctx);
        final String token = Sesi.token(ctx);
        POOL.execute(() -> {
            HttpURLConnection k = null;
            try {
                k = (HttpURLConnection) new URL(base + path).openConnection();
                k.setConnectTimeout(8000);
                k.setReadTimeout(10000);
                k.setRequestMethod(metode);
                k.setRequestProperty("Accept", "application/json");
                if (!token.isEmpty()) k.setRequestProperty("X-Token", token);
                if (body != null) {
                    k.setDoOutput(true);
                    k.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                    OutputStream o = k.getOutputStream();
                    o.write(body.toString().getBytes(StandardCharsets.UTF_8));
                    o.close();
                }
                final int kode = k.getResponseCode();
                InputStream in = kode >= 400 ? k.getErrorStream() : k.getInputStream();
                String teks = in == null ? "" : baca(in);
                JSONObject parsed = null;
                try {
                    parsed = new JSONObject(teks);
                } catch (JSONException e) {
                    // bukan JSON
                }
                final JSONObject j = parsed;
                if (j == null) {
                    kirimGagal(h, "Respon server tidak valid (kode " + kode + "). Cek alamat server.", kode);
                } else if (j.optBoolean("sukses", false)) {
                    MAIN.post(() -> h.sukses(j));
                } else {
                    kirimGagal(h, j.optString("pesan", "Permintaan gagal"), kode);
                }
            } catch (IOException e) {
                kirimGagal(h, "Tidak bisa terhubung ke server. Periksa internet dan alamat server.", 0);
            } finally {
                if (k != null) k.disconnect();
            }
        });
    }

    private static void kirimGagal(final Hasil h, final String pesan, final int kode) {
        MAIN.post(() -> h.gagal(pesan, kode));
    }

    private static String baca(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        int n;
        while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
        in.close();
        return new String(out.toByteArray(), StandardCharsets.UTF_8);
    }

    /** Tampilkan pesan error; jika sesi habis (401) kembali ke layar login. */
    public static void tanganiGagal(Activity a, String pesan, int kode) {
        if (a.isFinishing()) return;
        Toast.makeText(a, pesan, Toast.LENGTH_LONG).show();
        if (kode == 401) {
            Sesi.keluar(a);
            Intent i = new Intent(a, LoginActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            a.startActivity(i);
        }
    }
}
