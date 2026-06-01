package appmathly.quiz;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class HalamanMateri extends AppCompatActivity {

    private static final int COLOR_PEMBILANG = Color.parseColor("#D32F2F");
    private static final int COLOR_PENYEBUT = Color.parseColor("#2E7D32");
    private static final int COLOR_OPERATOR = Color.parseColor("#111827");
    private static final int COLOR_TEXT_DARK = Color.parseColor("#26364A");
    private static final int COLOR_TEXT_BODY = Color.parseColor("#374151");
    private static final int COLOR_LINE_FRACTION = Color.parseColor("#6B7280");

    private static final float BG_VOLUME_NORMAL = 0.10f;
    private static final float BG_VOLUME_DUCKED = 0.03f;
    private static final float NARRATION_VOLUME = 1.0f;

    private static final String COLLECTION_MATERI = "materi_quiz";

    private ScrollView scrollMateri;
    private LinearLayout sectionIntroPecahan, sectionPerkalianPecahan, sectionPembagianPecahan;
    private Button btnPerkalian, btnPembagian, btnKembali;
    private ImageButton btnAudioPerkalian, btnAudioPembagian;
    private ImageView imgP1, imgP2, imgB1, imgB2;

    private MediaPlayer bgMusicPlayer;
    private MediaPlayer narrationPlayer;

    private int audioAktif = -1;
    private String audioUrlAktif = "";
    private ImageButton tombolAudioAktif = null;
    private boolean audioSedangDiputar = false;
    private boolean narrationPausedBySystem = false;
    private boolean bgPausedBySystem = false;

    private FirebaseFirestore db;

    private final List<MateriExample> defaultPerkalianExamples = new ArrayList<>();
    private final List<MateriExample> defaultPembagianExamples = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_halaman_materi);

        setVolumeControlStream(AudioManager.STREAM_MUSIC);

        setupDefaultExamples();
        initViews();
        ensureMainIntroCard();
        renderAllExamples(defaultPerkalianExamples, defaultPembagianExamples);
        initFirebase();
        loadMateriFromFirebase();
    }

    private void initViews() {
        scrollMateri = findViewById(R.id.scrollMateri);

        sectionIntroPecahan = findViewById(R.id.sectionIntroPecahan);
        sectionPerkalianPecahan = findViewById(R.id.sectionPerkalianPecahan);
        sectionPembagianPecahan = findViewById(R.id.sectionPembagianPecahan);

        btnPerkalian = findViewById(R.id.btnPerkalianPecahan);
        btnPembagian = findViewById(R.id.btnPembagianPecahan);
        btnKembali = findViewById(R.id.btnKembaliMenu);

        btnAudioPerkalian = findViewById(R.id.btnAudioPerkalianPecahan);
        btnAudioPembagian = findViewById(R.id.btnAudioPembagianPecahan);

        imgP1 = findViewById(R.id.imgPerkalian1);
        imgP2 = findViewById(R.id.imgPerkalian2);
        imgB1 = findViewById(R.id.imgPembagian1);
        imgB2 = findViewById(R.id.imgPembagian2);

        if (sectionPerkalianPecahan != null) sectionPerkalianPecahan.setVisibility(View.GONE);
        if (sectionPembagianPecahan != null) sectionPembagianPecahan.setVisibility(View.GONE);

        btnPerkalian.setOnClickListener(v -> toggleMateriSection(sectionPerkalianPecahan));
        btnPembagian.setOnClickListener(v -> toggleMateriSection(sectionPembagianPecahan));
        btnKembali.setOnClickListener(v -> finish());

        btnAudioPerkalian.setOnClickListener(v ->
                playNarration(R.raw.audio_materi_perkalian_pecahan, btnAudioPerkalian));
        btnAudioPembagian.setOnClickListener(v ->
                playNarration(R.raw.audio_materi_pembagian_pecahan, btnAudioPembagian));
    }

    private void toggleMateriSection(View targetSection) {
        if (targetSection == null) return;

        boolean sedangTerbuka = targetSection.getVisibility() == View.VISIBLE;
        hideAllMateriSections();

        if (!sedangTerbuka) {
            targetSection.setVisibility(View.VISIBLE);
            if (scrollMateri != null) {
                scrollMateri.post(() -> scrollMateri.smoothScrollTo(0, Math.max(0, targetSection.getTop() - dp(8))));
            }
        }
    }

    private void hideAllMateriSections() {
        if (sectionPerkalianPecahan != null) sectionPerkalianPecahan.setVisibility(View.GONE);
        if (sectionPembagianPecahan != null) sectionPembagianPecahan.setVisibility(View.GONE);
    }

    private void ensureMainIntroCard() {
        if (sectionIntroPecahan == null) return;
        String introTag = "MATERI_INTRO_PEMBILANG_PENYEBUT_MAIN";
        if (sectionIntroPecahan.findViewWithTag(introTag) != null) return;

        LinearLayout introCard = buildFractionIntroCard();
        introCard.setTag(introTag);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, dp(12), 0, dp(14));

        sectionIntroPecahan.addView(introCard, lp);
    }

    private void initFirebase() {
        try {
            db = FirebaseFirestore.getInstance();
        } catch (Exception e) {
            db = null;
        }
    }

    private void setupDefaultExamples() {
        defaultPerkalianExamples.clear();
        defaultPembagianExamples.clear();

        defaultPerkalianExamples.add(new MateriExample(
                "Soal 1", 1, 3, "×", 3, 1,
                "Bilangan bulat 3 ditulis menjadi 3/1 hanya pada langkah pengerjaan agar sesuai dengan rumus pecahan."
        ));
        defaultPerkalianExamples.add(new MateriExample(
                "Soal 2", 3, 4, "×", 4, 5,
                "Pembilang dikalikan dengan pembilang, sedangkan penyebut dikalikan dengan penyebut."
        ));

        defaultPembagianExamples.add(new MateriExample(
                "Soal 3", 3, 5, "÷", 5, 1,
                "Pada pembagian pecahan, pecahan kedua dibalik terlebih dahulu, lalu operasi bagi diubah menjadi kali."
        ));
        defaultPembagianExamples.add(new MateriExample(
                "Soal 4", 1, 4, "÷", 1, 2,
                "Setelah pecahan kedua dibalik, hitung seperti perkalian pecahan biasa dan sederhanakan hasilnya."
        ));
    }

    private void loadMateriFromFirebase() {
        if (db == null) return;

        db.collection(COLLECTION_MATERI).document("perkalian")
                .get()
                .addOnSuccessListener(doc -> {
                    if (doc != null && doc.exists()) {
                        List<MateriExample> examples = parseExamples(doc, "×", defaultPerkalianExamples);
                        replaceExamples(imgP1, imgP2, examples,
                                Color.parseColor("#E3F2FD"), Color.parseColor("#64B5F6"));
                    }
                });

        db.collection(COLLECTION_MATERI).document("pembagian")
                .get()
                .addOnSuccessListener(doc -> {
                    if (doc != null && doc.exists()) {
                        List<MateriExample> examples = parseExamples(doc, "÷", defaultPembagianExamples);
                        replaceExamples(imgB1, imgB2, examples,
                                Color.parseColor("#FFF3E0"), Color.parseColor("#FFB74D"));
                    }
                });
    }

    private List<MateriExample> parseExamples(DocumentSnapshot doc, String defaultOperator,
                                              List<MateriExample> fallback) {
        List<MateriExample> result = new ArrayList<>();
        Object rawExamples = doc.get("examples");

        if (rawExamples instanceof List<?>) {
            List<?> list = (List<?>) rawExamples;
            for (int i = 0; i < list.size(); i++) {
                Object item = list.get(i);
                if (item instanceof Map<?, ?>) {
                    Map<?, ?> map = (Map<?, ?>) item;
                    String label = valueAsString(map.get("label"), "Soal " + (i + 1));
                    int p1 = valueAsInt(map.get("p1"), 1);
                    int q1 = valueAsInt(map.get("q1"), 1);
                    String operator = valueAsString(map.get("operator"), defaultOperator);
                    int p2 = valueAsInt(map.get("p2"), 1);
                    int q2 = valueAsInt(map.get("q2"), 1);
                    String catatan = valueAsString(map.get("catatan"), "Kerjakan sesuai aturan operasi pecahan.");
                    result.add(new MateriExample(label, p1, q1, operator, p2, q2, catatan));
                }
            }
        }

        if (result.isEmpty()) result.addAll(fallback);
        while (result.size() < 2 && !fallback.isEmpty()) {
            result.add(fallback.get(Math.min(result.size(), fallback.size() - 1)));
        }
        return result;
    }

    private String valueAsString(Object value, String fallback) {
        if (value == null) return fallback;
        String text = String.valueOf(value).trim();
        return text.isEmpty() ? fallback : text;
    }

    private int valueAsInt(Object value, int fallback) {
        if (value == null) return fallback;
        if (value instanceof Number) return ((Number) value).intValue();
        try {
            return Integer.parseInt(String.valueOf(value).trim());
        } catch (Exception e) {
            return fallback;
        }
    }

    // ----------------------------------------------------------------
    // Render
    // ----------------------------------------------------------------

    private void renderAllExamples(List<MateriExample> perkalian, List<MateriExample> pembagian) {
        replaceExamples(imgP1, imgP2, perkalian,
                Color.parseColor("#E3F2FD"), Color.parseColor("#64B5F6"));
        replaceExamples(imgB1, imgB2, pembagian,
                Color.parseColor("#FFF3E0"), Color.parseColor("#FFB74D"));
    }

    private void replaceExamples(ImageView firstImage, ImageView secondImage,
                                 List<MateriExample> examples, int cardFill, int cardStroke) {
        if (examples == null || examples.isEmpty()) return;

        replaceImageWithExample(firstImage, examples.get(0), cardFill, cardStroke);
        if (examples.size() > 1) {
            replaceImageWithExample(secondImage, examples.get(1), cardFill, cardStroke);
        }
    }

    private void ensureFractionIntroCard(ImageView anchor) {
        if (anchor == null) return;
        ViewGroup parent;
        try { parent = (ViewGroup) anchor.getParent(); }
        catch (Exception e) { return; }
        if (parent == null) return;

        String introTag = "MATERI_INTRO_PEMBILANG_PENYEBUT";
        if (parent.findViewWithTag(introTag) != null) return;

        int index = parent.indexOfChild(anchor);
        LinearLayout introCard = buildFractionIntroCard();
        introCard.setTag(introTag);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(dp(8), dp(12), dp(8), dp(14));

        if (index >= 0 && index <= parent.getChildCount()) parent.addView(introCard, index, lp);
        else parent.addView(introCard, lp);
    }

    private LinearLayout buildFractionIntroCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(14), dp(14), dp(14), dp(14));
        card.setBackground(makeRounded(Color.parseColor("#F8FAFC"), Color.parseColor("#94A3B8"), 18, 2));

        TextView title = new TextView(this);
        title.setText("Kenali pembilang dan penyebut terlebih dahulu");
        title.setTextSize(16);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(COLOR_TEXT_DARK);
        card.addView(title, matchWrap());

        FractionIntroView introView = new FractionIntroView(this);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(105));
        lp.setMargins(0, dp(8), 0, dp(4));
        card.addView(introView, lp);

        addIntroText(card, "Pembilang adalah angka yang berada di atas garis pecahan. Angka ini menunjukkan banyak bagian yang diambil atau dihitung.", COLOR_PEMBILANG);
        addIntroText(card, "Penyebut adalah angka yang berada di bawah garis pecahan. Angka ini menunjukkan jumlah seluruh bagian yang sama besar.", COLOR_PENYEBUT);
        addIntroText(card, "Pada langkah pengerjaan di bawah, angka merah berarti pembilang, sedangkan angka hijau berarti penyebut.", COLOR_OPERATOR);

        return card;
    }

    /**
     * Teks penjelasan dengan penanda warna di kiri.
     * dotColor=-1 → bullet hitam biasa
     */
    private void addIntroText(LinearLayout parent, String text) {
        addIntroText(parent, text, -1);
    }

    private void addIntroText(LinearLayout parent, String text, int dotColor) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(android.view.Gravity.TOP);

        LinearLayout.LayoutParams rowLp = matchWrap();
        rowLp.topMargin = dp(7);

        // Penanda bulat warna
        View dot = new View(this);
        int color = dotColor == -1 ? COLOR_TEXT_BODY : dotColor;
        android.graphics.drawable.GradientDrawable circle =
                new android.graphics.drawable.GradientDrawable();
        circle.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        circle.setColor(color);
        dot.setBackground(circle);
        LinearLayout.LayoutParams dotLp = new LinearLayout.LayoutParams(dp(8), dp(8));
        dotLp.topMargin = dp(5);
        dotLp.rightMargin = dp(8);
        row.addView(dot, dotLp);

        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(14);
        tv.setTextColor(COLOR_TEXT_BODY);
        tv.setLineSpacing(dp(2), 1.1f);
        LinearLayout.LayoutParams tvLp = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        row.addView(tv, tvLp);

        parent.addView(row, rowLp);
    }

    private void replaceImageWithExample(ImageView imageView, MateriExample example,
                                         int cardFill, int cardStroke) {
        if (imageView == null || example == null) return;

        ViewGroup parent = null;
        try { parent = (ViewGroup) imageView.getParent(); }
        catch (Exception ignored) {}

        if (parent == null) { imageView.setVisibility(View.GONE); return; }

        Object tag = imageView.getTag();
        if (tag != null && String.valueOf(tag).startsWith("REPLACED_")) {
            View existing = parent.findViewWithTag("MATERI_CARD_" + imageView.getId());
            if (existing instanceof LinearLayout) {
                updateExampleCard((LinearLayout) existing, example, cardFill, cardStroke);
                return;
            }
        }

        int index = parent.indexOfChild(imageView);
        imageView.setVisibility(View.GONE);
        imageView.setTag("REPLACED_" + imageView.getId());

        LinearLayout card = buildExampleCard(example, cardFill, cardStroke);
        card.setTag("MATERI_CARD_" + imageView.getId());

        ViewGroup.LayoutParams originalParams = imageView.getLayoutParams();
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(dp(8), dp(10), dp(8), dp(16));

        if (index >= 0 && index <= parent.getChildCount()) parent.addView(card, index + 1, lp);
        else parent.addView(card, lp);

        if (originalParams != null) imageView.setLayoutParams(originalParams);
    }

    private void updateExampleCard(LinearLayout card, MateriExample example,
                                   int cardFill, int cardStroke) {
        card.removeAllViews();
        card.setBackground(makeRounded(cardFill, cardStroke, 18, 2));
        fillExampleCard(card, example);
    }

    private LinearLayout buildExampleCard(MateriExample example, int cardFill, int cardStroke) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(14), dp(14), dp(14), dp(14));
        card.setBackground(makeRounded(cardFill, cardStroke, 18, 2));
        fillExampleCard(card, example);
        return card;
    }

    private void fillExampleCard(LinearLayout card, MateriExample example) {
        // Judul soal
        TextView title = new TextView(this);
        title.setText(example.label);
        title.setTextSize(17);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(Color.parseColor("#26364A"));
        title.setGravity(Gravity.CENTER);
        card.addView(title, matchWrap());

        // Tampilan persamaan soal (a/b OP c/d = hasil)
        EquationMateriView equationView = new EquationMateriView(this, example);
        LinearLayout.LayoutParams eqLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(120));
        eqLp.setMargins(0, dp(8), 0, dp(8));
        card.addView(equationView, eqLp);

        // Header langkah
        TextView langkahTitle = new TextView(this);
        langkahTitle.setText("Cara mengerjakan");
        langkahTitle.setTextSize(15);
        langkahTitle.setTypeface(Typeface.DEFAULT_BOLD);
        langkahTitle.setTextColor(Color.parseColor("#111827"));
        card.addView(langkahTitle, matchWrap());

        addStepViews(card, example);
    }

    // ================================================================
    // LANGKAH 1–4 — pecahan vertikal, terpisah label dan ekspresi
    // ================================================================
    private void addStepViews(LinearLayout card, MateriExample example) {
        Fraction f1 = new Fraction(example.p1, example.q1);
        Fraction f2 = new Fraction(example.p2, example.q2);

        addLegendText(card);

        if ("÷".equals(example.operator)) {
            // ---- PEMBAGIAN ----
            Fraction flipped = new Fraction(f2.denominator, f2.numerator, false);
            // raw = sebelum disederhanakan
            Fraction raw    = new Fraction(f1.numerator * flipped.numerator,
                    f1.denominator * flipped.denominator, false);
            // result = sudah disederhanakan
            Fraction result = new Fraction(raw.numerator, raw.denominator);

            // Langkah 1: Rumus vertikal
            addFormulaView(card, true);

            // Langkah 2: Tulis soal lengkap a/b ÷ c/d
            addStepLabel(card, "2. Tulis soal dalam bentuk pecahan:");
            addStepExpression(card,
                    MathPart.fraction(f1.numerator, f1.denominator, true),
                    MathPart.operator("÷", COLOR_OPERATOR),
                    MathPart.fraction(f2.numerator, f2.denominator, true)
            );

            // Langkah 3: Balik pecahan kedua → ubah ÷ menjadi ×
            addStepLabel(card, "3. Balik pecahan kedua, ubah ÷ menjadi ×:");
            addStepExpression(card,
                    MathPart.fraction(f1.numerator, f1.denominator, true),
                    MathPart.operator("×", COLOR_OPERATOR),
                    MathPart.fraction(flipped.numerator, flipped.denominator, true)
            );

            // Langkah 4: Hitung (p1×flipped.num) / (q1×flipped.den) — satu pecahan besar
            addStepLabel(card, "4. Kalikan pembilang × pembilang, penyebut × penyebut:");
            addMultiplyFractionView(card,
                    f1.numerator, flipped.numerator,
                    f1.denominator, flipped.denominator,
                    raw.numerator, raw.denominator);

            // Langkah 5: Sederhanakan / hasil akhir
            addStepLabel(card, "5. Sederhanakan / hasil akhir:");
            addStepExpression(card,
                    MathPart.fraction(raw.numerator, raw.denominator, raw.denominator != 1),
                    MathPart.operator("=", COLOR_OPERATOR),
                    MathPart.fraction(result.numerator, result.denominator, result.denominator != 1)
            );

        } else {
            // ---- PERKALIAN ----
            Fraction raw    = new Fraction(f1.numerator * f2.numerator,
                    f1.denominator * f2.denominator, false);
            Fraction result = new Fraction(raw.numerator, raw.denominator);

            // Langkah 1: Rumus vertikal
            addFormulaView(card, false);

            // Langkah 2: Tulis soal dalam bentuk pecahan (warna merah/hijau)
            addStepLabel(card, "2. Tulis soal dalam bentuk pecahan:");
            addColorLegendRow(card,
                    "Merah → pembilang", COLOR_PEMBILANG,
                    "Hijau → penyebut", COLOR_PENYEBUT);
            addStepExpression(card,
                    MathPart.fraction(f1.numerator, f1.denominator, true),
                    MathPart.operator("×", COLOR_OPERATOR),
                    MathPart.fraction(f2.numerator, f2.denominator, true)
            );

            // Langkah 3: Hitung (p1×p2)/(q1×q2) dengan keterangan
            addStepLabel(card, "3. Kalikan: (pembilang × pembilang) / (penyebut × penyebut):");
            addMultiplyFractionView(card,
                    f1.numerator, f2.numerator,
                    f1.denominator, f2.denominator,
                    raw.numerator, raw.denominator);

            // Langkah 4: Hasil akhir
            addStepLabel(card, "4. Sederhanakan / hasil akhir:");
            // Tampilkan raw/raw = hasil (misal 3/3 = 1)
            addStepExpression(card,
                    MathPart.fraction(raw.numerator, raw.denominator, raw.denominator != 1),
                    MathPart.operator("=", COLOR_OPERATOR),
                    MathPart.fraction(result.numerator, result.denominator, result.denominator != 1)
            );
        }

        addStepText(card, "Catatan: " + example.catatan);
    }

    // ----------------------------------------------------------------
    // Helper tampilan teks & ekspresi
    // ----------------------------------------------------------------

    private void addLegendText(LinearLayout parent) {
        TextView tv = new TextView(this);
        tv.setText("Keterangan warna: merah = pembilang, hijau = penyebut.");
        tv.setTextSize(14);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setTextColor(COLOR_TEXT_BODY);
        LinearLayout.LayoutParams lp = matchWrap();
        lp.topMargin = dp(4);
        parent.addView(tv, lp);
    }

    /** Baris keterangan warna dua kolom: merah kiri, hijau kanan */
    private void addColorLegendRow(LinearLayout parent,
                                   String leftText, int leftColor,
                                   String rightText, int rightColor) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);

        // Kiri: merah
        TextView left = new TextView(this);
        left.setText(leftText);
        left.setTextSize(13);
        left.setTypeface(Typeface.DEFAULT_BOLD);
        left.setTextColor(leftColor);
        LinearLayout.LayoutParams leftLp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        row.addView(left, leftLp);

        // Kanan: hijau
        TextView right = new TextView(this);
        right.setText(rightText);
        right.setTextSize(13);
        right.setTypeface(Typeface.DEFAULT_BOLD);
        right.setTextColor(rightColor);
        LinearLayout.LayoutParams rightLp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        row.addView(right, rightLp);

        LinearLayout.LayoutParams rowLp = matchWrap();
        rowLp.topMargin = dp(3);
        rowLp.bottomMargin = dp(2);
        parent.addView(row, rowLp);
    }

    /**
     * View khusus langkah 3 perkalian:
     * menggambar  (p1 × p2) / (q1 × q2)  = raw_num / raw_den
     * dengan pembilang merah, penyebut hijau, dan keterangan panah
     */
    private void addMultiplyFractionView(LinearLayout parent,
                                         int p1, int p2, int q1, int q2,
                                         int rawNum, int rawDen) {
        MultiplyStepView view = new MultiplyStepView(this, p1, p2, q1, q2, rawNum, rawDen);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(90));
        lp.topMargin = dp(2);
        lp.bottomMargin = dp(4);
        parent.addView(view, lp);
    }

    /**
     * Rumus langkah 1 dengan pecahan VERTIKAL (custom View).
     * isDiv=true  → rumus pembagian:  a/b ÷ c/d = a/b × d/c
     * isDiv=false → rumus perkalian: a/b × c/d = (a×c)/(b×d)
     */
    private void addFormulaView(LinearLayout parent, boolean isDiv) {
        TextView label = new TextView(this);
        label.setText(isDiv ? "1. Rumus pembagian pecahan:" : "1. Rumus perkalian pecahan:");
        label.setTextSize(14);
        label.setTypeface(Typeface.DEFAULT_BOLD);
        label.setTextColor(COLOR_TEXT_DARK);
        label.setPadding(dp(10), dp(8), dp(10), dp(4));
        label.setBackground(makeRounded(
                Color.parseColor("#EEF2FF"), Color.parseColor("#A5B4FC"), 12, 1));
        LinearLayout.LayoutParams labelLp = matchWrap();
        labelLp.topMargin = dp(8);
        parent.addView(label, labelLp);

        FormulaView fv = new FormulaView(this, isDiv);
        LinearLayout.LayoutParams fvLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(isDiv ? 90 : 72));
        fvLp.setMargins(0, 0, 0, dp(4));
        parent.addView(fv, fvLp);
    }

    /** Label teks sebelum ekspresi matematika */
    private void addStepLabel(LinearLayout parent, String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(14);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setTextColor(Color.parseColor("#374151"));
        LinearLayout.LayoutParams lp = matchWrap();
        lp.topMargin = dp(6);
        parent.addView(tv, lp);
    }

    private void addStepText(LinearLayout parent, String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(14);
        tv.setTextColor(Color.parseColor("#374151"));
        tv.setLineSpacing(dp(2), 1.05f);
        LinearLayout.LayoutParams lp = matchWrap();
        lp.topMargin = dp(4);
        parent.addView(tv, lp);
    }

    /** Ekspresi matematika (pecahan vertikal) tanpa label di atasnya */
    private void addStepExpression(LinearLayout parent, MathPart... parts) {
        MathExpressionView view = new MathExpressionView(this, parts);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(72));
        lp.topMargin = dp(2);
        lp.bottomMargin = dp(4);
        parent.addView(view, lp);
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
    }

    private void scrollTo(int id) {
        View target = findViewById(id);
        if (target != null && scrollMateri != null) {
            scrollMateri.post(() -> scrollMateri.smoothScrollTo(0, target.getTop()));
        }
    }

    // ----------------------------------------------------------------
    // Audio
    // ----------------------------------------------------------------

    private void applyBackgroundVolume(float volume) {
        try { if (bgMusicPlayer != null) bgMusicPlayer.setVolume(volume, volume); }
        catch (Exception ignored) {}
    }

    private void duckBackgroundMusic() { applyBackgroundVolume(BG_VOLUME_DUCKED); }
    private void restoreBackgroundMusic() { applyBackgroundVolume(BG_VOLUME_NORMAL); }

    private void playNarration(int resId, ImageButton tombolAudio) {
        try {
            if (narrationPlayer != null && audioAktif == resId && audioUrlAktif.isEmpty()) {
                toggleActiveNarration(tombolAudio);
                return;
            }
            stopNarrationOnly();
            narrationPlayer = MediaPlayer.create(this, resId);
            audioAktif = resId;
            audioUrlAktif = "";
            tombolAudioAktif = tombolAudio;

            if (narrationPlayer == null) {
                Toast.makeText(this, "Audio materi tidak ditemukan", Toast.LENGTH_SHORT).show();
                resetNarrationState();
                return;
            }

            narrationPlayer.setLooping(false);
            narrationPlayer.setVolume(NARRATION_VOLUME, NARRATION_VOLUME);
            duckBackgroundMusic();
            narrationPlayer.start();
            audioSedangDiputar = true;
            tombolAudio.setAlpha(0.6f);
            narrationPlayer.setOnCompletionListener(mp -> { stopNarrationOnly(); restoreBackgroundMusic(); });
        } catch (Exception e) {
            stopNarrationOnly();
            restoreBackgroundMusic();
            Toast.makeText(this, "Audio error", Toast.LENGTH_SHORT).show();
        }
    }

    private void toggleActiveNarration(ImageButton tombolAudio) {
        try {
            if (narrationPlayer == null) return;
            if (audioSedangDiputar) {
                narrationPlayer.pause();
                audioSedangDiputar = false;
                tombolAudio.setAlpha(1.0f);
                restoreBackgroundMusic();
            } else {
                duckBackgroundMusic();
                narrationPlayer.start();
                audioSedangDiputar = true;
                tombolAudio.setAlpha(0.6f);
            }
        } catch (Exception e) {
            stopNarrationOnly();
            restoreBackgroundMusic();
        }
    }

    private void stopNarrationOnly() {
        try {
            if (narrationPlayer != null) {
                if (narrationPlayer.isPlaying()) narrationPlayer.stop();
                narrationPlayer.release();
                narrationPlayer = null;
            }
        } catch (Exception ignored) {}
        if (tombolAudioAktif != null) tombolAudioAktif.setAlpha(1.0f);
        resetNarrationState();
    }

    private void resetNarrationState() {
        audioAktif = -1;
        audioUrlAktif = "";
        tombolAudioAktif = null;
        audioSedangDiputar = false;
    }

    private void releaseBackgroundMusic() {
        try {
            if (bgMusicPlayer != null) {
                if (bgMusicPlayer.isPlaying()) bgMusicPlayer.stop();
                bgMusicPlayer.release();
                bgMusicPlayer = null;
            }
        } catch (Exception ignored) {}
    }

    private GradientDrawable makeRounded(int fillColor, int strokeColor, int radiusDp, int strokeDp) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setColor(fillColor);
        d.setCornerRadius(dp(radiusDp));
        if (strokeDp > 0) d.setStroke(dp(strokeDp), strokeColor);
        return d;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private float sp(float value) {
        return value * getResources().getDisplayMetrics().scaledDensity;
    }

    // ----------------------------------------------------------------
    // Lifecycle
    // ----------------------------------------------------------------

    @Override
    protected void onPause() {
        super.onPause();
        try {
            if (narrationPlayer != null && narrationPlayer.isPlaying()) {
                narrationPlayer.pause();
                narrationPausedBySystem = true;
                audioSedangDiputar = false;
                if (tombolAudioAktif != null) tombolAudioAktif.setAlpha(1.0f);
            } else narrationPausedBySystem = false;
        } catch (Exception ignored) { narrationPausedBySystem = false; }

        try {
            if (bgMusicPlayer != null && bgMusicPlayer.isPlaying()) {
                bgMusicPlayer.pause(); bgPausedBySystem = true;
            } else bgPausedBySystem = false;
        } catch (Exception ignored) { bgPausedBySystem = false; }
    }

    @Override
    protected void onResume() {
        super.onResume();
        try {
            if (bgMusicPlayer != null && bgPausedBySystem) {
                bgMusicPlayer.start(); bgPausedBySystem = false;
            }
        } catch (Exception ignored) { bgPausedBySystem = false; }

        try {
            if (narrationPlayer != null && narrationPausedBySystem) {
                duckBackgroundMusic();
                narrationPlayer.start();
                narrationPausedBySystem = false;
                audioSedangDiputar = true;
                if (tombolAudioAktif != null) tombolAudioAktif.setAlpha(0.6f);
            } else if (!audioSedangDiputar) restoreBackgroundMusic();
        } catch (Exception ignored) {
            narrationPausedBySystem = false;
            restoreBackgroundMusic();
        }
    }

    @Override
    protected void onDestroy() {
        stopNarrationOnly();
        releaseBackgroundMusic();
        super.onDestroy();
    }

    // ================================================================
    // INNER CLASSES
    // ================================================================

    private static class MathPart {
        boolean term;
        int numerator, denominator;
        int color, numeratorColor, denominatorColor, lineColor;
        String operator;
        boolean forceFraction;

        static MathPart term(int numerator, int denominator, int numeratorColor,
                             int denominatorColor, boolean forceFraction) {
            MathPart p = new MathPart();
            p.term = true;
            p.numerator = numerator;
            p.denominator = denominator == 0 ? 1 : denominator;
            p.numeratorColor = numeratorColor;
            p.denominatorColor = denominatorColor;
            p.lineColor = COLOR_LINE_FRACTION;
            p.color = numeratorColor;
            p.forceFraction = forceFraction;
            return p;
        }

        static MathPart fraction(int numerator, int denominator, boolean forceFraction) {
            return term(numerator, denominator, COLOR_PEMBILANG, COLOR_PENYEBUT, forceFraction);
        }

        static MathPart numeratorValue(int value) {
            return term(value, 1, COLOR_PEMBILANG, COLOR_PEMBILANG, false);
        }

        static MathPart denominatorValue(int value) {
            return term(value, 1, COLOR_PENYEBUT, COLOR_PENYEBUT, false);
        }

        static MathPart operator(String operator, int color) {
            MathPart p = new MathPart();
            p.term = false;
            p.operator = operator;
            p.color = color;
            return p;
        }
    }

    /**
     * FormulaView — menggambar rumus pecahan secara VERTIKAL di dalam kotak.
     * isDiv=true  → a/b ÷ c/d = a/b × d/c
     * isDiv=false → a/b × c/d = (a×c)/(b×d)
     */
    private class FormulaView extends View {
        private final boolean isDiv;
        private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        FormulaView(Context context, boolean isDiv) {
            super(context);
            this.isDiv = isDiv;
            setWillNotDraw(false);
            setBackground(makeRounded(
                    Color.parseColor("#EEF2FF"), Color.parseColor("#A5B4FC"), 0, 1));
            textPaint.setTextAlign(Paint.Align.CENTER);
            textPaint.setFakeBoldText(true);
            linePaint.setStrokeWidth(dp(2));
            linePaint.setColor(COLOR_LINE_FRACTION);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float w = getWidth();
            float cy = getHeight() * 0.50f;

            textPaint.setTextSize(sp(18));

            if (isDiv) {
                // a/b ÷ c/d = a/b × d/c
                drawFrac(canvas, w * 0.10f, cy, "a", "b");
                drawOp(canvas,  w * 0.22f, cy, "÷");
                drawFrac(canvas, w * 0.33f, cy, "c", "d");
                drawOp(canvas,  w * 0.44f, cy, "=");
                drawFrac(canvas, w * 0.55f, cy, "a", "b");
                drawOp(canvas,  w * 0.66f, cy, "×");
                drawFrac(canvas, w * 0.77f, cy, "d", "c");
            } else {
                // a/b × c/d = (a×c)/(b×d)
                // a/b  ×  c/d  =  a×c / b×d
                drawFrac(canvas, w * 0.10f, cy, "a", "b");
                drawOp(canvas,  w * 0.22f, cy, "×");
                drawFrac(canvas, w * 0.34f, cy, "c", "d");
                drawOp(canvas,  w * 0.48f, cy, "=");
                drawFrac(canvas, w * 0.68f, cy, "a×c", "b×d");
            }
        }

        /** Gambar pecahan vertikal: huruf atas — garis LURUS PANJANG — huruf bawah */
        private void drawFrac(Canvas canvas, float cx, float cy, String top, String bot) {
            float gap = dp(6);

            Rect rt = new Rect();
            Rect rb = new Rect();
            textPaint.getTextBounds(top, 0, top.length(), rt);
            textPaint.getTextBounds(bot, 0, bot.length(), rb);

            // Garis selebar teks terpanjang + padding lebih besar agar terlihat panjang & lurus
            float lw = Math.max(rt.width(), rb.width()) + dp(16);

            float lineY = cy;
            float numY  = lineY - gap;
            float denY  = lineY + rb.height() + gap + dp(2);

            textPaint.setColor(COLOR_PEMBILANG);
            canvas.drawText(top, cx, numY, textPaint);

            linePaint.setColor(COLOR_LINE_FRACTION);
            canvas.drawLine(cx - lw / 2f, lineY, cx + lw / 2f, lineY, linePaint);

            textPaint.setColor(COLOR_PENYEBUT);
            canvas.drawText(bot, cx, denY, textPaint);
        }

        /** Gambar operator teks biasa (÷, ×, =) */
        private void drawOp(Canvas canvas, float cx, float cy, String op) {
            textPaint.setColor(COLOR_OPERATOR);
            Rect b = new Rect();
            textPaint.getTextBounds(op, 0, op.length(), b);
            canvas.drawText(op, cx, cy + b.height() / 2f, textPaint);
        }
    }

    /**
     * MultiplyStepView — menggambar langkah 3 perkalian:
     *   = (p1 × p2)   → merah         = rawNum
     *     ----------                   --------
     *     (q1 × q2)   → hijau           rawDen
     */
    private class MultiplyStepView extends View {
        private final int p1, p2, q1, q2, rawNum, rawDen;
        private final Paint pRed   = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint pGreen = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint pBlack = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint pLine  = new Paint(Paint.ANTI_ALIAS_FLAG);

        MultiplyStepView(Context ctx, int p1, int p2, int q1, int q2, int rn, int rd) {
            super(ctx);
            this.p1 = p1; this.p2 = p2; this.q1 = q1; this.q2 = q2;
            this.rawNum = rn; this.rawDen = rd;
            setWillNotDraw(false);

            for (Paint p : new Paint[]{pRed, pGreen, pBlack}) {
                p.setFakeBoldText(true);
                p.setTextAlign(Paint.Align.CENTER);
                p.setTextSize(sp(18));
                p.setAntiAlias(true);
            }
            pRed.setColor(COLOR_PEMBILANG);
            pGreen.setColor(COLOR_PENYEBUT);
            pBlack.setColor(COLOR_OPERATOR);

            pLine.setStrokeWidth(dp(2));
            pLine.setColor(COLOR_LINE_FRACTION);
            pLine.setAntiAlias(true);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float w = getWidth();
            float cy = getHeight() * 0.50f;
            float gap = dp(7);

            // Ukur teks untuk garis lurus
            String numStr = p1 + " × " + p2;
            String denStr = q1 + " × " + q2;
            String resNumStr = String.valueOf(rawNum);
            String resDenStr = String.valueOf(rawDen);

            Rect rn = new Rect(); pRed.getTextBounds(numStr, 0, numStr.length(), rn);
            Rect rd = new Rect(); pGreen.getTextBounds(denStr, 0, denStr.length(), rd);
            Rect rrn = new Rect(); pRed.getTextBounds(resNumStr, 0, resNumStr.length(), rrn);
            Rect rrd = new Rect(); pGreen.getTextBounds(resDenStr, 0, resDenStr.length(), rrd);

            float lw1 = Math.max(rn.width(), rd.width()) + dp(12);
            float lw2 = Math.max(rrn.width(), rrd.width()) + dp(12);

            // Posisi x: = (p1×p2)/(q1×q2)  =  rawNum/rawDen
            float cx1 = w * 0.38f;  // pecahan kiri
            float cx2 = w * 0.78f;  // pecahan kanan
            float xEq1 = w * 0.15f; // tanda =
            float xEq2 = w * 0.60f; // tanda =

            float lineY = cy;
            float numY  = lineY - gap;
            float denY  = lineY + rd.height() + gap + dp(2);

            // Tanda "=" pertama
            Rect be = new Rect(); pBlack.getTextBounds("=", 0, 1, be);
            canvas.drawText("=", xEq1, cy + be.height() / 2f, pBlack);

            // (p1 × p2) merah di atas
            canvas.drawText(numStr, cx1, numY, pRed);
            // garis
            canvas.drawLine(cx1 - lw1 / 2f, lineY, cx1 + lw1 / 2f, lineY, pLine);
            // (q1 × q2) hijau di bawah
            canvas.drawText(denStr, cx1, denY, pGreen);

            // Tanda "=" kedua
            canvas.drawText("=", xEq2, cy + be.height() / 2f, pBlack);

            // rawNum merah di atas
            canvas.drawText(resNumStr, cx2, numY, pRed);
            // garis
            canvas.drawLine(cx2 - lw2 / 2f, lineY, cx2 + lw2 / 2f, lineY, pLine);
            // rawDen hijau di bawah
            canvas.drawText(resDenStr, cx2, denY, pGreen);
        }
    }

    /**
     * Ilustrasi pembilang / penyebut.

     */
    private class FractionIntroView extends View {
        private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        FractionIntroView(Context context) {
            super(context);
            setWillNotDraw(false);
            textPaint.setTextAlign(Paint.Align.CENTER);
            textPaint.setFakeBoldText(true);
            textPaint.setTextSize(sp(18));
            linePaint.setStrokeWidth(dp(2));
            linePaint.setColor(COLOR_LINE_FRACTION);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);

            float w = getWidth();
            float centerX = w * 0.50f;
            float centerY = getHeight() * 0.47f;
            float lineWidth = dp(54);
            float gap = dp(8);

            textPaint.setTextSize(sp(22));
            textPaint.setTextAlign(Paint.Align.CENTER);

            textPaint.setColor(COLOR_PEMBILANG);
            canvas.drawText("1", centerX, centerY - gap, textPaint);

            canvas.drawLine(centerX - lineWidth / 2f, centerY, centerX + lineWidth / 2f, centerY, linePaint);

            textPaint.setColor(COLOR_PENYEBUT);
            canvas.drawText("3", centerX, centerY + dp(28), textPaint);

            textPaint.setTextSize(sp(14));
            textPaint.setTextAlign(Paint.Align.RIGHT);
            textPaint.setColor(COLOR_PEMBILANG);
            canvas.drawText("Pembilang", centerX - dp(42), centerY - dp(10), textPaint);
            textPaint.setColor(COLOR_PENYEBUT);
            canvas.drawText("Penyebut", centerX - dp(42), centerY + dp(30), textPaint);

            textPaint.setTextAlign(Paint.Align.LEFT);
            textPaint.setColor(COLOR_OPERATOR);
        }
    }

    /**
     * Menggambar ekspresi matematika dengan pecahan VERTIKAL
     * (pembilang di atas — garis horizontal — penyebut di bawah).
     */
    private class MathExpressionView extends View {
        private final MathPart[] parts;
        private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        MathExpressionView(Context context, MathPart... parts) {
            super(context);
            this.parts = parts == null ? new MathPart[0] : parts;
            setWillNotDraw(false);
            textPaint.setTextAlign(Paint.Align.CENTER);
            textPaint.setFakeBoldText(true);
            textPaint.setTextSize(sp(20));
            linePaint.setStrokeWidth(dp(2));
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            if (parts.length == 0) return;

            float centerY = getHeight() * 0.50f;
            float totalWidth = 0;
            for (MathPart part : parts) totalWidth += getPartWidth(part);

            float x = (getWidth() - totalWidth) / 2f;
            for (MathPart part : parts) {
                float width = getPartWidth(part);
                float cx = x + width / 2f;
                if (part.term) drawTerm(canvas, cx, centerY, part);
                else drawOperator(canvas, cx, centerY, part.operator, part.color);
                x += width;
            }
        }

        private float getPartWidth(MathPart part) {
            if (!part.term) return dp(38);
            if (part.denominator == 1 && !part.forceFraction) return dp(46);
            // Hitung lebar dinamis: ambil digit terpanjang antara pembilang & penyebut
            // digit 1 = dp(52), digit 2 = dp(62), digit 3+ = dp(72)
            int numLen = String.valueOf(part.numerator).length();
            int denLen = String.valueOf(part.denominator).length();
            int maxLen = Math.max(numLen, denLen);
            if (maxLen == 1) return dp(52);
            if (maxLen == 2) return dp(62);
            return dp(72);
        }

        private void drawTerm(Canvas canvas, float cx, float cy, MathPart part) {
            if (part.denominator == 1 && !part.forceFraction) {
                // Angka tunggal — rata tengah vertikal
                textPaint.setColor(part.numeratorColor);
                String value = String.valueOf(part.numerator);
                Rect bounds = new Rect();
                textPaint.getTextBounds(value, 0, value.length(), bounds);
                canvas.drawText(value, cx, cy + bounds.height() / 2f, textPaint);
                return;
            }

            // Pecahan vertikal: pembilang — garis LURUS PANJANG — penyebut
            String top    = String.valueOf(part.numerator);
            String bottom = String.valueOf(part.denominator);

            Rect topBounds    = new Rect();
            Rect bottomBounds = new Rect();
            textPaint.getTextBounds(top,    0, top.length(),    topBounds);
            textPaint.getTextBounds(bottom, 0, bottom.length(), bottomBounds);

            // Garis = lebar slot penuh (sama dengan getPartWidth) minus margin kecil
            float slotWidth = getPartWidth(part);
            float lineWidth = slotWidth - dp(8); // sedikit margin kiri-kanan

            float gap  = dp(7);
            float lineY = cy;
            float numY  = lineY - gap;
            float denY  = lineY + bottomBounds.height() + gap + dp(2);

            textPaint.setColor(part.numeratorColor);
            canvas.drawText(top, cx, numY, textPaint);

            linePaint.setColor(part.lineColor);
            canvas.drawLine(cx - lineWidth / 2f, lineY, cx + lineWidth / 2f, lineY, linePaint);

            textPaint.setColor(part.denominatorColor);
            canvas.drawText(bottom, cx, denY, textPaint);
        }

        private void drawOperator(Canvas canvas, float cx, float cy, String op, int color) {
            textPaint.setColor(color);
            String s = op == null ? "" : op;
            Rect bounds = new Rect();
            textPaint.getTextBounds(s, 0, s.length(), bounds);
            canvas.drawText(s, cx, cy + bounds.height() / 2f, textPaint);
        }
    }

    /** Tampilan persamaan soal: a/b OP c/d = hasil */
    private class EquationMateriView extends View {
        private final MateriExample example;
        private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        EquationMateriView(Context context, MateriExample example) {
            super(context);
            this.example = example;
            textPaint.setTextAlign(Paint.Align.CENTER);
            textPaint.setFakeBoldText(true);
            textPaint.setTextSize(sp(24));
            linePaint.setStrokeWidth(dp(2));
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float w = getWidth();
            float centerY = getHeight() * 0.50f;
            Fraction answer = example.calculateAnswer();

            drawFraction(canvas, w * 0.16f, centerY, example.p1, example.q1);
            drawOperator(canvas, w * 0.31f, centerY, example.operator);
            drawFraction(canvas, w * 0.46f, centerY, example.p2, example.q2);
            drawOperator(canvas, w * 0.61f, centerY, "=");
            drawFraction(canvas, w * 0.78f, centerY, answer.numerator, answer.denominator);
        }

        private void drawFraction(Canvas canvas, float cx, float cy, int num, int den) {
            linePaint.setColor(COLOR_LINE_FRACTION);
            if (den == 1) {
                textPaint.setColor(COLOR_PEMBILANG);
                String value = String.valueOf(num);
                Rect b = new Rect();
                textPaint.getTextBounds(value, 0, value.length(), b);
                canvas.drawText(value, cx, cy + b.height() / 2f, textPaint);
                return;
            }
            String top = String.valueOf(num);
            String bottom = String.valueOf(den);
            Rect bb = new Rect();
            textPaint.getTextBounds(bottom, 0, bottom.length(), bb);
            float lw = dp(46), gap = dp(8);
            float lineY = cy;
            float numY = lineY - gap;
            float denY = lineY + bb.height() + gap + dp(4);
            textPaint.setColor(COLOR_PEMBILANG);
            canvas.drawText(top, cx, numY, textPaint);
            canvas.drawLine(cx - lw / 2f, lineY, cx + lw / 2f, lineY, linePaint);
            textPaint.setColor(COLOR_PENYEBUT);
            canvas.drawText(bottom, cx, denY, textPaint);
        }

        private void drawOperator(Canvas canvas, float cx, float cy, String op) {
            textPaint.setColor(COLOR_OPERATOR);
            Rect b = new Rect();
            textPaint.getTextBounds(op, 0, op.length(), b);
            canvas.drawText(op, cx, cy + b.height() / 2f, textPaint);
        }
    }

    private static class MateriExample {
        String label, catatan, operator;
        int p1, q1, p2, q2;

        MateriExample(String label, int p1, int q1, String operator,
                      int p2, int q2, String catatan) {
            this.label    = label;
            this.p1       = p1;
            this.q1       = q1 == 0 ? 1 : q1;
            this.operator = (operator == null || operator.trim().isEmpty()) ? "×" : operator;
            this.p2       = p2;
            this.q2       = q2 == 0 ? 1 : q2;
            this.catatan  = catatan == null ? "" : catatan;
        }

        Fraction calculateAnswer() {
            if ("÷".equals(operator)) return new Fraction(p1 * q2, q1 * p2);
            return new Fraction(p1 * p2, q1 * q2);
        }
    }

    private static class Fraction {
        int numerator, denominator;

        Fraction(int numerator, int denominator) { this(numerator, denominator, true); }

        Fraction(int numerator, int denominator, boolean simplify) {
            if (denominator == 0) denominator = 1;
            if (simplify) {
                int fpb = gcd(Math.abs(numerator), Math.abs(denominator));
                numerator /= fpb;
                denominator /= fpb;
            }
            if (denominator < 0) { numerator *= -1; denominator *= -1; }
            this.numerator = numerator;
            this.denominator = denominator;
        }

        String inline() {
            return denominator == 1 ? String.valueOf(numerator) : numerator + "/" + denominator;
        }

        static int gcd(int a, int b) {
            if (b == 0) return a == 0 ? 1 : a;
            return gcd(b, a % b);
        }
    }
}
