package com.crownprodcutions.bpn.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.RadioGroup;
import com.crownprodcutions.bpn.R;

public class ShopFilterActivity extends BaseBpnActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shop_filter);
        wireBackButton(findViewById(R.id.btnBackFilter));

        RadioGroup group = findViewById(R.id.radioServiceFilter);
        findViewById(R.id.btnApplyShopFilter).setOnClickListener(v -> {
            int checked = group.getCheckedRadioButtonId();
            String filter = "";
            if (checked == R.id.radioPrintOnly) filter = "PRINT";
            if (checked == R.id.radioPhotocopyOnly) filter = "PHOTOCOPY";
            Intent data = new Intent();
            data.putExtra("service_filter", filter);
            setResult(RESULT_OK, data);
            finish();
        });
    }
}
