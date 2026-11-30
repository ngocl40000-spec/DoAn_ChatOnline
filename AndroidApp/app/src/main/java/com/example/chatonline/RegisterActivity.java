
package com.example.chatonline;

import android.os.Bundle;
import android.view.WindowManager;
import android.util.Patterns;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;

import org.json.JSONObject;

public class RegisterActivity extends AppCompatActivity {

    private EditText edtFullName;
    private EditText edtEmail;
    private EditText edtPassword;
    private EditText edtConfirmPassword;

    private Button btnRegister;
    private TextView tvGoLogin;

    private RequestQueue requestQueue;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        getWindow().setSoftInputMode(
                WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
        );

        // Anh xa cac thanh phan giao dien
        edtFullName = findViewById(R.id.edtFullName);
        edtEmail = findViewById(R.id.edtEmail);
        edtPassword = findViewById(R.id.edtPassword);
        edtConfirmPassword = findViewById(R.id.edtConfirmPassword);

        btnRegister = findViewById(R.id.btnRegister);
        tvGoLogin = findViewById(R.id.tvGoLogin);

        // Kiem tra ID giao dien
        if (edtFullName == null ||
                edtEmail == null ||
                edtPassword == null ||
                edtConfirmPassword == null ||
                btnRegister == null ||
                tvGoLogin == null) {

            Toast.makeText(
                    this,
                    "Loi giao dien dang ky: ID khong khop!",
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        // Khoi tao Volley
        requestQueue = Volley.newRequestQueue(
                getApplicationContext()
        );

        // Su kien nut dang ky
        btnRegister.setOnClickListener(v -> registerAccount());

        // Quay lai man hinh dang nhap
        tvGoLogin.setOnClickListener(v -> finish());
    }

    // Kiem tra thong tin dang ky
    private void registerAccount() {

        String fullName = edtFullName.getText().toString().trim();
        String email = edtEmail.getText().toString().trim();
        String password = edtPassword.getText().toString();
        String confirmPassword =
                edtConfirmPassword.getText().toString();

        if (fullName.isEmpty()) {
            edtFullName.setError("Vui long nhap ho ten");
            edtFullName.requestFocus();
            return;
        }

        if (email.isEmpty()) {
            edtEmail.setError("Vui long nhap email");
            edtEmail.requestFocus();
            return;
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            edtEmail.setError("Email khong hop le");
            edtEmail.requestFocus();
            return;
        }

        if (password.isEmpty()) {
            edtPassword.setError("Vui long nhap mat khau");
            edtPassword.requestFocus();
            return;
        }

        if (password.length() < 6) {
            edtPassword.setError(
                    "Mat khau phai co it nhat 6 ky tu"
            );
            edtPassword.requestFocus();
            return;
        }

        if (confirmPassword.isEmpty()) {
            edtConfirmPassword.setError(
                    "Vui long xac nhan mat khau"
            );
            edtConfirmPassword.requestFocus();
            return;
        }

        if (!password.equals(confirmPassword)) {
            edtConfirmPassword.setError(
                    "Mat khau xac nhan khong khop"
            );
            edtConfirmPassword.requestFocus();
            return;
        }

        // Gui yeu cau dang ky
        sendRegisterRequest(fullName, email, password);
    }

    // Gui du lieu den Backend
    private void sendRegisterRequest(
            String fullName,
            String email,
            String password
    ) {

        btnRegister.setEnabled(false);
        btnRegister.setText("DANG DANG KY...");

        try {

            JSONObject data = new JSONObject();

            // Du lieu phai khop voi authController.js
            data.put("username", email);
            data.put("full_name", fullName);
            data.put("email", email);
            data.put("password", password);
            data.put("phone", "");

            String url = ApiConfig.REGISTER_URL;

            JsonObjectRequest request = new JsonObjectRequest(
                    Request.Method.POST,
                    url,
                    data,

                    // Dang ky thanh cong
                    response -> {

                        btnRegister.setEnabled(true);
                        btnRegister.setText("ĐĂNG KÝ");

                        String message = response.optString(
                                "message",
                                "Dang ky thanh cong!"
                        );

                        Toast.makeText(
                                RegisterActivity.this,
                                message,
                                Toast.LENGTH_LONG
                        ).show();

                        // Quay lai man hinh dang nhap
                        finish();
                    },

                    // Dang ky that bai
                    error -> {

                        btnRegister.setEnabled(true);
                        btnRegister.setText("ĐĂNG KÝ");

                        String message =
                                "Khong the ket noi Backend";

                        if (error.networkResponse != null &&
                                error.networkResponse.data != null) {

                            try {

                                String body = new String(
                                        error.networkResponse.data,
                                        java.nio.charset.StandardCharsets.UTF_8
                                );

                                JSONObject errorObject =
                                        new JSONObject(body);

                                message = errorObject.optString(
                                        "message",
                                        "Dang ky that bai"
                                );

                            } catch (Exception e) {
                                message = "Loi phan hoi tu may chu";
                            }
                        }

                        Toast.makeText(
                                RegisterActivity.this,
                                message,
                                Toast.LENGTH_LONG
                        ).show();
                    }
            );

            request.setShouldCache(false);
            requestQueue.add(request);

        } catch (Exception e) {

            btnRegister.setEnabled(true);
            btnRegister.setText("ĐĂNG KÝ");

            Toast.makeText(
                    RegisterActivity.this,
                    "Loi: " + e.getMessage(),
                    Toast.LENGTH_LONG
            ).show();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();

        if (requestQueue != null) {
            requestQueue.cancelAll(this);
        }
    }
}
