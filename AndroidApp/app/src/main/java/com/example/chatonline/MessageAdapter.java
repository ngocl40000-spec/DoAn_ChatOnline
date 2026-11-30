package com.example.chatonline;

import android.content.Context;
import android.util.Log;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONObject;

import java.util.ArrayList;

public class MessageAdapter extends BaseAdapter {

    private final Context context;
    private final ArrayList<JSONObject> messages;
    private final int currentUserId;

    public MessageAdapter(
            Context context,
            ArrayList<JSONObject> messages,
            int currentUserId
    ) {
        this.context = context;
        this.messages = messages;
        this.currentUserId = currentUserId;
    }

    @Override
    public int getCount() {
        return messages.size();
    }

    @Override
    public Object getItem(int position) {
        return messages.get(position);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public View getView(
            int position,
            View convertView,
            ViewGroup parent
    ) {

        View view = convertView;

        if (view == null) {
            view = LayoutInflater.from(context).inflate(
                    R.layout.item_message,
                    parent,
                    false
            );
        }

        LinearLayout messageContainer =
                view.findViewById(R.id.layoutMessage);

        TextView tvMessageContent =
                view.findViewById(R.id.tvMessageContent);

        TextView tvSenderName =
                view.findViewById(R.id.tvSenderName);

        JSONObject message = messages.get(position);

        int senderId = message.optInt("sender_id");

        String content = message.optString("content", "");

        String senderName = message.optString(
                "sender_name",
                "Thành viên"
        );

        // KIEM TRA THONG TIN TIN NHAN
        Log.d(
                "CHAT_DEBUG",
                "Sender ID: " + senderId
                        + " | Sender Name: " + senderName
                        + " | Current User ID: " + currentUserId
        );

        if (senderId == currentUserId) {

            // Tin nhan cua minh: ben phai
            messageContainer.setGravity(Gravity.END);

            tvMessageContent.setBackgroundResource(
                    R.drawable.bg_message_sent
            );

            tvMessageContent.setTextColor(0xFFFFFFFF);

            // An ten nguoi gui cua chinh minh
            tvSenderName.setVisibility(View.GONE);

        } else {

            // Tin nhan cua thanh vien khac: ben trai
            messageContainer.setGravity(Gravity.START);

            tvMessageContent.setBackgroundResource(
                    R.drawable.bg_message_received
            );

            tvMessageContent.setTextColor(0xFF222222);

            // Hien thi ten nguoi gui
            tvSenderName.setText(senderName);
            tvSenderName.setVisibility(View.VISIBLE);
        }

        tvMessageContent.setText(content);

        return view;
    }
}
