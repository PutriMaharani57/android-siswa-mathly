package appmathly.quiz;

import android.app.Dialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class HalamanInformasiPembuat extends AppCompatActivity {

    private Button btnKembali;
    private TextView step1, step2, step3, step4, step5, step6;

    private static final int PINK = Color.parseColor("#E91E63");
    private static final int PINK_DARK = Color.parseColor("#C2185B");
    private static final int TEXT_DARK = Color.parseColor("#26364A");
    private static final int TEXT_BODY = Color.parseColor("#374151");
    private static final int BG_SOFT = Color.parseColor("#FFF5FA");

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_halaman_informasi_pembuat);

        bindViews();
        setupActions();
    }

    private void bindViews() {
        btnKembali = findViewById(R.id.btnKembali);

        step1 = findViewById(R.id.step1);
        step2 = findViewById(R.id.step2);
        step3 = findViewById(R.id.step3);
        step4 = findViewById(R.id.step4);
        step5 = findViewById(R.id.step5);
        step6 = findViewById(R.id.step6);
    }

    private void setupActions() {
        btnKembali.setOnClickListener(v -> finish());

        step1.setOnClickListener(v -> tampilkanPanduan(1));
        step2.setOnClickListener(v -> tampilkanPanduan(2));
        step3.setOnClickListener(v -> tampilkanPanduan(3));
        step4.setOnClickListener(v -> tampilkanPanduan(4));
        step5.setOnClickListener(v -> tampilkanPanduan(5));
        step6.setOnClickListener(v -> tampilkanPanduan(6));
    }

    private void tampilkanPanduan(int nomor) {
        int drawableId = getResources().getIdentifier("foto_" + nomor, "drawable", getPackageName());

        if (drawableId == 0) {
            Toast.makeText(this, "Foto panduan " + nomor + " belum ada di drawable.", Toast.LENGTH_SHORT).show();
            return;
        }

        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(14), dp(14), dp(14), dp(14));
        root.setBackground(makeRounded(Color.WHITE, Color.TRANSPARENT, 0, 0));

        TextView title = new TextView(this);
        title.setText("Panduan " + nomor);
        title.setTextColor(PINK);
        title.setTextSize(17);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setGravity(Gravity.CENTER);
        root.addView(title, matchWrap());

        TextView subTitle = new TextView(this);
        subTitle.setText(getJudulPanduan(nomor));
        subTitle.setTextColor(PINK);
        subTitle.setTextSize(16);
        subTitle.setTypeface(Typeface.DEFAULT_BOLD);
        subTitle.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams subLp = matchWrap();
        subLp.bottomMargin = dp(10);
        root.addView(subTitle, subLp);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(false);
        scroll.setScrollbarFadingEnabled(false);

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setGravity(Gravity.CENTER_HORIZONTAL);
        content.setPadding(0, 0, 0, dp(8));

        ImageView image = new ImageView(this);
        image.setImageResource(drawableId);
        image.setAdjustViewBounds(true);
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        image.setContentDescription("Foto panduan " + nomor);
        LinearLayout.LayoutParams imgLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        imgLp.leftMargin = dp(8);
        imgLp.rightMargin = dp(8);
        imgLp.bottomMargin = dp(12);
        content.addView(image, imgLp);

        LinearLayout analysisCard = new LinearLayout(this);
        analysisCard.setOrientation(LinearLayout.VERTICAL);
        analysisCard.setPadding(dp(12), dp(10), dp(12), dp(10));
        analysisCard.setBackground(makeRounded(BG_SOFT, Color.parseColor("#F8BBD0"), 14, 1));

        TextView analysisTitle = new TextView(this);
        analysisTitle.setText("Analisis tahap ini");
        analysisTitle.setTextColor(PINK_DARK);
        analysisTitle.setTextSize(14);
        analysisTitle.setTypeface(Typeface.DEFAULT_BOLD);
        analysisCard.addView(analysisTitle, matchWrap());

        TextView analysisText = new TextView(this);
        analysisText.setText(getAnalisisPanduan(nomor));
        analysisText.setTextColor(TEXT_BODY);
        analysisText.setTextSize(13);
        analysisText.setLineSpacing(dp(2), 1.08f);
        LinearLayout.LayoutParams textLp = matchWrap();
        textLp.topMargin = dp(6);
        analysisCard.addView(analysisText, textLp);

        LinearLayout.LayoutParams cardLp = matchWrap();
        cardLp.leftMargin = dp(6);
        cardLp.rightMargin = dp(6);
        cardLp.bottomMargin = dp(8);
        content.addView(analysisCard, cardLp);

        scroll.addView(content);
        LinearLayout.LayoutParams scrollLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
        );
        root.addView(scroll, scrollLp);

        Button btnTutup = new Button(this);
        btnTutup.setText("Tutup");
        btnTutup.setAllCaps(false);
        btnTutup.setTextColor(Color.WHITE);
        btnTutup.setTextSize(15);
        btnTutup.setTypeface(Typeface.DEFAULT_BOLD);
        btnTutup.setBackgroundResource(R.drawable.bg_button_pink);
        LinearLayout.LayoutParams btnLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(48)
        );
        btnLp.topMargin = dp(10);
        root.addView(btnTutup, btnLp);

        btnTutup.setOnClickListener(v -> dialog.dismiss());

        dialog.setContentView(root);
        dialog.setOnShowListener(d -> {
            Window window = dialog.getWindow();
            if (window != null) {
                window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
                int width = (int) (getResources().getDisplayMetrics().widthPixels * 0.92f);
                int height = (int) (getResources().getDisplayMetrics().heightPixels * 0.82f);
                window.setLayout(width, height);
            }
        });

        dialog.show();
    }

    private String getJudulPanduan(int nomor) {
        switch (nomor) {
            case 1:
                return "Login NISN & Kelas";
            case 2:
                return "Masuk Materi";
            case 3:
                return "Masuk Quiz Intro";
            case 4:
                return "Mulai Quiz Step By Step";
            case 5:
                return "Lihat Daftar Nilai";
            case 6:
                return "Informasi Pembuat";
            default:
                return "Panduan Aplikasi";
        }
    }

    private String getAnalisisPanduan(int nomor) {
        switch (nomor) {
            case 1:
                return "Pada tahap ini pengguna masuk ke aplikasi menggunakan NISN dan Nama Depan. Data ini dipakai agar hasil quiz dan daftar nilai tersimpan sesuai identitas siswa.";
            case 2:
                return "Setelah berhasil masuk, pengguna dapat melihat menu utama. Menu Profile menampilkan identitas siswa, sedangkan menu Materi digunakan untuk mempelajari konsep perkalian dan pembagian pecahan sebelum mengerjakan quiz.";
            case 3:
                return "Tahap ini mengarahkan pengguna ke halaman Quiz Intro. Di halaman tersebut siswa memilih jenis quiz, yaitu perkalian atau pembagian pecahan, serta melihat level yang sudah terbuka.";
            case 4:
                return "Pada tahap quiz, soal dikerjakan satu per satu. Level mudah memberi bantuan lengkap, level sedang memberi petunjuk singkat, sedangkan level sulit digunakan untuk menguji kemampuan tanpa petunjuk.";
            case 5:
                return "Menu Daftar Nilai menampilkan riwayat hasil quiz siswa. Dari halaman ini pengguna dapat melihat nilai, jumlah jawaban benar, status (meningkat, tetap, dan menurun), serta level yang sudah berhasil diselesaikan.";
            case 6:
                return "Halaman Informasi Pembuat berisi identitas pembuat aplikasi dan panduan penggunaan. Bagian ini membantu pengguna memahami alur aplikasi dari awal masuk sampai melihat hasil belajar.";
            default:
                return "Tahap ini berisi penjelasan penggunaan aplikasi Mathly.";
        }
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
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
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
