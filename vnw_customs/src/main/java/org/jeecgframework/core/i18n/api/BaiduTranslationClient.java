package org.jeecgframework.core.i18n.api;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.math.BigInteger;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.security.MessageDigest;
import java.util.Random;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.apache.log4j.Logger;
import org.jeecgframework.core.i18n.config.TranslationProperties;
import org.jeecgframework.core.util.StringUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;

/**
 * 百度翻译 API 客户端
 * 使用 HttpURLConnection 调用百度翻译 API
 * 支持超时控制和降级策略
 */
@Component
public class BaiduTranslationClient implements TranslationApiClient {

    private static final Logger log = Logger.getLogger(BaiduTranslationClient.class);

    private static final String BAIDU_TRANSLATE_URL = "https://fanyi-api.baidu.com/api/trans/vip/translate";
    private static final int MAX_TEXT_LENGTH = 5000;
    private static final ExecutorService executor = Executors.newCachedThreadPool();

    @Autowired
    private TranslationProperties properties;

    @Override
    public String translate(String text, String sourceLang, String targetLang) {
        // 空值检查
        if (StringUtil.isEmpty(text)) {
            return text;
        }

        // 超长文本检查
        if (text.length() > MAX_TEXT_LENGTH) {
            log.warn("Text exceeds max length " + MAX_TEXT_LENGTH + ", returning original text.");
            return text;
        }

        // 密钥检查
        if (StringUtil.isEmpty(properties.getBaiduAppId()) || StringUtil.isEmpty(properties.getBaiduSecretKey())) {
            log.warn("Baidu translation credentials not configured, returning original text.");
            return text;
        }

        try {
            String salt = String.valueOf(new Random().nextInt(100000));
            String sign = buildSign(properties.getBaiduAppId(), text, salt, properties.getBaiduSecretKey());

            String encodedText = URLEncoder.encode(text, "UTF-8");
            String urlStr = BAIDU_TRANSLATE_URL
                    + "?q=" + encodedText
                    + "&from=" + sourceLang
                    + "&to=" + targetLang
                    + "&appid=" + properties.getBaiduAppId()
                    + "&salt=" + salt
                    + "&sign=" + sign;

            // 使用 Future 实现超时控制
            Future<String> future = executor.submit(new Callable<String>() {
                @Override
                public String call() throws Exception {
                    return doHttpRequest(urlStr);
                }
            });

            long timeout = properties.getTimeout() > 0 ? properties.getTimeout() : 3000;
            String response = future.get(timeout, TimeUnit.MILLISECONDS);

            return parseResponse(response, text);
        } catch (Exception e) {
            log.error("Baidu translation failed: " + e.getMessage(), e);
            return text;
        }
    }

    /**
     * 构建 MD5 签名
     * 签名规则: MD5(appid + text + salt + secretKey)
     */
    private String buildSign(String appId, String text, String salt, String secretKey) {
        String src = appId + text + salt + secretKey;
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            md.update(src.getBytes("UTF-8"));
            byte[] digest = md.digest();
            String sign = new BigInteger(1, digest).toString(16);
            // 补全前导零
            while (sign.length() < 32) {
                sign = "0" + sign;
            }
            return sign;
        } catch (Exception e) {
            log.error("Build sign failed: " + e.getMessage(), e);
            return "";
        }
    }

    /**
     * 执行 HTTP GET 请求
     */
    private String doHttpRequest(String requestUrl) {
        StringBuffer buffer = new StringBuffer();
        HttpURLConnection httpUrlConn = null;
        try {
            URL url = new URL(requestUrl);
            httpUrlConn = (HttpURLConnection) url.openConnection();
            httpUrlConn.setDoOutput(false);
            httpUrlConn.setDoInput(true);
            httpUrlConn.setUseCaches(false);
            httpUrlConn.setRequestMethod("GET");
            httpUrlConn.setRequestProperty("Accept", "application/json");
            httpUrlConn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");
            httpUrlConn.connect();

            InputStream inputStream = httpUrlConn.getInputStream();
            InputStreamReader inputStreamReader = new InputStreamReader(inputStream, "UTF-8");
            BufferedReader bufferedReader = new BufferedReader(inputStreamReader);

            String str = null;
            while ((str = bufferedReader.readLine()) != null) {
                buffer.append(str);
            }
            bufferedReader.close();
            inputStreamReader.close();
            inputStream.close();
            httpUrlConn.disconnect();
        } catch (Exception e) {
            log.error("HTTP request error: " + e.getMessage(), e);
        } finally {
            try {
                if (httpUrlConn != null) {
                    httpUrlConn.disconnect();
                }
            } catch (Exception e) {
                log.error("HTTP close error: " + e.getMessage(), e);
            }
        }
        return buffer.toString();
    }

    /**
     * 解析百度翻译 API 响应
     */
    private String parseResponse(String response, String fallbackText) {
        if (StringUtil.isEmpty(response)) {
            return fallbackText;
        }
        try {
            JSONObject jsonObject = JSONObject.parseObject(response);
            if (jsonObject.containsKey("error_code")) {
                log.error("Baidu API error: " + jsonObject.getString("error_code")
                        + ", msg: " + jsonObject.getString("error_msg"));
                return fallbackText;
            }
            JSONArray transResult = jsonObject.getJSONArray("trans_result");
            if (transResult == null || transResult.isEmpty()) {
                return fallbackText;
            }
            StringBuilder result = new StringBuilder();
            for (int i = 0; i < transResult.size(); i++) {
                JSONObject item = transResult.getJSONObject(i);
                if (item != null && item.containsKey("dst")) {
                    if (result.length() > 0) {
                        result.append("\n");
                    }
                    result.append(item.getString("dst"));
                }
            }
            return result.length() > 0 ? result.toString() : fallbackText;
        } catch (Exception e) {
            log.error("Parse response failed: " + e.getMessage(), e);
            return fallbackText;
        }
    }
}
