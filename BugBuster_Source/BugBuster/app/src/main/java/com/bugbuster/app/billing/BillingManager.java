package com.bugbuster.app.billing;

import android.app.Activity;
import android.content.Context;
import com.android.billingclient.api.*;
import java.util.ArrayList;
import java.util.List;

public class BillingManager implements PurchasesUpdatedListener {

    public interface BillingCallback {
        void onPurchaseSuccess(String productId);
        void onPurchaseRestored(List<String> productIds);
        void onBillingError(String message);
    }

    private static final List<String> PRODUCT_IDS = List.of(
        "python_pack",
        "js_pack",
        "html_pack",
        "ultimate_bundle"
    );

    private final Context         mContext;
    private final BillingCallback mCallback;
    private       BillingClient   mBillingClient;

    public BillingManager(Context context, BillingCallback callback) {
        mContext  = context;
        mCallback = callback;
    }

    public void initialize() {
        mBillingClient = BillingClient.newBuilder(mContext)
            .setListener(this)
            .enablePendingPurchases()
            .build();

        mBillingClient.startConnection(new BillingClientStateListener() {
            @Override
            public void onBillingSetupFinished(BillingResult result) {
                if (result.getResponseCode() == BillingClient.BillingResponseCode.OK) {
                    queryExistingPurchases();
                } else {
                    mCallback.onBillingError("Setup failed: " + result.getDebugMessage());
                }
            }

            @Override
            public void onBillingServiceDisconnected() {
                // Optionally retry connection here
            }
        });
    }

    public void purchase(Activity activity, String productId) {
        List<QueryProductDetailsParams.Product> products = List.of(
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(productId)
                .setProductType(BillingClient.ProductType.INAPP)
                .build()
        );

        QueryProductDetailsParams params = QueryProductDetailsParams.newBuilder()
            .setProductList(products)
            .build();

        mBillingClient.queryProductDetailsAsync(params, (billingResult, productDetailsList) -> {
            if (billingResult.getResponseCode() != BillingClient.BillingResponseCode.OK
                    || productDetailsList.isEmpty()) {
                mCallback.onBillingError("Product not found: " + productId);
                return;
            }

            BillingFlowParams flowParams = BillingFlowParams.newBuilder()
                .setProductDetailsParamsList(List.of(
                    BillingFlowParams.ProductDetailsParams.newBuilder()
                        .setProductDetails(productDetailsList.get(0))
                        .build()
                ))
                .build();

            mBillingClient.launchBillingFlow(activity, flowParams);
        });
    }

    @Override
    public void onPurchasesUpdated(BillingResult result, List<Purchase> purchases) {
        if (result.getResponseCode() == BillingClient.BillingResponseCode.OK
                && purchases != null) {
            for (Purchase purchase : purchases) {
                acknowledgePurchase(purchase);
            }
        } else if (result.getResponseCode() != BillingClient.BillingResponseCode.USER_CANCELED) {
            mCallback.onBillingError(result.getDebugMessage());
        }
    }

    private void acknowledgePurchase(Purchase purchase) {
        if (purchase.getPurchaseState() != Purchase.PurchaseState.PURCHASED) return;

        if (!purchase.isAcknowledged()) {
            AcknowledgePurchaseParams params = AcknowledgePurchaseParams.newBuilder()
                .setPurchaseToken(purchase.getPurchaseToken())
                .build();

            mBillingClient.acknowledgePurchase(params, billingResult -> {
                if (billingResult.getResponseCode() == BillingClient.BillingResponseCode.OK) {
                    for (String productId : purchase.getProducts()) {
                        mCallback.onPurchaseSuccess(productId);
                    }
                }
            });
        } else {
            for (String productId : purchase.getProducts()) {
                mCallback.onPurchaseSuccess(productId);
            }
        }
    }

    private void queryExistingPurchases() {
        mBillingClient.queryPurchasesAsync(
            QueryPurchasesParams.newBuilder()
                .setProductType(BillingClient.ProductType.INAPP)
                .build(),
            (result, purchases) -> {
                if (result.getResponseCode() != BillingClient.BillingResponseCode.OK) return;
                List<String> ownedIds = new ArrayList<>();
                for (Purchase p : purchases) {
                    if (p.getPurchaseState() == Purchase.PurchaseState.PURCHASED) {
                        ownedIds.addAll(p.getProducts());
                    }
                }
                if (!ownedIds.isEmpty()) mCallback.onPurchaseRestored(ownedIds);
            }
        );
    }

    public void destroy() {
        if (mBillingClient != null) mBillingClient.endConnection();
    }
}
