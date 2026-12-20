package com.example.jahitku;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** Riwayat pesanan yang sudah diambil + total bulan ini. */
public class RiwayatActivity extends AppCompatActivity {
    private final List<Pesanan> data = new ArrayList<>();
    private BaseAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_riwayat);
        Util.insets(findViewById(R.id.root), findViewById(R.id.header));
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        adapter = new BaseAdapter() {
            @Override public int getCount() { return data.size(); }
            @Override public Object getItem(int i) { return data.get(i); }
            @Override public long getItemId(int i) { return data.get(i).id; }

            @Override
            public View getView(int pos, View v, ViewGroup parent) {
                if (v == null) v = LayoutInflater.from(RiwayatActivity.this)
                        .inflate(R.layout.item_riwayat, parent, false);
                Pesanan p = data.get(pos);
                java.util.Date t = p.tanggalDiambil != null ? p.tanggalDiambil : p.tanggalSelesai;
                ((TextView) v.findViewById(R.id.tvNama)).setText(p.pelanggan);
                ((TextView) v.findViewById(R.id.tvInfo)).setText(p.jenis + ", " + Util.indoPendek(t));
                ((TextView) v.findViewById(R.id.tvLunas)).setText("Lunas " + Util.rupiah(p.harga));
                return v;
            }
        };
        ((ListView) findViewById(R.id.lvRiwayat)).setAdapter(adapter);
        muat();
    }

    private void muat() {
        Api.get(this, "pesanan_list.php?mode=riwayat", new Api.Hasil() {
            @Override
            public void sukses(JSONObject d) {
                if (isFinishing()) return;
                CacheJson.simpan(RiwayatActivity.this, "riwayat.json", d);
                tampil(d);
            }

            @Override
            public void gagal(String pesan, int kode) {
                if (isFinishing()) return;
                JSONObject cache = kode == 0 ? CacheJson.baca(RiwayatActivity.this, "riwayat.json") : null;
                if (cache != null) {
                    Toast.makeText(RiwayatActivity.this, "Offline. Menampilkan data terakhir.",
                            Toast.LENGTH_SHORT).show();
                    tampil(cache);
                } else {
                    Api.tanganiGagal(RiwayatActivity.this, pesan, kode);
                }
            }
        });
    }

    private void tampil(JSONObject d) {
        data.clear();
        try {
            JSONArray arr = d.getJSONArray("data");
            for (int i = 0; i < arr.length(); i++) data.add(Pesanan.fromJson(arr.getJSONObject(i)));
        } catch (Exception e) {
            e.printStackTrace();
        }
        adapter.notifyDataSetChanged();
        findViewById(R.id.tvKosong).setVisibility(data.isEmpty() ? View.VISIBLE : View.GONE);
        ((TextView) findViewById(R.id.tvTotal)).setText(Util.rupiah(d.optInt("total_bulan_ini", 0)));
    }
}
