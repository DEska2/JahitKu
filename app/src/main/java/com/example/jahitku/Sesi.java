package com.example.jahitku;

import android.content.Context;
import android.content.SharedPreferences;

/** Menyimpan alamat server dan data login (token) di HP. */
public class Sesi {
    /** Emulator Android mengakses XAMPP di laptop lewat 10.0.2.2 */
    public static final String SERVER_BAWAAN = "http://10.0.2.2/jahitku/api/";

    private static SharedPreferences sp(Context c) {
        return c.getApplicationContext().getSharedPreferences("jahitku", Context.MODE_PRIVATE);
    }

    public static String server(Context c) {
        return sp(c).getString("server", SERVER_BAWAAN);
    }

    public static void setServer(Context c, String url) {
        url = url.trim();
        if (!url.startsWith("http://") && !url.startsWith("https://")) url = "http://" + url;
        if (!url.endsWith("/")) url += "/";
        sp(c).edit().putString("server", url).apply();
    }

    public static void simpan(Context c, String token, String peran, String nama) {
        sp(c).edit().putString("token", token).putString("peran", peran).putString("nama", nama).apply();
    }

    public static String token(Context c) { return sp(c).getString("token", ""); }
    public static String nama(Context c) { return sp(c).getString("nama", ""); }
    public static boolean isLogin(Context c) { return !token(c).isEmpty(); }
    public static boolean isAdmin(Context c) { return "admin".equals(sp(c).getString("peran", "")); }

    /** Mode tanpa server: data disimpan di HP (lokal.json), tanpa XAMPP/MySQL. */
    public static boolean isLokal(Context c) { return sp(c).getBoolean("lokal", false); }
    public static void setLokal(Context c, boolean v) { sp(c).edit().putBoolean("lokal", v).apply(); }

    public static String hp(Context c) { return sp(c).getString("hp", ""); }
    public static void setHp(Context c, String hp) { sp(c).edit().putString("hp", hp).apply(); }

    public static void keluar(Context c) {
        sp(c).edit().remove("token").remove("peran").remove("nama").remove("lokal").remove("hp").apply();
    }
}
