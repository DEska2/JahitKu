package com.example.jahitku;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.net.URLDecoder;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Mode tanpa server: meniru API PHP, tetapi data disimpan di file JSON lokal (lokal.json).
 *  Tidak perlu XAMPP atau MySQL. Cocok untuk demo; data tidak bisa dilihat pelanggan. */
public class ApiLokal {
    private static final String FILE = "lokal.json";
    private static final String[] URUT = {"Diterima", "Dijahit", "Selesai", "Diambil"};

    private static class Galat extends Exception {
        final int kode;
        Galat(String pesan, int kode) { super(pesan); this.kode = kode; }
    }

    private static String hariIni() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
    }

    private static String tambahHari(int n) {
        Calendar c = Calendar.getInstance();
        c.add(Calendar.DAY_OF_MONTH, n);
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(c.getTime());
    }

    private static boolean tanggalValid(String s) {
        try {
            SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
            f.setLenient(false);
            return f.format(f.parse(s)).equals(s);
        } catch (Exception e) {
            return false;
        }
    }

    private static String normalHp(String hp) {
        String d = hp.replaceAll("\\D+", "");
        if (d.startsWith("62")) d = "0" + d.substring(2);
        else if (d.startsWith("8")) d = "0" + d;
        return d;
    }

    /** Dipanggil dari Api saat mode tanpa server aktif. */
    public static void jalankan(Context c, String metode, String path, JSONObject body, Api.Hasil h) {
        try {
            h.sukses(tangani(c.getApplicationContext(), path, body));
        } catch (Galat g) {
            h.gagal(g.getMessage(), g.kode);
        } catch (Exception e) {
            h.gagal("Kesalahan data lokal", 500);
        }
    }

    private static JSONObject tangani(Context c, String path, JSONObject body) throws Exception {
        String nama = path, query = "";
        int q = path.indexOf('?');
        if (q >= 0) { nama = path.substring(0, q); query = path.substring(q + 1); }

        JSONObject ok = new JSONObject().put("sukses", true);
        if (nama.equals("logout.php")) return ok;

        JSONObject db = muat(c);
        JSONArray data = db.getJSONArray("data");
        final boolean admin = Sesi.isAdmin(c);
        final String hpSaya = normalHp(Sesi.hp(c));
        if (!admin && !nama.equals("pesanan_list.php") && !nama.equals("pesanan_detail.php"))
            throw new Galat("Hanya penjahit yang boleh melakukan ini", 403);

        switch (nama) {
            case "pesanan_list.php": {
                boolean riwayat = "riwayat".equals(param(query, "mode"));
                String cari = param(query, "cari").toLowerCase(Locale.ROOT);
                List<JSONObject> hasil = new ArrayList<>();
                for (int i = 0; i < data.length(); i++) {
                    JSONObject o = data.getJSONObject(i);
                    boolean diambil = "Diambil".equals(o.getString("status"));
                    if (riwayat != diambil) continue;
                    if (!admin && !normalHp(o.optString("no_hp")).equals(hpSaya)) continue;
                    if (!cari.isEmpty() && !o.getString("pelanggan").toLowerCase(Locale.ROOT).contains(cari)) continue;
                    hasil.add(o);
                }
                Collections.sort(hasil, new Comparator<JSONObject>() {
                    @Override public int compare(JSONObject a, JSONObject b) {
                        if (riwayat) {
                            int r = kunciRiwayat(b).compareTo(kunciRiwayat(a));
                            return r != 0 ? r : b.optInt("id") - a.optInt("id");
                        }
                        int r = a.optString("tanggal_selesai").compareTo(b.optString("tanggal_selesai"));
                        return r != 0 ? r : a.optInt("id") - b.optInt("id");
                    }
                });
                JSONArray arr = new JSONArray();
                int total = 0;
                String bulan = hariIni().substring(0, 7);
                for (JSONObject o : hasil) {
                    arr.put(o);
                    if (riwayat && kunciRiwayat(o).startsWith(bulan)) total += o.getInt("harga");
                }
                return ok.put("data", arr).put("total_bulan_ini", total);
            }
            case "pesanan_detail.php": {
                int id = parseInt(param(query, "id"));
                JSONObject o = cari(data, id);
                if (o == null || (!admin && !normalHp(o.optString("no_hp")).equals(hpSaya)))
                    throw new Galat("Pesanan tidak ditemukan", 404);
                return ok.put("data", o);
            }
            case "pesanan_simpan.php": {
                int id = body.optInt("id", 0);
                String nm = body.optString("pelanggan", "").trim();
                String hp = normalHp(body.optString("no_hp", ""));
                String jenis = body.optString("jenis", "").trim();
                JSONObject u = body.optJSONObject("ukuran");
                if (u == null) u = new JSONObject();
                String catatan = body.optString("catatan", "").trim();
                if (catatan.length() > 200) catatan = catatan.substring(0, 200);
                int harga = body.optInt("harga", 0);
                int dp = body.optInt("dp", 0);
                String selesai = body.optString("tanggal_selesai", "");
                if (nm.isEmpty()) throw new Galat("Nama pelanggan wajib diisi", 400);
                if (hp.length() < 9 || hp.length() > 15) throw new Galat("No. HP wajib diisi dengan benar", 400);
                if (jenis.isEmpty()) throw new Galat("Jenis jahitan wajib diisi", 400);
                if (harga <= 0) throw new Galat("Harga wajib diisi", 400);
                if (dp < 0 || dp > harga) throw new Galat("DP tidak boleh melebihi harga", 400);
                if (!tanggalValid(selesai)) throw new Galat("Tanggal selesai tidak valid", 400);

                JSONObject ukuran = new JSONObject()
                        .put("lingkar_dada", Math.max(0, u.optDouble("lingkar_dada", 0)))
                        .put("lingkar_pinggang", Math.max(0, u.optDouble("lingkar_pinggang", 0)))
                        .put("panjang_baju", Math.max(0, u.optDouble("panjang_baju", 0)));
                JSONObject o;
                if (id > 0) {
                    o = cari(data, id);
                    if (o == null) throw new Galat("Pesanan tidak ditemukan", 404);
                    if (!"Diterima".equals(o.getString("status")))
                        throw new Galat("Pesanan hanya bisa diedit saat status Diterima", 409);
                } else {
                    id = db.getInt("next");
                    db.put("next", id + 1);
                    o = new JSONObject().put("id", id).put("tanggal_masuk", hariIni()).put("status", "Diterima");
                    data.put(o);
                }
                o.put("pelanggan", nm).put("no_hp", hp).put("jenis", jenis).put("ukuran", ukuran)
                        .put("catatan", catatan).put("harga", harga).put("dp", dp)
                        .put("sisa", harga - dp).put("tanggal_selesai", selesai);
                simpan(c, db);
                return ok.put("id", id);
            }
            case "pesanan_status.php": {
                JSONObject o = cari(data, body.optInt("id", 0));
                if (o == null) throw new Galat("Pesanan tidak ditemukan", 404);
                int i = 0;
                while (i < URUT.length && !URUT[i].equals(o.getString("status"))) i++;
                if (i >= URUT.length - 1) throw new Galat("Pesanan sudah diambil", 409);
                String baru = URUT[i + 1];
                o.put("status", baru);
                if ("Diambil".equals(baru)) {
                    o.put("dp", o.getInt("harga")).put("sisa", 0).put("tanggal_diambil", hariIni());
                }
                simpan(c, db);
                return ok.put("status", baru);
            }
            case "pesanan_hapus.php": {
                int id = body.optInt("id", 0);
                for (int i = 0; i < data.length(); i++) {
                    JSONObject o = data.getJSONObject(i);
                    if (o.getInt("id") != id) continue;
                    if (!"Diterima".equals(o.getString("status")))
                        throw new Galat("Pesanan hanya bisa dihapus saat status Diterima", 409);
                    JSONArray baru = new JSONArray();
                    for (int j = 0; j < data.length(); j++) if (j != i) baru.put(data.get(j));
                    db.put("data", baru);
                    simpan(c, db);
                    return ok;
                }
                throw new Galat("Pesanan tidak ditemukan", 404);
            }
            default:
                throw new Galat("Fitur ini butuh server (mode tanpa server aktif)", 400);
        }
    }

    private static String kunciRiwayat(JSONObject o) {
        String t = o.optString("tanggal_diambil", "");
        return t.isEmpty() ? o.optString("tanggal_selesai", "") : t;
    }

    private static JSONObject cari(JSONArray data, int id) throws Exception {
        for (int i = 0; i < data.length(); i++) {
            JSONObject o = data.getJSONObject(i);
            if (o.getInt("id") == id) return o;
        }
        return null;
    }

    private static int parseInt(String s) {
        try { return Integer.parseInt(s); } catch (Exception e) { return 0; }
    }

    private static String param(String query, String kunci) {
        for (String p : query.split("&")) {
            int e = p.indexOf('=');
            if (e > 0 && p.substring(0, e).equals(kunci)) {
                try { return URLDecoder.decode(p.substring(e + 1), "UTF-8"); } catch (Exception x) { return ""; }
            }
        }
        return "";
    }

    private static void simpan(Context c, JSONObject db) {
        CacheJson.simpan(c, FILE, db);
    }

    /** Baca lokal.json; jika belum ada, isi dengan 3 data contoh. */
    private static JSONObject muat(Context c) throws Exception {
        JSONObject db = CacheJson.baca(c, FILE);
        if (db != null) return db;
        db = new JSONObject().put("next", 4);
        JSONArray a = new JSONArray();
        a.put(contoh(1, "Bu Sari", "081234567890", "Kebaya", 90, 72, 65, "Payet di bagian dada", 350000, 150000, -5, -1, "Dijahit"));
        a.put(contoh(2, "Pak Budi", "082111222333", "Kemeja", 100, 90, 72, "", 200000, 100000, -2, 3, "Diterima"));
        a.put(contoh(3, "Ibu Rina", "085777888999", "Gamis", 94, 80, 130, "Lengan panjang", 450000, 200000, -8, 2, "Selesai"));
        db.put("data", a);
        simpan(c, db);
        return db;
    }

    private static JSONObject contoh(int id, String nama, String hp, String jenis, double dada, double ping,
                                     double pjg, String cat, int harga, int dp, int masuk, int selesai,
                                     String status) throws Exception {
        return new JSONObject().put("id", id).put("pelanggan", nama).put("no_hp", hp).put("jenis", jenis)
                .put("ukuran", new JSONObject().put("lingkar_dada", dada).put("lingkar_pinggang", ping)
                        .put("panjang_baju", pjg))
                .put("catatan", cat).put("harga", harga).put("dp", dp).put("sisa", harga - dp)
                .put("tanggal_masuk", tambahHari(masuk)).put("tanggal_selesai", tambahHari(selesai))
                .put("status", status);
    }
}
