package appmathly.quiz;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;

import androidx.appcompat.app.AppCompatActivity;

public class HalamanMenu extends AppCompatActivity {

    private String nisn, kelas, nama;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_halaman_menu);

        nisn = getIntent().getStringExtra("NISN");
        kelas = getIntent().getStringExtra("KELAS");
        nama = getIntent().getStringExtra("NAMA");

        if (nisn == null) nisn = "";
        if (kelas == null) kelas = "";
        if (nama == null) nama = "";

        Button btnProfile = findViewById(R.id.btnProfile);
        Button btnMateri = findViewById(R.id.btnMateri);
        Button btnQuiz = findViewById(R.id.btnQuiz);
        Button btnPerkembangan = findViewById(R.id.btnPerkembangan);
        Button btnInfo = findViewById(R.id.btnInfo);

        btnProfile.setOnClickListener(v -> {
            Intent intent = new Intent(HalamanMenu.this, HalamanProfile.class);
            intent.putExtra("NISN", nisn);
            intent.putExtra("KELAS", kelas);
            intent.putExtra("NAMA", nama);
            startActivity(intent);
        });

        btnMateri.setOnClickListener(v -> {
            Intent intent = new Intent(HalamanMenu.this, HalamanMateri.class);
            intent.putExtra("NISN", nisn);
            intent.putExtra("KELAS", kelas);
            intent.putExtra("NAMA", nama);
            startActivity(intent);
        });

        btnQuiz.setOnClickListener(v -> {
            Intent intent = new Intent(HalamanMenu.this, HalamanQuizIntro.class);
            intent.putExtra("NISN", nisn);
            intent.putExtra("KELAS", kelas);
            intent.putExtra("NAMA", nama);
            startActivity(intent);
        });

        btnPerkembangan.setOnClickListener(v -> {
            Intent intent = new Intent(HalamanMenu.this, HalamanPerkembanganBelajar.class);
            intent.putExtra("NISN", nisn);
            intent.putExtra("KELAS", kelas);
            intent.putExtra("NAMA", nama);
            startActivity(intent);
        });

        btnInfo.setOnClickListener(v -> {
            Intent intent = new Intent(HalamanMenu.this, HalamanInformasiPembuat.class);
            startActivity(intent);
        });
    }
}