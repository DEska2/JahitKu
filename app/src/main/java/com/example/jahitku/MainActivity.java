package com.example.jahitku;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** Layar utama. Penjahit: semua pesanan aktif. Pelanggan: hanya pesanan miliknya (hanya lihat). */
public class MainActivity extends AppCompatActivity {
    private EditText etCari;
    private TextView tvJumlah, tvKosong;
    private PesananAdapter adapter;
    private boolean admin;
    private int reqId = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        Util.insets(findViewById(R.id.root), findViewById(R.id.header));
        admin = Sesi.isAdmin(this);

        etCari = findViewById(R.id.etCari);
        tvJumlah = findViewById(R.id.tvJumlah);
        tvKosong = findViewById(R.id.tvKosong);
        ListView lv = findViewById(R.id.lvPesanan);

        if (!admin) {   // pelanggan: tanpa pencarian dan tanpa tombol tambah
            ((TextView) findViewById(R.id.tvJudul)).setText("Pesanan Saya");
            etCari.setVisibility(View.GONE);
            findViewById(R.id.btnTambah).setVisibility(View.GONE);
            tvKosong.setText("Belum ada pesanan untuk No. HP kamu");
        }

        adapter = new PesananAdapter(this, new ArrayList<>());
        lv.setAdapter(adapter);
        lv.setOnItemClickListener((parent, view, pos, id) -> {
            Intent i = new Intent(this, DetailActivity.class);
            i.putExtra(DetailActivity.EXTRA_ID, (int) id);
            startActivity(i);
        });

        etCari.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void afterTextChanged(Editable s) { muat(); }
        });

        findViewById(R.id.btnTambah).setOnClickListener(
                v -> startActivity(new Intent(this, FormActivity.class)));
        findViewById(R.id.btnRiwayat).setOnClickListener(
                v -> startActivity(new Intent(this, RiwayatActivity.class)));
        TextView btnMode = findViewById(R.id.btnKeluar);   // tombol pojok: ganti mode penjahit / pelanggan
        btnMode.setText(admin ? "Mode Pelanggan" : "Mode Penjahit");
        btnMode.setTextColor(0xFF3F51B5);
        btnMode.setOnClickListener(v -> gantiMode());
    }

    @Override
    protected void onResume() {
        super.onResume();
        muat();
    }

    private void gantiMode() {
        if (admin) {
            final EditText et = new EditText(this);
            et.setInputType(android.text.InputType.TYPE_CLASS_PHONE);
            et.setHint("08xxxxxxxxxx");
            new androidx.appcompat.app.AlertDialog.Builder(this)
                    .setTitle("Lihat sebagai pelanggan")
                    .setMessage("Isi No. HP pelanggan (contoh: 081234567890). Hanya pesanan No. HP itu yang tampil.")
                    .setView(et)
                    .setNegativeButton("Batal", null)
                    .setPositiveButton("Lihat", (d, w) -> {
                        String hp = et.getText().toString().trim();
                        if (hp.isEmpty()) return;
                        Sesi.simpan(this, "lokal", "pelanggan", hp);
                        Sesi.setHp(this, hp);
                        Sesi.setLokal(this, true);
                        mulaiUlang();
                    })
                    .show();
        } else {
            Sesi.simpan(this, "lokal", "admin", "Penjahit");
            Sesi.setLokal(this, true);
            mulaiUlang();
        }
    }

    private void mulaiUlang() {
        Intent i = new Intent(this, MainActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);
    }

    private void muat() {
        final int saya = ++reqId;
        final String cari = admin ? etCari.getText().toString().trim() : "";
        tvKosong.setVisibility(View.GONE);
        Api.get(this, "pesanan_list.php?mode=aktif&cari=" + Util.enc(cari), new Api.Hasil() {
            @Override
            public void sukses(JSONObject d) {
                if (saya != reqId || isFinishing()) return;
                if (cari.isEmpty()) CacheJson.simpan(MainActivity.this, "jahit.json", d);
                tampil(d);
            }

            @Override
            public void gagal(String pesan, int kode) {
                if (saya != reqId || isFinishing()) return;
                JSONObject cache = kode == 0 ? CacheJson.baca(MainActivity.this, "jahit.json") : null;
                if (cache != null && cari.isEmpty()) {
                    Toast.makeText(MainActivity.this,
                            "Offline. Menampilkan data terakhir.", Toast.LENGTH_SHORT).show();
                    tampil(cache);
                } else {
                    Api.tanganiGagal(MainActivity.this, pesan, kode);
                }
            }
        });
    }

    private void tampil(JSONObject d) {
        List<Pesanan> list = new ArrayList<>();
        try {
            JSONArray arr = d.getJSONArray("data");
            for (int i = 0; i < arr.length(); i++) list.add(Pesanan.fromJson(arr.getJSONObject(i)));
        } catch (Exception e) {
            e.printStackTrace();
        }
        adapter.setData(list);
        tvJumlah.setText(admin ? list.size() + " pesanan aktif"
                : "Halo, " + Sesi.nama(this) + " (" + list.size() + " aktif)");
        tvKosong.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
    }
}
