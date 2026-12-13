package com.livia.rakdlms;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.media.audiofx.DynamicsProcessing;
import android.media.audiofx.Visualizer;
import android.os.Build;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

public class MainActivity extends AppCompatActivity {

    private WebView webView;
    private DynamicsProcessing globalDsp;
    private Visualizer visualizer;

    private float currentInputGain = 0f;
    private float currentMasterGain = 0f;
    private float bbeLoContour = 0f;
    private float bbeProcess = 0f;
    private boolean dspEnabled = true;

    private static final float[] FREQ_31 = {
        20f, 25f, 31.5f, 40f, 50f, 63f, 80f, 100f, 125f, 160f,
        200f, 250f, 315f, 400f, 500f, 630f, 800f, 1000f, 1250f, 1600f,
        2000f, 2500f, 3150f, 4000f, 5000f, 6300f, 8000f, 10000f, 12500f, 16000f, 20000f
    };
    private final float[] userEqGains = new float[31];

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Jalankan Foreground Service agar tidak mati saat tombol Home ditekan
        Intent serviceIntent = new Intent(this, AudioDspService.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(serviceIntent);
        } else {
            startService(serviceIntent);
        }

        // Minta izin RECORD_AUDIO untuk pembacaan LED VU Meter real-time
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.RECORD_AUDIO}, 200);
        }

        initGlobalDsp();
        initVisualizer();

        webView = new WebView(this);
        setContentView(webView);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setAllowFileAccess(true);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setCacheMode(WebSettings.LOAD_DEFAULT);

        webView.addJavascriptInterface(new DspBridge(), "AndroidDSP");
        webView.setWebChromeClient(new WebChromeClient());
        webView.setWebViewClient(new WebViewClient());
        webView.loadUrl("file:///android_asset/index.html");
    }

    private void initGlobalDsp() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            try {
                DynamicsProcessing.Config.Builder builder =
                        new DynamicsProcessing.Config.Builder(
                                DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
                                2,      // Stereo L/R
                                true,   // Pre-EQ
                                31,     // 31 Band Pre-EQ
                                true,   // Multi-Band Compressor
                                4,      // 4 Band MBC
                                true,   // Post-EQ
                                31,     // 31 Band Post-EQ
                                true    // Brickwall Limiter
                        );

                DynamicsProcessing.Config config = builder.build();

                for (int ch = 0; ch < 2; ch++) {
                    DynamicsProcessing.Eq preEq = config.getPreEqByChannelIndex(ch);
                    DynamicsProcessing.Eq postEq = config.getPostEqByChannelIndex(ch);
                    for (int b = 0; b < 31; b++) {
                        preEq.getBand(b).setCutoffFrequency(FREQ_31[b]);
                        preEq.getBand(b).setGain(0f);
                        postEq.getBand(b).setCutoffFrequency(FREQ_31[b]);
                        postEq.getBand(b).setGain(0f);
                    }
                    config.setPreEqByChannelIndex(ch, preEq);
                    config.setPostEqByChannelIndex(ch, postEq);

                    DynamicsProcessing.Limiter limiter = config.getLimiterByChannelIndex(ch);
                    limiter.setEnabled(true);
                    limiter.setAttackTime(1f);
                    limiter.setReleaseTime(60f);
                    limiter.setRatio(10f);
                    limiter.setThreshold(-1.5f);
                    limiter.setPostGain(0f);
                    config.setLimiterByChannelIndex(ch, limiter);
                }

                // Session 0 = Mengontrol SEMUA audio output sistem Android
                globalDsp = new DynamicsProcessing(0, 0, config);
                globalDsp.setEnabled(true);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    private void initVisualizer() {
        try {
            visualizer = new Visualizer(0);
            visualizer.setCaptureSize(Visualizer.getCaptureSizeRange()[1]);
            visualizer.setDataCaptureListener(new Visualizer.OnDataCaptureListener() {
                @Override
                public void onWaveFormDataCapture(Visualizer vis, byte[] waveform, int samplingRate) {
                    long sum = 0;
                    for (byte b : waveform) {
                        int val = (b & 0xFF) - 128;
                        sum += (long) val * val;
                    }
                    double rms = Math.sqrt((double) sum / waveform.length) / 128.0;
                    final int level = (int) Math.min(100, rms * 260);
                    runOnUiThread(() -> {
                        if (webView != null) {
                            webView.evaluateJavascript("if(window.updateVuFromAndroid) updateVuFromAndroid(" + level + ");", null);
                        }
                    });
                }

                @Override
                public void onFftDataCapture(Visualizer vis, byte[] fft, int samplingRate) {}
            }, Visualizer.getMaxCaptureRate() / 2, true, false);
            visualizer.setEnabled(true);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void applyAllEqAndBbe() {
        if (globalDsp == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return;
        try {
            for (int ch = 0; ch < 2; ch++) {
                for (int b = 0; b < 31; b++) {
                    float bbeBoost = 0f;
                    // Lo Contour (40Hz - 160Hz)
                    if (b >= 3 && b <= 9) {
                        bbeBoost += (bbeLoContour / 100f) * 7.5f;
                    }
                    // Process Clarity (3.15kHz - 16kHz)
                    if (b >= 22 && b <= 29) {
                        bbeBoost += (bbeProcess / 100f) * 8.0f;
                    }
                    float totalBandGain = Math.max(-15f, Math.min(15f, userEqGains[b] + bbeBoost));
                    DynamicsProcessing.EqBand band = new DynamicsProcessing.EqBand(true, FREQ_31[b], totalBandGain);
                    globalDsp.setPostEqBandByChannelIndex(ch, b, band);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public class DspBridge {

        @JavascriptInterface
        public void setMaster(float inputDb, float masterDb) {
            currentInputGain = inputDb;
            currentMasterGain = masterDb;
            if (globalDsp != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                globalDsp.setInputGainAllChannelsTo(currentInputGain + currentMasterGain);
            }
        }

        @JavascriptInterface
        public void setEqBand(int index, float gainDb) {
            if (index >= 0 && index < 31) {
                userEqGains[index] = gainDb;
                applyAllEqAndBbe();
            }
        }

        @JavascriptInterface
        public void setBbe(float loContourPct, float processPct) {
            bbeLoContour = loContourPct;
            bbeProcess = processPct;
            applyAllEqAndBbe();
        }

        @JavascriptInterface
        public void setLimiter(boolean enabled, float thresholdDb) {
            if (globalDsp != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                for (int ch = 0; ch < 2; ch++) {
                    DynamicsProcessing.Limiter lim = new DynamicsProcessing.Limiter(
                            enabled, true, 1, 1f, 60f, 12f, thresholdDb, 0f
                    );
                    globalDsp.setLimiterByChannelIndex(ch, lim);
                }
            }
        }

        @JavascriptInterface
        public void setGlobalBypass(boolean active) {
            dspEnabled = active;
            if (globalDsp != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                globalDsp.setEnabled(dspEnabled);
            }
        }

        @JavascriptInterface
        public void openExternalYouTube() {
            Intent launch = getPackageManager().getLaunchIntentForPackage("com.google.android.youtube");
            if (launch != null) {
                startActivity(launch);
            }
        }
    }

    @Override
    protected void onDestroy() {
        if (visualizer != null) {
            visualizer.release();
        }
        if (globalDsp != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            globalDsp.release();
        }
        super.onDestroy();
    }
}
