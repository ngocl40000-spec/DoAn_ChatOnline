
package com.example.chatonline;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class CreateGroupActivity extends AppCompatActivity {

    private EditText edtGroupName;
    private ListView lvGroupUsers;
    private TextView tvSelectedCount;
    private Button btnCreateGroupConfirm;

    private ArrayList<JSONObject> users;
    private ArrayList<String> userNames;
    private ArrayAdapter<String> adapter;

    private String authToken = "";
    private int currentUserId = -1;

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_create_group);

        edtGroupName = findViewById(R.id.edtGroupName);
        lvGroupUsers = findViewById(R.id.lvGroupUsers);
        tvSelectedCount = findViewById(R.id.tvSelectedCount);
        btnCreateGroupConfirm = findViewById(R.id.btnCreateGroupConfirm);

        SharedPreferences prefs =
                getSharedPreferences("ChatOnline", MODE_PRIVATE);

        authToken = prefs.getString("token", "");

        try {
            JSONObject user = new JSONObject(
                    prefs.getString("user", "{}")
            );

            currentUserId = user.optInt(
                    "user_id",
                    user.optInt("id", -1)
            );

        } catch (Exception e) {
            currentUserId = -1;
        }

        if (authToken.isEmpty() || currentUserId <= 0) {
            Toast.makeText(
                    this,
                    "Vui lòng đăng nhập lại!",
                    Toast.LENGTH_LONG
            ).show();

            finish();
            return;
        }

        users = new ArrayList<>();
        userNames = new ArrayList<>();

        adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_list_item_multiple_choice,
                userNames
        );

        lvGroupUsers.setAdapter(adapter);
        lvGroupUsers.setChoiceMode(ListView.CHOICE_MODE_MULTIPLE);

        lvGroupUsers.setOnItemClickListener(
                (parent, view, position, id) -> updateSelectedCount()
        );

        btnCreateGroupConfirm.setOnClickListener(
                v -> validateAndCreateGroup()
        );

        loadUsers();
    }

    // Đọc danh sách ID đang được chọn trực tiếp từ ListView
    private ArrayList<Integer> getSelectedUserIds() {

        ArrayList<Integer> selectedIds = new ArrayList<>();
        Set<Integer> uniqueIds = new HashSet<>();

        for (int i = 0; i < users.size(); i++) {

            if (!lvGroupUsers.isItemChecked(i)) {
                continue;
            }

            JSONObject user = users.get(i);

            int userId = user.optInt(
                    "user_id",
                    user.optInt("id", -1)
            );

            if (userId > 0
                    && userId != currentUserId
                    && uniqueIds.add(userId)) {

                selectedIds.add(userId);
            }
        }

        return selectedIds;
    }

    private void updateSelectedCount() {

        ArrayList<Integer> selectedIds = getSelectedUserIds();

        tvSelectedCount.setText(
                "Đã chọn: " + selectedIds.size() + " thành viên"
        );
    }

    // Tải danh sách người dùng
    private void loadUsers() {

        executor.execute(() -> {

            HttpURLConnection connection = null;

            try {

                URL url = new URL(ApiConfig.USERS_URL);

                connection = (HttpURLConnection) url.openConnection();

                connection.setRequestMethod("GET");

                connection.setRequestProperty(
                        "Authorization",
                        "Bearer " + authToken
                );

                connection.setConnectTimeout(10000);
                connection.setReadTimeout(10000);

                int responseCode = connection.getResponseCode();

                InputStream inputStream =
                        responseCode >= 200 && responseCode < 300
                                ? connection.getInputStream()
                                : connection.getErrorStream();

                StringBuilder response = new StringBuilder();

                if (inputStream != null) {

                    BufferedReader reader = new BufferedReader(
                            new InputStreamReader(inputStream, "UTF-8")
                    );

                    String line;

                    while ((line = reader.readLine()) != null) {
                        response.append(line);
                    }

                    reader.close();
                }

                if (responseCode == 200) {

                    JSONObject json =
                            new JSONObject(response.toString());

                    JSONArray data = json.getJSONArray("users");

                    ArrayList<JSONObject> resultUsers =
                            new ArrayList<>();

                    ArrayList<String> resultNames =
                            new ArrayList<>();

                    for (int i = 0; i < data.length(); i++) {

                        JSONObject user = data.getJSONObject(i);

                        int userId = user.optInt("user_id", -1);

                        if (userId <= 0 || userId == currentUserId) {
                            continue;
                        }

                        String fullName = user.optString(
                                "full_name",
                                "Người dùng"
                        );

                        String email = user.optString("email", "");

                        resultUsers.add(user);

                        if (!email.isEmpty()) {
                            resultNames.add(fullName + "\n" + email);
                        } else {
                            resultNames.add(fullName);
                        }
                    }

                    runOnUiThread(() -> {

                        users.clear();
                        users.addAll(resultUsers);

                        userNames.clear();
                        userNames.addAll(resultNames);

                        adapter.notifyDataSetChanged();

                        updateSelectedCount();

                        if (users.isEmpty()) {
                            Toast.makeText(
                                    CreateGroupActivity.this,
                                    "Chưa có người dùng khác để chọn!",
                                    Toast.LENGTH_LONG
                            ).show();
                        }
                    });

                } else {

                    String error = response.toString();

                    runOnUiThread(() ->
                            Toast.makeText(
                                    CreateGroupActivity.this,
                                    "Lỗi tải người dùng: " + error,
                                    Toast.LENGTH_LONG
                            ).show()
                    );
                }

            } catch (Exception e) {

                runOnUiThread(() ->
                        Toast.makeText(
                                CreateGroupActivity.this,
                                "Lỗi kết nối: " + e.getMessage(),
                                Toast.LENGTH_LONG
                        ).show()
                );

            } finally {

                if (connection != null) {
                    connection.disconnect();
                }
            }
        });
    }

    // Kiểm tra thông tin trước khi tạo nhóm
    private void validateAndCreateGroup() {

        String groupName = edtGroupName.getText()
                .toString()
                .trim();

        if (groupName.isEmpty()) {

            edtGroupName.setError("Vui lòng nhập tên nhóm!");
            edtGroupName.requestFocus();

            return;
        }

        ArrayList<Integer> selectedIds = getSelectedUserIds();

        if (selectedIds.size() < 2) {

            Toast.makeText(
                    this,
                    "Bạn phải chọn ít nhất 2 thành viên khác!",
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        btnCreateGroupConfirm.setEnabled(false);
        btnCreateGroupConfirm.setText("Đang tạo nhóm...");

        createGroupOnServer(groupName, selectedIds);
    }

    // Gửi yêu cầu tạo nhóm lên Backend
    private void createGroupOnServer(
            String groupName,
            ArrayList<Integer> selectedIds
    ) {

        JSONArray memberArray = new JSONArray();

        for (int userId : selectedIds) {
            memberArray.put(userId);
        }

        executor.execute(() -> {

            HttpURLConnection connection = null;

            try {

                URL url = new URL(
                        ApiConfig.CONVERSATIONS_URL + "/group"
                );

                connection = (HttpURLConnection) url.openConnection();

                connection.setRequestMethod("POST");
                connection.setDoOutput(true);

                connection.setRequestProperty(
                        "Content-Type",
                        "application/json; charset=UTF-8"
                );

                connection.setRequestProperty(
                        "Accept",
                        "application/json"
                );

                connection.setRequestProperty(
                        "Authorization",
                        "Bearer " + authToken
                );

                connection.setConnectTimeout(10000);
                connection.setReadTimeout(10000);

                JSONObject requestBody = new JSONObject();

                requestBody.put("group_name", groupName);
                requestBody.put("member_ids", memberArray);

                android.util.Log.d(
                        "CREATE_GROUP",
                        "Request: " + requestBody
                );

                try (OutputStream outputStream =
                             connection.getOutputStream()) {

                    outputStream.write(
                            requestBody.toString().getBytes("UTF-8")
                    );

                    outputStream.flush();
                }

                int responseCode = connection.getResponseCode();

                InputStream inputStream =
                        responseCode >= 200 && responseCode < 300
                                ? connection.getInputStream()
                                : connection.getErrorStream();

                StringBuilder response = new StringBuilder();

                if (inputStream != null) {

                    BufferedReader reader = new BufferedReader(
                            new InputStreamReader(inputStream, "UTF-8")
                    );

                    String line;

                    while ((line = reader.readLine()) != null) {
                        response.append(line);
                    }

                    reader.close();
                }

                android.util.Log.d(
                        "CREATE_GROUP",
                        "Response: " + response
                );

                JSONObject json =
                        new JSONObject(response.toString());

                boolean success = json.optBoolean("success", false);

                if (responseCode >= 200
                        && responseCode < 300
                        && success) {

                    String message = json.optString(
                            "message",
                            "Tạo nhóm thành công!"
                    );

                    runOnUiThread(() -> {

                        Toast.makeText(
                                CreateGroupActivity.this,
                                message,
                                Toast.LENGTH_LONG
                        ).show();

                        setResult(RESULT_OK);
                        finish();
                    });

                } else {

                    String message = json.optString(
                            "message",
                            "Không thể tạo nhóm!"
                    );

                    runOnUiThread(() -> {

                        btnCreateGroupConfirm.setEnabled(true);
                        btnCreateGroupConfirm.setText("Tạo nhóm");

                        Toast.makeText(
                                CreateGroupActivity.this,
                                message,
                                Toast.LENGTH_LONG
                        ).show();
                    });
                }

            } catch (Exception e) {

                runOnUiThread(() -> {

                    btnCreateGroupConfirm.setEnabled(true);
                    btnCreateGroupConfirm.setText("Tạo nhóm");

                    Toast.makeText(
                            CreateGroupActivity.this,
                            "Lỗi kết nối: " + e.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });

            } finally {

                if (connection != null) {
                    connection.disconnect();
                }
            }
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }
}
