package com.example.jahitku;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONObject;

/** Pendaftaran akun pelanggan. No. HP dipakai untuk mencocokkan pesanan milik pelanggan. */
public class DaftarActivity extends AppCompatActivity {
    private EditText etNama, etHp, etPass, etPass2;
    private Button btnDaftar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_daftar);
        Util.insets(findViewById(R.id.root), findViewById(R.id.header));

        etNama = findViewById(R.id.etNama);
        etHp = findViewById(R.id.etHp);
        etPass = findViewById(R.id.etPass);
        etPass2 = findViewById(R.id.etPass2);
        btnDaftar = findViewById(R.id.btnDaftar);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        btnDaftar.setOnClickListener(v -> daftar());
    }

    private void daftar() {
        String nama = etNama.getText().toString().trim();
        String hp = etHp.getText().toString().trim();
        String pass = etPass.getText().toString();
        if (nama.isEmpty()) { etNama.setError("Nama wajib diisi"); return; }
        if (hp.length() < 9) { etHp.setError("No. HP tidak valid"); return; }
        if (pass.length() < 6) { etPass.setError("Password minimal 6 karakter"); return; }
        if (!pass.equals(etPass2.getText().toString())) { etPass2.setError("Password tidak sama"); return; }

        JSONObject body = new JSONObject();
        try {
            body.put("nama", nama);
            body.put("no_hp", hp);
            body.put("password", pass);
        } catch (Exception ignored) { }

        btnDaftar.setEnabled(false);
        Api.post(this, "daftar.php", body, new Api.Hasil() {
            @Override
            public void sukses(JSONObject d) {
                if (isFinishing()) return;
                Toast.makeText(DaftarActivity.this, "Akun dibuat, silakan masuk", Toast.LENGTH_LONG).show();
                finish();
            }

            @Override
            public void gagal(String pesan, int kode) {
                if (isFinishing()) return;
                btnDaftar.setEnabled(true);
                Toast.makeText(DaftarActivity.this, pesan, Toast.LENGTH_LONG).show();
            }
        });
    }
}
