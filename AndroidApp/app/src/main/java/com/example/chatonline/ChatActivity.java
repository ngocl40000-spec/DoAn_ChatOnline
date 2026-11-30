
package com.example.chatonline;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ChatActivity extends AppCompatActivity {

    private static final String TAG = "CHAT_DEBUG";

    private TextView tvChatName;
    private TextView tvBack;
    private EditText edtMessage;
    private Button btnSend;
    private Button btnGroupInfo;
    private ListView lvMessages;

    private final ArrayList<JSONObject> messages = new ArrayList<>();

    private MessageAdapter adapter;
    private ExecutorService executor;

    private String token = "";
    private String userName = "";

    private int currentUserId = -1;
    private int conversationId = -1;

    private boolean isGroup = false;
    private boolean isAdmin = false;

    private JSONArray groupMembers = new JSONArray();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat);

        tvChatName = findViewById(R.id.tvChatName);
        tvBack = findViewById(R.id.tvBack);
        edtMessage = findViewById(R.id.edtMessage);
        btnSend = findViewById(R.id.btnSend);
        btnGroupInfo = findViewById(R.id.btnGroupInfo);
        lvMessages = findViewById(R.id.lvMessages);

        userName = getIntent().getStringExtra("user_name");
        conversationId = getIntent().getIntExtra("conversation_id", -1);

        if (userName == null || userName.trim().isEmpty()) {
            userName = "Cuộc trò chuyện";
        }

        tvChatName.setText(userName);

        SharedPreferences prefs = getSharedPreferences(
                "ChatOnline",
                MODE_PRIVATE
        );

        token = prefs.getString("token", "");

        String userJson = prefs.getString("user", "");

        try {
            JSONObject user = new JSONObject(userJson);
            currentUserId = user.optInt("user_id", -1);

        } catch (Exception e) {
            currentUserId = -1;
            Log.e(TAG, "Loi doc thong tin user", e);
        }

        if (token.isEmpty() || currentUserId == -1 || conversationId == -1) {
            Toast.makeText(
                    this,
                    "Thông tin đăng nhập hoặc cuộc trò chuyện không hợp lệ!",
                    Toast.LENGTH_SHORT
            ).show();

            finish();
            return;
        }

        executor = Executors.newSingleThreadExecutor();

        adapter = new MessageAdapter(
                this,
                messages,
                currentUserId
        );

        lvMessages.setAdapter(adapter);

        tvBack.setOnClickListener(v -> finish());

        btnSend.setOnClickListener(v -> sendMessage());

        btnGroupInfo.setVisibility(View.GONE);

        btnGroupInfo.setOnClickListener(v -> loadGroupMembers());

        loadMessages();

        // Kiem tra cuoc tro chuyen co phai nhom khong
        checkGroupConversation();
    }

    // ==========================================
    // HAM DOC RESPONSE
    // ==========================================

    private String readResponse(InputStream inputStream) throws Exception {

        if (inputStream == null) {
            return "";
        }

        StringBuilder response = new StringBuilder();

        BufferedReader reader = new BufferedReader(
                new InputStreamReader(
                        inputStream,
                        StandardCharsets.UTF_8
                )
        );

        String line;

        while ((line = reader.readLine()) != null) {
            response.append(line);
        }

        reader.close();

        return response.toString();
    }

    // ==========================================
    // HAM GOI API
    // ==========================================

    private JSONObject apiRequest(
            String urlString,
            String method,
            JSONObject body
    ) throws Exception {

        HttpURLConnection connection = null;

        try {
            URL url = new URL(urlString);

            connection = (HttpURLConnection) url.openConnection();

            connection.setRequestMethod(method);
            connection.setConnectTimeout(15000);
            connection.setReadTimeout(15000);

            connection.setRequestProperty(
                    "Authorization",
                    "Bearer " + token
            );

            connection.setRequestProperty(
                    "Content-Type",
                    "application/json; charset=UTF-8"
            );

            if (body != null) {
                connection.setDoOutput(true);

                byte[] data = body.toString().getBytes(
                        StandardCharsets.UTF_8
                );

                OutputStream outputStream = connection.getOutputStream();

                outputStream.write(data);
                outputStream.flush();
                outputStream.close();
            }

            int responseCode = connection.getResponseCode();

            InputStream inputStream;

            if (responseCode >= 200 && responseCode < 300) {
                inputStream = connection.getInputStream();
            } else {
                inputStream = connection.getErrorStream();
            }

            String response = readResponse(inputStream);

            Log.d(TAG, method + " " + urlString + ": " + response);

            JSONObject result;

            if (response.isEmpty()) {
                result = new JSONObject();
            } else {
                result = new JSONObject(response);
            }

            result.put("_http_code", responseCode);

            return result;

        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    // ==========================================
    // KIEM TRA NHOM CHAT
    // ==========================================

    private void checkGroupConversation() {

        executor.execute(() -> {

            try {
                String url = ApiConfig.GROUP_MEMBERS_URL
                        + "/" + conversationId
                        + "/members";

                JSONObject response = apiRequest(
                        url,
                        "GET",
                        null
                );

                boolean success = response.optBoolean("success", false);

                runOnUiThread(() -> {

                    if (success) {
                        isGroup = true;
                        btnGroupInfo.setVisibility(View.VISIBLE);
                    } else {
                        isGroup = false;
                        btnGroupInfo.setVisibility(View.GONE);
                    }
                });

            } catch (Exception e) {

                Log.e(TAG, "Loi kiem tra nhom", e);

                runOnUiThread(() ->
                        btnGroupInfo.setVisibility(View.GONE)
                );
            }
        });
    }

    // ==========================================
    // TAI LICH SU TIN NHAN
    // ==========================================

    private void loadMessages() {

        executor.execute(() -> {

            try {

                String url = ApiConfig.GET_MESSAGES_URL
                        + "/" + conversationId;

                JSONObject jsonResponse = apiRequest(
                        url,
                        "GET",
                        null
                );

                if (jsonResponse.optInt("_http_code") >= 200
                        && jsonResponse.optInt("_http_code") < 300) {

                    JSONArray data = jsonResponse.optJSONArray("data");

                    ArrayList<JSONObject> newMessages = new ArrayList<>();

                    if (data != null) {

                        for (int i = 0; i < data.length(); i++) {
                            newMessages.add(data.getJSONObject(i));
                        }
                    }

                    runOnUiThread(() -> {

                        messages.clear();
                        messages.addAll(newMessages);

                        adapter.notifyDataSetChanged();

                        if (!messages.isEmpty()) {
                            lvMessages.setSelection(messages.size() - 1);
                        }
                    });

                } else {

                    runOnUiThread(() ->
                            Toast.makeText(
                                    this,
                                    "Không thể tải tin nhắn!",
                                    Toast.LENGTH_SHORT
                            ).show()
                    );
                }

            } catch (Exception e) {

                Log.e(TAG, "Loi tai tin nhan", e);

                runOnUiThread(() ->
                        Toast.makeText(
                                this,
                                "Lỗi kết nối máy chủ!",
                                Toast.LENGTH_SHORT
                        ).show()
                );
            }
        });
    }

    // ==========================================
    // GUI TIN NHAN
    // ==========================================

    private void sendMessage() {

        String content = edtMessage.getText().toString().trim();

        if (content.isEmpty()) {
            return;
        }

        btnSend.setEnabled(false);

        executor.execute(() -> {

            try {

                JSONObject body = new JSONObject();

                body.put("conversation_id", conversationId);
                body.put("content", content);
                body.put("message_type", "text");

                JSONObject response = apiRequest(
                        ApiConfig.SEND_MESSAGE_URL,
                        "POST",
                        body
                );

                int code = response.optInt("_http_code");

                if (code >= 200 && code < 300) {

                    runOnUiThread(() -> edtMessage.setText(""));

                    loadMessages();

                } else {

                    runOnUiThread(() ->
                            Toast.makeText(
                                    this,
                                    "Gửi tin nhắn thất bại!",
                                    Toast.LENGTH_SHORT
                            ).show()
                    );
                }

            } catch (Exception e) {

                Log.e(TAG, "Loi gui tin nhan", e);

                runOnUiThread(() ->
                        Toast.makeText(
                                this,
                                "Không thể gửi tin nhắn!",
                                Toast.LENGTH_SHORT
                        ).show()
                );

            } finally {

                runOnUiThread(() -> btnSend.setEnabled(true));
            }
        });
    }

    // ==========================================
    // LAY DANH SACH THANH VIEN
    // ==========================================

    private void loadGroupMembers() {

        executor.execute(() -> {

            try {

                String url = ApiConfig.GROUP_MEMBERS_URL
                        + "/" + conversationId
                        + "/members";

                JSONObject response = apiRequest(
                        url,
                        "GET",
                        null
                );

                if (!response.optBoolean("success", false)) {

                    runOnUiThread(() ->
                            Toast.makeText(
                                    this,
                                    response.optString(
                                            "message",
                                            "Không thể tải thành viên!"
                                    ),
                                    Toast.LENGTH_SHORT
                            ).show()
                    );

                    return;
                }

                JSONArray members = response.optJSONArray("members");

                if (members == null) {
                    members = new JSONArray();
                }

                groupMembers = members;

                isAdmin = false;

                ArrayList<String> memberNames = new ArrayList<>();

                for (int i = 0; i < members.length(); i++) {

                    JSONObject member = members.getJSONObject(i);

                    int userId = member.optInt("user_id", -1);

                    String name = member.optString(
                            "full_name",
                            member.optString("username", "Thành viên")
                    );

                    String role = member.optString("role", "member");

                    if (userId == currentUserId && "admin".equals(role)) {
                        isAdmin = true;
                    }

                    String displayRole = "admin".equals(role)
                            ? "Admin"
                            : "Member";

                    memberNames.add(
                            name + " - " + displayRole
                                    + " (ID: " + userId + ")"
                    );
                }

                runOnUiThread(() -> showMembersDialog(memberNames));

            } catch (Exception e) {

                Log.e(TAG, "Loi lay thanh vien", e);

                runOnUiThread(() ->
                        Toast.makeText(
                                this,
                                "Không thể tải danh sách thành viên!",
                                Toast.LENGTH_SHORT
                        ).show()
                );
            }
        });
    }

    // ==========================================
    // HIEN THI DANH SACH THANH VIEN
    // ==========================================

    private void showMembersDialog(ArrayList<String> memberNames) {

        AlertDialog.Builder builder = new AlertDialog.Builder(this);

        builder.setTitle("Thành viên nhóm");

        String[] items = memberNames.toArray(new String[0]);

        builder.setItems(items, (dialog, which) -> {

            if (!isAdmin) {
                return;
            }

            try {

                JSONObject selected = groupMembers.getJSONObject(which);

                int selectedUserId = selected.optInt("user_id", -1);

                if (selectedUserId == currentUserId) {
                    Toast.makeText(
                            this,
                            "Bạn không thể tự xóa mình tại đây!",
                            Toast.LENGTH_SHORT
                    ).show();

                    return;
                }

                String selectedName = selected.optString(
                        "full_name",
                        selected.optString("username", "Thành viên")
                );

                new AlertDialog.Builder(this)
                        .setTitle("Xóa thành viên")
                        .setMessage("Bạn có muốn xóa " + selectedName + " khỏi nhóm?")
                        .setNegativeButton("Hủy", null)
                        .setPositiveButton("Xóa", (d, w) ->
                                removeGroupMember(selectedUserId)
                        )
                        .show();

            } catch (Exception e) {
                Log.e(TAG, "Loi chon thanh vien", e);
            }
        });

        builder.setPositiveButton(
                "Đóng",
                null
        );

        if (isAdmin) {
            builder.setNeutralButton(
                    "Thêm thành viên",
                    (dialog, which) -> showAddMemberDialog()
            );
        }

        builder.setNegativeButton(
                "Rời nhóm",
                (dialog, which) -> confirmLeaveGroup()
        );

        builder.show();
    }

    // ==========================================
    // THEM THANH VIEN
    // ==========================================

    private void showAddMemberDialog() {

        EditText input = new EditText(this);

        input.setHint("Nhập User ID cần thêm");
        input.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);

        new AlertDialog.Builder(this)
                .setTitle("Thêm thành viên")
                .setMessage("Nhập ID tài khoản muốn thêm vào nhóm:")
                .setView(input)
                .setNegativeButton("Hủy", null)
                .setPositiveButton("Thêm", (dialog, which) -> {

                    String value = input.getText().toString().trim();

                    if (value.isEmpty()) {
                        Toast.makeText(
                                this,
                                "Vui lòng nhập User ID!",
                                Toast.LENGTH_SHORT
                        ).show();

                        return;
                    }

                    try {

                        int userId = Integer.parseInt(value);

                        if (userId <= 0) {
                            Toast.makeText(
                                    this,
                                    "User ID không hợp lệ!",
                                    Toast.LENGTH_SHORT
                            ).show();

                            return;
                        }

                        addGroupMember(userId);

                    } catch (NumberFormatException e) {

                        Toast.makeText(
                                this,
                                "User ID không hợp lệ!",
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                })
                .show();
    }

    private void addGroupMember(int userId) {

        executor.execute(() -> {

            try {

                JSONObject body = new JSONObject();

                body.put("user_id", userId);

                String url = ApiConfig.GROUP_MEMBERS_URL
                        + "/" + conversationId
                        + "/members";

                JSONObject response = apiRequest(
                        url,
                        "POST",
                        body
                );

                boolean success = response.optBoolean("success", false);

                runOnUiThread(() -> {

                    Toast.makeText(
                            this,
                            response.optString(
                                    "message",
                                    success
                                            ? "Thêm thành viên thành công!"
                                            : "Thêm thành viên thất bại!"
                            ),
                            Toast.LENGTH_SHORT
                    ).show();

                    if (success) {
                        loadGroupMembers();
                    }
                });

            } catch (Exception e) {

                Log.e(TAG, "Loi them thanh vien", e);

                runOnUiThread(() ->
                        Toast.makeText(
                                this,
                                "Không thể thêm thành viên!",
                                Toast.LENGTH_SHORT
                        ).show()
                );
            }
        });
    }

    // ==========================================
    // XOA THANH VIEN
    // ==========================================

    private void removeGroupMember(int userId) {

        executor.execute(() -> {

            try {

                String url = ApiConfig.GROUP_MEMBERS_URL
                        + "/" + conversationId
                        + "/members/" + userId;

                JSONObject response = apiRequest(
                        url,
                        "DELETE",
                        null
                );

                boolean success = response.optBoolean("success", false);

                runOnUiThread(() -> {

                    Toast.makeText(
                            this,
                            response.optString(
                                    "message",
                                    success
                                            ? "Xóa thành viên thành công!"
                                            : "Xóa thành viên thất bại!"
                            ),
                            Toast.LENGTH_SHORT
                    ).show();

                    if (success) {
                        loadGroupMembers();
                    }
                });

            } catch (Exception e) {

                Log.e(TAG, "Loi xoa thanh vien", e);

                runOnUiThread(() ->
                        Toast.makeText(
                                this,
                                "Không thể xóa thành viên!",
                                Toast.LENGTH_SHORT
                        ).show()
                );
            }
        });
    }

    // ==========================================
    // ROI NHOM
    // ==========================================

    private void confirmLeaveGroup() {

        new AlertDialog.Builder(this)
                .setTitle("Rời nhóm")
                .setMessage("Bạn có chắc chắn muốn rời khỏi nhóm này?")
                .setNegativeButton("Hủy", null)
                .setPositiveButton("Rời nhóm", (dialog, which) ->
                        leaveGroup()
                )
                .show();
    }

    private void leaveGroup() {

        executor.execute(() -> {

            try {

                String url = ApiConfig.GROUP_MEMBERS_URL
                        + "/" + conversationId
                        + "/leave";

                JSONObject response = apiRequest(
                        url,
                        "POST",
                        null
                );

                boolean success = response.optBoolean("success", false);

                runOnUiThread(() -> {

                    Toast.makeText(
                            this,
                            response.optString(
                                    "message",
                                    success
                                            ? "Rời nhóm thành công!"
                                            : "Không thể rời nhóm!"
                            ),
                            Toast.LENGTH_SHORT
                    ).show();

                    if (success) {
                        finish();
                    }
                });

            } catch (Exception e) {

                Log.e(TAG, "Loi roi nhom", e);

                runOnUiThread(() ->
                        Toast.makeText(
                                this,
                                "Không thể rời nhóm!",
                                Toast.LENGTH_SHORT
                        ).show()
                );
            }
        });
    }

    // ==========================================
    // HUY ACTIVITY
    // ==========================================

    @Override
    protected void onDestroy() {
        super.onDestroy();

        if (executor != null) {
            executor.shutdown();
        }
    }
}
