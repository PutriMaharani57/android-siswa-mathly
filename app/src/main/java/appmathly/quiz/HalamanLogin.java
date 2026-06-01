package appmathly.quiz;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.Locale;

public class HalamanLogin extends AppCompatActivity {

    private static final String TAG = "HalamanLogin";

    private EditText etNISN, etNamaDepan;
    private Button btnMasuk;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_halaman_login);

        db = FirebaseFirestore.getInstance();

        etNISN = findViewById(R.id.et_nisn);
        etNamaDepan = findViewById(R.id.et_nama_depan);
        btnMasuk = findViewById(R.id.btn_masuk);

        btnMasuk.setOnClickListener(v -> prosesLogin());
    }

    private void prosesLogin() {
        String nisn = etNISN.getText().toString().trim();
        String namaDepanInput = etNamaDepan.getText().toString().trim();

        if (nisn.isEmpty()) {
            Toast.makeText(this, "NISN tidak boleh kosong!", Toast.LENGTH_SHORT).show();
            return;
        }

        if (nisn.length() != 10) {
            Toast.makeText(this, "NISN harus 10 digit!", Toast.LENGTH_SHORT).show();
            return;
        }

        if (namaDepanInput.isEmpty()) {
            Toast.makeText(this, "Nama depan tidak boleh kosong!", Toast.LENGTH_SHORT).show();
            return;
        }

        setLoading(true);

        db.collection("siswa")
                .whereEqualTo("nisn", nisn)
                .limit(1)
                .get()
                .addOnSuccessListener(query -> {
                    setLoading(false);

                    if (query.isEmpty()) {
                        Toast.makeText(this, "Data siswa tidak ditemukan.", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    DocumentSnapshot doc = query.getDocuments().get(0);
                    String namaLengkap = ambilString(doc, "namaLengkap");
                    if (namaLengkap.isEmpty()) {
                        namaLengkap = ambilString(doc, "nama");
                    }

                    String namaDepanDb = ambilString(doc, "namaDepan");
                    if (namaDepanDb.isEmpty()) {
                        namaDepanDb = ambilNamaDepan(namaLengkap);
                    }

                    if (!samakanNama(namaDepanInput, namaDepanDb)) {
                        Toast.makeText(this, "Nama depan tidak sesuai dengan NISN.", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    String kelasDb = ambilString(doc, "kelas");
                    String angkatanDb = ambilString(doc, "angkatan");
                    String fotoUrl = ambilString(doc, "fotoUrl");

                    Log.d(TAG, "Login berhasil. NISN: " + nisn + ", Nama Depan: " + namaDepanDb + ", Kelas: " + kelasDb);

                    Intent intent = new Intent(this, HalamanMenu.class);
                    intent.putExtra("NISN", nisn);
                    intent.putExtra("KELAS", kelasDb);
                    intent.putExtra("NAMA", namaDepanDb);
                    intent.putExtra("NAMA_DEPAN", namaDepanDb);
                    intent.putExtra("NAMA_LENGKAP", namaLengkap);
                    intent.putExtra("ANGKATAN", angkatanDb);
                    intent.putExtra("FOTO_URL", fotoUrl);
                    startActivity(intent);
                })
                .addOnFailureListener(e -> {
                    setLoading(false);
                    Log.e(TAG, "Gagal login", e);
                    Toast.makeText(this, "Gagal cek data siswa: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }

    private void setLoading(boolean loading) {
        btnMasuk.setEnabled(!loading);
        btnMasuk.setText(loading ? "Memeriksa..." : "Masuk");
    }

    private String ambilString(DocumentSnapshot doc, String field) {
        Object value = doc.get(field);
        return value == null ? "" : String.valueOf(value).trim();
    }

    private String ambilNamaDepan(String namaLengkap) {
        if (namaLengkap == null) return "";
        String nama = namaLengkap.trim();
        if (nama.isEmpty()) return "";
        return nama.split("\\s+")[0];
    }

    private boolean samakanNama(String input, String namaDb) {
        return bersihkan(input).equals(bersihkan(namaDb));
    }

    private String bersihkan(String value) {
        if (value == null) return "";
        return value.trim().toLowerCase(Locale.ROOT);
    }
}
