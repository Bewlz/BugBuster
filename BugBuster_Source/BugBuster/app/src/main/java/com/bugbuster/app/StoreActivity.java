package com.bugbuster.app;

import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.android.billingclient.api.*;
import com.bugbuster.app.billing.BillingManager;
import java.util.List;

public class StoreActivity extends AppCompatActivity implements BillingManager.BillingCallback {

    private BillingManager mBillingManager;

    private Button mBtnPython;
    private Button mBtnJs;
    private Button mBtnHtml;
    private Button mBtnBundle;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_store);

        mBillingManager = new BillingManager(this, this);
        mBillingManager.initialize();

        bindButtons();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        mBillingManager.destroy();
    }

    private void bindButtons() {
        mBtnPython = findViewById(R.id.btn_buy_python);
        mBtnJs     = findViewById(R.id.btn_buy_js);
        mBtnHtml   = findViewById(R.id.btn_buy_html);
        mBtnBundle = findViewById(R.id.btn_buy_bundle);

        mBtnPython.setOnClickListener(v -> mBillingManager.purchase(this, "python_pack"));
        mBtnJs    .setOnClickListener(v -> mBillingManager.purchase(this, "js_pack"));
        mBtnHtml  .setOnClickListener(v -> mBillingManager.purchase(this, "html_pack"));
        mBtnBundle.setOnClickListener(v -> mBillingManager.purchase(this, "ultimate_bundle"));
    }

    // ── BillingCallback ───────────────────────────────────────────────────────

    @Override
    public void onPurchaseSuccess(String productId) {
        getSharedPreferences("bugbuster", MODE_PRIVATE)
            .edit()
            .putBoolean("premium_unlocked", true)
            .putBoolean("purchased_" + productId, true)
            .apply();

        runOnUiThread(() ->
            Toast.makeText(this, "Unlocked! New challenges are ready.", Toast.LENGTH_LONG).show()
        );
        updateButtonStates();
    }

    @Override
    public void onPurchaseRestored(List<String> productIds) {
        if (productIds.isEmpty()) return;
        var prefs = getSharedPreferences("bugbuster", MODE_PRIVATE).edit();
        prefs.putBoolean("premium_unlocked", true);
        for (String id : productIds) prefs.putBoolean("purchased_" + id, true);
        prefs.apply();
        updateButtonStates();
    }

    @Override
    public void onBillingError(String message) {
        runOnUiThread(() ->
            Toast.makeText(this, "Billing error: " + message, Toast.LENGTH_LONG).show()
        );
    }

    private void updateButtonStates() {
        var prefs = getSharedPreferences("bugbuster", MODE_PRIVATE);
        runOnUiThread(() -> {
            if (prefs.getBoolean("purchased_python_pack", false))
                mBtnPython.setText("Owned ✓");
            if (prefs.getBoolean("purchased_js_pack", false))
                mBtnJs.setText("Owned ✓");
            if (prefs.getBoolean("purchased_html_pack", false))
                mBtnHtml.setText("Owned ✓");
            if (prefs.getBoolean("purchased_ultimate_bundle", false))
                mBtnBundle.setText("Owned ✓");
        });
    }
}
