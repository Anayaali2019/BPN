package com.crownprodcutions.bpn.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.RadioGroup;
import android.widget.Spinner;
import com.crownprodcutions.bpn.R;
import com.crownprodcutions.bpn.models.OrderDraft;

public class PrintOptionsActivity extends BaseBpnActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_print_options);
        wireBackButton(findViewById(R.id.btnBackPrintOpts));

        OrderDraft draft = (OrderDraft) getIntent().getSerializableExtra("order_draft");
        if (draft == null) draft = new OrderDraft();

        Spinner spinnerPaper = findViewById(R.id.spinnerPaperSize);
        String[] sizes = new String[]{"A4", "A3", "Letter", "Legal"};
        spinnerPaper.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, sizes));

        RadioGroup colorGroup = findViewById(R.id.radioGroupColor);
        RadioGroup sideGroup = findViewById(R.id.radioGroupSides);
        EditText editCopies = findViewById(R.id.editCopies);
        EditText editPageSelection = findViewById(R.id.editPageSelection);

        OrderDraft finalDraft = draft;
        findViewById(R.id.btnPrintOptsNext).setOnClickListener(v -> {
            finalDraft.paperSize = spinnerPaper.getSelectedItem().toString();
            finalDraft.colorMode = colorGroup.getCheckedRadioButtonId() == R.id.radioColour
                    ? "colour"
                    : "blackandwhite";
            finalDraft.sideMode = sideGroup.getCheckedRadioButtonId() == R.id.radioDoubleSided
                    ? "dbl"
                    : "sgl";
            String copiesStr = editCopies.getText().toString().trim();
            int copies = copiesStr.isEmpty() ? 1 : Integer.parseInt(copiesStr);
            if (copies < 1) {
                showToast("Copies must be at least 1.");
                return;
            }
            finalDraft.copies = copies;
            finalDraft.pageSelection = editPageSelection.getText().toString().trim();
            if (finalDraft.pageSelection.isEmpty()) finalDraft.pageSelection = "all";

            Intent next = new Intent(this, FinishingOptionsActivity.class);
            next.putExtra("order_draft", finalDraft);
            startActivity(next);
        });
    }
}
