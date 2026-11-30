
package com.example.chatonline;

import android.os.Bundle;
import android.content.Intent;
import android.content.SharedPreferences;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import android.text.TextWatcher;
import android.text.Editable;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONArray;
import org.json.JSONObject;

import java.net.HttpURLConnection;
import java.net.URL;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class HomeActivity extends AppCompatActivity {

    private EditText edtSearch;
    private ListView lvUsers;
    private ListView lvConversations;
    private TextView tvWelcome;
    private Button btnCreateGroup;

    private ArrayList<JSONObject> allUsers;
    private ArrayList<JSONObject> displayedUsers;
    private ArrayList<JSONObject> conversations;

    private UserAdapter adapter;
    private ConversationAdapter conversationAdapter;

    private String authToken = "";
    private int currentUserId = -1;

    private boolean firstResume = true;

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        // Anh xa giao dien
        edtSearch = findViewById(R.id.edtSearch);
        lvUsers = findViewById(R.id.lvUsers);
        lvConversations = findViewById(R.id.lvConversations);
        tvWelcome = findViewById(R.id.tvWelcome);
        btnCreateGroup = findViewById(R.id.btnCreateGroup);

        // Lay thong tin dang nhap
        SharedPreferences prefs = getSharedPreferences(
                "ChatOnline",
                MODE_PRIVATE
        );

        authToken = prefs.getString("token", "");
        String userJson = prefs.getString("user", "");

        try {
            JSONObject user = new JSONObject(userJson);

            String fullName = user.optString(
                    "full_name",
                    "Người dùng"
            );

            currentUserId = user.optInt("user_id", -1);

            tvWelcome.setText("Xin chào, " + fullName + "!");

        } catch (Exception e) {
            tvWelcome.setText("Xin chào!");
        }

        // Kiem tra tai khoan
        if (authToken.isEmpty() || currentUserId <= 0) {

            Toast.makeText(
                    this,
                    "Vui lòng đăng nhập lại!",
                    Toast.LENGTH_LONG
            ).show();

            finish();
            return;
        }

        // Khoi tao danh sach
        allUsers = new ArrayList<>();
        displayedUsers = new ArrayList<>();
        conversations = new ArrayList<>();

        adapter = new UserAdapter(this, displayedUsers);
        lvUsers.setAdapter(adapter);

        conversationAdapter = new ConversationAdapter(
                this,
                conversations
        );

        lvConversations.setAdapter(conversationAdapter);

        // Mo man hinh tao nhom chat
        btnCreateGroup.setOnClickListener(v -> {

            Intent intent = new Intent(
                    HomeActivity.this,
                    CreateGroupActivity.class
            );

            startActivity(intent);
        });

        // Tim kiem nguoi dung
        edtSearch.addTextChangedListener(new TextWatcher() {

            @Override
            public void beforeTextChanged(
                    CharSequence s,
                    int start,
                    int count,
                    int after
            ) {
            }

            @Override
            public void onTextChanged(
                    CharSequence s,
                    int start,
                    int before,
                    int count
            ) {
                filterUsers(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        // Nhan vao nguoi dung de chat rieng
        lvUsers.setOnItemClickListener(
                (parent, view, position, id) -> {

                    JSONObject selectedUser =
                            adapter.getItem(position);

                    if (selectedUser != null) {

                        String name = selectedUser.optString(
                                "full_name",
                                "Người dùng"
                        );

                        int userId = selectedUser.optInt(
                                "user_id",
                                -1
                        );

                        if (userId <= 0 || userId == currentUserId) {

                            Toast.makeText(
                                    HomeActivity.this,
                                    "Không thể trò chuyện với chính mình!",
                                    Toast.LENGTH_SHORT
                            ).show();

                            return;
                        }

                        createOrGetConversation(name, userId);
                    }
                }
        );

        // Nhan vao cuoc tro chuyen gan day
        lvConversations.setOnItemClickListener(
                (parent, view, position, id) -> {

                    if (position < 0 ||
                            position >= conversations.size()) {
                        return;
                    }

                    JSONObject selectedConversation =
                            conversations.get(position);

                    int conversationId =
                            selectedConversation.optInt(
                                    "conversation_id",
                                    -1
                            );

                    int otherUserId =
                            selectedConversation.optInt(
                                    "other_user_id",
                                    -1
                            );

                    String conversationType =
                            selectedConversation.optString(
                                    "conversation_type",
                                    "private"
                            );

                    String userName;

                    // Neu la nhom chat
                    if ("group".equalsIgnoreCase(conversationType)) {

                        userName = selectedConversation.optString(
                                "conversation_name",
                                "Nhóm chat"
                        );

                        if (userName.isEmpty() ||
                                userName.equals("null")) {

                            userName = "Nhóm chat";
                        }

                    } else {

                        // Neu la chat rieng
                        userName = selectedConversation.optString(
                                "other_user_name",
                                "Người dùng"
                        );
                    }

                    // Chi can conversationId hop le
                    // Khong bat buoc otherUserId phai > 0
                    if (conversationId > 0) {

                        openChat(
                                userName,
                                otherUserId,
                                conversationId
                        );

                    } else {

                        Toast.makeText(
                                HomeActivity.this,
                                "Không tìm thấy cuộc trò chuyện!",
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                }
        );

        // Tai du lieu tu Backend
        loadUsers(authToken);
        loadConversations();
    }

    // Tai lai danh sach khi quay tro ve Home
    @Override
    protected void onResume() {
        super.onResume();

        if (firstResume) {

            firstResume = false;

        } else if (!authToken.isEmpty()) {

            loadConversations();
        }
    }

    // Mo man hinh ChatActivity
    private void openChat(
            String userName,
            int otherUserId,
            int conversationId
    ) {

        Intent intent = new Intent(
                HomeActivity.this,
                ChatActivity.class
        );

        intent.putExtra("user_name", userName);
        intent.putExtra("user_id", otherUserId);
        intent.putExtra("conversation_id", conversationId);

        startActivity(intent);
    }

    // Loc danh sach nguoi dung
    private void filterUsers(String keyword) {

        if (allUsers == null ||
                displayedUsers == null ||
                adapter == null) {
            return;
        }

        displayedUsers.clear();

        for (JSONObject user : allUsers) {

            int userId = user.optInt("user_id", -1);

            if (userId == currentUserId) {
                continue;
            }

            String name = user.optString("full_name", "");
            String email = user.optString("email", "");

            if (name.toLowerCase().contains(
                    keyword.toLowerCase()
            ) || email.toLowerCase().contains(
                    keyword.toLowerCase()
            )) {

                displayedUsers.add(user);
            }
        }

        adapter.notifyDataSetChanged();
    }

    // Tai danh sach nguoi dung
    private void loadUsers(String token) {

        executor.execute(() -> {

            HttpURLConnection connection = null;

            try {

                URL url = new URL(ApiConfig.USERS_URL);

                connection = (HttpURLConnection)
                        url.openConnection();

                connection.setRequestMethod("GET");

                connection.setRequestProperty(
                        "Authorization",
                        "Bearer " + token
                );

                connection.setConnectTimeout(10000);
                connection.setReadTimeout(10000);

                int responseCode = connection.getResponseCode();

                String responseText =
                        readResponse(connection, responseCode);

                runOnUiThread(() -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    if (responseCode == 200) {

                        try {

                            JSONObject json =
                                    new JSONObject(responseText);

                            JSONArray users =
                                    json.getJSONArray("users");

                            allUsers.clear();

                            for (int i = 0; i < users.length(); i++) {
                                allUsers.add(users.getJSONObject(i));
                            }

                            filterUsers(
                                    edtSearch.getText().toString()
                            );

                        } catch (Exception e) {

                            Toast.makeText(
                                    HomeActivity.this,
                                    "Lỗi đọc người dùng: " + e.getMessage(),
                                    Toast.LENGTH_LONG
                            ).show();
                        }

                    } else {

                        Toast.makeText(
                                HomeActivity.this,
                                "Lỗi tải người dùng: " + responseCode
                                        + " - " + responseText,
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });

            } catch (Exception e) {

                runOnUiThread(() -> {

                    if (!isFinishing() && !isDestroyed()) {

                        Toast.makeText(
                                HomeActivity.this,
                                "Lỗi kết nối Backend: " + e.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });

            } finally {

                if (connection != null) {
                    connection.disconnect();
                }
            }
        });
    }

    // Tai danh sach cuoc tro chuyen gan day
    private void loadConversations() {

        executor.execute(() -> {

            HttpURLConnection connection = null;

            try {

                URL url = new URL(ApiConfig.CONVERSATIONS_URL);

                connection = (HttpURLConnection)
                        url.openConnection();

                connection.setRequestMethod("GET");

                connection.setRequestProperty(
                        "Authorization",
                        "Bearer " + authToken
                );

                connection.setConnectTimeout(10000);
                connection.setReadTimeout(10000);

                int responseCode = connection.getResponseCode();

                String responseText =
                        readResponse(connection, responseCode);

                if (responseCode == 200) {

                    JSONObject json =
                            new JSONObject(responseText);

                    JSONArray data =
                            json.getJSONArray("conversations");

                    ArrayList<JSONObject> result =
                            new ArrayList<>();

                    for (int i = 0; i < data.length(); i++) {
                        result.add(data.getJSONObject(i));
                    }

                    runOnUiThread(() -> {

                        if (isFinishing() || isDestroyed()) {
                            return;
                        }

                        conversations.clear();
                        conversations.addAll(result);

                        conversationAdapter.notifyDataSetChanged();
                    });

                } else {

                    runOnUiThread(() -> {

                        if (!isFinishing() && !isDestroyed()) {

                            Toast.makeText(
                                    HomeActivity.this,
                                    "Lỗi tải cuộc trò chuyện: "
                                            + responseCode
                                            + " - " + responseText,
                                    Toast.LENGTH_LONG
                            ).show();
                        }
                    });
                }

            } catch (Exception e) {

                runOnUiThread(() -> {

                    if (!isFinishing() && !isDestroyed()) {

                        Toast.makeText(
                                HomeActivity.this,
                                "Lỗi tải danh sách trò chuyện: "
                                        + e.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });

            } finally {

                if (connection != null) {
                    connection.disconnect();
                }
            }
        });
    }

    // Tim hoac tao cuoc tro chuyen rieng
    private void createOrGetConversation(
            String userName,
            int otherUserId
    ) {

        executor.execute(() -> {

            HttpURLConnection connection = null;

            try {

                URL url = new URL(ApiConfig.CONVERSATIONS_URL);

                connection = (HttpURLConnection)
                        url.openConnection();

                connection.setRequestMethod("POST");
                connection.setDoOutput(true);

                connection.setRequestProperty(
                        "Content-Type",
                        "application/json; charset=UTF-8"
                );

                connection.setRequestProperty(
                        "Authorization",
                        "Bearer " + authToken
                );

                connection.setConnectTimeout(10000);
                connection.setReadTimeout(10000);

                JSONObject requestBody = new JSONObject();
                requestBody.put("other_user_id", otherUserId);

                try (OutputStream os = connection.getOutputStream()) {

                    os.write(
                            requestBody.toString().getBytes("UTF-8")
                    );

                    os.flush();
                }

                int responseCode = connection.getResponseCode();

                String responseText =
                        readResponse(connection, responseCode);

                JSONObject response =
                        new JSONObject(responseText);

                if (responseCode == 200 || responseCode == 201) {

                    boolean success =
                            response.optBoolean("success", false);

                    if (!success) {

                        throw new Exception(
                                response.optString(
                                        "message",
                                        "Không thể tạo cuộc trò chuyện!"
                                )
                        );
                    }

                    int conversationId =
                            response.optInt("conversation_id", -1);

                    if (conversationId <= 0) {

                        throw new Exception(
                                "Không nhận được conversation_id!"
                        );
                    }

                    runOnUiThread(() -> {

                        if (!isFinishing() && !isDestroyed()) {

                            openChat(
                                    userName,
                                    otherUserId,
                                    conversationId
                            );
                        }
                    });

                } else {

                    String errorMessage =
                            response.optString(
                                    "message",
                                    "Lỗi tạo cuộc trò chuyện!"
                            );

                    runOnUiThread(() -> {

                        if (!isFinishing() && !isDestroyed()) {

                            Toast.makeText(
                                    HomeActivity.this,
                                    "Lỗi " + responseCode
                                            + ": " + errorMessage,
                                    Toast.LENGTH_LONG
                            ).show();
                        }
                    });
                }

            } catch (Exception e) {

                runOnUiThread(() -> {

                    if (!isFinishing() && !isDestroyed()) {

                        Toast.makeText(
                                HomeActivity.this,
                                "Lỗi tạo cuộc trò chuyện: "
                                        + e.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });

            } finally {

                if (connection != null) {
                    connection.disconnect();
                }
            }
        });
    }

    // Dinh dang thoi gian tin nhan
    private String formatTime(String time) {

        if (time == null ||
                time.isEmpty() ||
                time.equals("null")) {
            return "";
        }

        try {

            Date date = null;

            String[] patterns = {
                    "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
                    "yyyy-MM-dd'T'HH:mm:ss'Z'",
                    "yyyy-MM-dd HH:mm:ss"
            };

            for (String pattern : patterns) {

                try {

                    SimpleDateFormat inputFormat =
                            new SimpleDateFormat(
                                    pattern,
                                    Locale.getDefault()
                            );

                    inputFormat.setTimeZone(
                            TimeZone.getTimeZone("UTC")
                    );

                    date = inputFormat.parse(time);

                    if (date != null) {
                        break;
                    }

                } catch (Exception ignored) {
                }
            }

            if (date == null) {
                return time;
            }

            SimpleDateFormat outputFormat =
                    new SimpleDateFormat(
                            "HH:mm dd/MM",
                            Locale.getDefault()
                    );

            return outputFormat.format(date);

        } catch (Exception e) {

            return "";
        }
    }

    // Doc response tu Backend
    private String readResponse(
            HttpURLConnection connection,
            int responseCode
    ) throws IOException {

        java.io.InputStream inputStream;

        if (responseCode >= 200 && responseCode < 300) {

            inputStream = connection.getInputStream();

        } else {

            inputStream = connection.getErrorStream();
        }

        if (inputStream == null) {
            return "";
        }

        StringBuilder response = new StringBuilder();

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(inputStream, "UTF-8"))) {

            String line;

            while ((line = reader.readLine()) != null) {
                response.append(line);
            }
        }

        return response.toString();
    }

    // Adapter hien thi cuoc tro chuyen
    private class ConversationAdapter
            extends ArrayAdapter<JSONObject> {

        public ConversationAdapter(
                HomeActivity context,
                ArrayList<JSONObject> data
        ) {

            super(
                    context,
                    android.R.layout.simple_list_item_2,
                    data
            );
        }

        @Override
        public View getView(
                int position,
                View convertView,
                ViewGroup parent
        ) {

            View view = convertView;

            if (view == null) {

                view = getLayoutInflater().inflate(
                        android.R.layout.simple_list_item_2,
                        parent,
                        false
                );
            }

            TextView title =
                    view.findViewById(android.R.id.text1);

            TextView subtitle =
                    view.findViewById(android.R.id.text2);

            JSONObject item = getItem(position);

            if (item != null) {

                String conversationType =
                        item.optString(
                                "conversation_type",
                                "private"
                        );

                String name;

                if ("group".equalsIgnoreCase(conversationType)) {

                    name = item.optString(
                            "conversation_name",
                            "Nhóm chat"
                    );

                    if (name.isEmpty() || name.equals("null")) {
                        name = "Nhóm chat";
                    }

                    int memberCount =
                            item.optInt("member_count", 0);

                    if (memberCount > 0) {
                        name += " (" + memberCount + " thành viên)";
                    }

                } else {

                    name = item.optString(
                            "other_user_name",
                            "Người dùng"
                    );
                }

                String lastMessage = item.optString(
                        "last_message",
                        ""
                );

                String lastMessageTime = formatTime(
                        item.optString("last_message_time", "")
                );

                if (lastMessage.isEmpty() ||
                        lastMessage.equals("null")) {

                    lastMessage = "Chưa có tin nhắn";
                }

                title.setText(name);

                if (!lastMessageTime.isEmpty()) {

                    subtitle.setText(
                            lastMessage + "  •  " + lastMessageTime
                    );

                } else {

                    subtitle.setText(lastMessage);
                }
            }

            return view;
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }
}
