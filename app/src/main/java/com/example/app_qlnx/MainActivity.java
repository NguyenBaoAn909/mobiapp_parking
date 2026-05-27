package com.example.app_qlnx;

import android.Manifest;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.nfc.NfcAdapter;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.util.Base64;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.ToggleButton;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

import java.io.ByteArrayOutputStream;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {
    ConnectionClass connectionClass;
    Connection con;
    ResultSet rs;
    String name, str;
    String message;

    private TextView txtbs;
    private TextView txttgv;
    private TextView txttgr;
    private TextView txttien;
    private Button btnsta;
    private Button btnca;
    private ToggleButton togglebutton;
    private ImageView image;
    private EditText txtnfc;
    private Bitmap capturedBitmap;

    private String bsv;
    private String tg;
    private String bsr;
    private final ExecutorService executorService = Executors.newSingleThreadExecutor();
    //   private static final int REQUEST_IMAGE_CAPTURE = 1;
    private static final int CAMERA_PERMISSION_CODE = 100;
    private ActivityResultLauncher<Intent> cameraLauncher;
    //    private static final int REQUEST_CAMERA_PERMISSION = 100;
    private static String convertText;
    /* luu kq xl text*/
    private NfcAdapter nfcAdapter;
    private PendingIntent pendingIntent;
    private static String nfcId;
    private int check = 0;
    private Bitmap imageBitmap;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        connectionClass = new ConnectionClass();

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        /* mapping */
        txtbs = findViewById(R.id.txtbs);
        txttgv = findViewById(R.id.txttgv);
        txttgr = findViewById(R.id.txttgr);
        txttien = findViewById(R.id.txttien);
        txtnfc = findViewById(R.id.txtnfc);
        image = findViewById(R.id.imageView);
        ToggleButton tbvr = findViewById(R.id.tbvr);

        btnca = findViewById(R.id.btnca);
//        btnsta = findViewById(R.id.start);

        /*Assign a button press to the event*/
        btnca.setOnClickListener(v -> checkCameraPermission());
//        btnsta.setOnClickListener(v -> insertDataToMySQL());

        /*Register ActivityResultLauncher to receive results from the camera */
        /*Call the license plate recognition function*/
        /* time*/

        tbvr.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked) {
                // Toggle ở trạng thái ON ra
                check = 0;
            } else {
                // Toggle ở trạng thái OFF vao
                check = 1;
            }
        });

        cameraLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK && result.getData() != null)
                    {
                        Bundle extras = result.getData().getExtras();
                        if (extras != null)
                        {
                            imageBitmap = (Bitmap) extras.get("data");
                            if (imageBitmap != null)
                            {
                                ((TextView) findViewById(R.id.txtbs)).setText("");       // Biển số
                                ((TextView) findViewById(R.id.txttgr)).setText("");      // Thời gian ra
                                ((TextView) findViewById(R.id.txttgv)).setText("");
                                ((TextView) findViewById(R.id.txttien)).setText("");     // Tiền gửi xe
                                      // NFC ID (nếu cần reset)

                                image.setImageBitmap(imageBitmap); // Hiển thị ảnh lên ImageView
//                                extractPlateNumber(imageBitmap);  // Gọi hàm OCR nhận diện biển số
                                capturedBitmap = imageBitmap;
                                if (check == 1) {
                                    updateTimestamp_v();
                                    extractPlateNumber_v();

/*
                                    new Handler(Looper.getMainLooper()).postDelayed(() -> {

                                        String bienSo = txtbs.getText().toString().trim();
                                        String thoiGianVao = txttgv.getText().toString().trim();
                                        String nfcId = txtnfc.getText().toString().trim();

                                        if (!bienSo.isEmpty() && !thoiGianVao.isEmpty() && !nfcId.isEmpty()) {
                                            insertDataToMySQL();
                                        } else {
                                            Log.d("AutoInsert", "Thiếu dữ liệu: bienSo=" + bienSo + ", tgv=" + thoiGianVao + ", nfc=" + nfcId);
                                        }
                                    }, 300); // Delay 300ms để chờ extractPlateNumber() hoàn tất setText

*/
                                } else if (check == 0) {

                                    extractPlateNumber(imageBitmap);

                                    updateTimestamp_r();
                                    new Handler(Looper.getMainLooper()).postDelayed(() -> {
                                        // Việc cần làm sau khi trễ
                                        Log.d("Delay", "Đã trễ  ");
                                    }, 200);

                                    insertDataToMySQL_xr();

                                }

                            } else
                            {
                                Toast.makeText(this, "Không thể lấy ảnh", Toast.LENGTH_SHORT).show();
                            }
                        }
                    }
                }
        );


    }

    /* ______________________________________________ NFC________________________________________*/
    /*check if the devide supports NFC*/
/*
        nfcAdapter = NfcAdapter.getDefaultAdapter(this);
        if(nfcAdapter == null)
        {
            Toast.makeText(this, " Device not supports NFC", Toast.LENGTH_LONG).show();
            finish();
        }

//         intent configuration
        pendingIntent = PendingIntent.getActivity(
                this, 0,
                new Intent(this, getClass()).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_MUTABLE
        );

    }
//     read data from NFC and display it on textview
    @Override
    protected void onNewIntent(Intent intent)
    {
        super.onNewIntent(intent);
        if (NfcAdapter.ACTION_TAG_DISCOVERED.equals(intent.getAction()) ||
                NfcAdapter.ACTION_TECH_DISCOVERED.equals(intent.getAction()) ||
                NfcAdapter.ACTION_NDEF_DISCOVERED.equals(intent.getAction()))
        {
            Tag tag = intent.getParcelableExtra(NfcAdapter.EXTRA_TAG);
            if(tag != null)
            {
                byte[] tagId = tag.getId();
                String nfcData = bytesToHex(tagId);
                txtnfc.setText("NFC ID : " + nfcData);
            }
        }
    }
    private String bytesToHex(byte[] bytes)
    {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02X", b)); // Chuyển byte thành dạng HEX
        }
        return sb.toString();
    }

*/



    /*_________________________________update time_____________________________________________________*/

    private void updateTimestamp_v() {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
        String currentTime = sdf.format(new Date());
        txttgv.setText(currentTime);
    }

    private void updateTimestamp_r() {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
        String currentTime = sdf.format(new Date());
        txttgr.setText(currentTime);
    }

    /*_________________________________________CAMERA__________________________________________________*/
    /* check camera permission*/
    private void checkCameraPermission()
    {
        if (ContextCompat.checkSelfPermission(this, android.Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
        {
            openCamera(); // Nếu đã có quyền, mở camera
        } else
        {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CAMERA},CAMERA_PERMISSION_CODE);
        }
    }

    private void openCamera()
    {
        Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        if (intent.resolveActivity(getPackageManager()) != null)
        {
            cameraLauncher.launch(intent);
        } else
        {
            Toast.makeText(this, "Không tìm thấy ứng dụng camera!", Toast.LENGTH_SHORT).show();
        }
    }

    /*Handle the result of the camera permission request*/
    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults)
    {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == CAMERA_PERMISSION_CODE)
        {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED)
            {
                openCamera();
            } else
            {
                Toast.makeText(this, "Bạn cần cấp quyền camera để sử dụng tính năng này!", Toast.LENGTH_SHORT).show();
            }
        }
    }

    /* image processing*/
    /*
    public void extractPlateNumber(Bitmap imageBitmap) {
        if (imageBitmap == null) {
            Log.e("OCR", "Ảnh chụp bị null!");
            return;
        }

        InputImage image = InputImage.fromBitmap(imageBitmap, 0);
        TextRecognizer recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);

        recognizer.process(image)
                .addOnSuccessListener(result -> {
                    StringBuilder fullText = new StringBuilder();
                    for (Text.TextBlock block : result.getTextBlocks()) {
                        for (Text.Line line : block.getLines()) {
                            fullText.append(line.getText()).append(" ");
                        }
                    }

                    // Chuỗi nhận diện đầy đủ
                    String plateNumberRaw = fullText.toString().trim();

                    // Làm sạch chuỗi: chỉ giữ chữ và số, chuyển về chữ hoa, và loại bỏ khoảng trắng
                    String plateNumberClean = plateNumberRaw
                            .replaceAll("[^A-Za-z0-9]", "") // chỉ giữ chữ và số
                            .toUpperCase(Locale.ROOT)       // chuyển về chữ hoa
                            .trim();                        // loại bỏ khoảng trắng thừa

                    // Hiển thị kết quả đã làm sạch
                    txtbs.setText(plateNumberClean);
                })
                .addOnFailureListener(e -> {
                    Log.e("OCR", "Lỗi nhận diện biển số: " + e.getMessage());
                });
    }

*/
    public void extractPlateNumber(Bitmap imageBitmap) {
        if (imageBitmap == null) {
            Log.e("OCR", "Ảnh chụp bị null!");
            return;
        }

        InputImage image = InputImage.fromBitmap(imageBitmap, 0);
        TextRecognizer recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);

        recognizer.process(image)
                .addOnSuccessListener(result -> {
                    StringBuilder fullText = new StringBuilder();
                    for (Text.TextBlock block : result.getTextBlocks()) {
                        for (Text.Line line : block.getLines()) {
                            fullText.append(line.getText()).append(" ");
                        }
                    }

                    String plateNumberRaw = fullText.toString().trim();
                    String plateNumberClean = plateNumberRaw
                            .replaceAll("[^A-Za-z0-9]", "")
                            .toUpperCase(Locale.ROOT)
                            .trim();

                    continueXedira(plateNumberClean);

                    txtbs.setText(plateNumberClean);
                })
                .addOnFailureListener(e -> {
                    Log.e("OCR", "Lỗi nhận diện biển số: " + e.getMessage());
                });
    }

    public void extractPlateNumber_v() {
        if (imageBitmap == null) {
            Log.e("OCR", "Ảnh chụp bị null!");
            return;
        }

        InputImage image = InputImage.fromBitmap(imageBitmap, 0);
        TextRecognizer recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);

        recognizer.process(image)
                .addOnSuccessListener(result -> {
                    StringBuilder fullText = new StringBuilder();
                    for (Text.TextBlock block : result.getTextBlocks()) {
                        for (Text.Line line : block.getLines()) {
                            fullText.append(line.getText()).append(" ");
                        }
                    }

                    String plateNumberRaw = fullText.toString().trim();
                    String plateNumberClean = plateNumberRaw
                            .replaceAll("[^A-Za-z0-9]", "")
                            .toUpperCase(Locale.ROOT)
                            .trim();

                    continueXedivao(plateNumberClean);
                    txtbs.setText(plateNumberClean);
                })
                .addOnFailureListener(e -> {
                    Log.e("OCR", "Lỗi nhận diện biển số: " + e.getMessage());
                });
    }


    /*___________________________________________Base64____________________________________________________________*/
    private String bitmapToBase64(Bitmap bitmap) {
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.JPEG, 50, outputStream); // 50% chất lượng để giảm dung lượng
        byte[] imageBytes = outputStream.toByteArray();
        return Base64.encodeToString(imageBytes, Base64.DEFAULT);
    }

    /*_______________________________________tinh tien lam tron len  ___________________________________________________________*/

    private void tinhTien() {
        try {
            // Lấy thời gian vào và ra từ TextView
            String strThoiGianVao = txttgv.getText().toString().trim();
            String strThoiGianRa = txttgr.getText().toString().trim();

            // Định dạng chuẩn thời gian
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());

            // Chuyển chuỗi thành Timestamp
            Date dateVao = sdf.parse(strThoiGianVao);
            Date dateRa = sdf.parse(strThoiGianRa);

            if (dateVao == null || dateRa == null) {
                Toast.makeText(this, "Không thể phân tích thời gian!", Toast.LENGTH_SHORT).show();
                return;
            }

            Timestamp tgv = new Timestamp(dateVao.getTime());
            Timestamp tgr = new Timestamp(dateRa.getTime());

            // Tính chênh lệch thời gian (milliseconds)
            long durationMillis = tgr.getTime() - tgv.getTime();

            if (durationMillis < 0) {
                Toast.makeText(this, "Thời gian ra phải sau thời gian vào!", Toast.LENGTH_SHORT).show();
                return;
            }

            // Chuyển sang giờ và làm tròn lên
            double hours = durationMillis / (1000.0 * 60 * 60);
            int roundedHours = (int) Math.ceil(hours);

            // Tính tiền: mỗi giờ 1000 VNĐ
            int tien = roundedHours * 1000;

            // Hiển thị kết quả
            txttien.setText(tien + " VNĐ");

        } catch (ParseException e) {
            e.printStackTrace();
            Toast.makeText(this, "Lỗi định dạng thời gian!", Toast.LENGTH_SHORT).show();
        }
    }




    /* __________________________________lay thoi gian vao ra __________________________________________________*/

    /*
    private void Xedira() {
        extractPlateNumber(imageBitmap);
        Log.d("Xedira", "Hàm Xedira() bắt đầu");

        String nfcId = ((EditText) findViewById(R.id.txtnfc)).getText().toString().trim();
        String bienSo = ((TextView) findViewById(R.id.txtbs)).getText().toString().trim();
        Log.d("Xedira", "NFC ID: " + nfcId);
        Log.d("Xedira", "Biển số: " + bienSo);

        ExecutorService executor = Executors.newSingleThreadExecutor();
        executor.execute(() -> {
            Connection con;
            try {
                con = connectionClass.CONN();
                if (con == null) {
                    Log.e("Xedira", "Không thể kết nối DB");
                    runOnUiThread(() -> Toast.makeText(this, "Không thể kết nối cơ sở dữ liệu!", Toast.LENGTH_SHORT).show());
                    return;
                }
                Log.d("Xedira", "Đã kết nối DB");

                // Truy vấn với điều kiện AND: cả NFC_ID và BienSo đều phải trùng
                String checkQuery = "SELECT ThoiGianVao FROM startup_baiguixe WHERE NFC_ID = ? AND BienSoXe = ?";
                PreparedStatement checkStmt = con.prepareStatement(checkQuery);
                checkStmt.setString(1, nfcId);
                checkStmt.setString(2, bienSo);

                ResultSet rs = checkStmt.executeQuery();

                if (rs.next()) {
                    Log.d("Xedira", "Có dữ liệu từ DB (NFC + Biển số trùng)");
                    Timestamp thoiGianVao = rs.getTimestamp("ThoiGianVao");

                    SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
                    String formattedTime = sdf.format(thoiGianVao);

                    runOnUiThread(() -> {
                        StringBuilder asciiValues = new StringBuilder();
                        for (char c : formattedTime.toCharArray()) {
                            asciiValues.append((int) c).append(" ");
                        }
                        Log.d("Xedira", "Formatted Time: " + formattedTime);
                        Log.d("Xedira", "Formatted Time (ASCII): " + asciiValues.toString());
                        txttgv.setText(formattedTime);
                        tinhTien();
                    });
                } else {
                    Log.d("Xedira", "Không tìm thấy dữ liệu với NFC + Biển số khớp");
                    runOnUiThread(() -> Toast.makeText(this, "Không tìm thấy xe với NFC và biển số phù hợp!", Toast.LENGTH_SHORT).show());
                }

                rs.close();
                checkStmt.close();
                con.close();
            } catch (Exception e) {
                Log.e("Xedira", "Lỗi: " + e.getMessage(), e);
                runOnUiThread(() -> Toast.makeText(this, "Lỗi: " + e.getMessage(), Toast.LENGTH_LONG).show());
            }
        });
    }
*/
    private void continueXedira(String BienSo) {
        String nfcId = ((EditText) findViewById(R.id.txtnfc)).getText().toString().trim();
        Log.d("Xedira", "NFC ID: " + nfcId);
        Log.d("Xedira", "Biển số: " + BienSo);
        bsr = BienSo;

        ExecutorService executor = Executors.newSingleThreadExecutor();
        executor.execute(() -> {
            try {
                Connection con = connectionClass.CONN();
                if (con == null) {
                    runOnUiThread(() -> Toast.makeText(this, "Không thể kết nối cơ sở dữ liệu!", Toast.LENGTH_SHORT).show());
                    return;
                }

                String checkQuery = "SELECT ThoiGianVao FROM startup_baiguixe WHERE NFC_ID = ? AND BienSoXe = ?";
                PreparedStatement checkStmt = con.prepareStatement(checkQuery);
                checkStmt.setString(1, nfcId);
                checkStmt.setString(2, BienSo);

                ResultSet rs = checkStmt.executeQuery();

                if (rs.next()) {
                    Timestamp thoiGianVao = rs.getTimestamp("ThoiGianVao");

                    String formattedTime = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(thoiGianVao);
                    runOnUiThread(() -> {
                        tg = formattedTime;
                        txttgv.setText(formattedTime);
                        tinhTien();
                    });
                } else {
                    runOnUiThread(() -> Toast.makeText(this, "Không tìm thấy xe với NFC và biển số phù hợp!", Toast.LENGTH_SHORT).show());
                }

                rs.close();
                checkStmt.close();
                con.close();
            } catch (Exception e) {
                Log.e("Xedira", "Lỗi: " + e.getMessage(), e);
                runOnUiThread(() -> Toast.makeText(this, "Lỗi: " + e.getMessage(), Toast.LENGTH_LONG).show());
            }
        });
    }

    private void continueXedivao(String bienSo) {

        String thoiGianVao = txttgv.getText().toString().trim();
        String nfcId = txtnfc.getText().toString().trim();
        Log.d("Xedivao", "Bien so: " + bienSo);
        bsv = bienSo;

        if (!bienSo.isEmpty() && !thoiGianVao.isEmpty() && !nfcId.isEmpty()) {
            insertDataToMySQL();
        } else {
            Log.d("AutoInsert", "Thiếu dữ liệu: bienSo=" + bienSo + ", tgv=" + thoiGianVao + ", nfc=" + nfcId);
        }
    }


    /* _______________________________insertdata___________________________________________*/
    private void insertDataToMySQL() {
        String nfcId = ((EditText) findViewById(R.id.txtnfc)).getText().toString().trim();
//        String bienSoXe = ((TextView) findViewById(R.id.txtbs)).getText().toString().trim();
        String bienSoXe = bsv;
        String thoiGianVao = ((TextView) findViewById(R.id.txttgv)).getText().toString().trim();
        String thoiGianRa = ((TextView) findViewById(R.id.txttgr)).getText().toString().trim();

        String tienGuiXe = ((TextView) findViewById(R.id.txttien)).getText().toString().trim();

        // ✨ Lấy chuỗi Base64 từ ảnh
        final String anhXeVaoBase64 =
                (capturedBitmap != null)
                        ? bitmapToBase64(capturedBitmap)                        : "";

        ExecutorService executorService = Executors.newSingleThreadExecutor();
        executorService.execute(() -> {
            Connection con;
            try {
                con = connectionClass.CONN();
                if (con == null) {
                    message = "Không thể kết nối đến MySQL!";
                } else {
                    String query = "INSERT INTO startup_baiguixe (NFC_ID, BienSoXe, ThoiGianVao, ThoiGianRa, TienGuiXe, AnhXeVao) VALUES (?, ?, ?, ?, ?, ?)";
                    PreparedStatement stmt = con.prepareStatement(query);
                    stmt.setString(1, nfcId);
                    stmt.setString(2, bienSoXe);
                    stmt.setString(3, thoiGianVao);
                    if (thoiGianRa.isEmpty()) {
                        stmt.setNull(4, java.sql.Types.TIMESTAMP);
                    } else {
                        stmt.setString(4, thoiGianRa);
                    }

                    //stmt.setString(5, tienGuiXe);
                    // 🛠 Xử lý đặc biệt cho TienGuiXe:
                    if (tienGuiXe.isEmpty()) {
                        stmt.setInt(5, 0);  // nếu trống, ghi 0
                    } else {
                        stmt.setInt(5, Integer.parseInt(tienGuiXe));  // nếu có số, ghi số đó
                    }
                    stmt.setString(6,anhXeVaoBase64);  // <-- đưa chuỗi Base64 vào

                    int result = stmt.executeUpdate();
                    if (result > 0) {
                        message = "Xe đi vào!";
                    } else {
                        message = "Lỗi hệ thống !";
                    }

                    stmt.close();
                    con.close();
                }
            } catch (Exception e) {
                e.printStackTrace();
                message = "Lỗi hệ thống: " + e.getMessage();
            }

            runOnUiThread(() -> Toast.makeText(MainActivity.this, message, Toast.LENGTH_SHORT).show());
        });
    }

    private void insertDataToMySQL_xr() {
        String nfcId = ((EditText) findViewById(R.id.txtnfc)).getText().toString().trim();
        String bienSoXe = ((TextView) findViewById(R.id.txtbs)).getText().toString().trim();
//        String bienSoXe = bsr;
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            // Việc cần làm sau khi trễ
            Log.d("Delay", "Đã trễ  ");
        }, 200);
        String thoiGianVao = ((TextView) findViewById(R.id.txttgv)).getText().toString().trim();
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            // Việc cần làm sau khi trễ
            Log.d("Delay", "Đã trễ  ");
        }, 100);
        String thoiGianRa = ((TextView) findViewById(R.id.txttgr)).getText().toString().trim();

        String tienGuiXe = ((TextView) findViewById(R.id.txttien)).getText().toString().trim();

        // ✨ Lấy chuỗi Base64 từ ảnh
        final String anhXeVaoBase64 =
                (capturedBitmap != null)
                        ? bitmapToBase64(capturedBitmap)                        : "";

        ExecutorService executorService = Executors.newSingleThreadExecutor();
        executorService.execute(() -> {
            Connection con;
            try {
                con = connectionClass.CONN();
                if (con == null) {
                    message = "Không thể kết nối đến MySQL!";
                } else {
                    String query = "INSERT INTO startup_baiguixe (NFC_ID, BienSoXe, ThoiGianVao, ThoiGianRa, TienGuiXe, AnhXeVao) VALUES (?, ?, ?, ?, ?, ?)";
                    PreparedStatement stmt = con.prepareStatement(query);
                    stmt.setString(1, nfcId);
                    stmt.setString(2, bienSoXe);
                    stmt.setString(3, thoiGianVao);
                    if (thoiGianRa.isEmpty()) {
                        stmt.setNull(4, java.sql.Types.TIMESTAMP);
                    } else {
                        stmt.setString(4, thoiGianRa);
                    }

                    //stmt.setString(5, tienGuiXe);
                    // 🛠 Xử lý đặc biệt cho TienGuiXe:
                    if (tienGuiXe.isEmpty()) {
                        stmt.setInt(5, 0);  // nếu trống, ghi 0
                    } else {
                        stmt.setInt(5, Integer.parseInt(tienGuiXe));  // nếu có số, ghi số đó
                    }
                    stmt.setString(6,anhXeVaoBase64);  // <-- đưa chuỗi Base64 vào

                    int result = stmt.executeUpdate();
                    if (result > 0) {
                        message = "Xe đi vào!";
                    } else {
                        message = "Lỗi hệ thống !";
                    }

                    stmt.close();
                    con.close();
                }
            } catch (Exception e) {
                e.printStackTrace();
                message = "Lỗi hệ thống: " + e.getMessage();
            }

            runOnUiThread(() -> Toast.makeText(MainActivity.this, message, Toast.LENGTH_SHORT).show());
        });
    }

}