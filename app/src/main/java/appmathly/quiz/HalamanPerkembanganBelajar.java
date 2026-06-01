package appmathly.quiz;

import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class HalamanPerkembanganBelajar extends AppCompatActivity {

    private LinearLayout tableWrapper;
    private TextView tvTotal;
    private TextView tvKkmInfo;

    // "guru"  = lihat semua siswa (quiz terbaru per siswa)
    // "siswa" = lihat riwayat diri sendiri berdasarkan NISN
    private String mode      = "siswa";
    private String nisnSiswa = "";

    private static final String BIRU_TUA  = "#1A3A6B";
    private static final String BIRU_MUDA = "#D6E8FB";
    private static final String PUTIH     = "#FFFFFF";
    private static final String NAIK      = "#F5A623";
    private static final String TURUN     = "#E53935";
    private static final String TETAP     = "#F5A623";

    private static final int KKM_MATEMATIKA = 71;

    private static class BarisSiswa {
        String    nama;
        String    nisn;
        int       nilai;
        String    tanggal;
        boolean   mudah, sedang, sulit;
        Timestamp waktu;

        BarisSiswa(String nama, String nisn, int nilai, String tanggal,
                   boolean mudah, boolean sedang, boolean sulit,
                   Timestamp waktu) {
            this.nama    = nama;
            this.nisn    = nisn;
            this.nilai   = nilai;
            this.tanggal = tanggal;
            this.mudah   = mudah;
            this.sedang  = sedang;
            this.sulit   = sulit;
            this.waktu   = waktu;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getSupportActionBar() != null) getSupportActionBar().hide();

        mode      = getIntent().getStringExtra("MODE") != null
                ? getIntent().getStringExtra("MODE") : "siswa";
        nisnSiswa = getIntent().getStringExtra("NISN") != null
                ? getIntent().getStringExtra("NISN") : "";

        buatUI();
        muatDariFirestore();
    }

    // ----------------------------------------------------------------
    // Bangun UI
    // ----------------------------------------------------------------
    private void buatUI() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#E8F3FC"));

        CardView card = new CardView(this);
        card.setRadius(24f);
        card.setCardElevation(6f);
        card.setCardBackgroundColor(Color.WHITE);
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        cp.setMargins(24, 8, 24, 16);
        card.setLayoutParams(cp);

        LinearLayout cardInner = new LinearLayout(this);
        cardInner.setOrientation(LinearLayout.VERTICAL);
        cardInner.setPadding(0, 0, 0, 16);

        // Header card biru
        LinearLayout cardHeader = new LinearLayout(this);
        cardHeader.setBackgroundColor(Color.parseColor(BIRU_TUA));
        cardHeader.setPadding(24, 20, 24, 20);
        cardHeader.setGravity(Gravity.CENTER_VERTICAL);
        TextView tvHeaderLabel = new TextView(this);
        tvHeaderLabel.setText("📝  Daftar Nilai");
        tvHeaderLabel.setTextSize(18f);
        tvHeaderLabel.setTextColor(Color.WHITE);
        tvHeaderLabel.setTypeface(null, Typeface.BOLD);
        cardHeader.addView(tvHeaderLabel);
        cardInner.addView(cardHeader);

        // Tabel wrapper
        tableWrapper = new LinearLayout(this);
        tableWrapper.setOrientation(LinearLayout.VERTICAL);
        TextView tvLoading = new TextView(this);
        tvLoading.setText("Memuat data...");
        tvLoading.setTextSize(14f);
        tvLoading.setTextColor(Color.parseColor("#1565C0"));
        tvLoading.setPadding(24, 24, 24, 24);
        tableWrapper.addView(tvLoading);

        ScrollView sv = new ScrollView(this);
        sv.addView(tableWrapper);
        cardInner.addView(sv);

        tvTotal = new TextView(this);
        tvTotal.setTextSize(12f);
        tvTotal.setTextColor(Color.parseColor("#1565C0"));
        tvTotal.setGravity(Gravity.CENTER);
        tvTotal.setPadding(0, 12, 0, 4);
        cardInner.addView(tvTotal);

        tvKkmInfo = new TextView(this);
        tvKkmInfo.setText("Keterangan: Minimal KKM yang dianggap lulus atau nilai batas minimal kelulusan mata pelajaran matematika adalah " + KKM_MATEMATIKA + ".");
        tvKkmInfo.setTextSize(12f);
        tvKkmInfo.setTextColor(Color.parseColor("#1A3A6B"));
        tvKkmInfo.setTypeface(null, Typeface.BOLD);
        tvKkmInfo.setGravity(Gravity.CENTER);
        tvKkmInfo.setLineSpacing(2f, 1.1f);
        tvKkmInfo.setPadding(24, 4, 24, 10);
        cardInner.addView(tvKkmInfo);

        cardInner.addView(buatLegenda());
        card.addView(cardInner);
        root.addView(card);

        // Tombol Kembali
        CardView btnCard = new CardView(this);
        btnCard.setRadius(50f);
        btnCard.setCardElevation(4f);
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        bp.setMargins(24, 8, 24, 32);
        btnCard.setLayoutParams(bp);
        TextView btnKembali = new TextView(this);
        btnKembali.setText("← Kembali");
        btnKembali.setTextSize(16f);
        btnKembali.setTextColor(Color.WHITE);
        btnKembali.setTypeface(null, Typeface.BOLD);
        btnKembali.setGravity(Gravity.CENTER);
        btnKembali.setBackgroundColor(Color.parseColor(BIRU_TUA));
        btnKembali.setPadding(0, 28, 0, 28);
        btnCard.addView(btnKembali);
        root.addView(btnCard);
        btnKembali.setOnClickListener(v -> finish());

        ScrollView rootScroll = new ScrollView(this);
        rootScroll.addView(root);
        setContentView(rootScroll);
    }

    // ----------------------------------------------------------------
    // Muat dari Firestore — collection "hasil_quiz"
    // ----------------------------------------------------------------
    private void muatDariFirestore() {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        Query query;

        if (mode.equals("siswa") && !nisnSiswa.isEmpty()) {
            // Filter per nisn saja — sorting dilakukan di Java, tidak perlu index
            query = db.collection("hasil_quiz")
                    .whereEqualTo("nisn", nisnSiswa);
        } else {
            // Guru: ambil semua dokumen
            query = db.collection("hasil_quiz");
        }

        query.get().addOnSuccessListener(snapshots -> {
            List<BarisSiswa> list = new ArrayList<>();

            if (mode.equals("guru")) {
                // Ambil 1 entri terbaru per nisn, sort di Java
                List<String> nisnSudah = new ArrayList<>();
                // Kumpulkan semua dulu
                List<BarisSiswa> semua = new ArrayList<>();
                for (QueryDocumentSnapshot doc : snapshots) {
                    BarisSiswa b = parseDoc(doc);
                    if (b != null) semua.add(b);
                }
                // Urutkan waktu terbaru dulu
                semua.sort((a, b) -> {
                    if (a.waktu == null && b.waktu == null) return 0;
                    if (a.waktu == null) return 1;
                    if (b.waktu == null) return -1;
                    return b.waktu.compareTo(a.waktu);
                });
                // Ambil 1 terbaru per nisn
                for (QueryDocumentSnapshot doc : snapshots) {
                    String nisn = doc.getString("nisn");
                    if (nisn == null || nisnSudah.contains(nisn)) continue;
                    nisnSudah.add(nisn);
                }
                for (BarisSiswa b : semua) {
                    if (b.nisn != null && !b.nisn.isEmpty()) {
                        boolean sudahAda = false;
                        for (BarisSiswa x : list) {
                            if (x.nisn != null && x.nisn.equals(b.nisn)) { sudahAda = true; break; }
                        }
                        if (!sudahAda) list.add(b);
                    }
                }
                // Urutkan nilai tertinggi di atas
                list.sort((a, b) -> b.nilai - a.nilai);
                tampilkanTabelGuru(list);
            } else {
                // Siswa: sort waktu terbaru di Java
                for (QueryDocumentSnapshot doc : snapshots) {
                    BarisSiswa b = parseDoc(doc);
                    if (b != null) list.add(b);
                }
                list.sort((a, b) -> {
                    if (a.waktu == null && b.waktu == null) return 0;
                    if (a.waktu == null) return 1;
                    if (b.waktu == null) return -1;
                    return b.waktu.compareTo(a.waktu);
                });
                tampilkanTabelSiswa(list);
            }
        }).addOnFailureListener(e -> tampilkanError(e.getMessage()));
    }

    // ----------------------------------------------------------------
    // Parse dokumen Firestore → BarisSiswa
    // Field sesuai struktur asli: kelas, nama, nilai, nisn, status, totalSoal, waktu
    // + tambahan: mudahLulus, sedangLulus, sulitLulus (dari HasilQuiz baru)
    // ----------------------------------------------------------------
    private BarisSiswa parseDoc(QueryDocumentSnapshot doc) {
        try {
            String    nama   = doc.getString("nama");
            Long      nilaiL = doc.getLong("nilai");
            Timestamp waktu  = doc.getTimestamp("waktu");

            if (nama == null || nilaiL == null) return null;

            // Format tanggal dari Timestamp
            String tanggal = "-";
            if (waktu != null) {
                tanggal = new SimpleDateFormat("d/M/yy", Locale.getDefault())
                        .format(waktu.toDate());
            }

            // Field level — bisa null kalau data lama (sebelum update)
            Boolean mudah  = doc.getBoolean("mudahLulus");
            Boolean sedang = doc.getBoolean("sedangLulus");
            Boolean sulit  = doc.getBoolean("sulitLulus");

            String nisnDoc = doc.getString("nisn");
            return new BarisSiswa(
                    nama,
                    nisnDoc != null ? nisnDoc : "",
                    nilaiL.intValue(),
                    tanggal,
                    mudah  != null && mudah,
                    sedang != null && sedang,
                    sulit  != null && sulit,
                    waktu
            );
        } catch (Exception e) {
            return null;
        }
    }

    // ----------------------------------------------------------------
    // Render tabel GURU
    // ----------------------------------------------------------------
    private void tampilkanTabelGuru(List<BarisSiswa> list) {
        tableWrapper.removeAllViews();
        tableWrapper.addView(buatHeaderTabel());
        for (int i = 0; i < list.size(); i++) {
            tableWrapper.addView(buatBaris(i + 1, list.get(i), "—", TETAP, i % 2 == 1));
        }
        tvTotal.setText("... " + list.size() + " siswa total");
    }

    // ----------------------------------------------------------------
    // Render tabel SISWA (dengan status naik/turun)
    // ----------------------------------------------------------------
    private void tampilkanTabelSiswa(List<BarisSiswa> list) {
        tableWrapper.removeAllViews();
        tableWrapper.addView(buatHeaderTabel());
        for (int i = 0; i < list.size(); i++) {
            BarisSiswa curr = list.get(i);
            BarisSiswa prev = (i + 1 < list.size()) ? list.get(i + 1) : null;

            String simbol, warna;
            if (prev == null)                   { simbol = "—"; warna = TETAP; }
            else if (curr.nilai > prev.nilai)   { simbol = "↑"; warna = NAIK; }
            else if (curr.nilai < prev.nilai)   { simbol = "↓"; warna = TURUN; }
            else                                { simbol = "—"; warna = TETAP; }

            tableWrapper.addView(buatBaris(i + 1, curr, simbol, warna, i % 2 == 1));
        }
        tvTotal.setText(list.size() + " riwayat quiz");
    }

    // ----------------------------------------------------------------
    // Komponen tabel
    // ----------------------------------------------------------------
    private LinearLayout buatHeaderTabel() {
        LinearLayout row = new LinearLayout(this);
        row.setBackgroundColor(Color.parseColor(BIRU_TUA));
        row.setPadding(4, 10, 4, 10);
        String[] kol   = {"No", "Nama", "Tgl", "Nilai", "Mudah", "Sedang", "Sulit", "Status"};
        int[]    bobot = { 1,    3,      2,     2,       2,       2,        2,       2};
        for (int i = 0; i < kol.length; i++) {
            row.addView(sel(kol[i], bobot[i], PUTIH, true));
        }
        return row;
    }

    private LinearLayout buatBaris(int no, BarisSiswa h, String simbol, String warna, boolean genapBiru) {
        LinearLayout row = new LinearLayout(this);
        row.setBackgroundColor(genapBiru ? Color.parseColor(BIRU_MUDA) : Color.parseColor(PUTIH));
        row.setPadding(4, 10, 4, 10);
        row.addView(sel(String.valueOf(no),      1, "#333333", false));
        row.addView(sel(h.nama,                  3, "#333333", false));
        row.addView(sel(h.tanggal,               2, "#333333", false));
        row.addView(sel(String.valueOf(h.nilai), 2, "#333333", true));
        row.addView(sel(h.mudah  ? "✓" : "-",   2, "#333333", false));
        row.addView(sel(h.sedang ? "✓" : "-",   2, "#333333", false));
        row.addView(sel(h.sulit  ? "✓" : "-",   2, "#333333", false));
        row.addView(sel(simbol,                  2, warna,     true));
        return row;
    }

    private TextView sel(String teks, int bobot, String warna, boolean bold) {
        TextView tv = new TextView(this);
        tv.setText(teks);
        tv.setTextSize(12f);
        tv.setTextColor(Color.parseColor(warna));
        tv.setGravity(Gravity.CENTER);
        if (bold) tv.setTypeface(null, Typeface.BOLD);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, bobot);
        p.setMargins(2, 0, 2, 0);
        tv.setLayoutParams(p);
        return tv;
    }

    private LinearLayout buatLegenda() {
        LinearLayout row = new LinearLayout(this);
        row.setPadding(24, 8, 24, 8);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.addView(legendaItem("↑ Meningkat", NAIK));
        row.addView(spasi(16));
        row.addView(legendaItem("— Tetap", TETAP));
        row.addView(spasi(16));
        row.addView(legendaItem("↓ Menurun", TURUN));
        return row;
    }

    private TextView legendaItem(String teks, String warna) {
        TextView tv = new TextView(this);
        tv.setText(teks);
        tv.setTextSize(12f);
        tv.setTextColor(Color.parseColor(warna));
        tv.setTypeface(null, Typeface.BOLD);
        return tv;
    }

    private android.view.View spasi(int dp) {
        android.view.View v = new android.view.View(this);
        v.setLayoutParams(new LinearLayout.LayoutParams(dp, 1));
        return v;
    }

    private void tampilkanError(String pesan) {
        tableWrapper.removeAllViews();
        TextView tv = new TextView(this);
        tv.setText("Gagal memuat data: " + pesan);
        tv.setTextSize(14f);
        tv.setTextColor(Color.parseColor("#C62828"));
        tv.setPadding(24, 24, 24, 24);
        tableWrapper.addView(tv);
    }
}
