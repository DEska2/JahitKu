package com.example.jahitku;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONObject;

/** Login untuk penjahit (admin) dan pelanggan. Peran ditentukan oleh server. */
public class LoginActivity extends AppCompatActivity {
    private EditText etUser, etPass;
    private Button btnMasuk, btnPenjahit;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);
        Util.insets(findViewById(R.id.root), findViewById(R.id.header));

        etUser = findViewById(R.id.etUser);
        etPass = findViewById(R.id.etPass);
        btnMasuk = findViewById(R.id.btnMasuk);

        btnMasuk.setOnClickListener(v -> masukPelanggan());
        btnPenjahit = findViewById(R.id.btnPenjahit);
        // Penjahit cukup satu ketukan, tanpa mengetik username dan password.
        findViewById(R.id.btnLokal).setOnClickListener(v -> {
            Sesi.simpan(this, "lokal", "admin", "Penjahit");
            Sesi.setLokal(this, true);
            Intent i = new Intent(this, MainActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(i);
        });
        btnPenjahit.setOnClickListener(v -> kirimLogin("admin", "admin123", btnPenjahit, "Masuk sebagai Penjahit (Online)"));
        findViewById(R.id.tvDaftar).setOnClickListener(
                v -> startActivity(new Intent(this, DaftarActivity.class)));
        findViewById(R.id.tvServer).setOnClickListener(v -> dialogServer());
    }

    private void masukPelanggan() {
        String user = etUser.getText().toString().trim();
        String pass = etPass.getText().toString();
        if (user.isEmpty()) { etUser.setError("Isi No. HP"); return; }
        if (pass.isEmpty()) { etPass.setError("Isi password"); return; }
        kirimLogin(user, pass, btnMasuk, "Masuk");
    }

    private void kirimLogin(String user, String pass, final Button tombol, final String teksAsli) {

        JSONObject body = new JSONObject();
        try {
            body.put("username", user);
            body.put("password", pass);
        } catch (Exception ignored) { }

        Sesi.setLokal(this, false);
        btnMasuk.setEnabled(false);
        btnPenjahit.setEnabled(false);
        tombol.setText("Memproses...");
        Api.post(this, "login.php", body, new Api.Hasil() {
            @Override
            public void sukses(JSONObject d) {
                if (isFinishing()) return;
                Sesi.simpan(LoginActivity.this, d.optString("token"),
                        d.optString("peran"), d.optString("nama"));
                Intent i = new Intent(LoginActivity.this, MainActivity.class);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(i);
            }

            @Override
            public void gagal(String pesan, int kode) {
                if (isFinishing()) return;
                btnMasuk.setEnabled(true);
                btnPenjahit.setEnabled(true);
                tombol.setText(teksAsli);
                Toast.makeText(LoginActivity.this, pesan, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void dialogServer() {
        final EditText et = new EditText(this);
        et.setInputType(InputType.TYPE_TEXT_VARIATION_URI);
        et.setText(Sesi.server(this));
        et.setSelection(et.getText().length());
        new AlertDialog.Builder(this)
                .setTitle("Alamat server")
                .setMessage("Contoh: http://192.168.1.5/jahitku/api/ atau https://domainmu.com/jahitku/api/")
                .setView(et)
                .setNegativeButton("Batal", null)
                .setNeutralButton("Bawaan", (d, w) -> Sesi.setServer(this, Sesi.SERVER_BAWAAN))
                .setPositiveButton("Simpan", (d, w) -> Sesi.setServer(this, et.getText().toString()))
                .show();
    }
}
