package com.hexorbit.battle;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.os.Bundle;
import android.view.View;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.JavascriptInterface;
import android.os.CancellationSignal;
import androidx.credentials.ClearCredentialStateRequest;
import androidx.credentials.Credential;
import androidx.credentials.CredentialManager;
import androidx.credentials.CredentialManagerCallback;
import androidx.credentials.CustomCredential;
import androidx.credentials.GetCredentialRequest;
import androidx.credentials.GetCredentialResponse;
import androidx.credentials.exceptions.ClearCredentialException;
import androidx.credentials.exceptions.GetCredentialCancellationException;
import androidx.credentials.exceptions.GetCredentialException;
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption;
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private WebView web;
    private ValueCallback<Uri[]> fileCb;

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        web = new WebView(this);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        web.setBackgroundColor(0xFF0B0D14);
        web.setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) {
                if (fileCb != null) fileCb.onReceiveValue(null);
                fileCb = cb;
                Intent i = new Intent(Intent.ACTION_GET_CONTENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                i.setType("*/*");
                i.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"audio/*", "video/*"});
                try { startActivityForResult(Intent.createChooser(i, "اختار أغنية"), 7); }
                catch (Exception e) { fileCb = null; return false; }
                return true;
            }
        });
        web.addJavascriptInterface(new NZ(), "NZAuth");
        setContentView(web);
        web.loadUrl("file:///android_asset/index.html");
    }

    static final String WEB_CID = "466751987595-6gt0tdbpdfoqfrdguvt163i18qjpfa9a.apps.googleusercontent.com";
    static final String PKG = "com.hexorbit.battle", CERT = "495F763077CD02E4FA5EFF4FC2B6B705D78F7625";

    private void js(final String code) { runOnUiThread(() -> { if (web != null) web.evaluateJavascript(code, null); }); }

    class NZ {
        @JavascriptInterface public void signIn() { runOnUiThread(() -> doSignIn()); }
        @JavascriptInterface public void signOut() {
            try {
                CredentialManager.create(MainActivity.this).clearCredentialStateAsync(new ClearCredentialStateRequest(), new CancellationSignal(), Executors.newSingleThreadExecutor(),
                    new CredentialManagerCallback<Void, ClearCredentialException>() {
                        @Override public void onResult(Void r) {}
                        @Override public void onError(ClearCredentialException e) {}
                    });
            } catch (Throwable t) {}
        }
        @JavascriptInterface public void http(final String id, final String method, final String url, final String body, final String auth, final String ctype) {
            new Thread(() -> {
                int code = 0; String out = "";
                try {
                    HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
                    c.setConnectTimeout(15000); c.setReadTimeout(20000);
                    String m = method;
                    if ("PATCH".equals(m)) { c.setRequestProperty("X-HTTP-Method-Override", "PATCH"); m = "POST"; }
                    c.setRequestMethod(m);
                    c.setRequestProperty("X-Android-Package", PKG);
                    c.setRequestProperty("X-Android-Cert", CERT);
                    if (auth != null && auth.length() > 0) c.setRequestProperty("Authorization", "Bearer " + auth);
                    if (body != null && body.length() > 0) {
                        c.setDoOutput(true);
                        c.setRequestProperty("Content-Type", (ctype != null && ctype.length() > 0) ? ctype : "application/json; charset=utf-8");
                        OutputStream os = c.getOutputStream(); os.write(body.getBytes("UTF-8")); os.close();
                    }
                    code = c.getResponseCode();
                    InputStream is = code >= 400 ? c.getErrorStream() : c.getInputStream();
                    if (is != null) { ByteArrayOutputStream bo = new ByteArrayOutputStream(); byte[] b = new byte[8192]; int n; while ((n = is.read(b)) > 0) bo.write(b, 0, n); out = bo.toString("UTF-8"); }
                } catch (Throwable t) { out = String.valueOf(t.getMessage()); }
                js("window.__nzHttp&&window.__nzHttp(" + JSONObject.quote(id) + "," + code + "," + JSONObject.quote(out) + ")");
            }).start();
        }
    }

    private void doSignIn() {
        try {
            GetSignInWithGoogleOption opt = new GetSignInWithGoogleOption.Builder(WEB_CID).build();
            GetCredentialRequest req = new GetCredentialRequest.Builder().addCredentialOption(opt).build();
            CredentialManager.create(this).getCredentialAsync(this, req, new CancellationSignal(), Executors.newSingleThreadExecutor(),
                new CredentialManagerCallback<GetCredentialResponse, GetCredentialException>() {
                    @Override public void onResult(GetCredentialResponse r) {
                        Credential cr = r.getCredential();
                        if (cr instanceof CustomCredential && GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL.equals(cr.getType())) {
                            try {
                                String tok = GoogleIdTokenCredential.createFrom(cr.getData()).getIdToken();
                                js("window.__nzSign&&window.__nzSign(true," + JSONObject.quote(tok) + ")");
                            } catch (Throwable t) { js("window.__nzSign&&window.__nzSign(false," + JSONObject.quote("token") + ")"); }
                        } else js("window.__nzSign&&window.__nzSign(false," + JSONObject.quote("type") + ")");
                    }
                    @Override public void onError(GetCredentialException e) {
                        String m = (e instanceof GetCredentialCancellationException) ? "cancel" : (e.getClass().getSimpleName() + ": " + e.getMessage());
                        js("window.__nzSign&&window.__nzSign(false," + JSONObject.quote(m) + ")");
                    }
                });
        } catch (Throwable t) { js("window.__nzSign&&window.__nzSign(false," + JSONObject.quote(String.valueOf(t.getMessage())) + ")"); }
    }

    @Override
    protected void onPause() {
        if (web != null) { web.evaluateJavascript("window.__appPause&&window.__appPause()", null); web.onPause(); }
        super.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (web != null) { web.onResume(); web.evaluateJavascript("window.__appResume&&window.__appResume()", null); }
    }

    @Override
    protected void onActivityResult(int rq, int rc, Intent d) {
        super.onActivityResult(rq, rc, d);
        if (rq == 7 && fileCb != null) {
            Uri[] r = null;
            if (rc == RESULT_OK && d != null && d.getData() != null) r = new Uri[]{d.getData()};
            fileCb.onReceiveValue(r);
            fileCb = null;
        }
    }

    @Override
    public void onBackPressed() {
        if (web.canGoBack()) web.goBack(); else super.onBackPressed();
    }
}
