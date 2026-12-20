package com.example.jahitku;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import android.widget.Button;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONObject;

import java.util.Calendar;
import java.util.Date;

/** Form tambah pesanan. Jika ada extra id, berfungsi sebagai form edit. */
public class FormActivity extends AppCompatActivity {
    public static final String EXTRA_JSON = "pesanan_json";

    private EditText etNama, etHp, etJenis, etDada, etPinggang, etPanjang, etCatatan, etHarga, etDp;
    private TextView tvTanggal, tvSisa;
    private Date selesai;
    private Pesanan edit;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_form);
        Util.insets(findViewById(R.id.root), findViewById(R.id.header));

        etNama = findViewById(R.id.etNama);
        etHp = findViewById(R.id.etHp);
        etJenis = findViewById(R.id.etJenis);
        etDada = findViewById(R.id.etDada);
        etPinggang = findViewById(R.id.etPinggang);
        etPanjang = findViewById(R.id.etPanjang);
        etCatatan = findViewById(R.id.etCatatan);
        etHarga = findViewById(R.id.etHarga);
        etDp = findViewById(R.id.etDp);
        tvTanggal = findViewById(R.id.tvTanggal);
        tvSisa = findViewById(R.id.tvSisa);

        String json = getIntent().getStringExtra(EXTRA_JSON);
        if (json != null) {
            try {
                edit = Pesanan.fromJson(new JSONObject(json));
            } catch (Exception e) {
                edit = null;
            }
        }
        if (edit != null) {
            ((TextView) findViewById(R.id.tvJudul)).setText("Edit Pesanan");
            etNama.setText(edit.pelanggan);
            etHp.setText(edit.noHp);
            etJenis.setText(edit.jenis);
            etDada.setText(angka(edit.dada));
            etPinggang.setText(angka(edit.pinggang));
            etPanjang.setText(angka(edit.panjangBaju));
            etCatatan.setText(edit.catatan);
            etHarga.setText(String.valueOf(edit.harga));
            etDp.setText(String.valueOf(edit.dp));
            selesai = edit.tanggalSelesai;
            tvTanggal.setText(Util.indo(selesai));
        }

        TextWatcher tw = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void afterTextChanged(Editable s) { hitungSisa(); }
        };
        etHarga.addTextChangedListener(tw);
        etDp.addTextChangedListener(tw);
        hitungSisa();

        tvTanggal.setOnClickListener(v -> pilihTanggal());
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnSimpan).setOnClickListener(v -> simpan());
    }

    private String angka(double d) {
        if (d == 0) return "";
        return d == (long) d ? String.valueOf((long) d) : String.valueOf(d);
    }

    private int angkaInt(EditText e) {
        try {
            return Integer.parseInt(e.getText().toString().trim());
        } catch (Exception ex) {
            return 0;
        }
    }

    private double angkaDouble(EditText e) {
        try {
            return Double.parseDouble(e.getText().toString().trim().replace(',', '.'));
        } catch (Exception ex) {
            return 0;
        }
    }

    private void hitungSisa() {
        tvSisa.setText(Util.rupiah(angkaInt(etHarga) - angkaInt(etDp)));
    }

    private void pilihTanggal() {
        Calendar c = Calendar.getInstance();
        c.setTime(selesai != null ? selesai : Util.tambahHari(7));
        new DatePickerDialog(this, (view, y, m, d) -> {
            Calendar n = Calendar.getInstance();
            n.set(y, m, d, 0, 0, 0);
            n.set(Calendar.MILLISECOND, 0);
            selesai = n.getTime();
            tvTanggal.setText(Util.indo(selesai));
            tvTanggal.setTextColor(0xFF000000);
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void simpan() {
        String nama = etNama.getText().toString().trim();
        String jenis = etJenis.getText().toString().trim();
        String hp = etHp.getText().toString().trim();
        int harga = angkaInt(etHarga);
        int dp = angkaInt(etDp);

        if (nama.isEmpty()) { etNama.setError("Nama wajib diisi"); return; }
        if (hp.length() < 9) { etHp.setError("No. HP wajib diisi (dipakai pelanggan untuk login)"); return; }
        if (jenis.isEmpty()) { etJenis.setError("Jenis jahitan wajib diisi"); return; }
        if (harga <= 0) { etHarga.setError("Harga wajib diisi"); return; }
        if (dp > harga) { etDp.setError("DP tidak boleh melebihi harga"); return; }
        if (selesai == null) {
            Toast.makeText(this, "Tanggal selesai wajib dipilih", Toast.LENGTH_SHORT).show();
            return;
        }

        JSONObject body = new JSONObject();
        try {
            if (edit != null) body.put("id", edit.id);
            body.put("pelanggan", nama);
            body.put("no_hp", hp);
            body.put("jenis", jenis);
            JSONObject u = new JSONObject();
            u.put("lingkar_dada", angkaDouble(etDada));
            u.put("lingkar_pinggang", angkaDouble(etPinggang));
            u.put("panjang_baju", angkaDouble(etPanjang));
            body.put("ukuran", u);
            body.put("catatan", etCatatan.getText().toString().trim());
            body.put("harga", harga);
            body.put("dp", dp);
            body.put("tanggal_selesai", Util.iso(selesai));
        } catch (Exception e) {
            return;
        }

        final Button btn = findViewById(R.id.btnSimpan);
        btn.setEnabled(false);
        Api.post(this, "pesanan_simpan.php", body, new Api.Hasil() {
            @Override
            public void sukses(JSONObject d) {
                if (isFinishing()) return;
                Toast.makeText(FormActivity.this, "Pesanan disimpan", Toast.LENGTH_SHORT).show();
                finish();
            }

            @Override
            public void gagal(String pesan, int kode) {
                if (isFinishing()) return;
                btn.setEnabled(true);
                Api.tanganiGagal(FormActivity.this, pesan, kode);
            }
        });
    }
}
