package com.ljx.susheguanli.student;

import android.content.Context;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.card.MaterialCardView;
import com.ljx.susheguanli.R;
import com.ljx.susheguanli.data.entity.Gender;
import com.ljx.susheguanli.data.entity.Student;
import com.ljx.susheguanli.data.entity.StudentWithDorm;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * 学生列表的每一行：支持普通点击进详情，以及多选模式下的勾选操作。
 */
public class StudentAdapter extends ListAdapter<StudentWithDorm, StudentAdapter.Holder> {

    public interface OnStudentClick {
        void onClick(StudentWithDorm item);
    }

    public interface OnStudentLongClick {
        void onLongClick(StudentWithDorm item);
    }

    public interface OnSelectionChanged {
        void onChanged(int selectedCount);
    }

    private final OnStudentClick onClick;
    private final OnStudentLongClick onLongClick;
    private final OnSelectionChanged onSelectionChanged;
    private boolean selectionMode;
    private final Set<Long> selectedIds = new HashSet<>();

    public StudentAdapter(OnStudentClick onClick,
                          OnStudentLongClick onLongClick,
                          OnSelectionChanged onSelectionChanged) {
        super(DIFF);
        this.onClick = onClick;
        this.onLongClick = onLongClick;
        this.onSelectionChanged = onSelectionChanged;
    }

    public boolean isSelectionMode() {
        return selectionMode;
    }

    public void setSelectionMode(boolean enabled) {
        if (this.selectionMode == enabled) {
            return;
        }
        this.selectionMode = enabled;
        if (!enabled) {
            selectedIds.clear();
        }
        notifyDataSetChanged();
        onSelectionChanged.onChanged(selectedIds.size());
    }

    public void toggleSelection(long id) {
        if (!selectedIds.remove(id)) {
            selectedIds.add(id);
        }
        notifyDataSetChanged();
        onSelectionChanged.onChanged(selectedIds.size());
    }

    public void selectAllCurrent() {
        List<StudentWithDorm> current = getCurrentList();
        if (selectedIds.size() == current.size()) {
            selectedIds.clear();
        } else {
            selectedIds.clear();
            for (StudentWithDorm item : current) {
                selectedIds.add(item.student.id);
            }
        }
        notifyDataSetChanged();
        onSelectionChanged.onChanged(selectedIds.size());
    }

    public void retainVisible(List<StudentWithDorm> visible) {
        if (selectedIds.isEmpty()) {
            return;
        }
        Set<Long> visibleIds = new HashSet<>();
        for (StudentWithDorm item : visible) {
            visibleIds.add(item.student.id);
        }
        if (selectedIds.retainAll(visibleIds)) {
            onSelectionChanged.onChanged(selectedIds.size());
        }
    }

    public List<Long> selectedIds() {
        return new ArrayList<>(selectedIds);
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

        if (s.isArchived()) {
            holder.dorm.setText(Student.statusLabel(s.status));
            holder.dorm.setTextColor(ContextCompat.getColor(context, R.color.text_secondary));
            holder.bed.setVisibility(View.GONE);
        } else if (s.isCheckedIn()) {
            holder.dorm.setText(item.dormName());
            holder.dorm.setTextColor(ContextCompat.getColor(context, R.color.text_primary));
            holder.bed.setText(context.getString(R.string.bed_number, s.bedNo));
            holder.bed.setVisibility(View.VISIBLE);
        } else {
            holder.dorm.setText(R.string.student_unassigned);
            holder.dorm.setTextColor(ContextCompat.getColor(context, R.color.colorAccent));
            holder.bed.setVisibility(View.GONE);
        }

        boolean selected = selectionMode && selectedIds.contains(s.id);
        holder.checkbox.setVisibility(selectionMode ? View.VISIBLE : View.GONE);
        holder.checkbox.setChecked(selected);
        float d = context.getResources().getDisplayMetrics().density;
        holder.card.setStrokeColor(ContextCompat.getColor(context, selected ? R.color.colorPrimary : R.color.divider));
        holder.card.setStrokeWidth(Math.max(1, Math.round(d * (selected ? 1.5f : 1f))));

        holder.itemView.setOnClickListener(v -> {
            if (selectionMode) {
                toggleSelection(s.id);
            } else {
                onClick.onClick(item);
            }
        });
        holder.itemView.setOnLongClickListener(v -> {
            onLongClick.onLongClick(item);
            return true;
        });
    }

    static class Holder extends RecyclerView.ViewHolder {
        final MaterialCardView card;
        final CheckBox checkbox;
        final TextView name;
        final TextView gender;
        final TextView detail;
        final TextView dorm;
        final TextView bed;

        Holder(View view) {
            super(view);
            card = (MaterialCardView) view;
            checkbox = view.findViewById(R.id.checkbox);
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
                    && Objects.equals(x.status, y.status)
                    && Objects.equals(x.dormId, y.dormId)
                    && Objects.equals(x.bedNo, y.bedNo)
                    && Objects.equals(a.dormName(), b.dormName());
        }
    };
}
