package com.ljx.susheguanli.dorm;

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
import com.ljx.susheguanli.data.entity.Student;

/**
 * 宿舍详情里的床位列表：每个床位显示住的人，或者“空床”。点击交给页面处理。
 */
public class BedAdapter extends ListAdapter<Bed, BedAdapter.Holder> {

    public interface OnBedClick {
        void onClick(Bed bed);
    }

    private final OnBedClick onClick;

    public BedAdapter(OnBedClick onClick) {
        super(DIFF);
        this.onClick = onClick;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_bed, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        Bed bed = getItem(position);
        Context context = holder.itemView.getContext();
        holder.bedNo.setText(context.getString(R.string.bed_number, bed.number));
        if (bed.isEmpty()) {
            holder.resident.setText(R.string.bed_empty);
            holder.resident.setTextColor(ContextCompat.getColor(context, R.color.text_secondary));
        } else {
            Student s = bed.student;
            holder.resident.setText(context.getString(R.string.bed_resident, s.name, s.studentNo));
            holder.resident.setTextColor(ContextCompat.getColor(context, R.color.text_primary));
        }
        holder.itemView.setOnClickListener(v -> onClick.onClick(bed));
    }

    static class Holder extends RecyclerView.ViewHolder {
        final TextView bedNo;
        final TextView resident;

        Holder(View view) {
            super(view);
            bedNo = view.findViewById(R.id.bed_no);
            resident = view.findViewById(R.id.resident);
        }
    }

    private static final DiffUtil.ItemCallback<Bed> DIFF = new DiffUtil.ItemCallback<>() {
        @Override
        public boolean areItemsTheSame(@NonNull Bed a, @NonNull Bed b) {
            return a.number == b.number;
        }

        @Override
        public boolean areContentsTheSame(@NonNull Bed a, @NonNull Bed b) {
            if (a.student == null || b.student == null) {
                return a.student == null && b.student == null;
            }
            return a.student.id == b.student.id
                    && a.student.name.equals(b.student.name)
                    && a.student.studentNo.equals(b.student.studentNo);
        }
    };
}
