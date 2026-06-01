package appmathly.quiz;


import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatButton;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class HalamanProfile extends AppCompatActivity {

    private TextView tvNama, tvNISN, tvKelas;
    private ImageView imgProfile;
    private AppCompatButton btnKembali;

    private FirebaseFirestore db;

    private String nisnAktif = "";
    private String docIdSiswa = "";

    private static final String TAG = "HalamanProfile";

    // Cloud name kamu
    private static final String CLOUD_NAME = CloudinaryConfig.CLOUD_NAME;
    private static final String UPLOAD_PRESET = CloudinaryConfig.UPLOAD_PRESET;

    private static final OkHttpClient client = new OkHttpClient();

    private final ActivityResultLauncher<String> pickImageLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    imgProfile.setImageURI(uri);
                    uploadImageToCloudinary(uri);
                } else {
                    Toast.makeText(this, "Gambar tidak dipilih", Toast.LENGTH_SHORT).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_halaman_profile);

        tvNama = findViewById(R.id.tvNama);
        tvNISN = findViewById(R.id.tvNISN);
        tvKelas = findViewById(R.id.tvKelas);
        imgProfile = findViewById(R.id.imgProfile);
        btnKembali = findViewById(R.id.btnKembali);

        db = FirebaseFirestore.getInstance();

        String nisn = getIntent().getStringExtra("NISN");
        String kelas = getIntent().getStringExtra("KELAS");

        if (nisn == null) nisn = "";
        if (kelas == null) kelas = "";

        nisnAktif = nisn.trim();

        tvNISN.setText("NISN : " + nisnAktif);
        tvKelas.setText("Kelas : " + kelas);

        ambilDataSiswa(nisnAktif);

        btnKembali.setOnClickListener(v -> finish());

        imgProfile.setOnClickListener(v -> {
            if (docIdSiswa == null || docIdSiswa.isEmpty()) {
                Toast.makeText(this, "Data siswa belum ditemukan", Toast.LENGTH_SHORT).show();
                return;
            }

            pickImageLauncher.launch("image/*");
        });
    }

    private void ambilDataSiswa(String nisn) {
        if (nisn == null || nisn.isEmpty()) {
            Toast.makeText(this, "NISN kosong", Toast.LENGTH_SHORT).show();
            return;
        }

        db.collection("siswa")
                .whereEqualTo("nisn", nisn)
                .limit(1)
                .get()
                .addOnSuccessListener(query -> {
                    if (!query.isEmpty()) {
                        DocumentSnapshot doc = query.getDocuments().get(0);
                        docIdSiswa = doc.getId();

                        String nama = doc.getString("namaLengkap");
                        String nisnDb = doc.getString("nisn");
                        String kelasDb = doc.getString("kelas");
                        String fotoUrl = doc.getString("fotoUrl");

                        tvNama.setText("Nama : " + (nama != null ? nama : "-"));
                        tvNISN.setText("NISN : " + (nisnDb != null ? nisnDb : "-"));
                        tvKelas.setText("Kelas : " + (kelasDb != null ? kelasDb : "-"));

                        if (fotoUrl != null && !fotoUrl.isEmpty()) {
                            Glide.with(this)
                                    .load(fotoUrl)
                                    .skipMemoryCache(true)
                                    .diskCacheStrategy(DiskCacheStrategy.NONE)
                                    .into(imgProfile);
                        }

                        Log.d(TAG, "Data siswa ditemukan. Document ID: " + docIdSiswa);

                    } else {
                        tvNama.setText("Nama : Data tidak ditemukan");
                        Toast.makeText(this, "Data siswa tidak ditemukan", Toast.LENGTH_SHORT).show();
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Gagal mengambil data siswa", e);
                    Toast.makeText(this, "Gagal mengambil data siswa: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }

    private void uploadImageToCloudinary(Uri imageUri) {
        if (docIdSiswa == null || docIdSiswa.isEmpty()) {
            return;
        }

        new Thread(() -> {
            try {
                runOnUiThread(() ->
                        Toast.makeText(this, "Mengupload foto...", Toast.LENGTH_SHORT).show()
                );

                InputStream inputStream = getContentResolver().openInputStream(imageUri);

                if (inputStream == null) {
                    throw new Exception("File tidak bisa dibaca");
                }

                // 🔥 FIX: resize biar tidak crash
                BitmapFactory.Options options = new BitmapFactory.Options();
                options.inSampleSize = 2;

                Bitmap bitmap = BitmapFactory.decodeStream(inputStream, null, options);

                if (bitmap == null) {
                    throw new Exception("Bitmap gagal dibuat");
                }

                ByteArrayOutputStream baos = new ByteArrayOutputStream();
                bitmap.compress(Bitmap.CompressFormat.JPEG, 70, baos);
                byte[] imageBytes = baos.toByteArray();

                String fileName = "profile_" + System.currentTimeMillis() + ".jpg";

                RequestBody requestBody = new MultipartBody.Builder()
                        .setType(MultipartBody.FORM)
                        .addFormDataPart(
                                "file",
                                fileName,
                                RequestBody.create(imageBytes, MediaType.parse("image/jpeg"))
                        )
                        .addFormDataPart("upload_preset", UPLOAD_PRESET)
                        .build();

                String url = "https://api.cloudinary.com/v1_1/" + CLOUD_NAME + "/image/upload";

                Request request = new Request.Builder()
                        .url(url)
                        .post(requestBody)
                        .build();

                Response response = client.newCall(request).execute();
                String res = response.body() != null ? response.body().string() : "";

                Log.e(TAG, "RESPONSE: " + res);

                if (!response.isSuccessful()) {
                    throw new Exception("Gagal upload: " + res);
                }

                JSONObject json = new JSONObject(res);

                String imageUrl = json.getString("secure_url");
                String publicId = json.getString("public_id");

                saveUrlToFirestore(imageUrl, publicId);

            } catch (Exception e) {
                Log.e(TAG, "UPLOAD ERROR", e);

                runOnUiThread(() ->
                        Toast.makeText(this, "Upload gagal: " + e.getMessage(), Toast.LENGTH_LONG).show()
                );
            }
        }).start();
    }

    private void saveUrlToFirestore(String imageUrl, String publicId) {
        Map<String, Object> updateData = new HashMap<>();
        updateData.put("fotoUrl", imageUrl);
        updateData.put("fotoPublicId", publicId);

        Log.d(TAG, "SAVE → docId: " + docIdSiswa);

        runOnUiThread(() -> {
            db.collection("siswa")
                    .document(docIdSiswa)
                    .set(updateData, com.google.firebase.firestore.SetOptions.merge()) // 🔥 FIX
                    .addOnSuccessListener(unused -> {
                        Glide.with(this)
                                .load(imageUrl)
                                .skipMemoryCache(true)
                                .diskCacheStrategy(DiskCacheStrategy.NONE)
                                .into(imgProfile);

                        Toast.makeText(this, "Foto berhasil disimpan", Toast.LENGTH_SHORT).show();
                        Log.d(TAG, "Firestore SUCCESS: " + imageUrl);
                    })
                    .addOnFailureListener(e -> {
                        Log.e(TAG, "Firestore GAGAL TOTAL", e);

                        Toast.makeText(
                                this,
                                "Gagal simpan Firestore: " + e.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();
                    });
        });
    }
}