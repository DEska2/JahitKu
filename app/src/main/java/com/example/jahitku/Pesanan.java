package com.example.jahitku;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.Date;

/** Model data pesanan. Mengubah dari/ke JSON dan menghitung sisa bayar & keterlambatan. */
public class Pesanan {
    public int id;
    public String pelanggan = "";
    public String noHp = "";
    public String jenis = "";
    public double dada, pinggang, panjangBaju;
    public String catatan = "";
    public int harga, dp;
    public Date tanggalMasuk, tanggalSelesai, tanggalDiambil;
    public String status = "Diterima";

    /** Sisa bayar = harga - DP */
    public int getSisa() {
        return harga - dp;
    }

    /** Terlambat jika lewat tanggal selesai dan belum diambil. */
    public boolean isTerlambat() {
        return !"Diambil".equals(status) && tanggalSelesai.before(Util.hariIni());
    }

    public int getHariTerlambat() {
        if (!isTerlambat()) return 0;
        return (int) ((Util.hariIni().getTime() - tanggalSelesai.getTime()) / 86400000L);
    }

    /** Status berikutnya, atau null jika sudah Diambil. */
    public String getStatusBerikut() {
        for (int i = 0; i < Util.STATUS.length - 1; i++) {
            if (Util.STATUS[i].equals(status)) return Util.STATUS[i + 1];
        }
        return null;
    }

    /** Edit/hapus hanya saat status masih Diterima. */
    public boolean isBisaDiedit() {
        return "Diterima".equals(status);
    }

    public static Pesanan fromJson(JSONObject j) throws JSONException {
        Pesanan p = new Pesanan();
        p.id = j.getInt("id");
        p.pelanggan = j.getString("pelanggan");
        p.noHp = j.optString("no_hp", "");
        p.jenis = j.getString("jenis");
        JSONObject u = j.optJSONObject("ukuran");
        if (u != null) {
            p.dada = u.optDouble("lingkar_dada", 0);
            p.pinggang = u.optDouble("lingkar_pinggang", 0);
            p.panjangBaju = u.optDouble("panjang_baju", 0);
        }
        p.catatan = j.optString("catatan", "");
        p.harga = j.getInt("harga");
        p.dp = j.optInt("dp", 0);
        p.tanggalMasuk = Util.parse(j.getString("tanggal_masuk"));
        p.tanggalSelesai = Util.parse(j.getString("tanggal_selesai"));
        if (j.has("tanggal_diambil") && !j.isNull("tanggal_diambil")) p.tanggalDiambil = Util.parse(j.getString("tanggal_diambil"));
        p.status = j.optString("status", "Diterima");
        return p;
    }

    public JSONObject toJson() throws JSONException {
        JSONObject j = new JSONObject();
        j.put("id", id);
        j.put("pelanggan", pelanggan);
        j.put("no_hp", noHp);
        j.put("jenis", jenis);
        JSONObject u = new JSONObject();
        u.put("lingkar_dada", dada);
        u.put("lingkar_pinggang", pinggang);
        u.put("panjang_baju", panjangBaju);
        j.put("ukuran", u);
        j.put("catatan", catatan);
        j.put("harga", harga);
        j.put("dp", dp);
        j.put("sisa", getSisa());
        j.put("tanggal_masuk", Util.iso(tanggalMasuk));
        j.put("tanggal_selesai", Util.iso(tanggalSelesai));
        if (tanggalDiambil != null) j.put("tanggal_diambil", Util.iso(tanggalDiambil));
        j.put("status", status);
        return j;
    }
}
