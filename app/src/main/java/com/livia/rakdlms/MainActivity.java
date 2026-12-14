package com.livia.rakdlms;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.media.audiofx.DynamicsProcessing;
import android.media.audiofx.Equalizer;
import android.media.audiofx.LoudnessEnhancer;
import android.media.audiofx.Visualizer;
import android.net.Uri;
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
    private Equalizer globalEq;
    private LoudnessEnhancer loudnessEnhancer;
    private Visualizer visualizer;

    private float currentInputGain = -2f;
    private float currentMasterGain = 0f;
    private float bbeLoContour = 55f;
    private float bbeProcess = 35f;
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
        setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
        super.onCreate(savedInstanceState);

        Intent serviceIntent = new Intent(this, AudioDspService.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(serviceIntent);
        } else {
            startService(serviceIntent);
        }

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.RECORD_AUDIO}, 200);
        } else {
            initVisualizer();
        }

        initGlobalDsp();

        webView = new WebView(this);
        setContentView(webView);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setAllowFileAccess(true);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
        settings.setCacheMode(WebSettings.LOAD_DEFAULT);

        String chromeMobileUA = "Mozilla/5.0 (Linux; Android 13; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36";
        settings.setUserAgentString(chromeMobileUA);

        webView.addJavascriptInterface(new DspBridge(), "AndroidDSP");
        webView.setWebChromeClient(new WebChromeClient());
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                if (webView != null) {
                    webView.evaluateJavascript("if (typeof syncAndroid === 'function') { syncAndroid(); }", null);
                }
            }
        });

        webView.loadUrl("file:///android_asset/index.html");
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 200 && grantResults.length > 0
                && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            initVisualizer();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
                == PackageManager.PERMISSION_GRANTED && visualizer == null) {
            initVisualizer();
        }
        if (webView != null) {
            webView.onResume();
        }
    }

    private void initGlobalDsp() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            try {
                DynamicsProcessing.Config.Builder builder =
                        new DynamicsProcessing.Config.Builder(
                                DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
                                2,
                                true,
                                31,
                                true,
                                31,
                                true,
                                4,
                                true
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
                    limiter.setRatio(12f);
                    limiter.setThreshold(-3.0f);
                    limiter.setPostGain(0f);
                    config.setLimiterByChannelIndex(ch, limiter);
                }

                globalDsp = new DynamicsProcessing(0, 0, config);
                globalDsp.setInputGainAllChannelsTo(-2f);
                globalDsp.setEnabled(true);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        try {
            globalEq = new Equalizer(0, 0);
            globalEq.setEnabled(true);
        } catch (Exception e) {
            e.printStackTrace();
        }

        try {
            loudnessEnhancer = new LoudnessEnhancer(0);
            loudnessEnhancer.setTargetGain(0);
            loudnessEnhancer.setEnabled(true);
        } catch (Exception e) {
            e.printStackTrace();
        }

        applyAllEqAndBbe();
        applyGainToEffects();
    }

    private void initVisualizer() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        try {
            if (visualizer != null) {
                try { visualizer.setEnabled(false); } catch (Exception ignored) {}
                try { visualizer.release(); } catch (Exception ignored) {}
                visualizer = null;
            }

            visualizer = new Visualizer(0);
            try {
                int[] captureRange = Visualizer.getCaptureSizeRange();
                visualizer.setCaptureSize(captureRange[1]);
            } catch (Exception ignored) {}

            int safeRate = Math.max(1000, Visualizer.getMaxCaptureRate() / 4);
            visualizer.setDataCaptureListener(new Visualizer.OnDataCaptureListener() {
                @Override
                public void onWaveFormDataCapture(Visualizer vis, byte[] waveform, int samplingRate) {
                    if (waveform == null || waveform.length == 0) return;
                    long sum = 0;
                    int peak = 0;
                    for (byte b : waveform) {
                        int val = Math.abs((b & 0xFF) - 128);
                        if (val > peak) peak = val;
                        sum += (long) val * val;
                    }
                    double rms = Math.sqrt((double) sum / waveform.length) / 128.0;
                    double peakNorm = peak / 128.0;
                    final int level = Math.min(100, Math.max((int) (rms * 2200), (int) (peakNorm * 140)));

                    runOnUiThread(() -> {
                        if (webView != null && level > 1) {
                            webView.evaluateJavascript(
                                    "if (typeof window.updateVuFromAndroid === 'function') { window.updateVuFromAndroid(" + level + "); }",
                                    null
                            );
                        }
                    });
                }

                @Override
                public void onFftDataCapture(Visualizer vis, byte[] fft, int samplingRate) {
                }
            }, safeRate, true, false);

            visualizer.setEnabled(true);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private float getPeakOrAverageGainForRange(int startIdx, int endIdx) {
        int s = Math.max(0, startIdx);
        int e = Math.min(FREQ_31.length - 1, endIdx);
        if (e < s) return userEqGains[s];
        float sum = 0f;
        float maxAbs = 0f;
        float signedMax = 0f;
        int count = 0;
        for (int i = s; i <= e; i++) {
            float v = userEqGains[i];
            sum += v;
            count++;
            if (Math.abs(v) > maxAbs) {
                maxAbs = Math.abs(v);
                signedMax = v;
            }
        }
        float avg = count > 0 ? (sum / count) : 0f;
        return (avg * 0.35f) + (signedMax * 0.65f);
    }

    private float getComputedBandGain(int bandIndex) {
        float bbeBoost = 0f;
        if (bandIndex >= 0 && bandIndex <= 10) {
            bbeBoost += (bbeLoContour / 100f) * 8.5f;
        }
        if (bandIndex >= 21 && bandIndex <= 30) {
            bbeBoost += (bbeProcess / 100f) * 5.0f;
        }
        float lowScale = (bandIndex <= 10) ? 1.35f : 1.2f;
        return Math.max(-12f, Math.min(12f, userEqGains[bandIndex] * lowScale + bbeBoost));
    }

    private void applyAllEqAndBbe() {
        if (globalDsp != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            try {
                for (int ch = 0; ch < 2; ch++) {
                    for (int b = 0; b < 31; b++) {
                        float totalBandGain = getComputedBandGain(b);
                        DynamicsProcessing.EqBand band = new DynamicsProcessing.EqBand(true, FREQ_31[b], totalBandGain);
                        globalDsp.setPostEqBandByChannelIndex(ch, b, band);
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        if (globalEq != null) {
            try {
                short numBands = globalEq.getNumberOfBands();
                short[] range = globalEq.getBandLevelRange();
                short minMb = range[0];
                short maxMb = range[1];

                for (short b = 0; b < numBands; b++) {
                    int centerHz = globalEq.getCenterFreq(b) / 1000;
                    float bandDb;
                    if (centerHz < 240) {
                        bandDb = getPeakOrAverageGainForRange(0, 10) * 1.4f + ((bbeLoContour / 100f) * 8.0f);
                    } else if (centerHz < 1600) {
                        bandDb = getPeakOrAverageGainForRange(11, 19) * 1.2f;
                    } else {
                        bandDb = getPeakOrAverageGainForRange(20, 30) * 1.2f + ((bbeProcess / 100f) * 4.5f);
                    }
                    bandDb = Math.max(-12f, Math.min(12f, bandDb));
                    short levelMb = (short) Math.max(minMb, Math.min(maxMb, Math.round(bandDb * 100f)));
                    globalEq.setBandLevel(b, levelMb);
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    private void applyGainToEffects() {
        float totalGain = Math.max(-36f, Math.min(6f, currentInputGain + currentMasterGain));
        if (globalDsp != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            try {
                globalDsp.setInputGainAllChannelsTo(totalGain);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        if (loudnessEnhancer != null) {
            try {
                int gainMb = Math.round(Math.max(-1500f, Math.min(2000f, (totalGain + 4f) * 120f)));
                loudnessEnhancer.setTargetGain(gainMb);
                loudnessEnhancer.setEnabled(dspEnabled);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    public class DspBridge {
        @JavascriptInterface
        public void setMaster(float inputDb, float masterDb) {
            currentInputGain = inputDb;
            currentMasterGain = masterDb;
            runOnUiThread(() -> applyGainToEffects());
        }

        @JavascriptInterface
        public void setEqBand(int index, float gainDb) {
            if (index >= 0 && index < 31) {
                userEqGains[index] = gainDb;
                runOnUiThread(() -> applyAllEqAndBbe());
            }
        }

        @JavascriptInterface
        public void setBbe(float loContourPct, float processPct) {
            bbeLoContour = loContourPct;
            bbeProcess = processPct;
            runOnUiThread(() -> applyAllEqAndBbe());
        }

        @JavascriptInterface
        public void setLimiter(boolean enabled, float thresholdDb) {
            if (globalDsp != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                try {
                    for (int ch = 0; ch < 2; ch++) {
                        DynamicsProcessing.Limiter lim = new DynamicsProcessing.Limiter(
                                enabled, true, 1, 1f, 60f, 12f, thresholdDb, 0f
                        );
                        globalDsp.setLimiterByChannelIndex(ch, lim);
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }

        @JavascriptInterface
        public void setGlobalBypass(boolean active) {
            dspEnabled = active;
            runOnUiThread(() -> {
                if (globalDsp != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    try { globalDsp.setEnabled(dspEnabled); } catch (Exception e) { e.printStackTrace(); }
                }
                if (globalEq != null) {
                    try { globalEq.setEnabled(dspEnabled); } catch (Exception e) { e.printStackTrace(); }
                }
                if (loudnessEnhancer != null) {
                    try { loudnessEnhancer.setEnabled(dspEnabled); } catch (Exception e) { e.printStackTrace(); }
                }
            });
        }

        @JavascriptInterface
        public void openExternalYouTube() {
            Intent launch = getPackageManager().getLaunchIntentForPackage("com.google.android.youtube");
            if (launch != null) {
                startActivity(launch);
            } else {
                Intent webYt = new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com"));
                webYt.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(webYt);
            }
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (visualizer != null) {
            try { visualizer.setEnabled(false); } catch (Exception ignored) {}
            try { visualizer.release(); } catch (Exception ignored) {}
            visualizer = null;
        }
        if (globalDsp != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            try { globalDsp.release(); } catch (Exception ignored) {}
            globalDsp = null;
        }
        if (globalEq != null) {
            try { globalEq.release(); } catch (Exception ignored) {}
            globalEq = null;
        }
        if (loudnessEnhancer != null) {
            try { loudnessEnhancer.release(); } catch (Exception ignored) {}
            loudnessEnhancer = null;
        }
        if (webView != null) {
            webView.destroy();
            webView = null;
        }
    }
}
