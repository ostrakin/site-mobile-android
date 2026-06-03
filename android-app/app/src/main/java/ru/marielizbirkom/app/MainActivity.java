package ru.marielizbirkom.app;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.KeyEvent;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

/**
 * Простейшая стабильная оболочка-WebView для сайта Избирательной комиссии РМЭ.
 *
 * Что важно:
 *  - Единственное разрешение приложения — INTERNET (нужно, чтобы открыть сайт).
 *    Нет доступа к камере, контактам, геолокации, файлам и т.п.
 *  - Приложение просто открывает ваш сайт по HTTPS. Сайт рендерится на сервере
 *    Битрикса, поэтому никакие «привязки» (компоненты, ID инфоблоков, типы меню)
 *    на устройство не передаются — пользователь видит только готовый HTML.
 */
public class MainActivity extends Activity {

    private WebView webView;
    private String siteUrl;

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Адрес сайта задаётся в res/values/strings.xml (site_url)
        siteUrl = getString(R.string.site_url);

        webView = new WebView(this);
        webView.setBackgroundColor(Color.WHITE);
        setContentView(webView);

        WebSettings s = webView.getSettings();
        s.setJavaScriptEnabled(true);          // сайту нужен JS (меню, поиск, owl-carousel)
        s.setDomStorageEnabled(true);          // localStorage для скриптов сайта
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        s.setSupportZoom(false);
        s.setBuiltInZoomControls(false);
        s.setDisplayZoomControls(false);
        s.setCacheMode(WebSettings.LOAD_DEFAULT);
        // Метка приложения в User-Agent: сайт при желании сможет отличить
        // приложение от обычного браузера (например, чтобы спрятать лишнее).
        s.setUserAgentString(s.getUserAgentString() + " MarielApp/1.0");

        webView.setWebViewClient(new AppWebViewClient());

        if (savedInstanceState != null) {
            webView.restoreState(savedInstanceState);
        } else {
            webView.loadUrl(siteUrl);
        }
    }

    private class AppWebViewClient extends WebViewClient {

        @Override
        public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
            return handleUrl(request.getUrl().toString());
        }

        @SuppressWarnings("deprecation")
        @Override
        public boolean shouldOverrideUrlLoading(WebView view, String url) {
            return handleUrl(url);
        }

        @Override
        public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
            if (request.isForMainFrame()) {
                showOfflinePage();
            }
        }

        @SuppressWarnings("deprecation")
        @Override
        public void onReceivedError(WebView view, int errorCode, String description, String failingUrl) {
            showOfflinePage();
        }
    }

    /**
     * Свой домен открываем внутри приложения, остальное (другие сайты,
     * tel:, mailto:, PDF на сторонних ресурсах) — во внешнем приложении.
     */
    private boolean handleUrl(String url) {
        Uri uri = Uri.parse(url);
        String scheme = uri.getScheme();

        if (scheme != null && !scheme.equals("http") && !scheme.equals("https")) {
            openExternally(uri);
            return true;
        }

        String host = uri.getHost();
        String myHost = Uri.parse(siteUrl).getHost();
        // www и адрес без www считаем одним сайтом
        if (host != null) { host = host.replaceFirst("^www\\.", ""); }
        if (myHost != null) { myHost = myHost.replaceFirst("^www\\.", ""); }
        if (host != null && myHost != null && host.endsWith(myHost)) {
            return false; // загрузит сам WebView
        }

        openExternally(uri);
        return true;
    }

    private void openExternally(Uri uri) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, uri));
        } catch (Exception ignored) {
            // нет приложения, способного открыть ссылку — молча игнорируем
        }
    }

    private void showOfflinePage() {
        String html = "<!DOCTYPE html><html lang='ru'><head><meta charset='utf-8'>"
                + "<meta name='viewport' content='width=device-width, initial-scale=1'>"
                + "<style>html,body{margin:0;height:100%}"
                + "body{font-family:-apple-system,'Segoe UI',Roboto,Arial,sans-serif;"
                + "display:flex;align-items:center;justify-content:center;text-align:center;"
                + "color:#1f2a30;padding:24px}.c{max-width:340px}h1{font-size:20px;margin:0 0 8px}"
                + "p{color:#6b7780;line-height:1.5}a{display:inline-block;margin-top:18px;"
                + "background:#1a7fc7;color:#fff;text-decoration:none;padding:12px 24px;"
                + "border-radius:999px;font-weight:600}</style></head><body><div class='c'>"
                + "<h1>Нет подключения к интернету</h1>"
                + "<p>Проверьте соединение и попробуйте снова.</p>"
                + "<a href='" + siteUrl + "'>Повторить</a></div></body></html>";
        webView.loadDataWithBaseURL(siteUrl, html, "text/html", "UTF-8", null);
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_BACK && webView != null && webView.canGoBack()) {
            webView.goBack();
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        if (webView != null) {
            webView.saveState(outState);
        }
    }
}
