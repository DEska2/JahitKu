package com.example.jahitku;

import android.content.Context;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;

/** Salinan terakhir data dari server disimpan sebagai file JSON lokal (mis. jahit.json),
 *  supaya daftar tetap bisa dilihat saat internet putus. */
public class CacheJson {
    public static void simpan(Context c, String nama, JSONObject data) {
        try {
            FileOutputStream o = new FileOutputStream(new File(c.getFilesDir(), nama));
            o.write(data.toString().getBytes(StandardCharsets.UTF_8));
            o.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static JSONObject baca(Context c, String nama) {
        try {
            File f = new File(c.getFilesDir(), nama);
            if (!f.exists()) return null;
            FileInputStream in = new FileInputStream(f);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            in.close();
            return new JSONObject(new String(out.toByteArray(), StandardCharsets.UTF_8));
        } catch (Exception e) {
            return null;
        }
    }

    /** Hapus semua cache (dipanggil saat logout agar data tidak bocor ke akun lain). */
    public static void hapusSemua(Context c) {
        for (String n : new String[]{"jahit.json", "riwayat.json"}) new File(c.getFilesDir(), n).delete();
    }
}
