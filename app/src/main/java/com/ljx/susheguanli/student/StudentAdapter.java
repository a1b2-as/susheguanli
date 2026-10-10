package com.ljx.susheguanli.student;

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
import com.ljx.susheguanli.data.entity.Gender;
import com.ljx.susheguanli.data.entity.Student;
import com.ljx.susheguanli.data.entity.StudentWithDorm;

import java.util.Objects;

/**
 * 学生列表的每一行：姓名、性别、学号和班级，右边是宿舍和床位（或“未分配”）。
 */
public class StudentAdapter extends ListAdapter<StudentWithDorm, StudentAdapter.Holder> {

    public interface OnStudentClick {
        void onClick(StudentWithDorm item);
    }

    private final OnStudentClick onClick;

    public StudentAdapter(OnStudentClick onClick) {
        super(DIFF);
        this.onClick = onClick;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_student, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        StudentWithDorm item = getItem(position);
        Student s = item.student;
        Context context = holder.itemView.getContext();

        holder.name.setText(s.name);
        boolean female = Gender.FEMALE.equals(s.gender);
        holder.gender.setText(Gender.label(s.gender));
        holder.gender.setBackgroundColor(ContextCompat.getColor(context, female ? R.color.tag_female : R.color.tag_male));
        holder.detail.setText(TextUtils.isEmpty(s.className)
                ? s.studentNo
                : context.getString(R.string.student_item_detail, s.studentNo, s.className));

        if (s.isCheckedIn()) {
            holder.dorm.setText(item.dormName());
            holder.dorm.setTextColor(ContextCompat.getColor(context, R.color.text_primary));
            holder.bed.setText(context.getString(R.string.bed_number, s.bedNo));
            holder.bed.setVisibility(View.VISIBLE);
        } else {
            holder.dorm.setText(R.string.student_unassigned);
            holder.dorm.setTextColor(ContextCompat.getColor(context, R.color.colorAccent));
            holder.bed.setVisibility(View.GONE);
        }
        holder.itemView.setOnClickListener(v -> onClick.onClick(item));
    }

    static class Holder extends RecyclerView.ViewHolder {
        final TextView name;
        final TextView gender;
        final TextView detail;
        final TextView dorm;
        final TextView bed;

        Holder(View view) {
            super(view);
            name = view.findViewById(R.id.name);
            gender = view.findViewById(R.id.gender);
            detail = view.findViewById(R.id.detail);
            dorm = view.findViewById(R.id.dorm);
            bed = view.findViewById(R.id.bed);
        }
    }

    private static final DiffUtil.ItemCallback<StudentWithDorm> DIFF = new DiffUtil.ItemCallback<>() {
        @Override
        public boolean areItemsTheSame(@NonNull StudentWithDorm a, @NonNull StudentWithDorm b) {
            return a.student.id == b.student.id;
        }

        @Override
        public boolean areContentsTheSame(@NonNull StudentWithDorm a, @NonNull StudentWithDorm b) {
            Student x = a.student;
            Student y = b.student;
            return x.studentNo.equals(y.studentNo)
                    && x.name.equals(y.name)
                    && x.gender.equals(y.gender)
                    && Objects.equals(x.className, y.className)
                    && Objects.equals(x.dormId, y.dormId)
                    && Objects.equals(x.bedNo, y.bedNo)
                    && Objects.equals(a.dormName(), b.dormName());
        }
    };
}
