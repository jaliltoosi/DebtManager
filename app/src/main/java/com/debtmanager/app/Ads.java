package com.debtmanager.app;

import android.app.Activity;
import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

import com.google.android.gms.ads.AdError;
import com.google.android.gms.ads.AdListener;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdSize;
import com.google.android.gms.ads.AdView;
import com.google.android.gms.ads.FullScreenContentCallback;
import com.google.android.gms.ads.LoadAdError;
import com.google.android.gms.ads.MobileAds;
import com.google.android.gms.ads.interstitial.InterstitialAd;
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback;
import com.google.android.ump.ConsentForm;
import com.google.android.ump.ConsentInformation;
import com.google.android.ump.ConsentRequestParameters;
import com.google.android.ump.FormError;
import com.google.android.ump.UserMessagingPlatform;

import java.util.ArrayList;

/**
 * درآمدزایی از Google AdMob (Google Mobile Ads SDK) با رضایت‌گیری UMP:
 * - بنر تطبیقی (Adaptive Banner) در پایین صفحه اصلی
 * - تبلیغ میان‌برنامه‌ای (Interstitial) پس از ذخیره بدهی با محدودیت تعداد و فاصله زمانی
 * - رضایت تبلیغات شخصی‌سازی‌شده (UMP) و امکان تغییر آن از «تنظیمات ← تبلیغات و حریم خصوصی»
 * در صورت نبود رضایت یا خطا، هیچ تبلیغی بارگذاری نمی‌شود و برنامه بدون اختلال کار می‌کند.
 */
public final class Ads {

    private static final String TAG = "Ads";
    private static final long INTERSTITIAL_COOLDOWN_MS = 60_000L;
    private static final int SAVES_BEFORE_INTERSTITIAL = 2;

    private static boolean sdkInitialized = false;
    private static boolean canRequestAds = false;
    private static InterstitialAd interstitial;
    private static boolean loadingInterstitial = false;
    private static int savesSinceInterstitial = 0;
    private static long lastInterstitialShown = 0L;
    private static final ArrayList<Runnable> pendingBanners = new ArrayList<>();

    private Ads() {
    }

    /** شروع جریان رضایت UMP و سپس راه‌اندازی SDK (در MainActivity.onCreate صدا زده می‌شود) */
    public static void init(final Activity a) {
        if (a == null) return;
        try {
            final ConsentInformation ci = UserMessagingPlatform.getConsentInformation(a);
            if (ci.canRequestAds()) {
                // رضایت قبلی موجود است؛ فرم فقط در صورت نیاز نمایش داده می‌شود
                canRequestAds = true;
                initSdk();
            }
            ConsentRequestParameters params = new ConsentRequestParameters.Builder().build();
            ci.requestConsentInfoUpdate(a, params,
                    new ConsentInformation.OnConsentInfoUpdateSuccessListener() {
                        @Override
                        public void onConsentInfoUpdateSuccess() {
                            try {
                                UserMessagingPlatform.loadAndShowConsentFormIfRequired(a,
                                        new ConsentForm.OnConsentFormDismissedListener() {
                                            @Override
                                            public void onConsentFormDismissed(FormError error) {
                                                afterConsent(ci);
                                            }
                                        });
                            } catch (Throwable t) {
                                afterConsent(ci);
                            }
                        }
                    },
                    new ConsentInformation.OnConsentInfoUpdateFailureListener() {
                        @Override
                        public void onConsentInfoUpdateFailure(FormError error) {
                            afterConsent(ci);
                        }
                    });
        } catch (Throwable t) {
            // UMP در دسترس نیست؛ بدون رضایت هیچ تبلیغی نمایش داده نمی‌شود
            canRequestAds = false;
        }
    }

    private static void afterConsent(ConsentInformation ci) {
        boolean can = false;
        try {
            can = ci != null && ci.canRequestAds();
        } catch (Throwable ignored) {
        }
        canRequestAds = can;
        if (!can) return;
        initSdk();
    }

    private static void initSdk() {
        if (!sdkInitialized) {
            try {
                Context c = App.get();
                if (c == null) return;
                MobileAds.initialize(c);
                sdkInitialized = true;
            } catch (Throwable t) {
                sdkInitialized = false;
                return;
            }
        }
        runPendingBanners();
        loadInterstitial();
    }

    /** اتصال بنر تطبیقی به کانتینر؛ تا بارگذاری موفق، کانتینر مخفی می‌ماند */
    public static void attachBanner(final Activity a, final ViewGroup container) {
        if (a == null || container == null) return;
        container.setVisibility(View.GONE);
        if (!sdkInitialized || !canRequestAds) {
            pendingBanners.add(new Runnable() {
                @Override
                public void run() {
                    if (container.isAttachedToWindow() && !a.isFinishing()) attachBannerNow(a, container);
                }
            });
            return;
        }
        attachBannerNow(a, container);
    }

    private static void runPendingBanners() {
        if (pendingBanners.isEmpty()) return;
        ArrayList<Runnable> copy = new ArrayList<>(pendingBanners);
        pendingBanners.clear();
        for (Runnable r : copy) {
            try {
                r.run();
            } catch (Throwable ignored) {
            }
        }
    }

    private static void attachBannerNow(final Activity a, final ViewGroup container) {
        try {
            container.removeAllViews();
            AdView adView = new AdView(a);
            adView.setAdUnitId(a.getString(R.string.admob_banner_home));
            int widthDp = (int) (a.getResources().getDisplayMetrics().widthPixels / a.getResources().getDisplayMetrics().density);
            int adWidth = Math.max(200, widthDp - 32);
            adView.setAdSize(AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(a, adWidth));
            adView.setAdListener(new AdListener() {
                @Override
                public void onAdLoaded() {
                    container.setVisibility(View.VISIBLE);
                }

                @Override
                public void onAdFailedToLoad(LoadAdError adError) {
                    container.setVisibility(View.GONE);
                }
            });
            ViewGroup.LayoutParams lp = (container instanceof LinearLayout)
                    ? new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                    : new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            container.addView(adView, lp);
            adView.loadAd(new AdRequest.Builder().build());
        } catch (Throwable t) {
            container.setVisibility(View.GONE);
        }
    }

    /** پس از ذخیره بدهی: شمارش و نمایش تبلیغ میان‌برنامه‌ای با محدودیت (هر ۲ ذخیره و حداقل ۶۰ ثانیه فاصله) */
    public static void onDebtSaved(final Activity a) {
        if (a == null) return;
        try {
            savesSinceInterstitial++;
            if (!sdkInitialized || !canRequestAds) return;
            long now = System.currentTimeMillis();
            if (savesSinceInterstitial >= SAVES_BEFORE_INTERSTITIAL
                    && now - lastInterstitialShown >= INTERSTITIAL_COOLDOWN_MS
                    && interstitial != null) {
                savesSinceInterstitial = 0;
                lastInterstitialShown = now;
                final InterstitialAd ad = interstitial;
                interstitial = null;
                ad.setFullScreenContentCallback(new FullScreenContentCallback() {
                    @Override
                    public void onAdDismissedFullScreenContent() {
                        loadInterstitial();
                    }

                    @Override
                    public void onAdFailedToShowFullScreenContent(AdError adError) {
                        loadInterstitial();
                    }
                });
                ad.show(a);
            } else if (interstitial == null) {
                loadInterstitial();
            }
        } catch (Throwable ignored) {
        }
    }

    private static void loadInterstitial() {
        Context c = App.get();
        if (c == null || !sdkInitialized || !canRequestAds || interstitial != null || loadingInterstitial) return;
        loadingInterstitial = true;
        try {
            InterstitialAd.load(c, c.getString(R.string.admob_interstitial_save), new AdRequest.Builder().build(),
                    new InterstitialAdLoadCallback() {
                        @Override
                        public void onAdLoaded(InterstitialAd ad) {
                            loadingInterstitial = false;
                            interstitial = ad;
                        }

                        @Override
                        public void onAdFailedToLoad(LoadAdError adError) {
                            loadingInterstitial = false;
                            interstitial = null;
                        }
                    });
        } catch (Throwable t) {
            loadingInterstitial = false;
        }
    }

    /** نمایش فرم تنظیمات حریم خصوصی تبلیغات (تغییر رضایت) از تنظیمات */
    public static void showPrivacyOptions(final Activity a) {
        if (a == null) return;
        try {
            ConsentInformation ci = UserMessagingPlatform.getConsentInformation(a);
            if (ci.getPrivacyOptionsRequirementStatus() == ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED) {
                UserMessagingPlatform.showPrivacyOptionsForm(a, new ConsentForm.OnConsentFormDismissedListener() {
                    @Override
                    public void onConsentFormDismissed(FormError error) {
                        try {
                            afterConsent(UserMessagingPlatform.getConsentInformation(a));
                        } catch (Throwable ignored) {
                        }
                    }
                });
            } else {
                Ui.toast(a, T.t("تنظیمات حریم خصوصی تبلیغات در حال حاضر در دسترس نیست"));
            }
        } catch (Throwable t) {
            Ui.toast(a, T.t("تنظیمات حریم خصوصی تبلیغات در حال حاضر در دسترس نیست"));
        }
    }
}
