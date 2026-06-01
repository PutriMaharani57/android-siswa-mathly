package appmathly.quiz;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.MediaPlayer;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.view.View;
import android.view.Gravity;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.widget.ScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.widget.NestedScrollView;
import androidx.appcompat.widget.AppCompatButton;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

public class HalamanQuiz extends AppCompatActivity {

    private static final int KKM_QUIZ = 71;
    private static final String PREF_UNLOCK_QUIZ = "unlock_quiz_level";
    private static final int JUMLAH_SOAL_MUDAH = 10;
    private static final int JUMLAH_SOAL_SEDANG = 10;
    private static final int JUMLAH_SOAL_SULIT = 5;
    private static final int TOTAL_SOAL_FALLBACK = JUMLAH_SOAL_MUDAH;
    private static final int POIN_PER_SOAL = 2;
    private static final long TOTAL_TIME_MS = 30 * 60 * 1000L;
    private static final String TAG_RENDER_SOAL = "TAG_RENDER_SOAL";
    private static final String FIRESTORE_COLLECTION_SOAL = "soal_quiz";

    private static final float BG_VOLUME_NORMAL = 0.18f;
    private static final float BG_VOLUME_DUCKED = 0.07f;
    private static final float CORRECT_SOUND_VOLUME = 1.0f;
    private static final float WRONG_SOUND_VOLUME = 1.0f;

    private String nisn = "";
    private String kelas = "";
    private String nama = "";
    private String jenisKey = "perkalian";
    private String jenisSoalDipilih = "Perkalian Pecahan";
    private String selectedLevelKey = "MUDAH";

    private LinearLayout rootQuiz, panelTop, cardHint, cardQuestion;
    private LinearLayout cardOption1, cardOption2, cardOption3, cardOption4;

    private TextView tvProgress, tvPoinPerSoal, chipLevel, tvTimer;
    private TextView tvHintTitle, tvHintContent, tvJenisSoal;
    private TextView tvBenar, tvSalah, tvPoin;
    private TextView tvImagePlaceholder;

    private ImageView ivQuestionImage;
    private ProgressBar progressQuiz;
    private AppCompatButton btnPause, btnNext;

    private final List<QuizItem> allQuestionBank = new ArrayList<>();
    private final List<QuizItem> questionBank = new ArrayList<>();

    private int currentIndex = 0;
    private int benar = 0;
    private int salah = 0;
    private int poin = 0;

    private int mudahBenar = 0;
    private int sedangBenar = 0;
    private int sulitBenar = 0;

    private boolean answered = false;
    private boolean paused = false;
    private boolean quizSudahSelesai = false;

    private CountDownTimer countDownTimer;
    private long timeLeftMs = TOTAL_TIME_MS;

    private MediaPlayer bgMusic;
    private MediaPlayer correctAnswerSound;
    private MediaPlayer wrongAnswerSound;
    private boolean autoPausedBySystem = false;

    private LcgRandom lcg;
    private OptionHolder[] optionHolders;
    private QuizItem currentQuestion;

    private static final int[][] SOAL_PERKALIAN = {
            {1, 2, 2, 1},
            {1, 3, 3, 1},
            {2, 3, 3, 1},
            {1, 2, 4, 1},
            {3, 4, 2, 1},
            {2, 5, 5, 1},
            {3, 5, 5, 3},
            {1, 4, 3, 2},
            {2, 3, 3, 2},
            {1, 3, 2, 1},
            {1, 2, 1, 2},
            {3, 4, 2, 3},
            {2, 5, 5, 4},
            {1, 3, 2, 3},
            {1, 2, 3, 4},
            {2, 3, 1, 1},
            {3, 5, 2, 1},
            {4, 5, 1, 2},
            {1, 6, 3, 1},
            {3, 7, 2, 1},
            {2, 3, 1, 4},
            {1, 2, 5, 2},
            {3, 4, 3, 1},
            {2, 5, 3, 2},
            {1, 3, 3, 5},
            {2, 7, 7, 1},
            {3, 8, 4, 1},
            {4, 5, 5, 8},
            {3, 4, 1, 2},
            {1, 2, 7, 4},
            {2, 3, 2, 5},
            {1, 4, 2, 1},
            {3, 5, 4, 3},
            {2, 7, 3, 2},
            {1, 3, 4, 1},
            {3, 4, 2, 1},
            {2, 5, 3, 1},
            {1, 2, 5, 4},
            {2, 3, 3, 5},
            {3, 7, 7, 1},
            {1, 6, 2, 1},
            {2, 5, 5, 6},
            {3, 8, 4, 3},
            {1, 2, 3, 1},
            {2, 3, 1, 1},
            {1, 4, 3, 2},
            {3, 5, 2, 1},
            {2, 3, 5, 4},
            {1, 2, 7, 3},
            {3, 4, 2, 5}
    };

    private static final int[][] SOAL_PEMBAGIAN = {
            {1, 2, 2, 1},
            {2, 3, 2, 1},
            {3, 4, 2, 1},
            {1, 2, 1, 2},
            {2, 3, 1, 3},
            {3, 5, 3, 5},
            {1, 4, 1, 2},
            {3, 4, 3, 2},
            {2, 5, 4, 5},
            {1, 3, 2, 3},
            {1, 2, 4, 1},
            {3, 5, 2, 1},
            {2, 3, 3, 1},
            {1, 4, 3, 1},
            {3, 4, 4, 1},
            {2, 5, 1, 2},
            {3, 4, 1, 3},
            {1, 2, 3, 2},
            {2, 3, 3, 4},
            {3, 5, 2, 3},
            {1, 2, 5, 1},
            {2, 3, 6, 1},
            {3, 4, 3, 8},
            {1, 4, 1, 8},
            {2, 5, 1, 5},
            {3, 5, 1, 2},
            {2, 3, 1, 3},
            {3, 4, 1, 4},
            {1, 2, 1, 3},
            {2, 5, 2, 5},
            {3, 5, 3, 10},
            {1, 3, 1, 6},
            {1, 2, 1, 4},
            {3, 4, 1, 2},
            {2, 3, 1, 2},
            {1, 5, 1, 2},
            {3, 5, 1, 3},
            {1, 4, 1, 2},
            {2, 3, 2, 3},
            {1, 2, 1, 1},
            {3, 4, 3, 1},
            {2, 5, 2, 1},
            {1, 3, 2, 1},
            {1, 2, 3, 2},
            {2, 3, 3, 4},
            {3, 5, 5, 6},
            {1, 4, 1, 2},
            {2, 5, 1, 5},
            {3, 4, 1, 2},
            {1, 2, 3, 4}
    };

    private static final int[] NOMOR_PERKALIAN_DIPAKAI = {
            1, 2, 3, 4, 5, 8, 9, 11, 12, 14,
            15, 17, 18, 21, 22, 23, 24, 29, 30, 31,
            33, 34, 38, 39, 50
    };

    private static final int[] NOMOR_PEMBAGIAN_DIPAKAI = {
            1, 2, 3, 7, 8, 9, 11, 12, 13, 14,
            15, 16, 17, 18, 19, 20, 21, 22, 23, 26,
            29, 34, 35, 36, 37
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_halaman_quiz);

        ambilIntent();
        bindViews();
        hardHideLegacyImageArea();

        long seed = System.currentTimeMillis() & 0x7fffffffL;
        if (seed == 0) seed = 12345;
        lcg = new LcgRandom(seed);

        setupBasicTheme();
        buildQuestionBank();
        initBackgroundMusic();
        initCorrectAnswerSound();
        initWrongAnswerSound();

        if (questionBank.isEmpty()) {
            Toast.makeText(this, "Belum ada soal quiz yang berhasil dibuat.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        loadWebQuestionDataThenStartQuiz();

        btnPause.setOnClickListener(v -> togglePause());
        btnNext.setOnClickListener(v -> lanjutSoal());
    }

    private void ambilIntent() {
        Intent intent = getIntent();
        if (intent != null) {
            nisn = safe(intent.getStringExtra("NISN"));
            kelas = safe(intent.getStringExtra("KELAS"));
            nama = safe(intent.getStringExtra("NAMA"));

            String jenisIntent = safe(intent.getStringExtra("JENIS_KEY")).toLowerCase(Locale.US);
            if ("pembagian".equals(jenisIntent)) {
                jenisKey = "pembagian";
                jenisSoalDipilih = "Pembagian Pecahan";
            } else {
                jenisKey = "perkalian";
                jenisSoalDipilih = "Perkalian Pecahan";
            }

            String jenisLabelIntent = safe(intent.getStringExtra("JENIS_SOAL"));
            if (!jenisLabelIntent.trim().isEmpty()) {
                jenisSoalDipilih = jenisLabelIntent;
            }

            String levelIntent = safe(intent.getStringExtra("LEVEL_KEY")).toUpperCase(Locale.US);
            if ("SEDANG".equals(levelIntent) || "SULIT".equals(levelIntent)) {
                selectedLevelKey = levelIntent;
            } else {
                selectedLevelKey = "MUDAH";
            }
        }
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private void simpanLulusLocal(String jenisKey, String levelKey) {
        if (jenisKey == null || jenisKey.trim().isEmpty()) return;
        if (levelKey == null || levelKey.trim().isEmpty()) return;

        SharedPreferences.Editor editor = getSharedPreferences(PREF_UNLOCK_QUIZ, MODE_PRIVATE).edit();

        if (nisn != null && !nisn.trim().isEmpty()) {
            editor.putBoolean(getLocalUnlockKey(jenisKey, levelKey), true);
            editor.putLong(getLocalUnlockTimeKey(jenisKey, levelKey), System.currentTimeMillis());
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

    private String getLocalUnlockTimeKey(String jenisKey, String levelKey) {
        return getLocalUnlockKey(jenisKey, levelKey) + "_TIME";
    }

    private String getGlobalUnlockKey(String jenisKey, String levelKey) {
        String jenis = jenisKey == null ? "" : jenisKey.trim().toLowerCase(Locale.US);
        String level = levelKey == null ? "" : levelKey.trim().toUpperCase(Locale.US);
        return "GLOBAL_" + jenis + "_" + level;
    }

    private void bindViews() {
        rootQuiz = findViewById(R.id.rootQuiz);
        panelTop = findViewById(R.id.panelTop);
        cardHint = findViewById(R.id.cardHint);
        cardQuestion = findViewById(R.id.cardQuestion);

        tvProgress = findViewById(R.id.tvProgress);
        tvPoinPerSoal = findViewById(R.id.tvPoinPerSoal);
        chipLevel = findViewById(R.id.chipLevel);
        tvTimer = findViewById(R.id.tvTimer);

        tvHintTitle = findViewById(R.id.tvHintTitle);
        tvHintContent = findViewById(R.id.tvHintContent);
        tvJenisSoal = findViewById(R.id.tvJenisSoal);
        tvImagePlaceholder = findViewById(R.id.tvImagePlaceholder);

        ivQuestionImage = findViewById(R.id.ivQuestionImage);
        progressQuiz = findViewById(R.id.progressQuiz);

        tvBenar = findViewById(R.id.tvBenar);
        tvSalah = findViewById(R.id.tvSalah);
        tvPoin = findViewById(R.id.tvPoin);

        btnPause = findViewById(R.id.btnPause);
        btnNext = findViewById(R.id.btnNext);

        cardOption1 = findViewById(R.id.cardOption1);
        cardOption2 = findViewById(R.id.cardOption2);
        cardOption3 = findViewById(R.id.cardOption3);
        cardOption4 = findViewById(R.id.cardOption4);

        optionHolders = new OptionHolder[]{
                new OptionHolder(cardOption1),
                new OptionHolder(cardOption2),
                new OptionHolder(cardOption3),
                new OptionHolder(cardOption4)
        };

        for (OptionHolder holder : optionHolders) {
            holder.root.setOnClickListener(v -> pilihJawaban(holder));
        }
    }

    private void setupBasicTheme() {
        tvPoinPerSoal.setText(POIN_PER_SOAL + " poin/soal");

        tvBenar.setBackground(makeRounded(Color.parseColor("#E8F5E9"), Color.TRANSPARENT, 14, 0));
        tvSalah.setBackground(makeRounded(Color.parseColor("#FCE4EC"), Color.TRANSPARENT, 14, 0));
        tvPoin.setBackground(makeRounded(Color.parseColor("#E3F2FD"), Color.TRANSPARENT, 14, 0));

        btnPause.setBackground(makeRounded(Color.WHITE, Color.parseColor("#8D8D8D"), 18, 2));
        btnPause.setTextColor(Color.parseColor("#555555"));

        tvHintContent.setTypeface(Typeface.DEFAULT);
        tvHintContent.setTextSize(14);
        tvHintContent.setIncludeFontPadding(false);
    }

    private void buildQuestionBank() {
        allQuestionBank.clear();
        questionBank.clear();

        Fraction[] jawabanPerkalian = getJawabanPerkalian();
        Fraction[] jawabanPembagian = getJawabanPembagian();

        // Bank lokal tetap lengkap: 50 soal perkalian dan 50 soal pembagian.
        // Sesi quiz hanya mengambil sebagian sesuai jenis + level agar siswa tidak perlu mengerjakan 50 soal sekaligus.
        for (int i = 1; i <= 50; i++) {
            String kodeSoal = "perkalian_" + i;
            int[] soal = SOAL_PERKALIAN[i - 1];
            allQuestionBank.add(new QuizItem(
                    "Perkalian Pecahan", kodeSoal, i,
                    jawabanPerkalian[i - 1], false,
                    soal[0], soal[1], soal[2], soal[3], getLevelByNomorSoal(i)
            ));
        }

        for (int i = 1; i <= 50; i++) {
            String kodeSoal = "pembagian_" + i;
            int[] soal = SOAL_PEMBAGIAN[i - 1];
            allQuestionBank.add(new QuizItem(
                    "Pembagian Pecahan", kodeSoal, i,
                    jawabanPembagian[i - 1], true,
                    soal[0], soal[1], soal[2], soal[3], getLevelByNomorSoal(i)
            ));
        }

        List<QuizItem> poolSoal = new ArrayList<>();
        boolean pilihPembagian = "pembagian".equals(jenisKey);

        for (QuizItem item : allQuestionBank) {
            if (item.pembagian == pilihPembagian && selectedLevelKey.equals(item.levelKey)) {
                poolSoal.add(item);
            }
        }

        List<QuizItem> hasilAcak = lcgShuffle(poolSoal);
        int jumlahSoalDipakai = Math.min(getJumlahSoalUntukLevel(selectedLevelKey), hasilAcak.size());

        for (int i = 0; i < jumlahSoalDipakai; i++) {
            questionBank.add(hasilAcak.get(i));
        }
    }

    private String getLevelByNomorSoal(int nomorSoal) {
        if (nomorSoal <= 20) return "MUDAH";
        if (nomorSoal <= 40) return "SEDANG";
        return "SULIT";
    }

    private int getJumlahSoalUntukLevel(String levelKey) {
        if ("SULIT".equals(levelKey)) return JUMLAH_SOAL_SULIT;
        if ("SEDANG".equals(levelKey)) return JUMLAH_SOAL_SEDANG;
        return JUMLAH_SOAL_MUDAH;
    }

    private int getBenarMinimalUntukLulus() {
        int total = questionBank == null || questionBank.isEmpty()
                ? getJumlahSoalUntukLevel(selectedLevelKey)
                : questionBank.size();
        return (int) Math.ceil((KKM_QUIZ / 100.0) * total);
    }

    private boolean isNilaiLulus(int skor) {
        return skor >= KKM_QUIZ;
    }

    private QuizItem findQuizItem(boolean pembagian, int nomorSoal) {
        for (QuizItem item : allQuestionBank) {
            if (item.pembagian == pembagian && item.nomorSoal == nomorSoal) {
                return item;
            }
        }
        return null;
    }


    private QuizItem findQuizItemByKode(String kodeSoal) {
        if (kodeSoal == null) return null;

        String cleaned = kodeSoal.trim().toLowerCase(Locale.US);
        if (cleaned.isEmpty()) return null;

        for (QuizItem item : allQuestionBank) {
            if (item.imageName != null && item.imageName.toLowerCase(Locale.US).equals(cleaned)) {
                return item;
            }
        }

        return null;
    }

    private void loadWebQuestionDataThenStartQuiz() {
        Toast.makeText(this, "Mengambil data soal dari web...", Toast.LENGTH_SHORT).show();

        try {
            FirebaseFirestore.getInstance()
                    .collection(FIRESTORE_COLLECTION_SOAL)
                    .get()
                    .addOnSuccessListener(queryDocumentSnapshots -> {
                        int jumlahTersambung = 0;

                        for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                            Map<String, Object> data = doc.getData();
                            String kodeSoal = getStringFromMap(data, "kodeSoal");

                            // Cadangan: kalau nanti document ID dibuat sama dengan kodeSoal,
                            // misalnya perkalian_1 atau pembagian_7, Android tetap bisa membaca.
                            if (isBlank(kodeSoal)) {
                                kodeSoal = doc.getId();
                            }

                            QuizItem item = findQuizItemByKode(kodeSoal);
                            if (item != null) {
                                applyWebDocumentToQuizItem(item, data);
                                jumlahTersambung++;
                            }
                        }

                        if (jumlahTersambung > 0) {
                            Toast.makeText(
                                    this,
                                    jumlahTersambung + " data soal tersambung dari web.",
                                    Toast.LENGTH_SHORT
                            ).show();
                        }

                        startQuizSession();
                    })
                    .addOnFailureListener(e -> {
                        Toast.makeText(
                                this,
                                "Data web belum terbaca, quiz memakai data lokal.",
                                Toast.LENGTH_SHORT
                        ).show();
                        startQuizSession();
                    });
        } catch (Exception e) {
            Toast.makeText(this, "Firebase belum siap, quiz memakai data lokal.", Toast.LENGTH_SHORT).show();
            startQuizSession();
        }
    }

    private void startQuizSession() {
        startTimer();
        showQuestion();
        startBackgroundMusic();
    }

    private void applyWebDocumentToQuizItem(QuizItem item, Map<String, Object> data) {
        if (item == null || data == null) return;

        String jenisSoal = getStringFromMap(data, "jenisSoal");
        if (!isBlank(jenisSoal)) {
            item.jenisSoal = jenisSoal;
        }

        Map<String, Object> soalMap = getMapFromMap(data, "soal");

        int p1 = getIntFromMap(data, soalMap, "p1", "pembilang1", item.soalP1);
        int q1 = getIntFromMap(data, soalMap, "q1", "penyebut1", item.soalQ1);
        int p2 = getIntFromMap(data, soalMap, "p2", "pembilang2", item.soalP2);
        int q2 = getIntFromMap(data, soalMap, "q2", "penyebut2", item.soalQ2);

        if (q1 == 0) q1 = item.soalQ1;
        if (q2 == 0) q2 = item.soalQ2;

        item.soalP1 = p1;
        item.soalQ1 = q1;
        item.soalP2 = p2;
        item.soalQ2 = q2;

        String operator = getStringFromMap(data, "operator");
        if (isBlank(operator) && soalMap != null) {
            operator = getStringFromMap(soalMap, "operator");
        }

        if (!isBlank(operator)) {
            item.pembagian = operator.contains("÷") || operator.equalsIgnoreCase("/") || operator.equalsIgnoreCase("bagi");
            item.jenisSoal = item.pembagian ? "Pembagian Pecahan" : "Perkalian Pecahan";
        }

        Fraction jawabanWeb = parseFractionFromFirestore(data.get("jawabanBenar"));
        Fraction opsi1Web = parseFractionFromFirestore(data.get("opsi1"));
        Fraction opsi2Web = parseFractionFromFirestore(data.get("opsi2"));
        Fraction opsi3Web = parseFractionFromFirestore(data.get("opsi3"));

        if (jawabanWeb != null) {
            item.answer = jawabanWeb;
        }

        if (jawabanWeb != null && opsi1Web != null && opsi2Web != null && opsi3Web != null) {
            item.opsiDariWeb = new ArrayList<>();
            item.opsiDariWeb.add(jawabanWeb);
            item.opsiDariWeb.add(opsi1Web);
            item.opsiDariWeb.add(opsi2Web);
            item.opsiDariWeb.add(opsi3Web);
        }

        String levelWeb = getStringFromMap(data, "levelKey").toUpperCase(Locale.US);
        if ("MUDAH".equals(levelWeb) || "SEDANG".equals(levelWeb) || "SULIT".equals(levelWeb)) {
            item.levelKey = levelWeb;
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private String getStringFromMap(Map<String, Object> map, String key) {
        if (map == null || key == null) return "";
        Object value = map.get(key);
        return value == null ? "" : String.valueOf(value).trim();
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> getMapFromMap(Map<String, Object> map, String key) {
        if (map == null || key == null) return null;
        Object value = map.get(key);
        if (value instanceof Map) {
            return (Map<String, Object>) value;
        }
        return null;
    }

    private int getIntFromMap(Map<String, Object> data,
                              Map<String, Object> nested,
                              String key1,
                              String key2,
                              int fallback) {
        Object value = null;

        if (data != null) {
            value = data.get(key1);
            if (value == null) value = data.get(key2);
        }

        if (value == null && nested != null) {
            value = nested.get(key1);
            if (value == null) value = nested.get(key2);
        }

        Integer parsed = parseInteger(value);
        return parsed == null ? fallback : parsed;
    }

    private Integer parseInteger(Object value) {
        if (value == null) return null;

        try {
            if (value instanceof Number) {
                return ((Number) value).intValue();
            }

            String text = String.valueOf(value).trim();
            if (text.isEmpty()) return null;
            return Integer.parseInt(text);
        } catch (Exception e) {
            return null;
        }
    }

    @SuppressWarnings("unchecked")
    private Fraction parseFractionFromFirestore(Object value) {
        if (value == null) return null;

        if (value instanceof Map) {
            Map<String, Object> map = (Map<String, Object>) value;

            Object numObj = map.get("numerator");
            if (numObj == null) numObj = map.get("pembilang");
            if (numObj == null) numObj = map.get("num");

            Object denObj = map.get("denominator");
            if (denObj == null) denObj = map.get("penyebut");
            if (denObj == null) denObj = map.get("den");

            Integer num = parseInteger(numObj);
            Integer den = parseInteger(denObj);

            if (num == null || den == null || den == 0) return null;
            return new Fraction(num, den);
        }

        if (value instanceof Number) {
            return new Fraction(((Number) value).intValue(), 1);
        }

        return parseFractionFromWeb(String.valueOf(value));
    }

    private boolean imageExists(String imageName, boolean pembagian, int nomor) {
        int drawableResId = getDrawableId(imageName);
        if (drawableResId != 0) return true;

        String assetPath = getLegacyAssetPath(pembagian, nomor);

        try {
            InputStream is = getAssets().open(assetPath);
            is.close();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private String getLegacyAssetPath(boolean pembagian, int nomor) {
        if (pembagian) {
            return String.format(Locale.US, "quiz/Pembagian/Pembagian_%02d.jpg", nomor);
        } else {
            return String.format(Locale.US, "quiz/Perkalian/Perkalian_%02d.jpg", nomor);
        }
    }

    private int getDrawableId(String imageName) {
        return getResources().getIdentifier(imageName, "drawable", getPackageName());
    }

    private void showQuestion() {
        if (currentIndex < 0 || currentIndex >= questionBank.size()) return;

        answered = false;
        currentQuestion = questionBank.get(currentIndex);

        String levelSoal = getLevelByQuestionIndex(currentIndex);

        applyQuestionTheme(levelSoal);

        tvProgress.setText("Soal " + (currentIndex + 1) + " / " + questionBank.size());
        progressQuiz.setMax(questionBank.size());
        progressQuiz.setProgress(currentIndex + 1);

        tvJenisSoal.setText(currentQuestion.jenisSoal);

        setHintByLevel(levelSoal, currentQuestion, false);
        renderSoalPecahan(currentQuestion);

        List<Fraction> opsi = buildOptions(currentQuestion);

        for (int i = 0; i < optionHolders.length; i++) {
            optionHolders[i].setFraction(opsi.get(i));
            optionHolders[i].setStateDefault(levelSoal);
        }

        if (currentIndex == questionBank.size() - 1) {
            btnNext.setText("Selesai Quiz →");
        } else {
            btnNext.setText("Soal Berikutnya →");
        }

        updateStatistik();
    }

    private String getLevelByQuestionIndex(int index) {
        if (currentQuestion != null && currentQuestion.levelKey != null) {
            return currentQuestion.levelKey;
        }
        return selectedLevelKey;
    }

    private void setHintByLevel(String levelSoal, QuizItem item, boolean setelahMenjawab) {
        if ("MUDAH".equals(levelSoal)) {
            tvHintContent.setVisibility(View.VISIBLE);

            if (setelahMenjawab) {
                tvHintContent.setTypeface(Typeface.MONOSPACE);
                tvHintContent.setTextSize(12);
                tvHintTitle.setText("💡 Cara Penyelesaian Lengkap");
                tvHintContent.setText(buildStepByStepHint(item));
            } else {
                // Level mudah tetap berisi petunjuk awal. Monospace dipakai agar pecahan vertikal rapi.
                tvHintContent.setTypeface(Typeface.MONOSPACE);
                tvHintContent.setTextSize(13);
                tvHintTitle.setText("💡 Mudah");
                tvHintContent.setText(buildCaraPenyelesaianMudah(item));
            }
            return;
        }

        if ("SEDANG".equals(levelSoal)) {
            // Level sedang tetap singkat, tetapi pakai MONOSPACE supaya pecahan vertikal rapi.
            tvHintContent.setTypeface(Typeface.MONOSPACE);
            tvHintContent.setTextSize(13);
            tvHintTitle.setText(setelahMenjawab ? "📝 Cara Singkat" : "📝 Sedang");
            tvHintContent.setVisibility(View.VISIBLE);
            tvHintContent.setText(buildCaraSingkatSedang(item, setelahMenjawab));
            return;
        }

        tvHintTitle.setText("Sulit - tanpa petunjuk");
        tvHintContent.setText("");
        tvHintContent.setVisibility(View.GONE);
    }

    private String buildCaraPenyelesaianMudah(QuizItem item) {
        String catatanPenyebutSatu = buildCatatanPenyebutSatuMudah(item);

        if (item.pembagian) {
            return "Kerjakan dulu sendiri.\n\n"
                    + "Untuk pembagian pecahan:\n"
                    + catatanPenyebutSatu
                    + "1. Ubah ÷ menjadi ×.\n"
                    + "2. Balik pecahan kedua.\n"
                    + "3. Kalikan pembilang.\n"
                    + "4. Kalikan penyebut.\n"
                    + "5. Sederhanakan hasilnya.";
        } else {
            return "Kerjakan dulu sendiri.\n\n"
                    + "Untuk perkalian pecahan:\n"
                    + catatanPenyebutSatu
                    + "1. Kalikan pembilang.\n"
                    + "2. Kalikan penyebut.\n"
                    + "3. Sederhanakan hasilnya.";
        }
    }

    private String buildCatatanPenyebutSatuMudah(QuizItem item) {
        if (item == null) return "";

        // Permintaan khusus: jika bilangan kedua tidak memiliki penyebut,
        // tampilkan penjelasan khusus dan bentuk pecahannya secara vertikal.
        if (item.soalQ2 != 1) return "";

        String operator = item.pembagian ? "÷" : "×";

        return "Dikarenakan tidak ada penyebut, maka tambahkan penyebut 1 untuk bilangan kedua,\n"
                + "sehingga bentuknya menjadi:\n"
                + fractionExpressionVertical(item.soalP1, item.soalQ1, operator, item.soalP2, 1)
                + "\n\n";
    }

    private String buildCaraSingkatSedang(QuizItem item, boolean setelahMenjawab) {
        if (item == null) {
            return "Kerjakan dengan cara singkat, lalu sederhanakan hasilnya.";
        }

        StringBuilder sb = new StringBuilder();
        sb.append("Cara singkat:\n");
        sb.append(buildCatatanPenyebutSatuSedang(item));

        if (item.pembagian) {
            sb.append("Ubah ÷ menjadi ×, balik pecahan kedua, lalu sederhanakan.");
        } else {
            sb.append("Kalikan pembilang dan penyebut, lalu sederhanakan.");
        }

        if (setelahMenjawab && item.answer != null) {
            sb.append("\nJawaban benar:\n")
                    .append(singleFractionVertical(item.answer.numerator, item.answer.denominator));
        }

        return sb.toString();
    }

    private String buildCatatanPenyebutSatuSedang(QuizItem item) {
        if (item == null) return "";

        boolean bilanganPertamaBiasa = item.soalQ1 == 1;
        boolean bilanganKeduaBiasa = item.soalQ2 == 1;

        if (!bilanganPertamaBiasa && !bilanganKeduaBiasa) {
            return "";
        }

        if (bilanganPertamaBiasa && bilanganKeduaBiasa) {
            return "Dikarenakan bilangan pertama dan kedua tidak ada penyebut, "
                    + "tambahkan penyebut 1.\n";
        }

        if (bilanganKeduaBiasa) {
            return "Dikarenakan bilangan kedua tidak ada penyebut, "
                    + "tambahkan penyebut 1.\n";
        }

        return "Dikarenakan bilangan pertama tidak ada penyebut, "
                + "tambahkan penyebut 1.\n";
    }

    private String integerToFractionVertical(int angka) {
        // Format dibuat bertingkat agar garis pecahan lurus dan tidak bergeser.
        // Contoh tampilan:
        // 7 =
        //   7
        // ───
        //   1
        String kiri = angka + " =";
        String atas = String.valueOf(angka);
        String bawah = "1";
        int lebarPecahan = Math.max(3, Math.max(atas.length(), bawah.length()) + 2);

        return kiri + "\n"
                + centerText(atas, lebarPecahan) + "\n"
                + repeatText("─", lebarPecahan) + "\n"
                + centerText(bawah, lebarPecahan);
    }

    private String buildStepByStepHint(QuizItem item) {
        if (item.pembagian) {
            return buildPembagianHint(item.soalP1, item.soalQ1, item.soalP2, item.soalQ2);
        } else {
            return buildPerkalianHint(item.soalP1, item.soalQ1, item.soalP2, item.soalQ2);
        }
    }

    private String buildPerkalianHint(int p1, int q1, int p2, int q2) {
        int hasilP = p1 * p2;
        int hasilQ = q1 * q2;

        int fpb = gcd(Math.abs(hasilP), Math.abs(hasilQ));
        int sederhanaP = hasilP / fpb;
        int sederhanaQ = hasilQ / fpb;

        StringBuilder sb = new StringBuilder();

        sb.append("Langkah 1\n");
        if (adaBilanganBiasa(q1, q2)) {
            sb.append(buildPenjelasanPenyebutSatu(p1, q1, p2, q2));
            sb.append("Sehingga bentuk soalnya menjadi:\n");
        } else {
            sb.append("Tulis soal dalam bentuk pecahan.\n");
        }
        sb.append(fractionExpressionVertical(p1, q1, "×", p2, q2)).append("\n\n");

        sb.append("Langkah 2\n");
        sb.append("Kalikan pembilang dengan pembilang.\n");
        sb.append("Pembilang: ").append(p1).append(" × ").append(p2).append(" = ").append(hasilP).append("\n\n");

        sb.append("Langkah 3\n");
        sb.append("Kalikan penyebut dengan penyebut.\n");
        sb.append("Penyebut : ").append(q1).append(" × ").append(q2).append(" = ").append(hasilQ).append("\n\n");

        sb.append("Hasil perkalian:\n");
        sb.append(singleFractionVertical(hasilP, hasilQ)).append("\n\n");

        sb.append(buildSimplificationText(hasilP, hasilQ, fpb, sederhanaP, sederhanaQ, 4));

        return sb.toString();
    }

    private String buildPembagianHint(int p1, int q1, int p2, int q2) {
        int balikP = q2;
        int balikQ = p2;

        int hasilP = p1 * balikP;
        int hasilQ = q1 * balikQ;

        int fpb = gcd(Math.abs(hasilP), Math.abs(hasilQ));
        int sederhanaP = hasilP / fpb;
        int sederhanaQ = hasilQ / fpb;

        StringBuilder sb = new StringBuilder();

        sb.append("Langkah 1\n");
        if (adaBilanganBiasa(q1, q2)) {
            sb.append(buildPenjelasanPenyebutSatu(p1, q1, p2, q2));
            sb.append("Sehingga bentuk soalnya menjadi:\n");
        } else {
            sb.append("Tulis soal dalam bentuk pecahan.\n");
        }
        sb.append(fractionExpressionVertical(p1, q1, "÷", p2, q2)).append("\n\n");

        sb.append("Langkah 2\n");
        sb.append("Ubah tanda ÷ menjadi ×, lalu balik pecahan kedua.\n");
        sb.append(fracStr(p2, q2)).append(" dibalik menjadi ").append(fracStr(balikP, balikQ)).append(".\n\n");
        sb.append(fractionExpressionVertical(p1, q1, "×", balikP, balikQ)).append("\n\n");

        sb.append("Langkah 3\n");
        sb.append("Kalikan pembilang dengan pembilang.\n");
        sb.append("Pembilang: ").append(p1).append(" × ").append(balikP).append(" = ").append(hasilP).append("\n\n");

        sb.append("Langkah 4\n");
        sb.append("Kalikan penyebut dengan penyebut.\n");
        sb.append("Penyebut : ").append(q1).append(" × ").append(balikQ).append(" = ").append(hasilQ).append("\n\n");

        sb.append("Hasil pembagian:\n");
        sb.append(singleFractionVertical(hasilP, hasilQ)).append("\n\n");

        sb.append(buildSimplificationText(hasilP, hasilQ, fpb, sederhanaP, sederhanaQ, 5));

        return sb.toString();
    }

    private boolean adaBilanganBiasa(int q1, int q2) {
        return q1 == 1 || q2 == 1;
    }

    private String buildPenjelasanPenyebutSatu(int p1, int q1, int p2, int q2) {
        StringBuilder sb = new StringBuilder();

        if (q1 == 1 && q2 == 1) {
            sb.append("Dikarenakan bilangan pertama dan kedua tidak ada penyebut, ")
                    .append("maka tambahkan penyebut 1.\n");
        } else if (q1 == 1) {
            sb.append("Dikarenakan bilangan pertama tidak ada penyebut, ")
                    .append("maka tambahkan penyebut 1.\n");
        } else if (q2 == 1) {
            sb.append("Dikarenakan tidak ada penyebut, ")
                    .append("maka tambahkan penyebut 1 untuk bilangan kedua.\n");
        }

        return sb.toString();
    }

    private String buildSimplificationText(int hasilP, int hasilQ, int fpb,
                                           int sederhanaP, int sederhanaQ,
                                           int nomorLangkah) {
        StringBuilder sb = new StringBuilder();

        sb.append("Langkah ").append(nomorLangkah).append("\n");

        if (fpb > 1) {
            sb.append("Sederhanakan dengan membagi pembilang dan penyebut dengan ")
                    .append(fpb).append(".\n");

            sb.append(hasilP).append(" ÷ ").append(fpb)
                    .append(" = ").append(sederhanaP).append("\n");

            sb.append(hasilQ).append(" ÷ ").append(fpb)
                    .append(" = ").append(sederhanaQ).append("\n\n");
        } else {
            sb.append("Hasil sudah sederhana.\n");
            sb.append("FPB ").append(hasilP).append(" dan ")
                    .append(hasilQ).append(" = 1\n\n");
        }

        sb.append("Jadi, hasilnya:\n");
        sb.append(singleFractionVertical(sederhanaP, sederhanaQ));

        return sb.toString();
    }

    private String fractionExpressionVertical(int p1, int q1, String operator, int p2, int q2) {
        String top1 = String.valueOf(p1);
        String bottom1 = String.valueOf(q1);
        String top2 = String.valueOf(p2);
        String bottom2 = String.valueOf(q2);

        int width1 = Math.max(3, Math.max(top1.length(), bottom1.length()) + 2);
        int width2 = Math.max(3, Math.max(top2.length(), bottom2.length()) + 2);

        String gap = "   " + operator + "   ";
        String emptyGap = repeatText(" ", gap.length());

        return "  " + centerText(top1, width1) + gap + centerText(top2, width2) + "\n"
                + "  " + repeatText("─", width1) + emptyGap + repeatText("─", width2) + "\n"
                + "  " + centerText(bottom1, width1) + emptyGap + centerText(bottom2, width2);
    }

    private String singleFractionVertical(int p, int q) {
        if (q == 1) {
            return "  " + p;
        }

        String top = String.valueOf(p);
        String bottom = String.valueOf(q);
        int width = Math.max(3, Math.max(top.length(), bottom.length()) + 2);

        return "  " + centerText(top, width) + "\n"
                + "  " + repeatText("─", width) + "\n"
                + "  " + centerText(bottom, width);
    }

    private String centerText(String text, int width) {
        int totalSpace = Math.max(0, width - text.length());
        int leftSpace = totalSpace / 2;
        int rightSpace = totalSpace - leftSpace;

        return repeatText(" ", leftSpace) + text + repeatText(" ", rightSpace);
    }

    private String repeatText(String text, int count) {
        StringBuilder sb = new StringBuilder();

        for (int i = 0; i < count; i++) {
            sb.append(text);
        }

        return sb.toString();
    }

    private String fracStr(int p, int q) {
        if (q == 1) return String.valueOf(p);
        return p + "/" + q;
    }

    private int gcd(int a, int b) {
        if (b == 0) return a == 0 ? 1 : a;
        return gcd(b, a % b);
    }

    private void applyQuestionTheme(String levelSoal) {
        int warnaUtama;
        int warnaChip;
        int warnaHintFill;
        int warnaStroke;
        String label;

        if ("SEDANG".equals(levelSoal)) {
            warnaUtama = Color.parseColor("#EF6C00");
            warnaChip = Color.parseColor("#FFA64D");
            warnaHintFill = Color.parseColor("#FFF3E0");
            warnaStroke = Color.parseColor("#F9A825");
            label = "Sedang";
        } else if ("SULIT".equals(levelSoal)) {
            warnaUtama = Color.parseColor("#C62828");
            warnaChip = Color.parseColor("#E57373");
            warnaHintFill = Color.parseColor("#FFEBEE");
            warnaStroke = Color.parseColor("#EF9A9A");
            label = "Sulit";
        } else {
            warnaUtama = Color.parseColor("#2E7D32");
            warnaChip = Color.parseColor("#66BB6A");
            warnaHintFill = Color.parseColor("#E8F5E9");
            warnaStroke = Color.parseColor("#81C784");
            label = "Mudah";
        }

        panelTop.setBackground(makeRounded(warnaUtama, warnaUtama, 18, 0));
        chipLevel.setBackground(makeRounded(warnaChip, warnaChip, 999, 0));
        chipLevel.setText(label);

        cardHint.setBackground(makeRounded(warnaHintFill, warnaStroke, 18, 2));
        cardQuestion.setBackground(makeRounded(Color.WHITE, warnaStroke, 18, 2));

        for (OptionHolder holder : optionHolders) {
            holder.root.setBackground(makeRounded(Color.WHITE, warnaStroke, 18, 2));
        }

        btnNext.setBackground(makeRounded(warnaUtama, warnaUtama, 18, 0));

        if (progressQuiz.getProgressDrawable() != null) {
            progressQuiz.getProgressDrawable().setColorFilter(warnaChip, PorterDuff.Mode.SRC_IN);
        }
    }

    private void renderSoalPecahan(QuizItem item) {
        if (cardQuestion == null || item == null) return;

        // Matikan total area gambar lama dari XML supaya kotak abu-abu dan gambar soal tidak muncul lagi.
        hardHideLegacyImageArea();

        // Bersihkan card soal. Setelah ini isi card hanya judul + gambar pecahan baru dari Canvas.
        cardQuestion.removeAllViews();
        cardQuestion.setOrientation(LinearLayout.VERTICAL);
        cardQuestion.setGravity(Gravity.CENTER_HORIZONTAL);
        cardQuestion.setPadding(dp(14), dp(14), dp(14), dp(14));
        cardQuestion.setBackground(makeRounded(Color.WHITE, Color.parseColor("#81C784"), 18, 2));

        TextView title = new TextView(this);
        title.setText(item.jenisSoal);
        title.setTextSize(15);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(Color.parseColor("#666666"));
        title.setGravity(Gravity.CENTER);
        title.setIncludeFontPadding(false);

        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        titleLp.bottomMargin = dp(14);
        cardQuestion.addView(title, titleLp);

        EquationCanvasView equationView = new EquationCanvasView(
                this,
                item.soalP1,
                item.soalQ1,
                item.pembagian ? "÷" : "×",
                item.soalP2,
                item.soalQ2
        );
        equationView.setTag(TAG_RENDER_SOAL);
        equationView.setBackgroundColor(Color.WHITE);

        LinearLayout.LayoutParams equationLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(128)
        );
        equationLp.leftMargin = 0;
        equationLp.rightMargin = 0;
        equationLp.topMargin = 0;
        equationLp.bottomMargin = 0;
        cardQuestion.addView(equationView, equationLp);
    }

    private void hardHideLegacyImageArea() {
        hideOneLegacyView(ivQuestionImage);
        hideOneLegacyView(tvImagePlaceholder);

        if (tvJenisSoal != null) {
            tvJenisSoal.setVisibility(View.GONE);
            tvJenisSoal.setText("");
        }
    }

    private void hideOneLegacyView(View target) {
        if (target == null) return;

        target.setVisibility(View.GONE);
        target.setBackgroundColor(Color.TRANSPARENT);

        if (target instanceof ImageView) {
            ((ImageView) target).setImageDrawable(null);
        }
        if (target instanceof TextView) {
            ((TextView) target).setText("");
        }

        ViewGroup.LayoutParams ownLp = target.getLayoutParams();
        if (ownLp != null) {
            ownLp.width = 0;
            ownLp.height = 0;
            target.setLayoutParams(ownLp);
        }

        // Kalau ImageView berada di dalam FrameLayout/LinearLayout abu-abu,
        // parent-nya ikut dimatikan. Ini yang biasanya menyebabkan kotak abu-abu masih tampil.
        ViewParent parent = target.getParent();
        while (parent instanceof View) {
            View parentView = (View) parent;
            if (parentView == cardQuestion || parentView == rootQuiz) {
                break;
            }

            parentView.setVisibility(View.GONE);
            parentView.setBackgroundColor(Color.TRANSPARENT);
            ViewGroup.LayoutParams parentLp = parentView.getLayoutParams();
            if (parentLp != null) {
                parentLp.height = 0;
                parentView.setLayoutParams(parentLp);
            }

            parent = parentView.getParent();
        }
    }

    private float spToPx(float value) {
        return value * getResources().getDisplayMetrics().scaledDensity;
    }

    private class EquationCanvasView extends View {
        private final int leftNumerator;
        private final int leftDenominator;
        private final int rightNumerator;
        private final int rightDenominator;
        private final String operator;

        private final Paint numberPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint operatorPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        EquationCanvasView(android.content.Context context,
                           int leftNumerator,
                           int leftDenominator,
                           String operator,
                           int rightNumerator,
                           int rightDenominator) {
            super(context);
            this.leftNumerator = leftNumerator;
            this.leftDenominator = leftDenominator;
            this.operator = operator;
            this.rightNumerator = rightNumerator;
            this.rightDenominator = rightDenominator;

            setWillNotDraw(false);
            setLayerType(View.LAYER_TYPE_SOFTWARE, null);

            numberPaint.setColor(Color.parseColor("#111827"));
            numberPaint.setTextAlign(Paint.Align.CENTER);
            numberPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
            numberPaint.setTextSize(spToPx(30));

            operatorPaint.setColor(Color.parseColor("#111827"));
            operatorPaint.setTextAlign(Paint.Align.CENTER);
            operatorPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
            operatorPaint.setTextSize(spToPx(28));

            linePaint.setColor(Color.parseColor("#111827"));
            linePaint.setStrokeWidth(dp(2));
            linePaint.setStrokeCap(Paint.Cap.SQUARE);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);

            float width = getWidth();
            float height = getHeight();
            if (width <= 0 || height <= 0) return;

            canvas.drawColor(Color.WHITE);

            float lineY = height * 0.50f;
            float leftX = width * 0.30f;
            float operatorX = width * 0.50f;
            float rightX = width * 0.70f;

            drawFraction(canvas, leftX, lineY, leftNumerator, leftDenominator);
            drawOperator(canvas, operatorX, lineY, operator);
            drawFraction(canvas, rightX, lineY, rightNumerator, rightDenominator);
        }

        private void drawFraction(Canvas canvas, float centerX, float lineY, int numerator, int denominator) {
            // Untuk soal quiz, bilangan bulat jangan digambar sebagai pecahan /1.
            // Contoh: 1/3 × 3, bukan 1/3 × 3/1.
            if (denominator == 1) {
                String number = String.valueOf(numerator);
                Paint.FontMetrics fm = numberPaint.getFontMetrics();
                float baseline = lineY - (fm.ascent + fm.descent) / 2f;
                canvas.drawText(number, centerX, baseline, numberPaint);
                return;
            }

            String top = String.valueOf(numerator);
            String bottom = String.valueOf(denominator);

            Rect topBounds = new Rect();
            Rect bottomBounds = new Rect();
            numberPaint.getTextBounds(top, 0, top.length(), topBounds);
            numberPaint.getTextBounds(bottom, 0, bottom.length(), bottomBounds);

            float widest = Math.max(topBounds.width(), bottomBounds.width());
            float halfLine = Math.max(dp(24), widest / 2f + dp(10));

            Paint.FontMetrics fm = numberPaint.getFontMetrics();
            float textMiddleCorrection = (fm.ascent + fm.descent) / 2f;

            float numeratorCenterY = lineY - dp(31);
            float denominatorCenterY = lineY + dp(31);

            float numeratorBaseline = numeratorCenterY - textMiddleCorrection;
            float denominatorBaseline = denominatorCenterY - textMiddleCorrection;

            canvas.drawText(top, centerX, numeratorBaseline, numberPaint);
            canvas.drawLine(centerX - halfLine, lineY, centerX + halfLine, lineY, linePaint);
            canvas.drawText(bottom, centerX, denominatorBaseline, numberPaint);
        }

        private void drawOperator(Canvas canvas, float centerX, float centerY, String op) {
            Paint.FontMetrics fm = operatorPaint.getFontMetrics();
            float baseline = centerY - (fm.ascent + fm.descent) / 2f;
            canvas.drawText(op, centerX, baseline, operatorPaint);
        }
    }

    private Fraction parseFractionFromWeb(String value) {
        if (value == null) return null;
        String cleaned = value.trim();
        if (cleaned.isEmpty() || "-".equals(cleaned)) return null;

        try {
            if (cleaned.contains("/")) {
                String[] parts = cleaned.split("/");
                if (parts.length == 2) {
                    return new Fraction(
                            Integer.parseInt(parts[0].trim()),
                            Integer.parseInt(parts[1].trim())
                    );
                }
            }
            return new Fraction(Integer.parseInt(cleaned), 1);
        } catch (Exception e) {
            return null;
        }
    }

    private void applyWebAnswerAndOptions(QuizItem item,
                                          String jawabanBenar,
                                          String opsi1,
                                          String opsi2,
                                          String opsi3) {
        if (item == null) return;

        Fraction benarWeb = parseFractionFromWeb(jawabanBenar);
        Fraction pilihan1 = parseFractionFromWeb(opsi1);
        Fraction pilihan2 = parseFractionFromWeb(opsi2);
        Fraction pilihan3 = parseFractionFromWeb(opsi3);

        if (benarWeb == null || pilihan1 == null || pilihan2 == null || pilihan3 == null) {
            return;
        }

        item.answer = benarWeb;
        item.opsiDariWeb = new ArrayList<>();
        item.opsiDariWeb.add(benarWeb);
        item.opsiDariWeb.add(pilihan1);
        item.opsiDariWeb.add(pilihan2);
        item.opsiDariWeb.add(pilihan3);
    }

    private List<Fraction> buildOptions(QuizItem itemSoal) {
        Fraction correctAnswer = itemSoal.answer;

        // Kalau nanti jawaban benar + opsi 1/2/3 sudah berhasil diambil dari web/Firebase,
        // isi itemSoal.opsiDariWeb dengan 4 opsi tersebut. Bagian ini akan langsung memakainya.
        if (itemSoal.opsiDariWeb != null && itemSoal.opsiDariWeb.size() >= 4) {
            List<Fraction> opsiWeb = new ArrayList<>();
            for (Fraction item : itemSoal.opsiDariWeb) {
                if (!containsFraction(opsiWeb, item)) {
                    opsiWeb.add(item);
                }
            }

            if (opsiWeb.size() >= 4) {
                return lcgShuffle(opsiWeb.subList(0, 4));
            }
        }

        // Fallback lokal agar quiz tetap jalan walaupun data opsi dari web belum tersedia.
        List<Fraction> options = new ArrayList<>();
        options.add(correctAnswer);

        List<Fraction> kandidat = new ArrayList<>();

        for (QuizItem item : allQuestionBank) {
            if (!item.answer.equals(correctAnswer) && !containsFraction(kandidat, item.answer)) {
                kandidat.add(item.answer);
            }
        }

        kandidat = lcgShuffle(kandidat);

        for (Fraction item : kandidat) {
            if (options.size() >= 4) break;
            options.add(item);
        }

        int tambahan = 1;

        while (options.size() < 4) {
            Fraction dummy = new Fraction(correctAnswer.numerator + tambahan, correctAnswer.denominator);

            if (!containsFraction(options, dummy)) {
                options.add(dummy);
            }

            tambahan++;
        }

        return lcgShuffle(options);
    }

    private boolean containsFraction(List<Fraction> list, Fraction fraction) {
        for (Fraction item : list) {
            if (item.equals(fraction)) return true;
        }
        return false;
    }

    private void pilihJawaban(OptionHolder holder) {
        if (answered || paused || holder.fraction == null) return;

        answered = true;

        String levelSaatIni = getLevelByQuestionIndex(currentIndex);
        boolean isCorrect = holder.fraction.equals(currentQuestion.answer);

        if (isCorrect) {
            benar++;
            poin = benar * POIN_PER_SOAL;

            if ("MUDAH".equals(levelSaatIni)) {
                mudahBenar++;
            } else if ("SEDANG".equals(levelSaatIni)) {
                sedangBenar++;
            } else {
                sulitBenar++;
            }

            holder.setStateCorrect();
            playCorrectAnswerSound();
        } else {
            salah++;
            holder.setStateWrong();
            playWrongAnswerSound();

            for (OptionHolder item : optionHolders) {
                if (item.fraction != null && item.fraction.equals(currentQuestion.answer)) {
                    item.setStateCorrect();
                    break;
                }
            }
        }

        updateStatistik();
        setHintByLevel(levelSaatIni, currentQuestion, true);
        keepSelectedAnswerArea(holder.root);
    }

    private void lanjutSoal() {
        if (paused) {
            Toast.makeText(this, "Quiz sedang pause", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!answered) {
            Toast.makeText(this, "Pilih jawaban dulu ya", Toast.LENGTH_SHORT).show();
            return;
        }

        boolean soalTerakhir = currentIndex == questionBank.size() - 1;

        if (soalTerakhir) {
            selesaiQuiz();
            return;
        }

        currentIndex++;
        showQuestion();
    }

    private void selesaiQuiz() {
        if (quizSudahSelesai) return;

        quizSudahSelesai = true;

        if (countDownTimer != null) countDownTimer.cancel();

        int totalSoalDipakai = questionBank.size();
        if (totalSoalDipakai <= 0) totalSoalDipakai = TOTAL_SOAL_FALLBACK;

        int salahFinal = totalSoalDipakai - benar;
        if (salahFinal < 0) salahFinal = 0;

        int skor = Math.round((benar * 100f) / totalSoalDipakai);
        boolean lulusLevel = isNilaiLulus(skor);
        int benarMinimal = getBenarMinimalUntukLulus();
        poin = benar * POIN_PER_SOAL;

        // Simpan status lulus langsung dari halaman quiz.
        // Ini membuat level berikutnya tetap terbuka walaupun halaman hasil atau Firestore terlambat menyimpan data.
        if (lulusLevel) {
            simpanLulusLocal(jenisKey, selectedLevelKey);
        }

        long waktuTerpakaiMs = TOTAL_TIME_MS - timeLeftMs;
        if (waktuTerpakaiMs < 0) waktuTerpakaiMs = 0;

        String waktuSelesai = formatDurasi(waktuTerpakaiMs);

        Intent intent = new Intent(HalamanQuiz.this, HalamanHasilQuiz.class);
        intent.putExtra("NAMA", nama);
        intent.putExtra("NISN", nisn);
        intent.putExtra("KELAS", kelas);
        intent.putExtra("SKOR", skor);
        intent.putExtra("BENAR", benar);
        intent.putExtra("SALAH", salahFinal);
        intent.putExtra("TOTAL_SOAL", totalSoalDipakai);
        intent.putExtra("WAKTU_SELESAI", waktuSelesai);
        intent.putExtra("JENIS_KEY", jenisKey);
        intent.putExtra("JENIS_SOAL", jenisSoalDipilih);
        intent.putExtra("LEVEL_KEY", selectedLevelKey);
        intent.putExtra("KKM_QUIZ", KKM_QUIZ);
        intent.putExtra("LULUS_LEVEL", lulusLevel);
        intent.putExtra("BENAR_MINIMAL", benarMinimal);
        intent.putExtra("MUDAH_BENAR", mudahBenar);
        intent.putExtra("SEDANG_BENAR", sedangBenar);
        intent.putExtra("SULIT_BENAR", sulitBenar);
        intent.putExtra("MUDAH_TOTAL", getMudahTotal());
        intent.putExtra("SEDANG_TOTAL", getSedangTotal());
        intent.putExtra("SULIT_TOTAL", getSulitTotal());

        startActivity(intent);
        finish();
    }

    private String formatDurasi(long millis) {
        long totalDetik = millis / 1000;
        long menit = totalDetik / 60;
        long detik = totalDetik % 60;
        return String.format(Locale.US, "%02d:%02d", menit, detik);
    }

    private int getMudahTotal() {
        return "MUDAH".equals(selectedLevelKey) ? questionBank.size() : 0;
    }

    private int getSedangTotal() {
        return "SEDANG".equals(selectedLevelKey) ? questionBank.size() : 0;
    }

    private int getSulitTotal() {
        return "SULIT".equals(selectedLevelKey) ? questionBank.size() : 0;
    }

    private void updateStatistik() {
        tvBenar.setText("✓ Benar: " + benar);
        tvSalah.setText("✗ Salah: " + salah);
        tvPoin.setText("Poin: " + poin);
    }

    private void togglePause() {
        if (!paused) {
            paused = true;
            if (countDownTimer != null) countDownTimer.cancel();
            pauseBackgroundMusic();
            btnPause.setText("▶ Lanjut");
        } else {
            paused = false;
            startTimer();
            startBackgroundMusic();
            btnPause.setText("Ⅱ Pause");
        }
    }

    private void startTimer() {
        if (countDownTimer != null) countDownTimer.cancel();

        countDownTimer = new CountDownTimer(timeLeftMs, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                timeLeftMs = millisUntilFinished;
                long minutes = millisUntilFinished / 1000 / 60;
                long seconds = (millisUntilFinished / 1000) % 60;
                tvTimer.setText(String.format(Locale.US, "%02d:%02d", minutes, seconds));
            }

            @Override
            public void onFinish() {
                timeLeftMs = 0;
                tvTimer.setText("00:00");
                Toast.makeText(HalamanQuiz.this, "Waktu habis", Toast.LENGTH_SHORT).show();
                selesaiQuiz();
            }
        }.start();
    }

    @Override
    protected void onPause() {
        super.onPause();

        if (!quizSudahSelesai && !paused) {
            autoPausedBySystem = true;
            paused = true;

            if (countDownTimer != null) countDownTimer.cancel();

            pauseBackgroundMusic();

            if (btnPause != null) {
                btnPause.setText("▶ Lanjut");
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (!quizSudahSelesai && autoPausedBySystem) {
            autoPausedBySystem = false;
            paused = false;

            startTimer();
            startBackgroundMusic();

            if (btnPause != null) {
                btnPause.setText("Ⅱ Pause");
            }
        }
    }

    @Override
    protected void onDestroy() {
        if (countDownTimer != null) countDownTimer.cancel();
        releaseBackgroundMusic();
        releaseCorrectAnswerSound();
        releaseWrongAnswerSound();
        super.onDestroy();
    }

    private void initBackgroundMusic() {
        try {
            bgMusic = MediaPlayer.create(this, R.raw.last_friday_night);

            if (bgMusic != null) {
                bgMusic.setLooping(true);
                applyBackgroundVolume(BG_VOLUME_NORMAL);
            }
        } catch (Exception e) {
            Toast.makeText(this, "Audio last_friday_night tidak bisa diputar.", Toast.LENGTH_SHORT).show();
        }
    }

    private void initCorrectAnswerSound() {
        try {
            correctAnswerSound = MediaPlayer.create(this, R.raw.correct_answer);

            if (correctAnswerSound != null) {
                correctAnswerSound.setLooping(false);
                correctAnswerSound.setVolume(CORRECT_SOUND_VOLUME, CORRECT_SOUND_VOLUME);
                correctAnswerSound.setOnCompletionListener(mp -> {
                    try {
                        mp.seekTo(0);
                        restoreBackgroundVolume();
                    } catch (Exception ignored) {
                    }
                });
            }
        } catch (Exception e) {
            Toast.makeText(this, "Audio correct_answer tidak bisa diputar.", Toast.LENGTH_SHORT).show();
        }
    }

    private void initWrongAnswerSound() {
        try {
            wrongAnswerSound = MediaPlayer.create(this, R.raw.tetott_answer);

            if (wrongAnswerSound != null) {
                wrongAnswerSound.setLooping(false);
                wrongAnswerSound.setVolume(WRONG_SOUND_VOLUME, WRONG_SOUND_VOLUME);
                wrongAnswerSound.setOnCompletionListener(mp -> {
                    try {
                        mp.seekTo(0);
                        restoreBackgroundVolume();
                    } catch (Exception ignored) {
                    }
                });
            }
        } catch (Exception e) {
            Toast.makeText(this, "Audio tetott_answer tidak bisa diputar.", Toast.LENGTH_SHORT).show();
        }
    }

    private void playCorrectAnswerSound() {
        try {
            if (correctAnswerSound == null) {
                initCorrectAnswerSound();
            }

            duckBackgroundVolume();

            if (correctAnswerSound != null) {
                if (correctAnswerSound.isPlaying()) {
                    correctAnswerSound.pause();
                    correctAnswerSound.seekTo(0);
                } else {
                    correctAnswerSound.seekTo(0);
                }
                correctAnswerSound.start();
            }
        } catch (Exception ignored) {
            restoreBackgroundVolume();
        }
    }

    private void applyBackgroundVolume(float volume) {
        try {
            if (bgMusic != null) {
                bgMusic.setVolume(volume, volume);
            }
        } catch (Exception ignored) {
        }
    }

    private void duckBackgroundVolume() {
        applyBackgroundVolume(BG_VOLUME_DUCKED);
    }

    private void restoreBackgroundVolume() {
        applyBackgroundVolume(BG_VOLUME_NORMAL);
    }

    private void startBackgroundMusic() {
        try {
            restoreBackgroundVolume();
            if (bgMusic != null && !bgMusic.isPlaying()) {
                bgMusic.start();
            }
        } catch (Exception ignored) {
        }
    }

    private void pauseBackgroundMusic() {
        try {
            restoreBackgroundVolume();
            if (bgMusic != null && bgMusic.isPlaying()) {
                bgMusic.pause();
            }
            if (correctAnswerSound != null && correctAnswerSound.isPlaying()) {
                correctAnswerSound.pause();
                correctAnswerSound.seekTo(0);
            }
            if (wrongAnswerSound != null && wrongAnswerSound.isPlaying()) {
                wrongAnswerSound.pause();
                wrongAnswerSound.seekTo(0);
            }
        } catch (Exception ignored) {
        }
    }

    private void releaseBackgroundMusic() {
        try {
            if (bgMusic != null) {
                if (bgMusic.isPlaying()) {
                    bgMusic.stop();
                }
                bgMusic.release();
                bgMusic = null;
            }
        } catch (Exception ignored) {
        }
    }

    private void playWrongAnswerSound() {
        try {
            if (wrongAnswerSound == null) {
                initWrongAnswerSound();
            }

            duckBackgroundVolume();

            if (wrongAnswerSound != null) {
                if (wrongAnswerSound.isPlaying()) {
                    wrongAnswerSound.pause();
                    wrongAnswerSound.seekTo(0);
                } else {
                    wrongAnswerSound.seekTo(0);
                }
                wrongAnswerSound.start();
            }
        } catch (Exception ignored) {
            restoreBackgroundVolume();
        }
    }

    private void releaseCorrectAnswerSound() {
        try {
            if (correctAnswerSound != null) {
                if (correctAnswerSound.isPlaying()) {
                    correctAnswerSound.stop();
                }
                correctAnswerSound.release();
                correctAnswerSound = null;
            }
        } catch (Exception ignored) {
        }
    }

    private void releaseWrongAnswerSound() {
        try {
            if (wrongAnswerSound != null) {
                if (wrongAnswerSound.isPlaying()) {
                    wrongAnswerSound.stop();
                }
                wrongAnswerSound.release();
                wrongAnswerSound = null;
            }
        } catch (Exception ignored) {
        }
    }

    private void keepSelectedAnswerArea(View selectedView) {
        if (selectedView == null) return;

        selectedView.post(() -> {
            try {
                selectedView.requestFocusFromTouch();

                View scrollContainer = findScrollableParent(selectedView);
                if (scrollContainer == null) return;

                int targetY = Math.max(0, getViewTopInsideContainer(selectedView, scrollContainer) - dp(24));

                if (scrollContainer instanceof NestedScrollView) {
                    ((NestedScrollView) scrollContainer).scrollTo(0, targetY);
                } else if (scrollContainer instanceof ScrollView) {
                    ((ScrollView) scrollContainer).scrollTo(0, targetY);
                }
            } catch (Exception ignored) {
            }
        });
    }

    private View findScrollableParent(View child) {
        ViewParent parent = child.getParent();

        while (parent != null) {
            if (parent instanceof NestedScrollView || parent instanceof ScrollView) {
                return (View) parent;
            }
            parent = parent.getParent();
        }

        return null;
    }

    private int getViewTopInsideContainer(View child, View container) {
        int top = 0;
        View current = child;

        while (current != null && current != container) {
            top += current.getTop();

            ViewParent parent = current.getParent();
            if (!(parent instanceof View)) {
                break;
            }
            current = (View) parent;
        }

        return top;
    }

    private GradientDrawable makeRounded(int fillColor, int strokeColor, int radiusDp, int strokeDp) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.RECTANGLE);
        drawable.setColor(fillColor);
        drawable.setCornerRadius(dp(radiusDp));

        if (strokeDp > 0) {
            drawable.setStroke(dp(strokeDp), strokeColor);
        }

        return drawable;
    }

    private int dp(int value) {
        float density = getResources().getDisplayMetrics().density;
        return Math.round(value * density);
    }

    private <T> List<T> lcgShuffle(List<T> source) {
        List<T> list = new ArrayList<>(source);

        for (int i = list.size() - 1; i > 0; i--) {
            int j = lcg.nextInt(i + 1);
            Collections.swap(list, i, j);
        }

        return list;
    }

    private Fraction[] getJawabanPerkalian() {
        return new Fraction[]{
                new Fraction(1, 1),
                new Fraction(1, 1),
                new Fraction(2, 1),
                new Fraction(2, 1),
                new Fraction(3, 2),
                new Fraction(2, 1),
                new Fraction(1, 1),
                new Fraction(3, 8),
                new Fraction(1, 1),
                new Fraction(2, 3),
                new Fraction(1, 4),
                new Fraction(1, 2),
                new Fraction(1, 2),
                new Fraction(2, 9),
                new Fraction(3, 8),
                new Fraction(2, 3),
                new Fraction(6, 5),
                new Fraction(2, 5),
                new Fraction(1, 2),
                new Fraction(6, 7),
                new Fraction(1, 6),
                new Fraction(5, 4),
                new Fraction(9, 4),
                new Fraction(3, 5),
                new Fraction(1, 5),
                new Fraction(2, 1),
                new Fraction(3, 2),
                new Fraction(1, 2),
                new Fraction(3, 8),
                new Fraction(7, 8),
                new Fraction(4, 15),
                new Fraction(1, 2),
                new Fraction(4, 5),
                new Fraction(3, 7),
                new Fraction(4, 3),
                new Fraction(3, 2),
                new Fraction(6, 5),
                new Fraction(5, 8),
                new Fraction(2, 5),
                new Fraction(3, 1),
                new Fraction(1, 3),
                new Fraction(1, 3),
                new Fraction(1, 2),
                new Fraction(3, 2),
                new Fraction(2, 3),
                new Fraction(3, 8),
                new Fraction(6, 5),
                new Fraction(5, 6),
                new Fraction(7, 6),
                new Fraction(3, 10)
        };
    }

    private Fraction[] getJawabanPembagian() {
        return new Fraction[]{
                new Fraction(1, 4),
                new Fraction(1, 3),
                new Fraction(3, 8),
                new Fraction(1, 1),
                new Fraction(2, 1),
                new Fraction(1, 1),
                new Fraction(1, 2),
                new Fraction(1, 2),
                new Fraction(1, 2),
                new Fraction(1, 2),
                new Fraction(1, 8),
                new Fraction(3, 10),
                new Fraction(2, 9),
                new Fraction(1, 12),
                new Fraction(3, 16),
                new Fraction(4, 5),
                new Fraction(9, 4),
                new Fraction(1, 3),
                new Fraction(8, 9),
                new Fraction(9, 10),
                new Fraction(1, 10),
                new Fraction(1, 9),
                new Fraction(2, 1),
                new Fraction(2, 1),
                new Fraction(2, 1),
                new Fraction(6, 5),
                new Fraction(2, 1),
                new Fraction(3, 1),
                new Fraction(3, 2),
                new Fraction(1, 1),
                new Fraction(2, 1),
                new Fraction(2, 1),
                new Fraction(2, 1),
                new Fraction(3, 2),
                new Fraction(4, 3),
                new Fraction(2, 5),
                new Fraction(9, 5),
                new Fraction(1, 2),
                new Fraction(1, 1),
                new Fraction(1, 2),
                new Fraction(1, 4),
                new Fraction(1, 5),
                new Fraction(1, 6),
                new Fraction(1, 3),
                new Fraction(8, 9),
                new Fraction(18, 25),
                new Fraction(1, 2),
                new Fraction(2, 1),
                new Fraction(3, 2),
                new Fraction(2, 3)
        };
    }

    private static class QuizItem {
        String jenisSoal;
        String imageName;
        int nomorSoal;
        Fraction answer;
        List<Fraction> opsiDariWeb;
        boolean pembagian;
        int soalP1, soalQ1, soalP2, soalQ2;
        String levelKey;

        QuizItem(String jenisSoal, String imageName, int nomorSoal, Fraction answer, boolean pembagian,
                 int soalP1, int soalQ1, int soalP2, int soalQ2, String levelKey) {
            this.jenisSoal = jenisSoal;
            this.imageName = imageName;
            this.nomorSoal = nomorSoal;
            this.answer = answer;
            this.pembagian = pembagian;
            this.soalP1 = soalP1;
            this.soalQ1 = soalQ1;
            this.soalP2 = soalP2;
            this.soalQ2 = soalQ2;
            this.levelKey = levelKey == null ? "MUDAH" : levelKey;
        }
    }

    private static class Fraction {
        int numerator;
        int denominator;

        Fraction(int numerator, int denominator) {
            if (denominator == 0) denominator = 1;

            int fpb = gcd(Math.abs(numerator), Math.abs(denominator));
            numerator /= fpb;
            denominator /= fpb;

            if (denominator < 0) {
                numerator *= -1;
                denominator *= -1;
            }

            this.numerator = numerator;
            this.denominator = denominator;
        }

        static int gcd(int a, int b) {
            if (b == 0) return a == 0 ? 1 : a;
            return gcd(b, a % b);
        }

        @Override
        public boolean equals(Object obj) {
            if (!(obj instanceof Fraction)) return false;

            Fraction other = (Fraction) obj;
            return numerator == other.numerator && denominator == other.denominator;
        }

        @Override
        public int hashCode() {
            return 31 * numerator + denominator;
        }
    }

    private class OptionHolder {
        LinearLayout root;
        TextView tvNumerator;
        TextView tvDenominator;
        View viewLine;
        Fraction fraction;

        OptionHolder(LinearLayout root) {
            this.root = root;
            tvNumerator = root.findViewById(R.id.tvNumerator);
            tvDenominator = root.findViewById(R.id.tvDenominator);
            viewLine = root.findViewById(R.id.viewLine);
        }

        void setFraction(Fraction fraction) {
            this.fraction = fraction;

            if (fraction.denominator == 1) {
                tvNumerator.setText(String.valueOf(fraction.numerator));
                viewLine.setVisibility(View.GONE);
                tvDenominator.setVisibility(View.GONE);
            } else {
                tvNumerator.setText(String.valueOf(fraction.numerator));
                tvDenominator.setText(String.valueOf(fraction.denominator));
                viewLine.setVisibility(View.VISIBLE);
                tvDenominator.setVisibility(View.VISIBLE);
            }
        }

        void setStateDefault(String levelSoal) {
            int stroke;

            if ("SEDANG".equals(levelSoal)) {
                stroke = Color.parseColor("#F9A825");
            } else if ("SULIT".equals(levelSoal)) {
                stroke = Color.parseColor("#EF9A9A");
            } else {
                stroke = Color.parseColor("#81C784");
            }

            root.setBackground(makeRounded(Color.WHITE, stroke, 18, 2));
        }

        void setStateCorrect() {
            root.setBackground(makeRounded(Color.parseColor("#E8F5E9"), Color.parseColor("#43A047"), 18, 2));
        }

        void setStateWrong() {
            root.setBackground(makeRounded(Color.parseColor("#FFEBEE"), Color.parseColor("#E53935"), 18, 2));
        }
    }

    private static class LcgRandom {
        private long seed;
        private final long a = 1664525L;
        private final long c = 1013904223L;
        private final long m = (1L << 32);

        LcgRandom(long seed) {
            this.seed = seed;
        }

        int nextInt(int bound) {
            if (bound <= 0) return 0;
            seed = (a * seed + c) % m;
            return (int) (seed % bound);
        }
    }
}
