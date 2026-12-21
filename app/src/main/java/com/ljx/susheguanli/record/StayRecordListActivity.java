package com.ljx.susheguanli.record;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;
import com.ljx.susheguanli.R;
import com.ljx.susheguanli.data.entity.StayRecord;

/**
 * 全局住宿变动记录页：按动作类型筛选、按姓名/学号/楼栋/操作人搜索。
 */
public class StayRecordListActivity extends AppCompatActivity {
    private StayRecordListViewModel viewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_stay_record_list);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        TextView summary = findViewById(R.id.summary);
        TextView empty = findViewById(R.id.empty);
        TextInputEditText search = findViewById(R.id.search);
        ChipGroup chips = findViewById(R.id.action_chips);
        RecyclerView list = findViewById(R.id.list);

        StayRecordAdapter adapter = new StayRecordAdapter(true);
        list.setLayoutManager(new LinearLayoutManager(this));
        list.setAdapter(adapter);

        viewModel = new ViewModelProvider(this).get(StayRecordListViewModel.class);
        viewModel.records().observe(this, records -> {
            adapter.submitList(records);
            summary.setText(getString(R.string.record_summary, records.size()));
            empty.setVisibility(records.isEmpty() ? View.VISIBLE : View.GONE);
            empty.setText(viewModel.isFiltering() ? R.string.record_empty_filtered : R.string.record_empty);
        });

        addChip(chips, R.string.filter_all, null);
        addChip(chips, R.string.record_action_check_in, StayRecord.ACTION_CHECK_IN);
        addChip(chips, R.string.record_action_move, StayRecord.ACTION_MOVE);
        addChip(chips, R.string.record_action_auto_assign, StayRecord.ACTION_AUTO_ASSIGN);
        addChip(chips, R.string.record_action_swap, StayRecord.ACTION_SWAP);
        addChip(chips, R.string.record_action_check_out, StayRecord.ACTION_CHECK_OUT);
        addChip(chips, R.string.record_action_archive, StayRecord.ACTION_ARCHIVE);
        addChip(chips, R.string.record_action_restore, StayRecord.ACTION_RESTORE);
        addChip(chips, R.string.record_action_delete, StayRecord.ACTION_DELETE);
        chips.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (!checkedIds.isEmpty()) {
                Chip chip = group.findViewById(checkedIds.get(0));
                viewModel.setAction((String) chip.getTag());
            }
        });

        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                viewModel.setKeyword(s.toString());
            }
        });
    }

    private void addChip(ChipGroup group, int textRes, String action) {
        Chip chip = (Chip) getLayoutInflater().inflate(R.layout.chip_filter, group, false);
        chip.setId(View.generateViewId());
        chip.setText(textRes);
        chip.setTag(action);
        String current = viewModel.action();
        chip.setChecked(action == null ? current == null : action.equals(current));
        group.addView(chip);
    }
}
