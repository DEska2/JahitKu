package com.example.jahitku;

import android.content.Context;
import android.view.View;

import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.net.URLEncoder;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class Util {
    public static final String[] STATUS = {"Diterima", "Dijahit", "Selesai", "Diambil"};
    private static final String[] BULAN = {"Jan", "Feb", "Mar", "Apr", "Mei", "Jun",
            "Jul", "Agu", "Sep", "Okt", "Nov", "Des"};

    /** 250000 -> "Rp250.000" */
    public static String rupiah(int n) {
        String s = String.valueOf(Math.abs((long) n));
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            if (i > 0 && (s.length() - i) % 3 == 0) b.append('.');
            b.append(s.charAt(i));
        }
        return (n < 0 ? "-" : "") + "Rp" + b;
    }

    public static String iso(Date d) {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(d);
    }

    public static Date parse(String s) {
        try {
            return new SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(s);
        } catch (Exception e) {
            return new Date();
        }
    }

    /** 2026-11-02 -> "2 Nov 2026" */
    public static String indo(Date d) {
        Calendar c = Calendar.getInstance();
        c.setTime(d);
        return c.get(Calendar.DAY_OF_MONTH) + " " + BULAN[c.get(Calendar.MONTH)]
                + " " + c.get(Calendar.YEAR);
    }

    /** "2 Nov" */
    public static String indoPendek(Date d) {
        Calendar c = Calendar.getInstance();
        c.setTime(d);
        return c.get(Calendar.DAY_OF_MONTH) + " " + BULAN[c.get(Calendar.MONTH)];
    }

    public static Date hariIni() {
        Calendar c = Calendar.getInstance();
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTime();
    }

    public static Date tambahHari(int n) {
        Calendar c = Calendar.getInstance();
        c.setTime(hariIni());
        c.add(Calendar.DAY_OF_YEAR, n);
        return c.getTime();
    }

    public static Date tanggalBulanIni(int hari) {
        Calendar c = Calendar.getInstance();
        c.setTime(hariIni());
        c.set(Calendar.DAY_OF_MONTH, hari);
        return c.getTime();
    }

    public static int warnaStatus(Context ctx, String status) {
        int res;
        switch (status) {
            case "Dijahit":
                res = R.color.jk_oranye;
                break;
            case "Selesai":
                res = R.color.jk_hijau;
                break;
            case "Diambil":
                res = R.color.jk_abu;
                break;
            default:
                res = R.color.jk_biru;
        }
        return ContextCompat.getColor(ctx, res);
    }

    /** Beri jarak aman dari status bar / navigation bar (layar edge-to-edge). */
    public static void insets(View root, final View header) {
        final int atas = header.getPaddingTop();
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, ins) -> {
            Insets b = ins.getInsets(WindowInsetsCompat.Type.systemBars());
            header.setPadding(header.getPaddingLeft(), atas + b.top,
                    header.getPaddingRight(), header.getPaddingBottom());
            v.setPadding(0, 0, 0, b.bottom);
            return ins;
        });
    }

    /** Aman dipakai di URL (mis. kata pencarian). */
    public static String enc(String s) {
        try {
            return URLEncoder.encode(s, "UTF-8");
        } catch (Exception e) {
            return "";
        }
    }
}
