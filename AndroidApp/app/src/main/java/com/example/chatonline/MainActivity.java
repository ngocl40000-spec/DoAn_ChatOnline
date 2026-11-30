
package com.example.chatonline;

import android.os.Bundle;
import android.content.Intent;
import android.content.SharedPreferences;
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

public class MainActivity extends AppCompatActivity {

    private EditText edtEmail, edtPassword;
    private Button btnLogin;
    private TextView tvGoRegister;
    private RequestQueue requestQueue;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        edtEmail = findViewById(R.id.edtEmail);
        edtPassword = findViewById(R.id.edtPassword);
        btnLogin = findViewById(R.id.btnLogin);
        tvGoRegister = findViewById(R.id.tvGoRegister);

        requestQueue = Volley.newRequestQueue(this);

        // Mở màn hình đăng ký
        tvGoRegister.setOnClickListener(v -> {
            Intent intent = new Intent(
                    MainActivity.this,
                    RegisterActivity.class
            );
            startActivity(intent);
        });

        // Xử lý đăng nhập
        btnLogin.setOnClickListener(v -> login());
    }

    private void login() {

        String email = edtEmail.getText().toString().trim();
        String password = edtPassword.getText().toString().trim();

        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this,
                    "Vui lòng nhập đầy đủ thông tin!",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            JSONObject jsonBody = new JSONObject();
            jsonBody.put("username", email);
            jsonBody.put("password", password);

            JsonObjectRequest request = new JsonObjectRequest(
                    Request.Method.POST,
                    ApiConfig.LOGIN_URL,
                    jsonBody,

                    response -> {

                        boolean success =
                                response.optBoolean("success", false);

                        if (success) {

                            String token =
                                    response.optString("token", "");

                            JSONObject user =
                                    response.optJSONObject("user");

                            // Lưu phiên đăng nhập
                            SharedPreferences preferences =
                                    getSharedPreferences(
                                            "ChatOnline",
                                            MODE_PRIVATE
                                    );

                            SharedPreferences.Editor editor =
                                    preferences.edit();

                            editor.putString("token", token);
                            editor.putBoolean("isLoggedIn", true);

                            if (user != null) {
                                editor.putString(
                                        "user",
                                        user.toString()
                                );

                                editor.putInt(
                                        "user_id",
                                        user.optInt(
                                                "id",
                                                user.optInt("user_id", 0)
                                        )
                                );
                            }

                            editor.apply();

                            // Chuyển sang màn hình chính
                            Intent intent = new Intent(
                                    MainActivity.this,
                                    HomeActivity.class
                            );

                            intent.setFlags(
                                    Intent.FLAG_ACTIVITY_NEW_TASK |
                                            Intent.FLAG_ACTIVITY_CLEAR_TASK
                            );

                            startActivity(intent);

                            // Kết thúc màn hình đăng nhập
                            finish();

                        } else {

                            String message = response.optString(
                                    "message",
                                    "Đăng nhập thất bại!"
                            );

                            Toast.makeText(
                                    MainActivity.this,
                                    message,
                                    Toast.LENGTH_SHORT
                            ).show();
                        }
                    },

                    error -> {
                        Toast.makeText(
                                MainActivity.this,
                                "Không thể kết nối máy chủ!",
                                Toast.LENGTH_LONG
                        ).show();
                    }
            );

            requestQueue.add(request);

        } catch (Exception e) {
            Toast.makeText(
                    this,
                    "Lỗi: " + e.getMessage(),
                    Toast.LENGTH_LONG
            ).show();
        }
    }
}
