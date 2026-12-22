package com.ljx.susheguanli.dorm;

import android.content.Intent;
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
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;
import com.ljx.susheguanli.R;
import com.ljx.susheguanli.auth.SessionManager;
import com.ljx.susheguanli.data.entity.DormWithOccupancy;
import com.ljx.susheguanli.data.entity.Gender;

import java.util.List;

/**
 * 宿舍列表：搜索、按楼栋筛选、查看入住情况；点一项进详情，右下角按钮新增。
 */
public class DormListActivity extends AppCompatActivity {
    private DormListViewModel viewModel;
    private ChipGroup chipGroup;
    private TextView summary;
    private TextView empty;
    private TextInputEditText search;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dorm_list);
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());
        SessionManager session = new SessionManager(this);

        chipGroup = findViewById(R.id.building_chips);
        ChipGroup genderChips = findViewById(R.id.gender_chips);
        Chip vacantChip = findViewById(R.id.chip_vacant);
        summary = findViewById(R.id.summary);
        empty = findViewById(R.id.empty);
        search = findViewById(R.id.search);
        RecyclerView list = findViewById(R.id.list);

        DormAdapter adapter = new DormAdapter(item -> startActivity(
                new Intent(this, DormDetailActivity.class).putExtra(DormDetailActivity.EXTRA_DORM_ID, item.dorm.id)));
        list.setLayoutManager(new LinearLayoutManager(this));
        list.setAdapter(adapter);

        viewModel = new ViewModelProvider(this).get(DormListViewModel.class);
        viewModel.dorms().observe(this, dorms -> {
            adapter.submitList(dorms);
            showSummary(dorms);
        });
        viewModel.buildings().observe(this, this::showBuildingChips);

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
        chipGroup.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) {
                return;
            }
            Chip chip = group.findViewById(checkedIds.get(0));
            viewModel.setBuilding((String) chip.getTag());
        });

        addGenderChip(genderChips, R.string.filter_all, null);
        addGenderChip(genderChips, R.string.dorm_male, Gender.MALE);
        addGenderChip(genderChips, R.string.dorm_female, Gender.FEMALE);
        genderChips.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (!checkedIds.isEmpty()) {
                Chip chip = group.findViewById(checkedIds.get(0));
                viewModel.setGender((String) chip.getTag());
            }
        });
        vacantChip.setChecked(viewModel.onlyVacant());
        vacantChip.setOnCheckedChangeListener((btn, checked) -> viewModel.setOnlyVacant(checked));

        View fabAdd = findViewById(R.id.fab_add);
        fabAdd.setVisibility(session.isAdmin() ? View.VISIBLE : View.GONE);
        fabAdd.setOnClickListener(v -> showAddOptions());
    }

    private void showAddOptions() {
        BottomSheetDialog dialog = new BottomSheetDialog(this);
        View sheet = getLayoutInflater().inflate(R.layout.dialog_add_options, null);
        ((TextView) sheet.findViewById(R.id.sheet_title)).setText(R.string.dorm_add_sheet_title);
        ((TextView) sheet.findViewById(R.id.option_single_title)).setText(R.string.dorm_add_single);
        ((TextView) sheet.findViewById(R.id.option_single_desc)).setText(R.string.dorm_add_single_desc);
        ((TextView) sheet.findViewById(R.id.option_batch_title)).setText(R.string.dorm_batch_title);
        ((TextView) sheet.findViewById(R.id.option_batch_desc)).setText(R.string.dorm_batch_desc);

        sheet.findViewById(R.id.option_single).setOnClickListener(v -> {
            dialog.dismiss();
            startActivity(new Intent(this, DormEditActivity.class));
        });
        sheet.findViewById(R.id.option_batch).setOnClickListener(v -> {
            dialog.dismiss();
            startActivity(new Intent(this, DormBatchActivity.class));
        });
        dialog.setContentView(sheet);
        dialog.show();
    }

    /** 楼栋筛选标签：“全部” + 每栋楼一个 */
    private void showBuildingChips(List<String> buildings) {
        String selected = viewModel.building();
        if (selected != null && !buildings.contains(selected)) {
            // 选中的楼栋已经没有宿舍了，回到“全部”
            selected = null;
            viewModel.setBuilding(null);
        }
        chipGroup.removeAllViews();
        chipGroup.addView(makeChip(getString(R.string.all_buildings), null, selected == null));
        for (String b : buildings) {
            chipGroup.addView(makeChip(b, b, b.equals(selected)));
        }
    }

    private Chip makeChip(String text, String building, boolean checked) {
        Chip chip = (Chip) getLayoutInflater().inflate(R.layout.chip_filter, chipGroup, false);
        chip.setId(View.generateViewId());
        chip.setText(text);
        chip.setTag(building);
        chip.setChecked(checked);
        return chip;
    }

    private void addGenderChip(ChipGroup group, int textRes, String gender) {
        Chip chip = (Chip) getLayoutInflater().inflate(R.layout.chip_filter, group, false);
        chip.setId(View.generateViewId());
        chip.setText(textRes);
        chip.setTag(gender);
        String current = viewModel.gender();
        chip.setChecked(gender == null ? current == null : gender.equals(current));
        group.addView(chip);
    }

    private void showSummary(List<DormWithOccupancy> dorms) {
        int vacant = 0;
        for (DormWithOccupancy d : dorms) {
            vacant += d.vacancies();
        }
        summary.setText(getString(R.string.dorm_summary, dorms.size(), vacant));

        boolean filtering = viewModel.isFiltering();
        empty.setVisibility(dorms.isEmpty() ? View.VISIBLE : View.GONE);
        empty.setText(filtering ? R.string.dorm_empty_filtered : R.string.dorm_empty);
    }
}
