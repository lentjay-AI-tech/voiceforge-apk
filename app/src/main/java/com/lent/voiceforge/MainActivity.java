package com.lent.voiceforge;
import android.app.Activity;
import android.content.ContentValues;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.util.Base64;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import java.io.File;
import java.io.FileInputStream;
import java.io.OutputStream;
import java.util.Locale;

public class MainActivity extends Activity {
    private WebView web;
    private TextToSpeech tts;
    private boolean ttsReady = false;
    private ValueCallback<Uri[]> fileCb;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        tts = new TextToSpeech(this, status -> { ttsReady = status == TextToSpeech.SUCCESS; });
        web = new WebView(this);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        web.setWebViewClient(new WebViewClient());
        web.setWebChromeClient(new WebChromeClient() {
            @Override public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) {
                if (fileCb != null) fileCb.onReceiveValue(null);
                fileCb = cb;
                Intent i = new Intent(Intent.ACTION_GET_CONTENT);
                i.setType("audio/*");
                i.addCategory(Intent.CATEGORY_OPENABLE);
                try { startActivityForResult(Intent.createChooser(i, "Pick voice recording"), 42); }
                catch (Exception e) { fileCb = null; return false; }
                return true;
            }
        });
        web.addJavascriptInterface(new Bridge(), "AndroidTTS");
        web.loadUrl("file:///android_asset/index.html");
        setContentView(web);
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == 42 && fileCb != null) {
            Uri[] out = (res == RESULT_OK && data != null && data.getData() != null)
                    ? new Uri[]{data.getData()} : null;
            fileCb.onReceiveValue(out);
            fileCb = null;
        }
    }

    private void js(String code) { runOnUiThread(() -> web.evaluateJavascript(code, null)); }

    private String saveToDownloads(byte[] bytes, String name, String mime) throws Exception {
        ContentValues cv = new ContentValues();
        cv.put(MediaStore.Downloads.DISPLAY_NAME, name);
        cv.put(MediaStore.Downloads.MIME_TYPE, mime);
        cv.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);
        Uri uri = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv);
        if (uri == null) throw new Exception("Downloads insert failed");
        try (OutputStream os = getContentResolver().openOutputStream(uri)) { os.write(bytes); }
        return name;
    }

    public class Bridge {
        @JavascriptInterface public void speak(String text, float pitch, float rate, String loc, boolean save) {
            if (!ttsReady) { js("window.onSaveError&&onSaveError('Phone voice not ready yet, tap again in a second')"); return; }
            String[] p = loc.split("-");
            tts.setLanguage(p.length > 1 ? new Locale(p[0], p[1]) : new Locale(p[0]));
            tts.setPitch(Math.max(0.3f, Math.min(2.5f, pitch)));
            tts.setSpeechRate(Math.max(0.3f, Math.min(2.5f, rate)));
            if (!save) { tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "vf"); return; }
            final File tmp = new File(getCacheDir(), "voiceforge.wav");
            tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
                @Override public void onStart(String id) {}
                @Override public void onError(String id) { js("window.onSaveError&&onSaveError('Voice save failed')"); }
                @Override public void onDone(String id) {
                    try {
                        byte[] bytes = new byte[(int) tmp.length()];
                        try (FileInputStream in = new FileInputStream(tmp)) {
                            int off = 0, n; while ((n = in.read(bytes, off, bytes.length - off)) > 0) off += n;
                        }
                        String name = "voiceforge-" + System.currentTimeMillis() + ".wav";
                        saveToDownloads(bytes, name, "audio/wav");
                        js("window.onSaved&&onSaved('" + name + "')");
                    } catch (Exception e) { js("window.onSaveError&&onSaveError('" + e.getMessage() + "')"); }
                }
            });
            tts.synthesizeToFile(text, null, tmp, "vf-save");
            tts.speak(text, TextToSpeech.QUEUE_ADD, null, "vf-play");
        }
        @JavascriptInterface public void stop() { if (tts != null) tts.stop(); }
        @JavascriptInterface public void saveBase64(String b64, String name) {
            try {
                String safe = name.replaceAll("[^A-Za-z0-9._-]", "_");
                saveToDownloads(Base64.decode(b64, Base64.DEFAULT), safe, "audio/mpeg");
                js("window.onSaved&&onSaved('" + safe + "')");
            } catch (Exception e) { js("window.onSaveError&&onSaveError('" + e.getMessage() + "')"); }
        }
    }

    @Override protected void onDestroy() {
        if (tts != null) { tts.stop(); tts.shutdown(); }
        super.onDestroy();
    }
}
