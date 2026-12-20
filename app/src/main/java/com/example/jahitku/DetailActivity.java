package com.example.jahitku;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONObject;

/** Detail pesanan. Penjahit bisa ubah status, edit, hapus. Pelanggan hanya melihat. */
public class DetailActivity extends AppCompatActivity {
    public static final String EXTRA_ID = "id";

    private int id;
    private Pesanan p;
    private boolean admin;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_detail);
        Util.insets(findViewById(R.id.root), findViewById(R.id.header));
        id = getIntent().getIntExtra(EXTRA_ID, -1);
        admin = Sesi.isAdmin(this);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnEdit).setOnClickListener(v -> {
            if (p == null) return;
            try {
                Intent i = new Intent(this, FormActivity.class);
                i.putExtra(FormActivity.EXTRA_JSON, p.toJson().toString());
                startActivity(i);
            } catch (Exception ignored) { }
        });
        findViewById(R.id.btnHapus).setOnClickListener(v -> konfirmasiHapus());
        findViewById(R.id.btnStatus).setOnClickListener(v -> ubahStatus());

        // kosongkan tampilan contoh sampai data dari server tiba
        findViewById(R.id.btnEdit).setVisibility(View.GONE);
        findViewById(R.id.btnHapus).setVisibility(View.GONE);
        findViewById(R.id.btnStatus).setVisibility(View.GONE);
    }

    @Override
    protected void onResume() {
        super.onResume();
        muat();
    }

    private void muat() {
        Api.get(this, "pesanan_detail.php?id=" + id, new Api.Hasil() {
            @Override
            public void sukses(JSONObject d) {
                if (isFinishing()) return;
                try {
                    p = Pesanan.fromJson(d.getJSONObject("data"));
                    tampilkan();
                } catch (Exception e) {
                    api("Data pesanan tidak terbaca", 0);
                }
            }

            @Override
            public void gagal(String pesan, int kode) {
                api(pesan, kode);
                if (kode != 401 && !isFinishing()) finish();
            }
        });
    }

    private void api(String pesan, int kode) {
        Api.tanganiGagal(this, pesan, kode);
    }

    private String cm(double d) {
        if (d == 0) return "-";
        return (d == (long) d ? String.valueOf((long) d) : String.valueOf(d)) + " cm";
    }

    private void tampilkan() {
        ((TextView) findViewById(R.id.tvNama)).setText(p.pelanggan);
        ((TextView) findViewById(R.id.tvSub)).setText(
                p.noHp.isEmpty() ? p.jenis : p.jenis + " - " + p.noHp);
        ((TextView) findViewById(R.id.tvDada)).setText("Dada " + cm(p.dada));
        ((TextView) findViewById(R.id.tvPinggang)).setText("Pinggang " + cm(p.pinggang));
        ((TextView) findViewById(R.id.tvPanjang)).setText("Panjang baju " + cm(p.panjangBaju));
        TextView cat = findViewById(R.id.tvCatatan);
        cat.setVisibility(p.catatan.isEmpty() ? View.GONE : View.VISIBLE);
        cat.setText("Catatan: " + p.catatan);

        ((TextView) findViewById(R.id.tvHarga)).setText(Util.rupiah(p.harga));
        ((TextView) findViewById(R.id.tvDp)).setText(Util.rupiah(p.dp));
        ((TextView) findViewById(R.id.tvSisa)).setText(Util.rupiah(p.getSisa()));
        ((TextView) findViewById(R.id.tvMasuk)).setText("Tanggal masuk: " + Util.indo(p.tanggalMasuk));
        ((TextView) findViewById(R.id.tvSelesai)).setText("Janji selesai: " + Util.indo(p.tanggalSelesai));

        TextView terlambat = findViewById(R.id.tvTerlambat);
        terlambat.setVisibility(p.isTerlambat() ? View.VISIBLE : View.GONE);
        terlambat.setText("Terlambat " + p.getHariTerlambat() + " hari dari janji");

        int[] ids = {R.id.tvSt0, R.id.tvSt1, R.id.tvSt2, R.id.tvSt3};
        int idx = 0;
        for (int i = 0; i < Util.STATUS.length; i++) if (Util.STATUS[i].equals(p.status)) idx = i;
        for (int i = 0; i < ids.length; i++) {
            TextView t = findViewById(ids[i]);
            boolean tercapai = i <= idx;
            t.setText((tercapai ? "\u25CF " : "\u25CB ") + Util.STATUS[i]);
            t.setTextColor(tercapai ? Util.warnaStatus(this, Util.STATUS[i]) : Color.GRAY);
            t.setTypeface(null, i == idx ? Typeface.BOLD : Typeface.NORMAL);
        }

        int vis = admin && p.isBisaDiedit() ? View.VISIBLE : View.GONE;
        findViewById(R.id.btnEdit).setVisibility(vis);
        findViewById(R.id.btnHapus).setVisibility(vis);

        Button btn = findViewById(R.id.btnStatus);
        String next = p.getStatusBerikut();
        if (!admin || next == null) {
            btn.setVisibility(View.GONE);
        } else {
            btn.setVisibility(View.VISIBLE);
            btn.setEnabled(true);
            btn.setText("Ubah ke " + next);
        }
    }

    private void ubahStatus() {
        if (p == null || p.getStatusBerikut() == null) return;
        if ("Diambil".equals(p.getStatusBerikut())) {
            new AlertDialog.Builder(this)
                    .setTitle("Konfirmasi pengambilan")
                    .setMessage("Pelanggan melunasi sisa " + Util.rupiah(p.getSisa())
                            + "? Pesanan akan masuk Riwayat.")
                    .setNegativeButton("Batal", null)
                    .setPositiveButton("Ya, lunas", (d, w) -> kirimStatus(true))
                    .show();
        } else {
            kirimStatus(false);
        }
    }

    private void kirimStatus(final boolean selesai) {
        findViewById(R.id.btnStatus).setEnabled(false);
        JSONObject body = new JSONObject();
        try {
            body.put("id", id);
        } catch (Exception ignored) { }
        Api.post(this, "pesanan_status.php", body, new Api.Hasil() {
            @Override
            public void sukses(JSONObject d) {
                if (isFinishing()) return;
                if (selesai) finish(); else muat();
            }

            @Override
            public void gagal(String pesan, int kode) {
                findViewById(R.id.btnStatus).setEnabled(true);
                api(pesan, kode);
            }
        });
    }

    private void konfirmasiHapus() {
        if (p == null) return;
        new AlertDialog.Builder(this)
                .setTitle("Hapus pesanan?")
                .setMessage("Pesanan " + p.pelanggan + " akan dihapus permanen.")
                .setNegativeButton("Batal", null)
                .setPositiveButton("Hapus", (d, w) -> {
                    JSONObject body = new JSONObject();
                    try {
                        body.put("id", id);
                    } catch (Exception ignored) { }
                    Api.post(this, "pesanan_hapus.php", body, new Api.Hasil() {
                        @Override
                        public void sukses(JSONObject x) {
                            if (!isFinishing()) finish();
                        }

                        @Override
                        public void gagal(String pesan, int kode) {
                            api(pesan, kode);
                        }
                    });
                })
                .show();
    }
}
