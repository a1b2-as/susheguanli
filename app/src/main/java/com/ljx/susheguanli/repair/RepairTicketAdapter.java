package com.ljx.susheguanli.repair;

import android.content.Context;
import android.text.TextUtils;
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
import com.ljx.susheguanli.data.entity.RepairTicket;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Objects;

/**
 * 报修工单列表卡片适配器。
 */
public class RepairTicketAdapter extends ListAdapter<RepairTicket, RepairTicketAdapter.Holder> {

    public interface OnTicketClick {
        void onClick(RepairTicket ticket);
    }

    private final OnTicketClick onClick;
    private final SimpleDateFormat formatter = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US);

    public RepairTicketAdapter(OnTicketClick onClick) {
        super(DIFF);
        this.onClick = onClick;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_repair_ticket, parent, false);
        return new Holder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        RepairTicket t = getItem(position);
        Context context = holder.itemView.getContext();

        holder.title.setText(context.getString(R.string.repair_item_title, t.dormName, t.category));
        boolean urgent = RepairTicket.PRIORITY_URGENT.equals(t.priority);
        holder.priority.setVisibility(urgent ? View.VISIBLE : View.GONE);

        holder.status.setText(RepairTicket.statusLabel(t.status));
        holder.status.setBackgroundColor(ContextCompat.getColor(context, statusColor(t.status)));

        holder.desc.setText(t.description);

        StringBuilder meta = new StringBuilder(formatter.format(new Date(t.createdAt)));
        if (!TextUtils.isEmpty(t.reporter)) {
            meta.append(" · ").append(t.reporter);
        }
        if (!TextUtils.isEmpty(t.handler)) {
            meta.append(" · 处理：").append(t.handler);
        }
        holder.meta.setText(meta.toString());

        if (!TextUtils.isEmpty(t.handleNote)) {
            holder.note.setVisibility(View.VISIBLE);
            holder.note.setText(context.getString(R.string.repair_handle_note_prefix, t.handleNote));
        } else {
            holder.note.setVisibility(View.GONE);
        }

        holder.itemView.setOnClickListener(v -> onClick.onClick(t));
    }

    private static int statusColor(String status) {
        if (RepairTicket.STATUS_PENDING.equals(status)) {
            return R.color.status_full;
        } else if (RepairTicket.STATUS_IN_PROGRESS.equals(status)) {
            return R.color.colorAccent;
        } else if (RepairTicket.STATUS_COMPLETED.equals(status)) {
            return R.color.colorPrimary;
        }
        return R.color.text_secondary;
    }

    static class Holder extends RecyclerView.ViewHolder {
        final TextView title;
        final TextView priority;
        final TextView status;
        final TextView desc;
        final TextView note;
        final TextView meta;

        Holder(View view) {
            super(view);
            title = view.findViewById(R.id.title);
            priority = view.findViewById(R.id.priority);
            status = view.findViewById(R.id.status);
            desc = view.findViewById(R.id.desc);
            note = view.findViewById(R.id.note);
            meta = view.findViewById(R.id.meta);
        }
    }

    private static final DiffUtil.ItemCallback<RepairTicket> DIFF = new DiffUtil.ItemCallback<>() {
        @Override
        public boolean areItemsTheSame(@NonNull RepairTicket a, @NonNull RepairTicket b) {
            return a.id == b.id;
        }

        @Override
        public boolean areContentsTheSame(@NonNull RepairTicket a, @NonNull RepairTicket b) {
            return a.status.equals(b.status)
                    && a.priority.equals(b.priority)
                    && a.description.equals(b.description)
                    && Objects.equals(a.handler, b.handler)
                    && Objects.equals(a.handleNote, b.handleNote)
                    && Objects.equals(a.finishedAt, b.finishedAt);
        }
    };
}
