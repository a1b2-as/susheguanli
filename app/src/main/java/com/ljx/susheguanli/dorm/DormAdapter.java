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

import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.ljx.susheguanli.R;
import com.ljx.susheguanli.data.entity.Dorm;
import com.ljx.susheguanli.data.entity.DormWithOccupancy;
import com.ljx.susheguanli.data.entity.Gender;

import java.util.Objects;

/**
 * 宿舍列表的每一行：名称、男女寝、楼层、入住进度。
 */
public class DormAdapter extends ListAdapter<DormWithOccupancy, DormAdapter.Holder> {

    public interface OnDormClick {
        void onClick(DormWithOccupancy item);
    }

    private final OnDormClick onClick;

    public DormAdapter(OnDormClick onClick) {
        super(DIFF);
        this.onClick = onClick;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_dorm, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        DormWithOccupancy item = getItem(position);
        Dorm dorm = item.dorm;
        Context context = holder.itemView.getContext();

        holder.name.setText(dorm.displayName());
        boolean female = Gender.FEMALE.equals(dorm.gender);
        holder.gender.setText(female ? R.string.dorm_female : R.string.dorm_male);
        holder.gender.setBackgroundColor(ContextCompat.getColor(context, female ? R.color.tag_female : R.color.tag_male));
        if (dorm.isAvailableForAssign()) {
            holder.statusBadge.setVisibility(View.GONE);
        } else {
            holder.statusBadge.setVisibility(View.VISIBLE);
            holder.statusBadge.setText(Dorm.statusLabel(dorm.status));
            boolean disabled = Dorm.STATUS_DISABLED.equals(dorm.status);
            holder.statusBadge.setBackgroundColor(ContextCompat.getColor(
                    context, disabled ? R.color.status_full : R.color.colorAccent));
        }
        holder.detail.setText(context.getString(R.string.dorm_item_detail, dorm.floor, dorm.capacity));
        holder.occupancy.setText(context.getString(R.string.dorm_occupancy_ratio, item.occupied, dorm.capacity));
        holder.progress.setMax(dorm.capacity);
        holder.progress.setProgress(item.occupied);
        if (!dorm.isAvailableForAssign()) {
            holder.status.setText(Dorm.statusLabel(dorm.status));
            holder.status.setTextColor(ContextCompat.getColor(context,
                    Dorm.STATUS_DISABLED.equals(dorm.status) ? R.color.status_full : R.color.colorAccent));
        } else if (item.isFull()) {
            holder.status.setText(R.string.dorm_full);
            holder.status.setTextColor(ContextCompat.getColor(context, R.color.status_full));
        } else {
            holder.status.setText(context.getString(R.string.dorm_vacant_beds, item.vacancies()));
            holder.status.setTextColor(ContextCompat.getColor(context, R.color.status_vacant));
        }
        holder.itemView.setOnClickListener(v -> onClick.onClick(item));
    }

    static class Holder extends RecyclerView.ViewHolder {
        final TextView name;
        final TextView gender;
        final TextView statusBadge;
        final TextView detail;
        final TextView occupancy;
        final TextView status;
        final LinearProgressIndicator progress;

        Holder(View view) {
            super(view);
            name = view.findViewById(R.id.name);
            gender = view.findViewById(R.id.gender);
            statusBadge = view.findViewById(R.id.room_status_badge);
            detail = view.findViewById(R.id.detail);
            occupancy = view.findViewById(R.id.occupancy);
            status = view.findViewById(R.id.status);
            progress = view.findViewById(R.id.progress);
        }
    }

    private static final DiffUtil.ItemCallback<DormWithOccupancy> DIFF = new DiffUtil.ItemCallback<>() {
        @Override
        public boolean areItemsTheSame(@NonNull DormWithOccupancy a, @NonNull DormWithOccupancy b) {
            return a.dorm.id == b.dorm.id;
        }

        @Override
        public boolean areContentsTheSame(@NonNull DormWithOccupancy a, @NonNull DormWithOccupancy b) {
            return a.occupied == b.occupied
                    && a.dorm.capacity == b.dorm.capacity
                    && a.dorm.floor == b.dorm.floor
                    && a.dorm.building.equals(b.dorm.building)
                    && a.dorm.roomNo.equals(b.dorm.roomNo)
                    && a.dorm.gender.equals(b.dorm.gender)
                    && Objects.equals(a.dorm.status, b.dorm.status)
                    && Objects.equals(a.dorm.note, b.dorm.note);
        }
    };
}
