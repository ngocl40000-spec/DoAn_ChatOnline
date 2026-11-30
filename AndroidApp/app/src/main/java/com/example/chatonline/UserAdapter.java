
package com.example.chatonline;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import org.json.JSONObject;

import java.util.ArrayList;

public class UserAdapter extends ArrayAdapter<JSONObject> {

    private final LayoutInflater inflater;

    public UserAdapter(Context context, ArrayList<JSONObject> users) {
        super(context, 0, users);
        inflater = LayoutInflater.from(context);
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {

        ViewHolder holder;

        if (convertView == null) {
            convertView = inflater.inflate(
                    R.layout.item_user,
                    parent,
                    false
            );

            holder = new ViewHolder();
            holder.tvAvatar = convertView.findViewById(R.id.tvAvatar);
            holder.tvFullName = convertView.findViewById(R.id.tvFullName);
            holder.tvEmail = convertView.findViewById(R.id.tvEmail);
            holder.tvStatus = convertView.findViewById(R.id.tvStatus);

            convertView.setTag(holder);

        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        JSONObject user = getItem(position);

        if (user != null) {
            String fullName = user.optString("full_name", "Người dùng");
            String email = user.optString("email", "");
            String status = user.optString("status", "offline");

            String avatar = fullName.trim().isEmpty()
                    ? "?"
                    : fullName.trim().substring(0, 1).toUpperCase();

            holder.tvAvatar.setText(avatar);
            holder.tvFullName.setText(fullName);
            holder.tvEmail.setText(email);

            if (status.equalsIgnoreCase("online")) {
                holder.tvStatus.setText("● Đang hoạt động");
                holder.tvStatus.setTextColor(0xFF16A34A);
            } else {
                holder.tvStatus.setText("● Ngoại tuyến");
                holder.tvStatus.setTextColor(0xFF999999);
            }
        }

        return convertView;
    }

    private static class ViewHolder {
        TextView tvAvatar;
        TextView tvFullName;
        TextView tvEmail;
        TextView tvStatus;
    }
}
