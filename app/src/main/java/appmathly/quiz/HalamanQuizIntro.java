package appmathly.quiz;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatButton;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.Locale;
import java.util.Map;

public class HalamanQuizIntro extends AppCompatActivity {

    private static final int KKM_QUIZ = 71;
    private static final String PREF_UNLOCK_QUIZ = "unlock_quiz_level";

    private String nisn, kelas, nama;

    private TextView tvInfoUnlock;
    private AppCompatButton btnPerkalianMudah, btnPerkalianSedang, btnPerkalianSulit;
    private AppCompatButton btnPembagianMudah, btnPembagianSedang, btnPembagianSulit;
    private AppCompatButton btnKembaliMenu;

    private boolean perkalianSedangTerbuka = false;
    private boolean perkalianSulitTerbuka = false;
    private boolean pembagianMudahTerbuka = false;
    private boolean pembagianSedangTerbuka = false;
    private boolean pembagianSulitTerbuka = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_halaman_quiz_intro);

        ambilIntent();
        bindViews();
        setupActions();
        tampilkanStatusAwal();

        // Baca data lokal dulu supaya level langsung terbuka setelah siswa lulus quiz.
        // Firebase tetap dibaca setelahnya untuk sinkron riwayat nilai.
        muatStatusLevelDariLocal();
        terapkanUnlockDariIntent(getIntent());
        muatStatusLevelDariFirestore();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        ambilIntent();
        muatStatusLevelDariLocal();
        terapkanUnlockDariIntent(intent);
        muatStatusLevelDariFirestore();
    }

    @Override
    protected void onResume() {
        super.onResume();
        muatStatusLevelDariLocal();
        terapkanUnlockDariIntent(getIntent());
        muatStatusLevelDariFirestore();
    }

    private void ambilIntent() {
        nisn = getIntent().getStringExtra("NISN");
        kelas = getIntent().getStringExtra("KELAS");
        nama = getIntent().getStringExtra("NAMA");

        if (nisn == null) nisn = "";
        if (kelas == null) kelas = "";
        if (nama == null) nama = "";
    }

    private void bindViews() {
        tvInfoUnlock = findViewById(R.id.tvInfoUnlock);

        btnPerkalianMudah = findViewById(R.id.btnPerkalianMudah);
        btnPerkalianSedang = findViewById(R.id.btnPerkalianSedang);
        btnPerkalianSulit = findViewById(R.id.btnPerkalianSulit);

        btnPembagianMudah = findViewById(R.id.btnPembagianMudah);
        btnPembagianSedang = findViewById(R.id.btnPembagianSedang);
        btnPembagianSulit = findViewById(R.id.btnPembagianSulit);

        btnKembaliMenu = findViewById(R.id.btnKembaliMenu);
    }

    private void setupActions() {
        btnPerkalianMudah.setOnClickListener(v -> mulaiQuiz("perkalian", "Perkalian Pecahan", "MUDAH", true));
        btnPerkalianSedang.setOnClickListener(v -> mulaiQuiz("perkalian", "Perkalian Pecahan", "SEDANG", perkalianSedangTerbuka));
        btnPerkalianSulit.setOnClickListener(v -> mulaiQuiz("perkalian", "Perkalian Pecahan", "SULIT", perkalianSulitTerbuka));

        btnPembagianMudah.setOnClickListener(v -> mulaiQuiz("pembagian", "Pembagian Pecahan", "MUDAH", pembagianMudahTerbuka));
        btnPembagianSedang.setOnClickListener(v -> mulaiQuiz("pembagian", "Pembagian Pecahan", "SEDANG", pembagianSedangTerbuka));
        btnPembagianSulit.setOnClickListener(v -> mulaiQuiz("pembagian", "Pembagian Pecahan", "SULIT", pembagianSulitTerbuka));

        btnKembaliMenu.setOnClickListener(v -> finish());
    }

    private void tampilkanStatusAwal() {
        setButtonStatus(btnPerkalianMudah, true, "Perkalian · Mudah\n10 soal");
        setButtonStatus(btnPerkalianSedang, false, "Perkalian · Sedang 🔒\n10 soal");
        setButtonStatus(btnPerkalianSulit, false, "Perkalian · Sulit 🔒\n5 soal");

        setButtonStatus(btnPembagianMudah, false, "Pembagian · Mudah 🔒\n10 soal");
        setButtonStatus(btnPembagianSedang, false, "Pembagian · Sedang 🔒\n10 soal");
        setButtonStatus(btnPembagianSulit, false, "Pembagian · Sulit 🔒\n5 soal");

        if (tvInfoUnlock != null) {
            tvInfoUnlock.setText(buildInfoUnlockText());
        }
    }

    private void muatStatusLevelDariLocal() {
        // Jangan reset hanya karena ada NISN.
        // Kalau siswa baru selesai Perkalian Mudah dan nilainya 80,
        // status lokal harus langsung membuka Perkalian Sedang sambil menunggu Firebase.
        hitungStatusUnlockDariLocal();
        refreshTampilanTombol();
    }

    private void resetStatusUnlock() {
        perkalianSedangTerbuka = false;
        perkalianSulitTerbuka = false;
        pembagianMudahTerbuka = false;
        pembagianSedangTerbuka = false;
        pembagianSulitTerbuka = false;
    }

    private void hitungStatusUnlockDariLocal() {
        boolean lulusPerkalianMudah = sudahLulusLocal("perkalian", "MUDAH");
        boolean lulusPerkalianSedang = sudahLulusLocal("perkalian", "SEDANG");
        boolean lulusPerkalianSulit = sudahLulusLocal("perkalian", "SULIT");
        boolean lulusPembagianMudah = sudahLulusLocal("pembagian", "MUDAH");
        boolean lulusPembagianSedang = sudahLulusLocal("pembagian", "SEDANG");

        resetStatusUnlock();

        perkalianSedangTerbuka = lulusPerkalianMudah;
        perkalianSulitTerbuka = lulusPerkalianSedang;

        // Pembagian dikunci dulu karena pembagian pecahan tetap membutuhkan konsep perkalian pecahan.
        pembagianMudahTerbuka = lulusPerkalianMudah;
        pembagianSedangTerbuka = lulusPembagianMudah && lulusPerkalianSedang;
        pembagianSulitTerbuka = lulusPembagianSedang && lulusPerkalianSulit;
    }

    private void terapkanStatusGabungan(boolean lulusPerkalianMudahFirebase,
                                        boolean lulusPerkalianSedangFirebase,
                                        boolean lulusPerkalianSulitFirebase,
                                        boolean lulusPembagianMudahFirebase,
                                        boolean lulusPembagianSedangFirebase) {

        boolean lulusPerkalianMudah = lulusPerkalianMudahFirebase || sudahLulusLocal("perkalian", "MUDAH");
        boolean lulusPerkalianSedang = lulusPerkalianSedangFirebase || sudahLulusLocal("perkalian", "SEDANG");
        boolean lulusPerkalianSulit = lulusPerkalianSulitFirebase || sudahLulusLocal("perkalian", "SULIT");
        boolean lulusPembagianMudah = lulusPembagianMudahFirebase || sudahLulusLocal("pembagian", "MUDAH");
        boolean lulusPembagianSedang = lulusPembagianSedangFirebase || sudahLulusLocal("pembagian", "SEDANG");

        resetStatusUnlock();

        perkalianSedangTerbuka = lulusPerkalianMudah;
        perkalianSulitTerbuka = lulusPerkalianSedang;
        pembagianMudahTerbuka = lulusPerkalianMudah;
        pembagianSedangTerbuka = lulusPembagianMudah && lulusPerkalianSedang;
        pembagianSulitTerbuka = lulusPembagianSedang && lulusPerkalianSulit;
    }

    private boolean sudahLulusLocal(String jenisKey, String levelKey) {
        SharedPreferences prefs = getSharedPreferences(PREF_UNLOCK_QUIZ, MODE_PRIVATE);

        if (nisn != null && !nisn.trim().isEmpty()) {
            return prefs.getBoolean(getLocalUnlockKey(jenisKey, levelKey), false);
        }

        return prefs.getBoolean(getGlobalUnlockKey(jenisKey, levelKey), false);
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

    private void muatStatusLevelDariFirestore() {
        if (nisn == null || nisn.trim().isEmpty()) {
            refreshTampilanTombol();
            return;
        }

        FirebaseFirestore.getInstance()
                .collection("hasil_quiz")
                .whereEqualTo("nisn", nisn.trim())
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    boolean lulusPerkalianMudah = false;
                    boolean lulusPerkalianSedang = false;
                    boolean lulusPerkalianSulit = false;
                    boolean lulusPembagianMudah = false;
                    boolean lulusPembagianSedang = false;

                    for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                        Map<String, Object> data = doc.getData();
                        String jenisKey = ambilJenisKey(data);
                        String levelKey = ambilLevelKey(data);
                        boolean lulus = ambilStatusLulus(data);

                        if (!lulus) continue;

                        simpanLulusLocal(jenisKey, levelKey);

                        if ("perkalian".equals(jenisKey) && "MUDAH".equals(levelKey)) {
                            lulusPerkalianMudah = true;
                        } else if ("perkalian".equals(jenisKey) && "SEDANG".equals(levelKey)) {
                            lulusPerkalianSedang = true;
                        } else if ("perkalian".equals(jenisKey) && "SULIT".equals(levelKey)) {
                            lulusPerkalianSulit = true;
                        } else if ("pembagian".equals(jenisKey) && "MUDAH".equals(levelKey)) {
                            lulusPembagianMudah = true;
                        } else if ("pembagian".equals(jenisKey) && "SEDANG".equals(levelKey)) {
                            lulusPembagianSedang = true;
                        }
                    }

                    // Gabungkan Firebase + lokal agar setelah quiz selesai level langsung terbuka.
                    // Kalau Firebase terlambat menyimpan, data lokal tidak dipaksa hilang.
                    terapkanStatusGabungan(
                            lulusPerkalianMudah,
                            lulusPerkalianSedang,
                            lulusPerkalianSulit,
                            lulusPembagianMudah,
                            lulusPembagianSedang
                    );

                    refreshTampilanTombol();
                })
                .addOnFailureListener(e -> {
                    // Kalau Firebase gagal dibaca, tetap pakai lokal agar siswa tidak kehilangan progres.
                    muatStatusLevelDariLocal();
                    Toast.makeText(this, "Status level dari web belum terbaca. Aplikasi memakai data sementara di perangkat.", Toast.LENGTH_SHORT).show();
                });
    }

    private void terapkanUnlockDariIntent(Intent intent) {
        if (intent == null) return;

        boolean lulus = intent.getBooleanExtra("UNLOCK_LULUS", false)
                || intent.getBooleanExtra("LULUS_LEVEL", false);
        if (!lulus) return;

        String jenisKey = safeIntentString(intent.getStringExtra("UNLOCK_JENIS_KEY")).toLowerCase(Locale.US);
        if (jenisKey.isEmpty()) {
            jenisKey = safeIntentString(intent.getStringExtra("JENIS_KEY")).toLowerCase(Locale.US);
        }

        String levelKey = safeIntentString(intent.getStringExtra("UNLOCK_LEVEL_KEY")).toUpperCase(Locale.US);
        if (levelKey.isEmpty()) {
            levelKey = safeIntentString(intent.getStringExtra("LEVEL_KEY")).toUpperCase(Locale.US);
        }

        simpanLulusLocal(jenisKey, levelKey);
        hitungStatusUnlockDariLocal();
        refreshTampilanTombol();
    }

    private void refreshTampilanTombol() {
        setButtonStatus(btnPerkalianMudah, true, "Perkalian · Mudah\n10 soal");
        setButtonStatus(btnPerkalianSedang, perkalianSedangTerbuka,
                perkalianSedangTerbuka ? "Perkalian · Sedang\n10 soal" : "Perkalian · Sedang 🔒\n10 soal");
        setButtonStatus(btnPerkalianSulit, perkalianSulitTerbuka,
                perkalianSulitTerbuka ? "Perkalian · Sulit\n5 soal" : "Perkalian · Sulit 🔒\n5 soal");

        setButtonStatus(btnPembagianMudah, pembagianMudahTerbuka,
                pembagianMudahTerbuka ? "Pembagian · Mudah\n10 soal" : "Pembagian · Mudah 🔒\n10 soal");
        setButtonStatus(btnPembagianSedang, pembagianSedangTerbuka,
                pembagianSedangTerbuka ? "Pembagian · Sedang\n10 soal" : "Pembagian · Sedang 🔒\n10 soal");
        setButtonStatus(btnPembagianSulit, pembagianSulitTerbuka,
                pembagianSulitTerbuka ? "Pembagian · Sulit\n5 soal" : "Pembagian · Sulit 🔒\n5 soal");

        if (tvInfoUnlock != null) {
            tvInfoUnlock.setText(buildInfoUnlockText());
        }
    }

    private CharSequence buildInfoUnlockText() {
        SpannableStringBuilder sb = new SpannableStringBuilder();

        appendStyled(sb, "Panduan Quiz Mathly\n", "#0B4F9C", true);
        appendStyled(sb, "Untuk membuka level berikutnya, kamu harus\n", "#174A7C", false);
        appendStyled(sb, "mencapai KKM " + KKM_QUIZ + ". Target kelulusannya seperti ini:\n", "#174A7C", false);
        appendStyled(sb, "• 10 soal: minimal benar 8.\n", "#174A7C", false);
        appendStyled(sb, "• 5 soal: minimal benar 4.\n\n", "#174A7C", false);

        appendStyled(sb, "Tingkat bantuan saat mengerjakan:\n", "#0B4F9C", true);
        appendStyled(sb, "Mudah", "#2E7D32", true);
        appendStyled(sb, " : ada pembahasan lengkap.\n", "#174A7C", false);
        appendStyled(sb, "Sedang", "#EF6C00", true);
        appendStyled(sb, " : hanya ada petunjuk singkat.\n", "#174A7C", false);
        appendStyled(sb, "Sulit", "#C62828", true);
        appendStyled(sb, " : tanpa petunjuk.\n\n", "#174A7C", false);

        appendStyled(sb, "Alur membuka level:\n", "#0B4F9C", true);
        appendStyled(sb, "1. Perkalian Sedang terbuka setelah Perkalian Mudah lulus.\n", "#174A7C", false);
        appendStyled(sb, "2. Perkalian Sulit terbuka setelah Perkalian Sedang lulus.\n", "#174A7C", false);
        appendStyled(sb, "3. Pembagian Mudah terbuka setelah Perkalian Mudah lulus.\n", "#174A7C", false);
        appendStyled(sb, "4. Pembagian Sedang terbuka setelah Pembagian Mudah dan Perkalian Sedang lulus.\n", "#174A7C", false);
        appendStyled(sb, "5. Pembagian Sulit terbuka setelah Pembagian Sedang dan Perkalian Sulit lulus.", "#174A7C", false);

        return sb;
    }

    private void appendStyled(SpannableStringBuilder sb, String text, String colorHex, boolean bold) {
        int start = sb.length();
        sb.append(text);
        int end = sb.length();

        sb.setSpan(
                new ForegroundColorSpan(Color.parseColor(colorHex)),
                start,
                end,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        );

        if (bold) {
            sb.setSpan(
                    new StyleSpan(Typeface.BOLD),
                    start,
                    end,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            );
        }
    }

    private void setButtonStatus(AppCompatButton button, boolean terbuka, String text) {
        if (button == null) return;
        button.setText(text);
        button.setEnabled(true); // tetap bisa diklik agar siswa mendapat pesan alasan terkunci
        button.setAlpha(terbuka ? 1.0f : 0.55f);
        button.setTextColor(Color.WHITE);
        terapkanWarnaLevel(button, text);
    }

    private void terapkanWarnaLevel(AppCompatButton button, String text) {
        if (button == null || text == null) return;

        String teks = text.toLowerCase(Locale.US);
        if (teks.contains("mudah")) {
            button.setBackgroundResource(R.drawable.bg_intro_button_mudah);
        } else if (teks.contains("sedang")) {
            button.setBackgroundResource(R.drawable.bg_intro_button_sedang);
        } else if (teks.contains("sulit")) {
            button.setBackgroundResource(R.drawable.bg_intro_button_sulit);
        } else {
            button.setBackgroundResource(R.drawable.bg_intro_button_quiz);
        }
    }

    private void mulaiQuiz(String jenisKey, String jenisSoal, String levelKey, boolean bolehDibuka) {
        if (!bolehDibuka) {
            Toast.makeText(this, "Level masih terkunci. " + getPesanSyaratTerkunci(jenisKey, levelKey), Toast.LENGTH_LONG).show();
            return;
        }

        Intent intent = new Intent(HalamanQuizIntro.this, HalamanQuiz.class);
        intent.putExtra("NISN", nisn);
        intent.putExtra("KELAS", kelas);
        intent.putExtra("NAMA", nama);
        intent.putExtra("MODE", jenisKey.toUpperCase(Locale.US) + "_" + levelKey);
        intent.putExtra("JENIS_KEY", jenisKey);
        intent.putExtra("JENIS_SOAL", jenisSoal);
        intent.putExtra("LEVEL_KEY", levelKey);
        startActivity(intent);
    }

    private String getPesanSyaratTerkunci(String jenisKey, String levelKey) {
        String syaratMinimal = formatSyaratMinimal(levelKey);

        if ("pembagian".equals(jenisKey)) {
            if ("MUDAH".equals(levelKey)) {
                return "Selesaikan Perkalian Mudah dulu " + syaratMinimal + ".";
            }
            if ("SEDANG".equals(levelKey)) {
                return "Selesaikan Pembagian Mudah dan Perkalian Sedang dulu " + syaratMinimal + ".";
            }
            return "Selesaikan Pembagian Sedang dan Perkalian Sulit dulu " + syaratMinimal + ".";
        }

        if ("SEDANG".equals(levelKey)) {
            return "Selesaikan Perkalian Mudah dulu " + syaratMinimal + ".";
        }

        return "Selesaikan Perkalian Sedang dulu " + syaratMinimal + ".";
    }

    private String formatSyaratMinimal(String levelKey) {
        if ("SULIT".equals(levelKey)) {
            return "dengan KKM " + KKM_QUIZ + " atau minimal benar 4 dari 5 soal";
        }
        return "dengan KKM " + KKM_QUIZ + " atau minimal benar 8 dari 10 soal";
    }

    private String safeIntentString(String value) {
        return value == null ? "" : value.trim();
    }

    private String ambilJenisKey(Map<String, Object> data) {
        String jenisKey = getString(data, "jenisKey").toLowerCase(Locale.US);
        if (jenisKey.equals("perkalian") || jenisKey.equals("pembagian")) return jenisKey;

        String jenis = getString(data, "jenis").toLowerCase(Locale.US);
        if (jenis.equals("perkalian") || jenis.equals("pembagian")) return jenis;

        String jenisSoal = getString(data, "jenisSoal").toLowerCase(Locale.US);
        if (jenisSoal.contains("pembagian")) return "pembagian";
        if (jenisSoal.contains("perkalian")) return "perkalian";

        String mode = getString(data, "mode").toLowerCase(Locale.US);
        if (mode.contains("pembagian")) return "pembagian";
        if (mode.contains("perkalian")) return "perkalian";

        return "";
    }

    private String ambilLevelKey(Map<String, Object> data) {
        String levelKey = getString(data, "levelKey").toUpperCase(Locale.US);
        if (levelKey.equals("MUDAH") || levelKey.equals("SEDANG") || levelKey.equals("SULIT")) return levelKey;

        String level = getString(data, "level").toUpperCase(Locale.US);
        if (level.equals("MUDAH") || level.equals("SEDANG") || level.equals("SULIT")) return level;

        String mode = getString(data, "mode").toUpperCase(Locale.US);
        if (mode.contains("MUDAH")) return "MUDAH";
        if (mode.contains("SEDANG")) return "SEDANG";
        if (mode.contains("SULIT")) return "SULIT";

        return "";
    }

    private boolean ambilStatusLulus(Map<String, Object> data) {
        Object lulusObj = data.get("lulusLevel");
        if (lulusObj == null) lulusObj = data.get("lulus");
        if (lulusObj instanceof Boolean) return (Boolean) lulusObj;

        int nilai = parseInt(data.get("nilai"), -1);
        if (nilai < 0) nilai = parseInt(data.get("skor"), -1);
        if (nilai >= 0) return nilai >= KKM_QUIZ;

        int benar = parseInt(data.get("benar"), -1);
        int total = parseInt(data.get("totalSoal"), -1);
        if (total < 0) total = parseInt(data.get("total_soal"), -1);
        if (benar >= 0 && total > 0) {
            int benarMinimal = (int) Math.ceil((KKM_QUIZ / 100.0) * total);
            return benar >= benarMinimal;
        }

        return false;
    }

    private String getString(Map<String, Object> data, String key) {
        if (data == null || key == null) return "";
        Object value = data.get(key);
        return value == null ? "" : String.valueOf(value).trim();
    }

    private int parseInt(Object value, int fallback) {
        if (value == null) return fallback;
        try {
            if (value instanceof Number) return ((Number) value).intValue();
            return Integer.parseInt(String.valueOf(value).trim());
        } catch (Exception e) {
            return fallback;
        }
    }
}
