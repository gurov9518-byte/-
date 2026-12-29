package com.bublik.toothgame;

import android.app.Activity;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.speech.tts.TextToSpeech;
import android.view.Window;
import android.view.WindowManager;
import java.util.Locale;

public class MainActivity extends Activity {
    private WebView webView;
    private TextToSpeech textToSpeech;
    private boolean ttsReady = false;
    private boolean ttsInitComplete = false;
    private String pendingText;
    private float pendingRate = 0.95f;
    private float pendingPitch = 1.0f;

    private void speakNow(String text, float rate, float pitch) {
        if (textToSpeech == null || !ttsReady || text == null || text.isEmpty()) return;
        textToSpeech.stop();
        textToSpeech.setSpeechRate(Math.max(0.75f, Math.min(1.25f, rate)));
        textToSpeech.setPitch(Math.max(0.8f, Math.min(1.3f, pitch)));
        textToSpeech.speak(text, TextToSpeech.QUEUE_FLUSH, null, "bublik-" + System.currentTimeMillis());
    }

    private class SpeechBridge {
        @JavascriptInterface
        public void speak(final String text, final float rate, final float pitch) {
            runOnUiThread(() -> {
                if (ttsReady) {
                    speakNow(text, rate, pitch);
                } else if (!ttsInitComplete) {
                    pendingText = text;
                    pendingRate = rate;
                    pendingPitch = pitch;
                }
            });
        }

        @JavascriptInterface
        public boolean isAvailable() {
            return ttsReady || !ttsInitComplete;
        }

        @JavascriptInterface
        public void stop() {
            runOnUiThread(() -> {
                pendingText = null;
                if (textToSpeech != null) textToSpeech.stop();
            });
        }
    }

    @Override public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN, WindowManager.LayoutParams.FLAG_FULLSCREEN);

        textToSpeech = new TextToSpeech(this, status -> {
            ttsInitComplete = true;
            if (status == TextToSpeech.SUCCESS) {
                int result = textToSpeech.setLanguage(Locale.forLanguageTag("ru-RU"));
                if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                    result = textToSpeech.setLanguage(new Locale("ru"));
                }
                ttsReady = result != TextToSpeech.LANG_MISSING_DATA
                        && result != TextToSpeech.LANG_NOT_SUPPORTED;
                if (ttsReady && pendingText != null) {
                    speakNow(pendingText, pendingRate, pendingPitch);
                    pendingText = null;
                }
            }
        });

        webView = new WebView(this);
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);
        settings.setAllowFileAccess(true);
        settings.setAllowContentAccess(true);
        webView.addJavascriptInterface(new SpeechBridge(), "AndroidTTS");
        webView.setWebChromeClient(new WebChromeClient());
        webView.setWebViewClient(new WebViewClient());
        webView.setBackgroundColor(0xFF17102F);
        setContentView(webView);
        webView.loadUrl("file:///android_asset/index.html");
    }

    @Override public void onBackPressed() {
        if (webView != null && webView.canGoBack()) webView.goBack(); else super.onBackPressed();
    }

    @Override protected void onDestroy() {
        if (webView != null) {
            webView.removeJavascriptInterface("AndroidTTS");
            webView.destroy();
        }
        if (textToSpeech != null) {
            textToSpeech.stop();
            textToSpeech.shutdown();
        }
        super.onDestroy();
    }
}
