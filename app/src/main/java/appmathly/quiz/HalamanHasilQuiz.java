package appmathly.quiz;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatButton;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class HalamanHasilQuiz extends AppCompatActivity {

    private static final int DEFAULT_KKM_QUIZ = 71;
    private static final String PREF_UNLOCK_QUIZ = "unlock_quiz_level";

    private TextView tvSkor, tvPredikat;
    private TextView tvBenar, tvSalah, tvTotalSoal, tvWaktuSelesai;
    private TextView tvMudah, tvSedang, tvSulit, tvUnlockInfo;

    private AppCompatButton btnMenu, btnUlangi;

    private String nama = "";
    private String nisn = "";
    private String kelas = "";
    private String jenisKey = "perkalian";
    private String jenisSoalDipilih = "Perkalian Pecahan";
    private String levelKey = "MUDAH";

    private int skorTerakhir = 0;
    private int benarTerakhir = 0;
    private int salahTerakhir = 0;
    private int totalSoalTerakhir = 0;
    private int kkmQuiz = DEFAULT_KKM_QUIZ;
    private int benarMinimal = 0;
    private boolean lulusLevel = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_halaman_hasil_quiz);

        bindViews();
        ambilDanTampilkanData();
        setupActions();
    }

    private void bindViews() {
        tvSkor = findViewById(R.id.tvSkor);
        tvPredikat = findViewById(R.id.tvPredikat);
        tvBenar = findViewById(R.id.tvBenar);
        tvSalah = findViewById(R.id.tvSalah);
        tvTotalSoal = findViewById(R.id.tvTotalSoal);
        tvWaktuSelesai = findViewById(R.id.tvWaktuSelesai);
        tvMudah = findViewById(R.id.tvMudah);
        tvSedang = findViewById(R.id.tvSedang);
        tvSulit = findViewById(R.id.tvSulit);
        tvUnlockInfo = findViewById(R.id.tvUnlockInfo);
        btnMenu = findViewById(R.id.btnMenu);
        btnUlangi = findViewById(R.id.btnUlangi);
    }

    private void ambilDanTampilkanData() {
        Intent intent = getIntent();

        nama = safe(intent.getStringExtra("NAMA"));
        nisn = safe(intent.getStringExtra("NISN"));
        kelas = safe(intent.getStringExtra("KELAS"));

        jenisKey = safe(intent.getStringExtra("JENIS_KEY")).toLowerCase(Locale.US);
        if (!"pembagian".equals(jenisKey)) {
            jenisKey = "perkalian";
        }

        jenisSoalDipilih = safe(intent.getStringExtra("JENIS_SOAL"));
        if (jenisSoalDipilih.trim().isEmpty()) {
            jenisSoalDipilih = "pembagian".equals(jenisKey) ? "Pembagian Pecahan" : "Perkalian Pecahan";
        }

        levelKey = safe(intent.getStringExtra("LEVEL_KEY")).toUpperCase(Locale.US);
        if (!"SEDANG".equals(levelKey) && !"SULIT".equals(levelKey)) {
            levelKey = "MUDAH";
        }

        skorTerakhir = intent.getIntExtra("SKOR", 0);
        benarTerakhir = intent.getIntExtra("BENAR", 0);
        salahTerakhir = intent.getIntExtra("SALAH", 0);
        totalSoalTerakhir = intent.getIntExtra("TOTAL_SOAL", 0);
        String waktuSelesai = safe(intent.getStringExtra("WAKTU_SELESAI"));

        kkmQuiz = intent.getIntExtra("KKM_QUIZ", DEFAULT_KKM_QUIZ);
        benarMinimal = intent.getIntExtra("BENAR_MINIMAL", hitungBenarMinimal(totalSoalTerakhir));
        lulusLevel = intent.getBooleanExtra("LULUS_LEVEL", isLulus(benarTerakhir, totalSoalTerakhir, skorTerakhir));

        int mudahBenar = intent.getIntExtra("MUDAH_BENAR", 0);
        int sedangBenar = intent.getIntExtra("SEDANG_BENAR", 0);
        int sulitBenar = intent.getIntExtra("SULIT_BENAR", 0);
        int mudahTotal = intent.getIntExtra("MUDAH_TOTAL", 0);
        int sedangTotal = intent.getIntExtra("SEDANG_TOTAL", 0);
        int sulitTotal = intent.getIntExtra("SULIT_TOTAL", 0);

        tvSkor.setText(String.valueOf(skorTerakhir));
        tvPredikat.setText(getPredikat(skorTerakhir));

        tvBenar.setText(String.valueOf(benarTerakhir));
        tvSalah.setText(String.valueOf(salahTerakhir));
        tvTotalSoal.setText(String.valueOf(totalSoalTerakhir));
        tvWaktuSelesai.setText(waktuSelesai.isEmpty() ? "00:00" : waktuSelesai);

        tvMudah.setText(formatLevelResult(mudahBenar, mudahTotal));
        tvSedang.setText(formatLevelResult(sedangBenar, sedangTotal));
        tvSulit.setText(formatLevelResult(sulitBenar, sulitTotal));

        tvMudah.setTextColor(getLevelColor(mudahBenar, mudahTotal));
        tvSedang.setTextColor(getLevelColor(sedangBenar, sedangTotal));
        tvSulit.setTextColor(getLevelColor(sulitBenar, sulitTotal));

        tvBenar.setTextColor(Color.parseColor("#2E7D32"));
        tvSalah.setTextColor(Color.parseColor("#C62828"));
        tvTotalSoal.setTextColor(Color.parseColor("#1565C0"));
        tvWaktuSelesai.setTextColor(Color.parseColor("#EF6C00"));

        tampilkanInfoUnlock();

        if (lulusLevel) {
            simpanLulusLocal(jenisKey, levelKey);
        }

        simpanKeFirestore(
                skorTerakhir,
                benarTerakhir,
                salahTerakhir,
                totalSoalTerakhir,
                waktuSelesai,
                mudahBenar,
                mudahTotal,
                sedangBenar,
                sedangTotal,
                sulitBenar,
                sulitTotal
        );
    }

    private void tampilkanInfoUnlock() {
        if (tvUnlockInfo == null) return;

        if (lulusLevel) {
            tvUnlockInfo.setText(buildPesanLulus());
            tvUnlockInfo.setTextColor(Color.parseColor("#1B5E20"));
        } else {
            tvUnlockInfo.setText(buildPesanBelumLulus());
            tvUnlockInfo.setTextColor(Color.parseColor("#C62828"));
        }
    }

    private String buildPesanLulus() {
        if ("perkalian".equals(jenisKey)) {
            if ("MUDAH".equals(levelKey)) {
                return "🎉 Perkalian Sedang Terbuka! Kamu lulus Perkalian Mudah.";
            }
            if ("SEDANG".equals(levelKey)) {
                return "🎉 Perkalian Sulit Terbuka! Kamu lulus Perkalian Sedang.";
            }
            return "🎉 Level Perkalian Selesai! Lanjutkan Pembagian sesuai level yang terbuka.";
        }

        if ("MUDAH".equals(levelKey)) {
            return "🎉 Pembagian Sedang Terbuka! Kamu lulus Pembagian Mudah.";
        }
        if ("SEDANG".equals(levelKey)) {
            return "🎉 Pembagian Sulit Terbuka! Kamu lulus Pembagian Sedang.";
        }
        return "🎉 Semua Level Pembagian Selesai! Kamu sudah menyelesaikan level terakhir.";
    }

    private String buildPesanBelumLulus() {
        String namaLevel = getNamaJenis() + " " + getNamaLevel();
        String target = totalSoalTerakhir > 0
                ? "minimal benar " + benarMinimal + " dari " + totalSoalTerakhir + " soal"
                : "mencapai KKM " + kkmQuiz;

        return "Belum lulus " + namaLevel + ". Nilai kamu " + skorTerakhir
                + ". Ulangi sampai " + target + ".";
    }

    private String getNamaJenis() {
        return "pembagian".equals(jenisKey) ? "Pembagian" : "Perkalian";
    }

    private String getNamaLevel() {
        if ("SEDANG".equals(levelKey)) return "Sedang";
        if ("SULIT".equals(levelKey)) return "Sulit";
        return "Mudah";
    }

    private String formatLevelResult(int benar, int total) {
        if (total <= 0) return "0/0 soal -";
        return benar + "/" + total + " soal " + getLevelMark(benar, total);
    }

    private String getLevelMark(int benar, int total) {
        if (total <= 0) return "-";
        return benar >= hitungBenarMinimal(total) ? "✓" : "-";
    }

    private int getLevelColor(int benar, int total) {
        if (total <= 0) return Color.parseColor("#777777");
        return benar >= hitungBenarMinimal(total)
                ? Color.parseColor("#2E7D32")
                : Color.parseColor("#C62828");
    }

    private int hitungBenarMinimal(int totalSoal) {
        if (totalSoal <= 0) return 0;
        return (int) Math.ceil((kkmQuiz / 100.0) * totalSoal);
    }

    private boolean isLulus(int benar, int totalSoal, int skor) {
        if (totalSoal > 0) {
            return benar >= hitungBenarMinimal(totalSoal);
        }
        return skor >= kkmQuiz;
    }

    private void simpanLulusLocal(String jenisKey, String levelKey) {
        if (jenisKey == null || jenisKey.trim().isEmpty()) return;
        if (levelKey == null || levelKey.trim().isEmpty()) return;

        SharedPreferences.Editor editor = getSharedPreferences(PREF_UNLOCK_QUIZ, MODE_PRIVATE).edit();

        if (nisn != null && !nisn.trim().isEmpty()) {
            editor.putBoolean(getLocalUnlockKey(jenisKey, levelKey), true);
        } else {
            editor.putBoolean(getGlobalUnlockKey(jenisKey, levelKey), true);
        }

        editor.apply();
    }

    private String getLocalUnlockKey(String jenisKey, String levelKey) {
        String nisnKey = nisn == null ? "" : nisn.trim();
        String jenis = jenisKey == null ? "" : jenisKey.trim().toLowerCase(Locale.US);
        String level = levelKey == null ? "" : levelKey.trim().toUpperCase(Locale.US);
        return nisnKey + "_" + jenis + "_" + level;
    }

    private String getGlobalUnlockKey(String jenisKey, String levelKey) {
        String jenis = jenisKey == null ? "" : jenisKey.trim().toLowerCase(Locale.US);
        String level = levelKey == null ? "" : levelKey.trim().toUpperCase(Locale.US);
        return "GLOBAL_" + jenis + "_" + level;
    }

    private void simpanKeFirestore(int nilai,
                                   int benar,
                                   int salah,
                                   int totalSoal,
                                   String waktuSelesai,
                                   int mudahBenar,
                                   int mudahTotal,
                                   int sedangBenar,
                                   int sedangTotal,
                                   int sulitBenar,
                                   int sulitTotal) {

        if (nisn == null || nisn.trim().isEmpty()) return;

        boolean mudahLulus = mudahTotal > 0 && mudahBenar >= hitungBenarMinimal(mudahTotal);
        boolean sedangLulus = sedangTotal > 0 && sedangBenar >= hitungBenarMinimal(sedangTotal);
        boolean sulitLulus = sulitTotal > 0 && sulitBenar >= hitungBenarMinimal(sulitTotal);

        FirebaseFirestore db = FirebaseFirestore.getInstance();

        db.collection("siswa")
                .whereEqualTo("nisn", nisn)
                .limit(1)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {

                    String namaSiswa = nama;
                    String kelasSiswa = kelas;

                    if (!queryDocumentSnapshots.isEmpty()) {
                        DocumentSnapshot siswaDoc = queryDocumentSnapshots.getDocuments().get(0);

                        String namaDariFirestore = siswaDoc.getString("namaLengkap");
                        String kelasDariFirestore = siswaDoc.getString("kelas");

                        if (namaDariFirestore != null && !namaDariFirestore.trim().isEmpty()) {
                            namaSiswa = namaDariFirestore;
                        }

                        if (kelasDariFirestore != null && !kelasDariFirestore.trim().isEmpty()) {
                            kelasSiswa = kelasDariFirestore;
                        }
                    }

                    if (namaSiswa == null || namaSiswa.trim().isEmpty()) {
                        namaSiswa = "Siswa " + nisn;
                    }

                    if (kelasSiswa == null) {
                        kelasSiswa = "";
                    }

                    Map<String, Object> data = new HashMap<>();
                    data.put("kelas", kelasSiswa);
                    data.put("nama", namaSiswa);
                    data.put("nisn", nisn);

                    data.put("jenisKey", jenisKey);
                    data.put("jenisSoal", jenisSoalDipilih);
                    data.put("levelKey", levelKey);
                    data.put("mode", jenisKey.toUpperCase(Locale.US) + "_" + levelKey);

                    data.put("nilai", nilai);
                    data.put("benar", benar);
                    data.put("salah", salah);
                    data.put("totalSoal", totalSoal);
                    data.put("kkmQuiz", kkmQuiz);
                    data.put("benarMinimal", benarMinimal);
                    data.put("lulusLevel", lulusLevel);
                    data.put("status", getPredikat(nilai));

                    data.put("mudahBenar", mudahBenar);
                    data.put("mudahTotal", mudahTotal);
                    data.put("sedangBenar", sedangBenar);
                    data.put("sedangTotal", sedangTotal);
                    data.put("sulitBenar", sulitBenar);
                    data.put("sulitTotal", sulitTotal);

                    data.put("mudahLulus", mudahLulus);
                    data.put("sedangLulus", sedangLulus);
                    data.put("sulitLulus", sulitLulus);
                    data.put("waktuSelesai", waktuSelesai);
                    data.put("waktu", Timestamp.now());

                    db.collection("hasil_quiz").add(data);
                });
    }

    private String getPredikat(int skor) {
        if (skor >= 90) return "Istimewa";
        if (skor >= 80) return "Sangat Baik";
        if (skor >= 70) return "Baik";
        if (skor >= 60) return "Cukup";
        return "Perlu Latihan";
    }

    private void setupActions() {
        btnMenu.setOnClickListener(v -> {
            Intent intent = new Intent(HalamanHasilQuiz.this, HalamanQuizIntro.class);
            intent.putExtra("NAMA", nama);
            intent.putExtra("NISN", nisn);
            intent.putExtra("KELAS", kelas);
            intent.putExtra("UNLOCK_LULUS", lulusLevel);
            intent.putExtra("UNLOCK_JENIS_KEY", jenisKey);
            intent.putExtra("UNLOCK_LEVEL_KEY", levelKey);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
            finish();
        });

        btnUlangi.setOnClickListener(v -> {
            Intent intent = new Intent(HalamanHasilQuiz.this, HalamanQuiz.class);
            intent.putExtra("NAMA", nama);
            intent.putExtra("NISN", nisn);
            intent.putExtra("KELAS", kelas);
            intent.putExtra("JENIS_KEY", jenisKey);
            intent.putExtra("JENIS_SOAL", jenisSoalDipilih);
            intent.putExtra("LEVEL_KEY", levelKey);
            startActivity(intent);
            finish();
        });
    }

    private String safe(String value) {
        return value == null ? "" : value.trim();
    }
}
