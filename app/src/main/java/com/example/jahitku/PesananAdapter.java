package com.example.jahitku;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import java.util.List;

/** Adapter untuk daftar pesanan aktif (item_pesanan.xml). */
public class PesananAdapter extends BaseAdapter {
    private final Context ctx;
    private List<Pesanan> data;

    public PesananAdapter(Context ctx, List<Pesanan> data) {
        this.ctx = ctx;
        this.data = data;
    }

    public void setData(List<Pesanan> d) {
        this.data = d;
        notifyDataSetChanged();
    }

    @Override public int getCount() { return data.size(); }
    @Override public Pesanan getItem(int i) { return data.get(i); }
    @Override public long getItemId(int i) { return data.get(i).id; }

    @Override
    public View getView(int pos, View v, ViewGroup parent) {
        if (v == null) v = LayoutInflater.from(ctx).inflate(R.layout.item_pesanan, parent, false);
        Pesanan p = data.get(pos);
        View kartu = v.findViewById(R.id.kartu);
        TextView nama = v.findViewById(R.id.tvNama);
        TextView info = v.findViewById(R.id.tvInfo);
        TextView status = v.findViewById(R.id.tvStatus);

        nama.setText(p.pelanggan);
        int merah = ContextCompat.getColor(ctx, R.color.jk_merah);
        if (p.isTerlambat()) {
            kartu.setBackgroundResource(R.drawable.bg_kartu_terlambat);
            info.setText("Terlambat " + p.getHariTerlambat() + " hari");
            info.setTextColor(merah);
            status.setTextColor(merah);
        } else {
            kartu.setBackgroundResource(R.drawable.bg_kartu);
            info.setText(p.getSisa() == 0 ? p.jenis + ", lunas"
                    : p.jenis + ", Sisa " + Util.rupiah(p.getSisa()));
            info.setTextColor(0xFF222222);
            status.setTextColor(Util.warnaStatus(ctx, p.status));
        }
        status.setText(p.status);
        return v;
    }
}
