package com.ljx.susheguanli.repair;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;
import com.ljx.susheguanli.R;
import com.ljx.susheguanli.data.entity.Dorm;
import com.ljx.susheguanli.data.entity.RepairTicket;

import java.util.ArrayList;
import java.util.List;

/**
 * 报修工单列表页：登记报修、按状态筛选、搜索，点击工单推进状态流转。
 */
public class RepairListActivity extends AppCompatActivity {
    private static final String[] CATEGORIES = {
            RepairTicket.CAT_PLUMBING,
            RepairTicket.CAT_FURNITURE,
            RepairTicket.CAT_DOOR_WINDOW,
            RepairTicket.CAT_NETWORK,
            RepairTicket.CAT_OTHER
    };

    private RepairListViewModel viewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_repair_list);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        TextView summary = findViewById(R.id.summary);
        TextView empty = findViewById(R.id.empty);
        TextInputEditText search = findViewById(R.id.search);
        ChipGroup chips = findViewById(R.id.status_chips);
        RecyclerView list = findViewById(R.id.list);

        RepairTicketAdapter adapter = new RepairTicketAdapter(this::showHandleDialog);
        list.setLayoutManager(new LinearLayoutManager(this));
        list.setAdapter(adapter);

        viewModel = new ViewModelProvider(this).get(RepairListViewModel.class);
        viewModel.tickets().observe(this, tickets -> {
            adapter.submitList(tickets);
            int open = 0;
            for (RepairTicket t : tickets) {
                if (RepairTicket.STATUS_PENDING.equals(t.status) || RepairTicket.STATUS_IN_PROGRESS.equals(t.status)) {
                    open++;
                }
            }
            summary.setText(getString(R.string.repair_summary, tickets.size(), open));
            empty.setVisibility(tickets.isEmpty() ? View.VISIBLE : View.GONE);
            empty.setText(viewModel.isFiltering() ? R.string.repair_empty_filtered : R.string.repair_empty);
        });
        viewModel.message().observe(this, event -> {
            Integer msg = event.getContentIfNotHandled();
            if (msg != null) {
                Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
            }
        });
        viewModel.dormsForCreate().observe(this, event -> {
            List<Dorm> dorms = event.getContentIfNotHandled();
            if (dorms != null) {
                showCreateDialog(dorms);
            }
        });

        addChip(chips, R.string.filter_all, null);
        addChip(chips, R.string.repair_status_pending, RepairTicket.STATUS_PENDING);
        addChip(chips, R.string.repair_status_in_progress, RepairTicket.STATUS_IN_PROGRESS);
        addChip(chips, R.string.repair_status_completed, RepairTicket.STATUS_COMPLETED);
        addChip(chips, R.string.repair_status_closed, RepairTicket.STATUS_CLOSED);
        chips.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (!checkedIds.isEmpty()) {
                Chip chip = group.findViewById(checkedIds.get(0));
                viewModel.setStatus((String) chip.getTag());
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

        findViewById(R.id.fab_add).setOnClickListener(v -> viewModel.loadDormsForCreate());
    }

    private void addChip(ChipGroup group, int textRes, String status) {
        Chip chip = (Chip) getLayoutInflater().inflate(R.layout.chip_filter, group, false);
        chip.setId(View.generateViewId());
        chip.setText(textRes);
        chip.setTag(status);
        String current = viewModel.status();
        chip.setChecked(status == null ? current == null : status.equals(current));
        group.addView(chip);
    }

    private void showCreateDialog(List<Dorm> dorms) {
        if (dorms.isEmpty()) {
            Toast.makeText(this, R.string.err_repair_no_dorms, Toast.LENGTH_SHORT).show();
            return;
        }
        View view = getLayoutInflater().inflate(R.layout.dialog_create_repair, null);
        Spinner spDorm = view.findViewById(R.id.spinner_dorm);
        Spinner spCategory = view.findViewById(R.id.spinner_category);
        CheckBox cbUrgent = view.findViewById(R.id.urgent);
        EditText etDesc = view.findViewById(R.id.description);
        EditText etReporter = view.findViewById(R.id.reporter);
        EditText etPhone = view.findViewById(R.id.phone);

        String[] dormNames = new String[dorms.size()];
        for (int i = 0; i < dorms.size(); i++) {
            dormNames[i] = dorms.get(i).displayName();
        }
        spDorm.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, dormNames));
        spCategory.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, CATEGORIES));

        new AlertDialog.Builder(this)
                .setTitle(R.string.repair_add_title)
                .setView(view)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.save, (d, w) -> {
                    Dorm dorm = dorms.get(spDorm.getSelectedItemPosition());
                    String cat = CATEGORIES[spCategory.getSelectedItemPosition()];
                    String priority = cbUrgent.isChecked()
                            ? RepairTicket.PRIORITY_URGENT : RepairTicket.PRIORITY_NORMAL;
                    viewModel.createTicket(dorm, cat, priority,
                            etDesc.getText().toString(),
                            etReporter.getText().toString(),
                            etPhone.getText().toString());
                })
                .show();
    }

    private void showHandleDialog(RepairTicket ticket) {
        if (!viewModel.session().canManageBuilding(ticket.building)) {
            Toast.makeText(this, R.string.err_no_building_permission, Toast.LENGTH_SHORT).show();
            return;
        }
        List<String> labels = new ArrayList<>();
        List<String> targets = new ArrayList<>();
        if (RepairTicket.canTransition(ticket.status, RepairTicket.STATUS_IN_PROGRESS)) {
            labels.add(getString(R.string.repair_action_start));
            targets.add(RepairTicket.STATUS_IN_PROGRESS);
        }
        if (RepairTicket.canTransition(ticket.status, RepairTicket.STATUS_COMPLETED)) {
            labels.add(getString(R.string.repair_action_complete));
            targets.add(RepairTicket.STATUS_COMPLETED);
        }
        if (RepairTicket.canTransition(ticket.status, RepairTicket.STATUS_CLOSED)) {
            labels.add(getString(R.string.repair_action_close));
            targets.add(RepairTicket.STATUS_CLOSED);
        }
        if (RepairTicket.canTransition(ticket.status, RepairTicket.STATUS_PENDING)) {
            labels.add(getString(R.string.repair_action_reopen));
            targets.add(RepairTicket.STATUS_PENDING);
        }
        if (targets.isEmpty()) {
            Toast.makeText(this, R.string.repair_already_closed, Toast.LENGTH_SHORT).show();
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle(getString(R.string.repair_handle_title, ticket.dormName, RepairTicket.statusLabel(ticket.status)))
                .setItems(labels.toArray(new String[0]), (d, which) ->
                        showHandleNoteDialog(ticket, targets.get(which), labels.get(which)))
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void showHandleNoteDialog(RepairTicket ticket, String targetStatus, String actionLabel) {
        EditText input = new EditText(this);
        input.setHint(R.string.repair_handle_note_hint);
        if (ticket.handleNote != null) {
            input.setText(ticket.handleNote);
        }
        int pad = Math.round(getResources().getDisplayMetrics().density * 20);
        input.setPadding(pad, pad / 2, pad, pad / 2);

        new AlertDialog.Builder(this)
                .setTitle(actionLabel)
                .setView(input)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.save, (d, w) ->
                        viewModel.transitionTicket(ticket.id, targetStatus, input.getText().toString()))
                .show();
    }
}
