package com.CROWPRODUCTION.chatlibrary.ui.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.CROWPRODUCTION.chatlibrary.R;
import com.CROWPRODUCTION.chatlibrary.internal.AvatarLoader;
import com.CROWPRODUCTION.chatlibrary.models.ChatGroup;
import com.CROWPRODUCTION.chatlibrary.models.ChatUser;

import java.util.ArrayList;
import java.util.List;

/**
 * RecyclerView adapter displaying group members with owner/admin role badges.
 */
public class GroupMemberAdapter extends RecyclerView.Adapter<GroupMemberAdapter.ViewHolder> {

    public interface OnMemberClickListener {
        void onMemberClick(@NonNull ChatUser member);
    }

    private final List<ChatUser> members = new ArrayList<>();
    private ChatGroup group;
    private final OnMemberClickListener listener;

    public GroupMemberAdapter(@NonNull ChatGroup group, @NonNull OnMemberClickListener listener) {
        this.group = group;
        this.listener = listener;
    }

    public void update(@NonNull ChatGroup group, @NonNull List<ChatUser> membersList) {
        this.group = group;
        this.members.clear();
        this.members.addAll(membersList);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.crowproduction_chat_item_group_member, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        ChatUser member = members.get(position);
        holder.name.setText(member.getDisplayName());
        AvatarLoader.loadUserAvatar(holder.itemView.getContext(), member.getProfileImageUrl(), holder.avatar);

        if (group.isOwner(member.getUserId())) {
            holder.role.setText("Owner");
            holder.role.setVisibility(View.VISIBLE);
        } else if (group.isAdmin(member.getUserId())) {
            holder.role.setText("Admin");
            holder.role.setVisibility(View.VISIBLE);
        } else {
            holder.role.setText("Member");
            holder.role.setVisibility(View.VISIBLE);
        }

        holder.itemView.setOnClickListener(v -> listener.onMemberClick(member));
    }

    @Override
    public int getItemCount() {
        return members.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final ImageView avatar;
        final TextView name;
        final TextView role;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            avatar = itemView.findViewById(R.id.crowproduction_chat_img_member_avatar);
            name = itemView.findViewById(R.id.crowproduction_chat_text_member_name);
            role = itemView.findViewById(R.id.crowproduction_chat_text_member_role);
        }
    }
}
