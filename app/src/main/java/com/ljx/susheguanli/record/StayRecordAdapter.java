package com.ljx.susheguanli.record;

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
import com.ljx.susheguanli.data.entity.StayRecord;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * 住宿变动流水卡片适配器（复用于变动记录页和学生详情页）。
 */
public class StayRecordAdapter extends ListAdapter<StayRecord, StayRecordAdapter.Holder> {
    private final boolean showStudent;
    private final SimpleDateFormat formatter = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US);

    public StayRecordAdapter(boolean showStudent) {
        super(DIFF);
        this.showStudent = showStudent;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_stay_record, parent, false);
        return new Holder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        StayRecord r = getItem(position);
        Context context = holder.itemView.getContext();

        holder.badge.setText(StayRecord.actionLabel(r.action));
        holder.badge.setBackgroundColor(ContextCompat.getColor(context, badgeColor(r.action)));
        holder.time.setText(formatter.format(new Date(r.timestamp)));

        if (showStudent) {
            holder.student.setVisibility(View.VISIBLE);
            holder.student.setText(context.getString(R.string.record_student_title, r.studentName, r.studentNo));
        } else {
            holder.student.setVisibility(View.GONE);
        }

        holder.movement.setText(r.movementText());

        String meta = TextUtils.isEmpty(r.operator)
                ? (r.note == null ? "" : r.note)
                : TextUtils.isEmpty(r.note)
                ? context.getString(R.string.record_operator, r.operator)
                : context.getString(R.string.record_operator_note, r.operator, r.note);
        holder.meta.setVisibility(meta.isEmpty() ? View.GONE : View.VISIBLE);
        holder.meta.setText(meta);
    }

    private static int badgeColor(String action) {
        if (StayRecord.ACTION_CHECK_OUT.equals(action)
                || StayRecord.ACTION_DELETE.equals(action)
                || StayRecord.ACTION_ARCHIVE.equals(action)) {
            return R.color.status_full;
        }
        if (StayRecord.ACTION_MOVE.equals(action) || StayRecord.ACTION_SWAP.equals(action)) {
            return R.color.colorAccent;
        }
        return R.color.colorPrimary;
    }

    static class Holder extends RecyclerView.ViewHolder {
        final TextView badge;
        final TextView time;
        final TextView student;
        final TextView movement;
        final TextView meta;

        Holder(View view) {
            super(view);
            badge = view.findViewById(R.id.badge);
            time = view.findViewById(R.id.time);
            student = view.findViewById(R.id.student);
            movement = view.findViewById(R.id.movement);
            meta = view.findViewById(R.id.meta);
        }
    }

    private static final DiffUtil.ItemCallback<StayRecord> DIFF = new DiffUtil.ItemCallback<>() {
        @Override
        public boolean areItemsTheSame(@NonNull StayRecord a, @NonNull StayRecord b) {
            return a.id == b.id;
        }

        @Override
        public boolean areContentsTheSame(@NonNull StayRecord a, @NonNull StayRecord b) {
            return a.id == b.id && a.timestamp == b.timestamp;
        }
    };
}
