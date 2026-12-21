package com.ljx.susheguanli.auth;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.ljx.susheguanli.R;
import com.ljx.susheguanli.data.entity.User;

import java.util.Objects;

/**
 * 系统账号列表适配器（仅总管理员可见）。
 */
public class UserAdapter extends ListAdapter<User, UserAdapter.Holder> {

    public interface OnUserClick {
        void onClick(User user);
    }

    private final OnUserClick onClick;

    public UserAdapter(OnUserClick onClick) {
        super(DIFF);
        this.onClick = onClick;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_user, parent, false);
        return new Holder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        User u = getItem(position);
        Context context = holder.itemView.getContext();

        holder.username.setText(u.username);
        holder.role.setText(User.roleLabel(u.role));
        holder.role.setBackgroundColor(ContextCompat.getColor(
                context, u.isAdmin() ? R.color.colorPrimary : R.color.tag_male));

        if (!u.enabled) {
            holder.status.setText(R.string.account_disabled);
            holder.status.setTextColor(ContextCompat.getColor(context, R.color.status_full));
        } else {
            holder.status.setText(R.string.account_enabled);
            holder.status.setTextColor(ContextCompat.getColor(context, R.color.status_vacant));
        }

        String detail = u.isAdmin()
                ? context.getString(R.string.account_scope_all)
                : (u.managedBuilding == null || u.managedBuilding.isEmpty())
                ? context.getString(R.string.account_scope_none)
                : context.getString(R.string.account_scope_building, u.managedBuilding);
        holder.detail.setText(detail);

        holder.itemView.setOnClickListener(v -> onClick.onClick(u));
    }

    static class Holder extends RecyclerView.ViewHolder {
        final TextView username;
        final TextView role;
        final TextView status;
        final TextView detail;

        Holder(View view) {
            super(view);
            username = view.findViewById(R.id.username);
            role = view.findViewById(R.id.role);
            status = view.findViewById(R.id.status);
            detail = view.findViewById(R.id.detail);
        }
    }

    private static final DiffUtil.ItemCallback<User> DIFF = new DiffUtil.ItemCallback<>() {
        @Override
        public boolean areItemsTheSame(@NonNull User a, @NonNull User b) {
            return a.id == b.id;
        }

        @Override
        public boolean areContentsTheSame(@NonNull User a, @NonNull User b) {
            return a.username.equals(b.username)
                    && a.role.equals(b.role)
                    && Objects.equals(a.managedBuilding, b.managedBuilding)
                    && a.enabled == b.enabled;
        }
    };
}
