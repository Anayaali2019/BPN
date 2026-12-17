package com.CROWPRODUCTION.chatlibrary.ui.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.CROWPRODUCTION.chatlibrary.R;
import com.CROWPRODUCTION.chatlibrary.internal.AvatarLoader;
import com.CROWPRODUCTION.chatlibrary.models.ChatUser;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Reusable RecyclerView adapter for contact discovery, group member picking, and blocked user lists.
 */
public class UserAdapter extends RecyclerView.Adapter<UserAdapter.ViewHolder> {

    public interface OnUserClickListener {
        void onUserClick(@NonNull ChatUser user);
    }

    private final List<ChatUser> users = new ArrayList<>();
    private final Set<String> selectedIds = new HashSet<>();
    private final boolean multiSelectMode;
    @Nullable
    private final String actionButtonLabel;
    private final OnUserClickListener listener;

    public UserAdapter(boolean multiSelectMode,
                       @Nullable String actionButtonLabel,
                       @NonNull OnUserClickListener listener) {
        this.multiSelectMode = multiSelectMode;
        this.actionButtonLabel = actionButtonLabel;
        this.listener = listener;
    }

    public void setUsers(@NonNull List<ChatUser> newUsers) {
        users.clear();
        users.addAll(newUsers);
        notifyDataSetChanged();
    }

    @NonNull
    public List<String> getSelectedUserIds() {
        return new ArrayList<>(selectedIds);
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.crowproduction_chat_item_user, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        ChatUser user = users.get(position);
        holder.name.setText(user.getDisplayName());
        String sub = user.getPhone() != null && !user.getPhone().isEmpty()
                ? user.getPhone()
                : (user.getEmail() != null ? user.getEmail() : user.getUserId());
        holder.subtitle.setText(sub);
        AvatarLoader.loadUserAvatar(holder.itemView.getContext(), user.getProfileImageUrl(), holder.avatar);

        if (multiSelectMode) {
            holder.checkBox.setVisibility(View.VISIBLE);
            holder.checkBox.setOnCheckedChangeListener(null);
            holder.checkBox.setChecked(selectedIds.contains(user.getUserId()));
            holder.checkBox.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (isChecked) {
                    selectedIds.add(user.getUserId());
                } else {
                    selectedIds.remove(user.getUserId());
                }
            });
            holder.itemView.setOnClickListener(v -> holder.checkBox.toggle());
        } else {
            holder.checkBox.setVisibility(View.GONE);
            holder.itemView.setOnClickListener(v -> listener.onUserClick(user));
        }

        if (actionButtonLabel != null && !actionButtonLabel.isEmpty()) {
            holder.actionBtn.setVisibility(View.VISIBLE);
            holder.actionBtn.setText(actionButtonLabel);
            holder.actionBtn.setOnClickListener(v -> listener.onUserClick(user));
        } else {
            holder.actionBtn.setVisibility(View.GONE);
        }
    }

    @Override
    public int getItemCount() {
        return users.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final ImageView avatar;
        final TextView name;
        final TextView subtitle;
        final CheckBox checkBox;
        final Button actionBtn;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            avatar = itemView.findViewById(R.id.crowproduction_chat_img_user_avatar);
            name = itemView.findViewById(R.id.crowproduction_chat_text_user_name);
            subtitle = itemView.findViewById(R.id.crowproduction_chat_text_user_subtitle);
            checkBox = itemView.findViewById(R.id.crowproduction_chat_checkbox_user_selected);
            actionBtn = itemView.findViewById(R.id.crowproduction_chat_btn_user_action);
        }
    }
}
