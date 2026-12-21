package com.ljx.susheguanli.inspection;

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
import com.ljx.susheguanli.data.entity.DormInspection;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * 卫生检查与晚归/违纪记录列表卡片。
 */
public class InspectionAdapter extends ListAdapter<DormInspection, InspectionAdapter.Holder> {

    public interface OnInspectionClick {
        void onClick(DormInspection item);
    }

    private final OnInspectionClick onClick;
    private final SimpleDateFormat formatter = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US);

    public InspectionAdapter(OnInspectionClick onClick) {
        super(DIFF);
        this.onClick = onClick;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_inspection, parent, false);
        return new Holder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        DormInspection item = getItem(position);
        Context context = holder.itemView.getContext();

        holder.badge.setText(DormInspection.typeLabel(item.type));
        holder.badge.setBackgroundColor(ContextCompat.getColor(context, badgeColor(item.type)));
        holder.time.setText(formatter.format(new Date(item.checkedAt)));
        holder.dorm.setText(item.dormName);

        if (DormInspection.TYPE_HYGIENE.equals(item.type) && item.score != null) {
            holder.score.setVisibility(View.VISIBLE);
            holder.score.setText(context.getString(R.string.inspection_score_fmt,
                    item.score, DormInspection.gradeLabel(item.score)));
            holder.score.setTextColor(ContextCompat.getColor(context,
                    item.score < 60 ? R.color.status_full
                            : item.score < 80 ? R.color.colorAccent : R.color.status_vacant));
        } else {
            holder.score.setVisibility(View.GONE);
        }

        if (!TextUtils.isEmpty(item.studentName)) {
            holder.student.setVisibility(View.VISIBLE);
            holder.student.setText(TextUtils.isEmpty(item.studentNo)
                    ? item.studentName
                    : context.getString(R.string.record_student_title, item.studentName, item.studentNo));
        } else {
            holder.student.setVisibility(View.GONE);
        }

        if (!TextUtils.isEmpty(item.note)) {
            holder.note.setVisibility(View.VISIBLE);
            holder.note.setText(item.note);
        } else {
            holder.note.setVisibility(View.GONE);
        }

        holder.inspector.setText(context.getString(R.string.inspection_by, item.inspector));
        holder.itemView.setOnClickListener(v -> onClick.onClick(item));
    }

    private static int badgeColor(String type) {
        if (DormInspection.TYPE_VIOLATION.equals(type)) {
            return R.color.status_full;
        } else if (DormInspection.TYPE_LATE.equals(type)) {
            return R.color.colorAccent;
        }
        return R.color.colorPrimary;
    }

    static class Holder extends RecyclerView.ViewHolder {
        final TextView badge;
        final TextView time;
        final TextView dorm;
        final TextView score;
        final TextView student;
        final TextView note;
        final TextView inspector;

        Holder(View view) {
            super(view);
            badge = view.findViewById(R.id.badge);
            time = view.findViewById(R.id.time);
            dorm = view.findViewById(R.id.dorm);
            score = view.findViewById(R.id.score);
            student = view.findViewById(R.id.student);
            note = view.findViewById(R.id.note);
            inspector = view.findViewById(R.id.inspector);
        }
    }

    private static final DiffUtil.ItemCallback<DormInspection> DIFF = new DiffUtil.ItemCallback<>() {
        @Override
        public boolean areItemsTheSame(@NonNull DormInspection a, @NonNull DormInspection b) {
            return a.id == b.id;
        }

        @Override
        public boolean areContentsTheSame(@NonNull DormInspection a, @NonNull DormInspection b) {
            return a.id == b.id && a.checkedAt == b.checkedAt;
        }
    };
}
