package org.jeecg.modules.utils;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.io.resource.ClassPathResource;
import cn.hutool.core.util.ObjectUtil;
import com.alibaba.druid.util.StringUtils;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.aspose.font.Font;
import com.aspose.font.*;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sun.mail.util.MailSSLSocketFactory;
import kotlin.Pair;
import okhttp3.*;
import lombok.extern.slf4j.Slf4j;
import okhttp3.Authenticator;
import org.apache.commons.io.FileUtils;
import org.apache.poi.EncryptedDocumentException;
import org.apache.poi.ss.usermodel.*;
import org.jeecg.common.util.SpringContextUtils;
import org.jeecg.common.util.oConvertUtils;
import org.jeecg.modules.demo.overseas.sendemailrecord.entity.LdcMail;
import org.jeecg.modules.demo.rpa.model.tax.TaxQueryTask;
import org.jeecg.modules.demo.rpa.service.tax.TaxDataSupport;
import org.jeecg.modules.demo.syscookie.entity.SysCookie;
import org.jeecg.modules.demo.tb.customsdeclaration.entity.CustomsDeclaration;
import org.jeecg.modules.utils.danyi.BoatCipher;
import org.jeecg.modules.utils.danyi.CommonCipher;
import org.jeecg.modules.utils.danyi.FeeCipher;
import org.jeecg.modules.utils.danyi.HezhuCipher;
import org.jeecg.modules.utils.shanghai.Md5SignatureUtils;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.MailAuthenticationException;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;
import sun.misc.BASE64Decoder;

import javax.activation.DataHandler;
import javax.activation.DataSource;
import javax.mail.Address;
import javax.mail.*;
import javax.mail.internet.*;
import javax.mail.util.ByteArrayDataSource;
import javax.script.ScriptEngine;
import javax.script.ScriptEngineManager;
import javax.script.ScriptException;
import java.io.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;


@Slf4j
@Component // 告诉 Spring 这个类需要被管理
public class common {
    public static  String  enterpriseMailboxTwo = "smtp.exmail.qq.com";
    public static  String  enterpriseMailbox = "smtphz.qiye.163.com";
    public static  String  path = "";
    public static String ip = "http://39.108.36.113:8080/ldserver/";
    public static String xuWeiIp = "http://39.108.36.113:9091/aeo_smart/";
    public static String serverUrl = "http://47.100.48.221:8087/api/";
    public static String getCheckData = "http://39.108.36.113:9091/lida_api/decMainInterface.do?getCheckData";
    public static String sendQywxUsers = "http://47.100.48.221:8087/api/sendQywxUsers";
//    public static String serverUrl = "http://127.0.0.1:8087/api/";
//    static String proxyIp = "180.103.123.171"; // 代理服务器的IP地址
//    static int proxyPort = 16817;             // 代理服务器的端口号
//    // 用户名密码认证(私密代理/独享代理)
//    static String username = "ivodoyqr";
//    static String password = "91bsh4el";
    static String proxyIp = "58.211.13.102"; // 代理服务器的IP地址
    static int proxyPort = 7515;             // 代理服务器的端口号
    // 用户名密码认证(私密代理/独享代理)
    static String username = "kmoz26a1";
    static String password = "zKawV4EI";
    private static final OkHttpClient OkClient = new OkHttpClient();
//    // 创建代理对象
    static Proxy proxy = new Proxy(Proxy.Type.HTTP, new InetSocketAddress(proxyIp, proxyPort));

//    static Proxy proxy = null;
//    static String proxyIp = "180.102.134.10"; // 代理服务器的IP地址
//    static int proxyPort = 50004;             // 代理服务器的端口号
//    // 用户名密码认证(私密代理/独享代理)d
//    static String username = "nsg645";
//    static String password = "7ex474bs";
//    //    // 创建代理对象
//    static Proxy proxy = new Proxy(Proxy.Type.HTTP, new InetSocketAddress(proxyIp, proxyPort));
//    static Authenticator authenticator  = null;
//    static Authenticator authenticator = new Authenticator() {
//        @Override
//        public Request authenticate(Route route, Response response) throws IOException {
//            String credential = Credentials.basic(username, password);
//            return response.request().newBuilder()
//                    .header("Proxy-Authorization", credential)
//                    .build();
//        }
//    };

    public static  String  userToken = "";
    public static final MediaType application = MediaType.get("application/json; charset=utf-8");
    public static  String  qr_ = "@1278";
    private static final String CHARACTERS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
    private static final int CODE_LENGTH = 18;

    private static OkHttpClient okHttpClient = null;
    @Autowired
    public common(OkHttpClient okHttpClient) {
        this.okHttpClient = okHttpClient;
    }

    public static String sendInspection(List r, CustomsDeclaration tb,ServiceImpl impl){
        try{
            tb = ObjectUtil.cloneByStream(tb);
            List name = new ArrayList();
            Collections.reverse(r);
            for (int i = 0; i < r.size(); i++) {
                Map c = (Map) r.get(i);
                if ((c.get("note")+"").contains("口岸检查")){
                    name.add("口岸检查");
                }else if ((c.get("note")+"").contains("目的地检查")){
                    name.add("目的地检查");
                }
            }
            String k = String.join(",",name);
            tb.setInspection(k);
            tb.setInspectionDesc(new StringBuffer(k).reverse().toString());
            String t = tb.getInspectionTime();
            impl.saveOrUpdate(tb);
            List ts = new ArrayList();
            if (oConvertUtils.isNotEmpty(t)){
                String[] array = t.split(",");
                ts = new ArrayList<>(Arrays.asList(array));
            }
            List send = new ArrayList();
            String time = DateUtil.format(new Date(), DatePattern.NORM_DATETIME_FORMAT);
            for (int i = 0; i < name.size(); i++) {
                if (i < ts.size()){
                    System.out.println("已经发送过");
                }else{
                    send.add(name.get(i));
                    ts.add(time);
                }
            }
            if (send.size()!=0){
                JSONObject json = new JSONObject();
                json.put("entryId", tb.getEntryId());
                json.put("seqNo", tb.getCusCiqNo());
                json.put("agentCodeScc", tb.getCompany());
                json.put("checkType", String.join(",", send));
//                System.out.print(json.toJSONString());
                String postResult = common.doPost(getCheckData, json.toJSONString(), null);
                Map res = JSONObject.parseObject(postResult);
//                System.out.print(postResult);
                if (("true").equals(res.get("success")+"")){
                    tb.setInspectionTime(String.join(",",ts));
                    impl.saveOrUpdate(tb);
                }else{
//                    common.doPost(sendQywxUsers, "{\"tousers\":\"LuXiaoFeng\",\"message\":"+json.toJSONString()+"}", null);
                    impl.saveOrUpdate(tb);
                }
            }
        }catch (Exception e) {
            e.printStackTrace();
            System.out.println(e.getMessage());
        } finally {
            return "";
        }
    }

    public static String sendEmail(LdcMail ldcMail){
        try {
            Properties props = new Properties();
            // 开启debug调试
            props.setProperty("mail.debug", "true");
            // 发送服务器需要身份验证
            props.setProperty("mail.smtp.auth", "true");
            // 设置邮件服务器主机名
            if (oConvertUtils.isNotEmpty(ldcMail.getHost())){
                props.setProperty("mail.host", ldcMail.getHost());
            }else{
                props.setProperty("mail.host", enterpriseMailbox);
            }
            // 发送邮件协议名称
            props.setProperty("mail.transport.pro   tocol", "smtp");
            props.setProperty("mail.smtp.socketFactory.port", "465");

            MailSSLSocketFactory sf = new MailSSLSocketFactory()    ;
            sf.setTrustAllHosts(true);
            props.put("mail.smtp.ssl.enable", "true");

            props.put("mail.smtp.ssl.socketFactory", sf);
            props.put("mail.smtp.socketFactory.class", "javax.net.ssl.SSLSocketFactory");
            Session session = Session.getInstance(props);
            session.setDebug(false);
            Message msg = new MimeMessage(session);
            MimeMultipart mp = new MimeMultipart();
            // 设置收件人
            if (!oConvertUtils.isEmpty(ldcMail.getRecive())) {
                String[] aa=ldcMail.getRecive().split(",");
                InternetAddress[] bb=new InternetAddress[aa.length];
                for (int i=0;i<bb.length;i++) {
                    bb[i]=new InternetAddress(aa[i]);
                }
                msg.setRecipients(Message.RecipientType.TO, bb);
            }
            // 设置抄送人
            if (!oConvertUtils.isEmpty(ldcMail.getRecipients())) {
                String[] cc=ldcMail.getRecipients().split(",");
                InternetAddress[] dd=new InternetAddress[cc.length];
                for (int i=0;i<cc.length;i++) {
                    dd[i]=new InternetAddress(cc[i]);
                }
                msg.setRecipients(Message.RecipientType.CC, dd);
            }
            // 设置主题
            msg.setSubject(ldcMail.getSubject());
            // 设置正文
            BodyPart bp = new MimeBodyPart();
            bp.setContent(ldcMail.getMsg(), "text/html;charset=utf-8");
            mp.addBodyPart(bp);
            // 设置附件
            String realPath = ldcMail.getRealpath();
            if (!oConvertUtils.isEmpty(realPath)) {
                String[] fileList=realPath.split(",");
                for (int i = 0; i < fileList.length; i++) {
                    bp = new MimeBodyPart();
                    URL url= new URL(fileList[i]);
                    String name = fileList[i].replace(common.path+"sys/common/static/temp/","");
                    DataHandler handler = new DataHandler(url);
                    bp.setDataHandler(handler);
                    bp.setFileName(MimeUtility.encodeText(name, "UTF-8", "B"));
                    mp.addBodyPart(bp);
                }
            }
            // 设置附件
            List<Map> streams = ldcMail.getStreams();
            if (!oConvertUtils.isEmpty(streams)) {
                for (int i = 0; i < streams.size(); i++) {
                    Map file = streams.get(i);
                    bp = new MimeBodyPart();
                    InputStream is = (InputStream) file.get("file");
                    DataSource dataSource=new ByteArrayDataSource(is, "application/pdf");
                    DataHandler handler = new DataHandler(dataSource);
                    bp.setDataHandler(handler);
                    bp.setFileName(MimeUtility.encodeText(file.get("name")+"", "UTF-8", "B"));
                    mp.addBodyPart(bp);
                }
            }
            msg.setContent(mp);

            msg.saveChanges();

            // 设置发件人
            msg.setFrom(new InternetAddress(ldcMail.getSendname(),ldcMail.getFileid(),"UTF-8"));
            Transport transport = session.getTransport();
            transport.connect(props.getProperty("mail.host"),ldcMail.getSendname(),ldcMail.getPass());
            transport.sendMessage(msg, msg.getAllRecipients());
            transport.close();
        }catch (MailAuthenticationException e){
            System.out.println(e);
            return "邮件用户名或密码不正确";
        }catch (SendFailedException sfe){
            String error = "发送异常";
            if (oConvertUtils.isEmpty(ldcMail.getEnd())) {
                List cc = new ArrayList<>(Arrays.asList(ldcMail.getRecipients().split(",")));
                List zz = new ArrayList<>(Arrays.asList(ldcMail.getRecive().split(",")));
                Address[] invalidAddresses = sfe.getInvalidAddresses();
                if(invalidAddresses != null) {
//                        StringBuilder addressStr = new StringBuilder();
                    for (Address address : invalidAddresses) {
                        cc.remove(address.toString());
                        zz.remove(address.toString());
                    }

                }
                ldcMail.setRecive(String.join(",",zz));
                ldcMail.setRecipients(String.join(",",cc));
                ldcMail.setEnd("1");
                error = sendEmail(ldcMail);
            }
            return error;
        }catch (Exception e) {
            System.out.println(e);
            return "发送异常";
        }

        return null;
    }

    public static void sortByTopLeft(List<Map<String, Object>> items) {
        // 分离有 page 和无 page 的元素
        List<Map<String, Object>> itemsWithPage = new ArrayList<>();
        List<Map<String, Object>> itemsWithoutPage = new ArrayList<>();
        List<Integer> originalIndicesWithoutPage = new ArrayList<>(); // 记录无 page 元素的原始索引

        // 分组
        for (int i = 0; i < items.size(); i++) {
            Map<String, Object> item = items.get(i);
            if (item.containsKey("page") && item.get("page") != null) { // 有 page 且不为空
                itemsWithPage.add(item);
            } else {
                itemsWithoutPage.add(item);
                originalIndicesWithoutPage.add(i); // 记录原始位置
            }
        }
        // 对有 page 的元素按 page 分组
        Map<String, List<Map<String, Object>>> groupedByPage = new LinkedHashMap<>();
        for (Map<String, Object> item : itemsWithPage) {
            String page = item.get("page") + ""; // 确保是字符串
            groupedByPage.computeIfAbsent(page, k -> new ArrayList<>()).add(item);
        }

        // 对每个 page 内的元素排序，top 相差 5 以内视为同一行
        for (List<Map<String, Object>> pageItems : groupedByPage.values()) {
            Collections.sort(pageItems, new Comparator<Map<String, Object>>() {
                @Override
                public int compare(Map<String, Object> o1, Map<String, Object> o2) {
                    Map<String, Integer> loc1 = (Map<String, Integer>) o1.get("location");
                    Map<String, Integer> loc2 = (Map<String, Integer>) o2.get("location");
                    int top1 = loc1.get("top");
                    int top2 = loc2.get("top");

                    // 如果 top 相差 5 以内，视为同一行，按 left 排序
                    if (Math.abs(top1 - top2) <= 5) {
                        return Integer.compare(loc1.get("left"), loc2.get("left"));
                    }
                    // 否则按 top 从上到下排序
                    return Integer.compare(top1, top2);
                }
            });
        }

        // 合并结果：先放入排序后的有 page 元素，再按原始顺序插入无 page 元素
        List<Map<String, Object>> sortedResult = new ArrayList<>();
        for (List<Map<String, Object>> pageItems : groupedByPage.values()) {
            sortedResult.addAll(pageItems);
        }

        // 将无 page 的元素按原始顺序插入
        List<Map<String, Object>> finalResult = new ArrayList<>(items.size());
        for (int i = 0; i < items.size(); i++) {
            finalResult.add(null); // 占位
        }

        // 先填入有 page 的排序结果
        int sortedIndex = 0;
        for (int i = 0; i < items.size(); i++) {
            if (!originalIndicesWithoutPage.contains(i)) {
                if (sortedIndex < sortedResult.size()) {
                    finalResult.set(i, sortedResult.get(sortedIndex++));
                }
            }
        }

        // 再填入无 page 的元素
        for (int i = 0; i < itemsWithoutPage.size(); i++) {
            finalResult.set(originalIndicesWithoutPage.get(i), itemsWithoutPage.get(i));
        }

        // 更新原列表
        items.clear();
        items.addAll(finalResult);
    }
    public static void sndEmail(Map data){
        LdcMail ldcMail = new LdcMail();
        ldcMail.setHost(enterpriseMailboxTwo);
        if (oConvertUtils.isNotEmpty(data.get("streams"))) {
            ldcMail.setStreams((List<Map>) data.get("streams"));
        }
        ldcMail.setMsg(data.get("content")+"");
        ldcMail.setRecive("1983980885@qq.com");
        ldcMail.setSubject(data.get("title")+"");
        ldcMail.setSendname("yandaokun@ntmtkj.wecom.work");
        ldcMail.setPass("1993YDKgyq");

        String result = common.sendEmail(ldcMail);
        if (result == null) {
            result = "发送成功";
        }else{
            result = "发送失败";
        }
    }
    // woff 转为tff
    public static void woffToTff(String fontPath,String outPath) throws IOException {
        // Load the Font file
        FileSystemStreamSource source = new FileSystemStreamSource(fontPath);

        // Create font file definition
        FontFileDefinition fileDefinition = new FontFileDefinition("woff", source);

        // Create font definition
        FontDefinition fontDefinition = new FontDefinition(FontType.TTF, fileDefinition);

        // Open font
        Font font = Font.open(fontDefinition);
//        System.out.println(font.getGlyphsForText(outPath));
        // TTF output path
        FileOutputStream outStream = new FileOutputStream(outPath);
        // Convert WOFF to TTF
        font.saveToFormat(outStream, FontSavingFormats.TTF);
    }
    /**
     * 向指定URL发送GET方法的请求
     *
     * @param httpurl
     *            请求参数用?拼接在url后边，请求参数应该是 name1=value1&name2=value2 的形式。
     * @return result 所表明远程资源的响应结果
     */
    public static String doGet(String httpurl, Map<String, String> header) {
        HttpURLConnection connection = null;
        InputStream is = null;
        BufferedReader br = null;
        String result = null;// 返回结果字符串
        try {
            // 建立远程url链接对象
            URL url = new URL(httpurl);
            // 经过远程url链接对象打开一个链接，强转成httpURLConnection类
            connection = (HttpURLConnection) url.openConnection();
            // 设置链接方式：get
            connection.setRequestMethod("GET");
            // 设置链接主机服务器的超时时间：15000毫秒
            connection.setConnectTimeout(150000);
            // 设置读取远程返回的数据时间：60000毫秒
            connection.setReadTimeout(600000);
            if (header!=null) {
                Iterator<Map.Entry<String, String>> it =header.entrySet().iterator();
                while(it.hasNext()){
                    Map.Entry<String, String> entry = it.next();
                    connection.setRequestProperty(entry.getKey(), entry.getValue());
                }
            }
            // 发送请求
            connection.connect();
            // 经过connection链接，获取输入流
            if (connection.getResponseCode() == 200) {
                is = connection.getInputStream();
                // 封装输入流is，并指定字符集
                br = new BufferedReader(new InputStreamReader(is, "UTF-8"));
                // 存放数据
                StringBuffer sbf = new StringBuffer();
                String temp = null;
                while ((temp = br.readLine()) != null) {
                    sbf.append(temp);
                    sbf.append("\r\n");
                }
                result = sbf.toString();
            }
        } catch (MalformedURLException e) {
            e.printStackTrace();
        } catch (IOException e) {
            e.printStackTrace();
        } finally {
            // 关闭资源
            if (null != br) {
                try {
                    br.close();
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
            if (null != is) {
                try {
                    is.close();
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
            connection.disconnect();// 关闭远程链接
        }
        return result;
    }
    public static OkHttpClient creteOkHttp(){
//        OkHttpClient client = null;
//        if (proxy!=null){
//            client = new OkHttpClient.Builder().proxy(proxy).proxyAuthenticator(authenticator).readTimeout(300, TimeUnit.SECONDS).connectTimeout(300, TimeUnit.SECONDS) .addInterceptor(new RetryInterceptor(3, 2000)).build();
//        }else{
//            client = new OkHttpClient.Builder().readTimeout(300, TimeUnit.SECONDS).connectTimeout(300, TimeUnit.SECONDS) .addInterceptor(new RetryInterceptor(3, 2000)).build();
//        }
        return okHttpClient;
    }

    // 单一窗口下载文件
    public static Object OkHttpPostFileStream(String httpUrl, String param, Map<String, String> headers) throws IOException {
        OkHttpClient client = creteOkHttp();
        URL urlStr = new URL(httpUrl);
        MediaType mediaType = MediaType.parse("application/json");
        Request request = new Request.Builder().url(urlStr).
                addHeader("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36").
                addHeader("Accept-Encoding", "gzip, deflate, br, zstd").
                addHeader("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,image/avif,image/webp,image/apng,*/*;q=0.8,application/signed-exchange;v=b3;q=0.7").
                addHeader("Accept-Language", "zh-CN,zh;q=0.9").
                addHeader("Connection", "keep-alive").
                addHeader("Cookie", headers.get("Cookie")).get().build();
        try (Response response = client.newCall(request).execute()) {
            ResponseBody body = response.body();
            if (body == null) {
                return null;
            }
            byte[] bs = body.bytes();
            if (new String(bs).contains("<title>中国国际贸易单一窗口登录管理</title>")){
                return "400002";
            }
            // 直接读取为 byte[]，body 和 response 会自动关闭
            return bs;
        }
    }
    public static Map dongfanghangkong(JSONObject data) throws IOException, InterruptedException {
        Map dd = null;
        for (int i = 0; i < 10; i++) {
            dd = dongfang(data);
            if(!"2".equals(String.valueOf(dd.get("result")))){
                break;
            }
        }
        return dd;
    }
    // 东方航空
    public static Map dongfang(JSONObject data) throws IOException, InterruptedException {
        // 创建OkHttpClient对象
        OkHttpClient client = creteOkHttp();
        URL urlStr = new URL("http://cargo2.ceair.com/mu/VerificationCodeAwb.aspx");
        Request request = new Request.Builder().url(urlStr)
                .addHeader("User-Agent"," Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/113.0.0.0 Safari/537.36")
                .get().build();
        Response response = null;
        response = client.newCall(request).execute();
        ResponseBody body = response.body();
        InputStream is = body.byteStream();
        byte[] getData = readInputStream(is);
        String cargo2ceaircom = "C:\\"+DateUtil.format(new Date(), DatePattern.PURE_DATETIME_FORMAT)+".png";
        File newFile = new File(cargo2ceaircom);  //空的目标文件
        FileOutputStream os = new FileOutputStream(newFile);
        os.write(getData);
        if (os != null) {
            os.close();
        }
        if (is != null) {
            is.close();
        }
        response.close();

        String cookie = response.header("Set-Cookie");
        //调用脚本获取字体转义

        Map canshu = new HashMap(){{
            put("type",2);
            put("url",cargo2ceaircom);
        }};
//        String charData = pyexe(Base64.getEncoder().encodeToString(JSONObject.toJSONString(canshu).getBytes("utf-8")),"c:\\pythonSdk\\pythonSdk.exe");
//        deleteFile(cargo2ceaircom);
//        if(charData.length()<5){
//            return new HashMap();
//        }
//        charData = charData.substring(2,charData.length()-2);
//        charData = new String(Base64.getDecoder().decode(charData), "UTF-8");
        String charData = (String) pyexe(JSONObject.toJSONString(canshu));

        urlStr = new URL("http://cargo2.ceair.com/mu/Service/getawbinfo.aspx?strCul=zh-CN");
        request = new Request.Builder().url(urlStr).
                addHeader("Cookie", cookie)
                .addHeader("Content-Type", "application/x-www-form-urlencoded")
                .addHeader("User-Agent","Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/113.0.0.0 Safari/537.36\",\"Accept-Encoding\": \"gzip, deflate")
                .get().build();
        String jsong = null;
        try (Response response1 = client.newCall(request).execute()) {
            // 在这里，response.body().string() 会自动关闭 ResponseBody 的内部资源
            jsong = response1.body().string();
            // 处理你的 jsong 字符串...
        } catch (IOException e) {
            log.error("HTTP请求失败", e);
        }
        Document document = Jsoup.parse(jsong);
        String __VIEWSTATE = document.getElementById("__VIEWSTATE").val();
        String __EVENTVALIDATION = document.getElementById("__EVENTVALIDATION").val();

        FormBody.Builder formBody = new FormBody.Builder();//创建表单请求体
        String main_no = data.get("main_no")+"";
        main_no = main_no.replace("-","");
        String txtstrAwbPfx0 = main_no.substring(0,3);
        String txtstrbum0 = main_no.replace(txtstrAwbPfx0,"");
        formBody
                .add("__VIEWSTATE",__VIEWSTATE)
                .add("__EVENTVALIDATION",__EVENTVALIDATION)
                .add("rowid","1")
                .add("clientOffset","+08:00")
                .add("clientOffsetMinutes","-480")
                .add("txtstrAwbPfx0",txtstrAwbPfx0)
                .add("txtstrbum0",txtstrbum0)
                .add("btnQry","")
                .add("txtStatusCode$__txtSelect",   "")
                .add("txtAwbs","")
                .add("txtMailAddr","")
                .add("strVCodeAWB",charData)
                .add("hidStatusCode"," ");
        request = new Request.Builder().url(urlStr).
                addHeader("Cookie", cookie)
                .addHeader("Content-Type", "application/x-www-form-urlencoded")
                .addHeader("User-Agent","Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/113.0.0.0 Safari/537.36\",\"Accept-Encoding\": \"gzip, deflate")
                .post(formBody.build()).build();
        try (Response response1 = client.newCall(request).execute()) {
            // 在这里，response.body().string() 会自动关闭 ResponseBody 的内部资源
            jsong = response1.body().string();
            // 处理你的 jsong 字符串...
        } catch (IOException e) {
            log.error("HTTP请求失败", e);
        }
        document = Jsoup.parse(jsong);
        // 进港代理
        Map result = new HashMap(){{
            put("actual_arrival_time","");
            put("agent","");
            put("result",0);
        }};
        Element div = document.getElementById("lblNote");
        if("验证码输入错误".equals(div.text())){
            result.put("result",2);
            return result;
        }
        Elements divLemmaSummary = document.getElementsContainingOwnText("进港代理");
        if(divLemmaSummary.size()!=0){
            result.put("agent",divLemmaSummary.get(0).text().replace("进港代理:","").substring(1));
        }
        // 实际到港时间
        Element ele = document.getElementById("result");

        if(ele!=null && ele.select("tbody").select("table").size()>1){
            Elements trs =ele.select("tbody").select("table").get(1).select("tr");
            if(trs.size()>2){
                Element tr = trs.get(trs.size()-1);
                List datas = Arrays.asList(tr.text().split(" "));
                String arrival_time = (datas.get(7)+" ").substring(1);
                result.put("result",1);
                result.put("actual_arrival_time",arrival_time.substring(0,4)+"-"+arrival_time.substring(4,6)+"-"+arrival_time.substring(6,8)+" "+datas.get(8));
            }


        }
        return result;
    }

    // 义达快递
    public static Map yidakuaidi(JSONObject data) throws IOException, InterruptedException {
        // 创建OkHttpClient对象
        OkHttpClient client = creteOkHttp();
        URL urlStr = new URL("https://track.ydhex.com/track_query.aspx");
        Request request = new Request.Builder().url(urlStr)
                .addHeader("User-Agent"," Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/113.0.0.0 Safari/537.36")
                .get().build();
        Response response = null;
        response = client.newCall(request).execute();
        String cookie = response.header("Set-Cookie");
        cookie = cookie.replace("HttpOnly","");
        response.close();

        FormBody.Builder formBody = new FormBody.Builder();//创建表单请求体
        formBody
                .add("__VIEWSTATE","")
                .add("system","")
                .add("track_number",data.get("main_no")+"")
                .add("btnSearch","查询");
        request = new Request.Builder().url(urlStr).
                addHeader("Cookie", cookie+"; i18next=zh")
                .addHeader("Content-Type", "application/x-www-form-urlencoded")
                .addHeader("User-Agent","Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/113.0.0.0 Safari/537.36\",\"Accept-Encoding\": \"gzip, deflate")
                .post(formBody.build()).build();
        String jsong = null;
        try (Response response1 = client.newCall(request).execute()) {
            // 在这里，response.body().string() 会自动关闭 ResponseBody 的内部资源
            jsong = response1.body().string();
            // 处理你的 jsong 字符串...
        } catch (IOException e) {
            log.error("HTTP请求失败", e);
        }
        jsong = jsong.replace("&nbsp;","").replace(" vertical-date","vertical-date");
        Document document = Jsoup.parse(jsong);
        // 进港代理
        Map result = new HashMap(){{
            put("basic",new ArrayList[]{});
        }};
        Element form = document.getElementById("Form1");
        Elements divs = form.select(".vote-info");
        if(divs.size()!=0){
            String basic = divs.get(0).text();
            List bb = Arrays.asList(basic.split(" "));
            result.put("basic",bb);
        }
        Elements lis = form.getElementsByClass("vertical-date");
        List list = new ArrayList();
        for (int i = 0; i < lis.size(); i++) {
            String text = lis.get(i).text();
            List cc = Arrays.asList(text.split(" "));
            list.add(cc);
        }
        result.put("line",list);
        return result;
    }

    // 长华 报价管理
    public static Object changHuaBaoJiaGuanLi(JSONObject data) throws IOException, ScriptException, URISyntaxException {
        // 创建OkHttpClient对象
        QueryWrapper<SysCookie> queryWrapper = new QueryWrapper<SysCookie>();
        queryWrapper.eq("type",data.get("type"));
        ServiceImpl impl = (ServiceImpl) SpringContextUtils.getBean("sysCookieServiceImpl");
        SysCookie cookie =(SysCookie) impl.getOne(queryWrapper);
        OkHttpClient client = new OkHttpClient.Builder()
                .hostnameVerifier((hostname, session) -> true) // 绕过主机名验证
                .connectTimeout(300, TimeUnit.SECONDS)  // 设置连接超时
                .readTimeout(300, TimeUnit.SECONDS)  // 设置读取超时
                .writeTimeout(300, TimeUnit.SECONDS)  // 设置写入超时
                .retryOnConnectionFailure(true)
                .addInterceptor(new common.RetryInterceptor(3, 2000))// 连接失败时自动重试
                .build();
        int pageNum = 1;
        String start_time = "";
        String end_time = "";
        String podName = "";
        String rfqCode = "";
        if(oConvertUtils.isNotEmpty(data.get("pageNum"))){
            pageNum = (int) data.get("pageNum");
        }
        if(oConvertUtils.isNotEmpty(data.get("start_time"))){
            start_time = data.get("start_time") + "";
        }
        if(oConvertUtils.isNotEmpty(data.get("end_time"))){
            end_time = data.get("end_time") + "";
        }
        if(oConvertUtils.isNotEmpty(data.get("podName"))){
            podName = data.get("podName") + "";
        }
        if(oConvertUtils.isNotEmpty(data.get("rfqCode"))){
            rfqCode = data.get("rfqCode") + "";
        }
        URL urlStr = new URL("https://58.210.81.154:20081/prod-api/inquiry/quotation/listBusRfq?pageNum="+pageNum+"&pageSize=50&podName="+podName+"&rfqCode="+rfqCode+"");

        Request request = new Request.Builder().url(urlStr).
                addHeader("authorization",cookie.getCookie())
                .addHeader("user-agent","Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/113.0.0.0 Safari/537.36\",\"Accept-Encoding\": \"gzip, deflate")
                .get().build();
        String dd = null;
        try (Response response = client.newCall(request).execute()) {
            // 在这里，response.body().string() 会自动关闭 ResponseBody 的内部资源
            dd = response.body().string();
            // 处理你的 jsong 字符串...
        } catch (IOException e) {
            log.error("HTTP请求失败", e);
        }
        Map cd = JSONObject.parseObject(dd);
        List<Map> rows = (List) cd.get("rows");
        int total = (int) cd.get("total");
        if (oConvertUtils.isEmpty(start_time) || oConvertUtils.isEmpty(end_time)){
            return rows;
        }
        String finalStart_time = start_time;
        String finalEnd_time = end_time;
        List<Map> list = rows.stream().filter(item -> {
                    String publishTime = (String) item.get("publishTime");
                    return publishTime.compareTo(finalStart_time) >= 0 && publishTime.compareTo(finalEnd_time + "23:59:59") <= 0;
                }).collect(Collectors.toList());
        if (list.size()!=0 && rows.size()!=0&&(list.get(list.size()-1).get("id")+"").equals(rows.get(rows.size()-1).get("id")+"")&&total>pageNum*50){// 继续查询下次的
            data.put("pageNum", pageNum + 1);
            List<Map> ls = (List<Map>) changHuaBaoJiaGuanLi(data);
            list.addAll(ls);
        }
        return list;
    }

    // 长华 报价中标
    public static Object changHuaBaoJiaZhongBiao(JSONObject data) throws IOException, ScriptException, URISyntaxException {
        // 创建OkHttpClient对象
        QueryWrapper<SysCookie> queryWrapper = new QueryWrapper<SysCookie>();
        queryWrapper.eq("type",data.get("type"));
        ServiceImpl impl = (ServiceImpl) SpringContextUtils.getBean("sysCookieServiceImpl");
        SysCookie cookie =(SysCookie) impl.getOne(queryWrapper);
        OkHttpClient client = new OkHttpClient.Builder()
                .hostnameVerifier((hostname, session) -> true) // 绕过主机名验证
                .connectTimeout(300, TimeUnit.SECONDS)  // 设置连接超时
                .readTimeout(300, TimeUnit.SECONDS)  // 设置读取超时
                .writeTimeout(300, TimeUnit.SECONDS)  // 设置写入超时
                .retryOnConnectionFailure(true)
                .addInterceptor(new common.RetryInterceptor(3, 2000))// 连接失败时自动重试
                .build();
        int pageNum = 1;
        String quotationCode = "";
        String serialNumber = "";
        String contractNo = "";
        if(oConvertUtils.isNotEmpty(data.get("pageNum"))){
            pageNum = (int) data.get("pageNum");
        }
        if(oConvertUtils.isNotEmpty(data.get("quotationCode"))){
            quotationCode = data.get("quotationCode") + "";
        }
        if(oConvertUtils.isNotEmpty(data.get("serialNumber"))){
            serialNumber = data.get("serialNumber") + "";
        }
        if(oConvertUtils.isNotEmpty(data.get("contractNo"))){
            contractNo = data.get("contractNo") + "";
        }
        URL urlStr = new URL("https://58.210.81.154:20081/prod-api/inquiry/compare/listBid?pageNum=1&pageSize=10&quotationCode="+quotationCode+"&serialNumber="+serialNumber+"&contractNo="+contractNo+"");

        Request request = new Request.Builder().url(urlStr).
                addHeader("authorization",cookie.getCookie())
                .addHeader("user-agent","Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/113.0.0.0 Safari/537.36\",\"Accept-Encoding\": \"gzip, deflate")
                .get().build();
        String dd = null;
        try (Response response = client.newCall(request).execute()) {
            // 在这里，response.body().string() 会自动关闭 ResponseBody 的内部资源
            dd = response.body().string();
            // 处理你的 jsong 字符串...
        } catch (IOException e) {
            log.error("HTTP请求失败", e);
        }
        Map cd = JSONObject.parseObject(dd);
        List<Map> rows = (List) cd.get("rows");
        return rows;
    }


    // 长华 查看报价
    public static Object changHuaChaKanBaoJia(JSONObject data) throws IOException, ScriptException, URISyntaxException {
        // 创建OkHttpClient对象
        QueryWrapper<SysCookie> queryWrapper = new QueryWrapper<SysCookie>();
        queryWrapper.eq("type",data.get("type"));
        ServiceImpl impl = (ServiceImpl) SpringContextUtils.getBean("sysCookieServiceImpl");
        SysCookie cookie =(SysCookie) impl.getOne(queryWrapper);
        OkHttpClient client = new OkHttpClient.Builder()
                .hostnameVerifier((hostname, session) -> true) // 绕过主机名验证
                .connectTimeout(300, TimeUnit.SECONDS)  // 设置连接超时
                .readTimeout(300, TimeUnit.SECONDS)  // 设置读取超时
                .writeTimeout(300, TimeUnit.SECONDS)  // 设置写入超时
                .retryOnConnectionFailure(true)
                .addInterceptor(new common.RetryInterceptor(3, 2000))// 连接失败时自动重试
                .build();
        int pageNum = 1;
        String id = "";
        if(oConvertUtils.isNotEmpty(data.get("id"))){
            id = data.get("id") + "";
        }
        URL urlStr = new URL("https://58.210.81.154:20081/prod-api/inquiry/rfq/"+id);
        Request request = new Request.Builder().url(urlStr).
                addHeader("authorization",cookie.getCookie())
                .addHeader("user-agent","Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/113.0.0.0 Safari/537.36\",\"Accept-Encoding\": \"gzip, deflate")
                .get().build();
        String dd = null;
        try (Response response = client.newCall(request).execute()) {
            // 在这里，response.body().string() 会自动关闭 ResponseBody 的内部资源
            dd = response.body().string();
            // 处理你的 jsong 字符串...
        } catch (IOException e) {
            log.error("HTTP请求失败", e);
        }
        Map cd = JSONObject.parseObject(dd);
        Map d = (Map) cd.get("data");

        urlStr = new URL("https://58.210.81.154:20081/prod-api/inquiry/quotation/listSelf?rfqId="+id);
        request = new Request.Builder().url(urlStr).
                addHeader("authorization",cookie.getCookie())
                .addHeader("user-agent","Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/113.0.0.0 Safari/537.36\",\"Accept-Encoding\": \"gzip, deflate")
                .get().build();
        try (Response response = client.newCall(request).execute()) {
            // 在这里，response.body().string() 会自动关闭 ResponseBody 的内部资源
            dd = response.body().string();
            // 处理你的 jsong 字符串...
        } catch (IOException e) {
            log.error("HTTP请求失败", e);
        }
        cd = JSONObject.parseObject(dd);
        List list = (List) cd.get("data");
        d.put("quoteDetails",list);
        return d;
    }

    // 单一窗口报关列表综合查询
    public static Map customQuery(Map data) throws Exception {
        // 创建OkHttpClient对象
        OkHttpClient client = creteOkHttp();
        String main_no = data.get("main_no")+"";
        String cookie_type = data.get("cookie_type")+"";
        if(data.get("cookie_type")==null){
            cookie_type = data.get("type")+"";
        }
        ServiceImpl impl = (ServiceImpl) SpringContextUtils.getBean("sysCookieServiceImpl");
        QueryWrapper<SysCookie> queryWrapper = new QueryWrapper<SysCookie>();
        queryWrapper.eq("type",cookie_type);
        SysCookie sysCookie =(SysCookie) impl.getOne(queryWrapper);
        String cookie = sysCookie.getCookie();
        URL urlStr = null;

        queryWrapper.clear();
//        SysCookie rdtime = new SysCookie();
//        if("1".equals(cookie_type)){
//            queryWrapper.eq("type","21");
//        }else if("2".equals(cookie_type)){
//            queryWrapper.eq("type","22");
//        }else if("3".equals(cookie_type)){
//            queryWrapper.eq("type","23");
//        }else if("24".equals(cookie_type)){
//            rdtime.setCookie(sysCookie.getUpdateBy());
//        }else{
//            URL c = new URL("https://swapp.singlewindow.cn/splserver/sw/spl/para/getUserinfo");
//            FormBody.Builder formBody = new FormBody.Builder();//创建表单请求体
//            Request request = new Request.Builder().url(c).
//                    addHeader("Cookie",cookie)
//                    .addHeader("User-Agent","Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/113.0.0.0 Safari/537.36\",\"Accept-Encoding\": \"gzip, deflate")
//                    .post(formBody.build()).build();
//            Response response = null;
//            response = client.newCall(request).execute();
//            String dd = response.body().string();
//            JSONObject ddMap = JSONObject.parseObject(dd);
//            if("100".equals(ddMap.get("errCode"))) {
//                Map unSafeBusiness = (Map) ddMap.get("unSafeBusinessData");
//                Map unSafeBusinessData = (Map) unSafeBusiness.get("data");
//                rdtime.setCookie((String) unSafeBusinessData.get("rdtime"));
//            }else{
//                return null;
//            }
//        }
//        if(oConvertUtils.isEmpty(rdtime.getCookie())){
//            rdtime =(SysCookie) impl.getOne(queryWrapper);
//        }

        if("E".equals(main_no.substring(0,1))||"I".equals(main_no.substring(0,1))){
            urlStr = new URL("https://swapp.singlewindow.cn/decserver/sw/dec/merge/cusQueryNew?limit=10&offset=0&stName=updateTime&stOrder=desc&decStatusInfo=%25257B%252522cusCiqNoHidden%252522%3A%252522%252522%2C%252522dclTrnRelFlagHidden%252522%3A%252522%252522%2C%252522transPreNoHidden%252522%3A%252522%252522%2C%252522cusIEFlagHidden%252522%3A%252522%252522%2C%252522cusOrgCode%252522%3A%252522%252522%2C%252522dclTrnRelFlag%252522%3A%2525220%252522%2C%252522cusDecStatus%252522%3A%252522%252522%2C%252522etpsCategory%252522%3A%252522A%252522%2C%252522cusIEFlag%252522%3A%252522E%252522%2C%252522entryId%252522%3A%252522%252522%2C%252522cusCiqNo%252522%3A%252522"+main_no+"%252522%2C%252522cnsnTradeCode%252522%3A%252522%252522%2C%252522billNo%252522%3A%252522%252522%2C%252522customMaster%252522%3A%252522%252522%2C%252522tableFlag%252522%3A%2525220%252522%2C%252522updateTime%252522%3A%252522%252522%2C%252522updateTimeEnd%252522%3Anull%2C%252522operateDate%252522%3A%2525221%252522%2C%252522verifyCode%252522%3A%252522%252522%2C%252522queryPage%252522%3A%252522cusBasicQuery%252522%2C%252522operType%252522%3A%2525220%252522%25257D&_="+new Date().getTime());
        }else{
            urlStr = new URL("https://swapp.singlewindow.cn/decserver/sw/dec/merge/cusQueryNew?limit=10&offset=0&stName=updateTime&stOrder=desc&decStatusInfo=%25257B%252522cusCiqNoHidden%252522%3A%252522%252522%2C%252522dclTrnRelFlagHidden%252522%3A%252522%252522%2C%252522transPreNoHidden%252522%3A%252522%252522%2C%252522cusIEFlagHidden%252522%3A%252522%252522%2C%252522cusOrgCode%252522%3A%252522%252522%2C%252522dclTrnRelFlag%252522%3A%2525220%252522%2C%252522cusDecStatus%252522%3A%252522%252522%2C%252522etpsCategory%252522%3A%252522A%252522%2C%252522cusIEFlag%252522%3A%252522I%252522%2C%252522entryId%252522%3A%252522"+main_no+"%252522%2C%252522cusCiqNo%252522%3A%252522%252522%2C%252522cnsnTradeCode%252522%3A%252522%252522%2C%252522billNo%252522%3A%252522%252522%2C%252522customMaster%252522%3A%252522%252522%2C%252522tableFlag%252522%3A%2525220%252522%2C%252522updateTime%252522%3A%252522%252522%2C%252522updateTimeEnd%252522%3Anull%2C%252522operateDate%252522%3A%2525221%252522%2C%252522verifyCode%252522%3A%252522%252522%2C%252522queryPage%252522%3A%252522cusBasicQuery%252522%2C%252522operType%252522%3A%2525220%252522%25257D&_="+new Date().getTime());
        }
        Request request = new Request.Builder().url(urlStr)
                .addHeader("Cookie",cookie)
//                .addHeader("rdtime",rdtime.getCookie())
                .addHeader("host","swapp.singlewindow.cn")
                .addHeader("User-Agent","Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/113.0.0.0 Safari/537.36\",\"Accept-Encoding\": \"gzip, deflate")
                .get().build();
        String jsong = null;
        try (Response response = client.newCall(request).execute()) {
            // 在这里，response.body().string() 会自动关闭 ResponseBody 的内部资源
            jsong = response.body().string();
            // 处理你的 jsong 字符串...
        } catch (IOException e) {
            log.error("HTTP请求失败", e);
        }
        if (jsong.contains("<title>中国国际贸易单一窗口登录管理</title>")){
            Map res = new HashMap();
            res.put("e_code", "400002");
            return res;
        }
        Map result = JSONObject.parseObject(jsong);
        List<Map> rows = (List) result.get("rows");
        if (rows.size()>0){
            return rows.get(0);
        }else{
            return null;
        }
    }

    /**
     * 在 min 到 max 秒之间随机等待
     *
     * @param min 最小等待时间（秒）
     * @param max 最大等待时间（秒）
     */
    public static void waitRandom(int min, int max) {
        if (min >= max || min < 0) {
            throw new IllegalArgumentException("min 必须小于 max，且不能为负数");
        }
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        System.out.println("延时前 ：" + dateFormat.format(new Date()));
        Random random = new Random();
        int waitTime = random.nextInt(max - min + 1) + min; // 随机等待时间（秒）
        long startTime = System.currentTimeMillis();
        long endTime = startTime + waitTime * 1000L; // 转换为毫秒
        System.out.println("等待 " + waitTime + " 秒");
        // 使用死循环精确等待
        while (System.currentTimeMillis() < endTime) {
            try {
                Thread.sleep(1);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        System.out.println("等待结束");
    }

    // 单一窗口报关列表综合查询
    public static Map customQueryCommonList(Map data) throws Exception {
        // 创建OkHttpClient对象
        OkHttpClient client = creteOkHttp();
        String cookie_type = data.get("cookie_type")+"";
        ServiceImpl impl = (ServiceImpl) SpringContextUtils.getBean("sysCookieServiceImpl");
        QueryWrapper<SysCookie> queryWrapper = new QueryWrapper<SysCookie>();
        if(data.get("cookie_type")==null){
            cookie_type = data.get("type")+"";
        }
        queryWrapper.eq("type",cookie_type);
        SysCookie sysCookie =(SysCookie) impl.getOne(queryWrapper);
        String cookie = sysCookie.getCookie();
        URL urlStr = null;

        queryWrapper.clear();
//        SysCookie rdtime = new SysCookie();
//        if("1".equals(cookie_type)){
//            queryWrapper.eq("type","21");
//        }else if("2".equals(cookie_type)){
//            queryWrapper.eq("type","22");
//        }else if("3".equals(cookie_type)){
//            queryWrapper.eq("type","23");
//        }else if("24".equals(cookie_type)){
//            rdtime.setCookie(sysCookie.getUpdateBy());
//        }else{
//            URL c = new URL("https://swapp.singlewindow.cn/splserver/sw/spl/para/getUserinfo");
//            FormBody.Builder formBody = new FormBody.Builder();//创建表单请求体
//            Request request = new Request.Builder().url(c).
//                    addHeader("Cookie",cookie)
//                    .addHeader("User-Agent","Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/113.0.0.0 Safari/537.36\",\"Accept-Encoding\": \"gzip, deflate")
//                    .post(formBody.build()).build();
//            Response response = null;
//            response = client.newCall(request).execute();
//            String dd = response.body().string();
//            JSONObject ddMap = JSONObject.parseObject(dd);
//            if("100".equals(ddMap.get("errCode"))) {
//                Map unSafeBusiness = (Map) ddMap.get("unSafeBusinessData");
//                Map unSafeBusinessData = (Map) unSafeBusiness.get("data");
//                rdtime.setCookie((String) unSafeBusinessData.get("rdtime"));
//            }else{
//                return null;
//            }
//        }
//        if(oConvertUtils.isEmpty(rdtime.getCookie())){
//            rdtime =(SysCookie) impl.getOne(queryWrapper);
//        }

        if("出口".equals(data.get("cusIEFlag")) && "是".equals(data.get("tableFlag"))){
            urlStr = new URL("https://swapp.singlewindow.cn/decserver/sw/dec/merge/cusQueryNew?limit="+data.get("pageSize")+"&offset=0&stName=updateTime&stOrder=desc&decStatusInfo=%25257B%252522cusCiqNoHidden%252522%3A%252522%252522%2C%252522dclTrnRelFlagHidden%252522%3A%252522%252522%2C%252522transPreNoHidden%252522%3A%252522%252522%2C%252522cusIEFlagHidden%252522%3A%252522%252522%2C%252522cusOrgCode%252522%3A%252522%252522%2C%252522operType%252522%3A%2525220%252522%2C%252522dclTrnRelFlag%252522%3A%2525220%252522%2C%252522etpsCategory%252522%3A%252522A%252522%2C%252522cusIEFlag%252522%3A%252522E%252522%2C%252522cusTradeNationCode%252522%3A%252522%252522%2C%252522cusTradeNationCodeName%252522%3A%252522%252522%2C%252522orgCode%252522%3A%252522%252522%2C%252522orgCodeName%252522%3A%252522%252522%2C%252522cusCiqNo%252522%3A%252522%252522%2C%252522entryId%252522%3A%252522%252522%2C%252522cusDecStatus%252522%3A%25252210%252522%2C%252522updateTime%252522%3A%252522"+data.get("start_time")+"%252522%2C%252522updateTimeEnd%252522%3A%252522"+data.get("end_time")+"%252522%2C%252522operateDate%252522%3A%2525221%252522%2C%252522billNo%252522%3A%252522%252522%2C%252522isBillNoExactQuery%252522%3A%2525220%252522%2C%252522verifyCode%252522%3A%252522%252522%2C%252522queryPage%252522%3A%252522cusAdvancedQuery%252522%25257D&_="+new Date().getTime());
        }else if("出口".equals(data.get("cusIEFlag")) && "否".equals(data.get("tableFlag"))){
            urlStr = new URL("https://swapp.singlewindow.cn/decserver/sw/dec/merge/cusQueryNew?limit="+data.get("pageSize")+"&offset=0&stName=updateTime&stOrder=desc&decStatusInfo=%25257B%252522cusCiqNoHidden%252522%3A%252522%252522%2C%252522dclTrnRelFlagHidden%252522%3A%252522%252522%2C%252522transPreNoHidden%252522%3A%252522%252522%2C%252522cusIEFlagHidden%252522%3A%252522%252522%2C%252522cusOrgCode%252522%3A%252522%252522%2C%252522operType%252522%3A%2525220%252522%2C%252522dclTrnRelFlag%252522%3A%2525220%252522%2C%252522etpsCategory%252522%3A%252522A%252522%2C%252522cusIEFlag%252522%3A%252522E%252522%2C%252522cusTradeNationCode%252522%3A%252522%252522%2C%252522cusTradeNationCodeName%252522%3A%252522%252522%2C%252522orgCode%252522%3A%252522%252522%2C%252522orgCodeName%252522%3A%252522%252522%2C%252522cusCiqNo%252522%3A%252522%252522%2C%252522entryId%252522%3A%252522%252522%2C%252522cusDecStatus%252522%3A%252522%252522%2C%252522updateTime%252522%3A%252522"+data.get("start_time")+"%252522%2C%252522updateTimeEnd%252522%3A%252522"+data.get("end_time")+"%252522%2C%252522operateDate%252522%3A%2525221%252522%2C%252522billNo%252522%3A%252522%252522%2C%252522isBillNoExactQuery%252522%3A%2525220%252522%2C%252522verifyCode%252522%3A%252522%252522%2C%252522queryPage%252522%3A%252522cusAdvancedQuery%252522%25257D&_="+new Date().getTime());
        }else if("进口".equals(data.get("cusIEFlag")) && "是".equals(data.get("tableFlag"))){
            urlStr = new URL("https://swapp.singlewindow.cn/decserver/sw/dec/merge/cusQueryNew?limit="+data.get("pageSize")+"&offset=0&stName=updateTime&stOrder=desc&decStatusInfo=%25257B%252522cusCiqNoHidden%252522%3A%252522%252522%2C%252522dclTrnRelFlagHidden%252522%3A%252522%252522%2C%252522transPreNoHidden%252522%3A%252522%252522%2C%252522cusIEFlagHidden%252522%3A%252522%252522%2C%252522cusOrgCode%252522%3A%252522%252522%2C%252522operType%252522%3A%2525220%252522%2C%252522dclTrnRelFlag%252522%3A%2525220%252522%2C%252522etpsCategory%252522%3A%252522A%252522%2C%252522cusIEFlag%252522%3A%252522I%252522%2C%252522cusTradeNationCode%252522%3A%252522%252522%2C%252522cusTradeNationCodeName%252522%3A%252522%252522%2C%252522orgCode%252522%3A%252522%252522%2C%252522orgCodeName%252522%3A%252522%252522%2C%252522cusCiqNo%252522%3A%252522%252522%2C%252522entryId%252522%3A%252522%252522%2C%252522cusDecStatus%252522%3A%25252210%252522%2C%252522updateTime%252522%3A%252522"+data.get("start_time")+"%252522%2C%252522updateTimeEnd%252522%3A%252522"+data.get("end_time")+"%252522%2C%252522operateDate%252522%3A%2525221%252522%2C%252522billNo%252522%3A%252522%252522%2C%252522isBillNoExactQuery%252522%3A%2525220%252522%2C%252522verifyCode%252522%3A%252522%252522%2C%252522queryPage%252522%3A%252522cusAdvancedQuery%252522%25257D&_="+new Date().getTime());
        }else if("进口".equals(data.get("cusIEFlag")) && "否".equals(data.get("tableFlag"))){
            urlStr = new URL("https://swapp.singlewindow.cn/decserver/sw/dec/merge/cusQueryNew?limit="+data.get("pageSize")+"&offset=0&stName=updateTime&stOrder=desc&decStatusInfo=%25257B%252522cusCiqNoHidden%252522%3A%252522%252522%2C%252522dclTrnRelFlagHidden%252522%3A%252522%252522%2C%252522transPreNoHidden%252522%3A%252522%252522%2C%252522cusIEFlagHidden%252522%3A%252522%252522%2C%252522cusOrgCode%252522%3A%252522%252522%2C%252522operType%252522%3A%2525220%252522%2C%252522dclTrnRelFlag%252522%3A%2525220%252522%2C%252522etpsCategory%252522%3A%252522A%252522%2C%252522cusIEFlag%252522%3A%252522I%252522%2C%252522cusTradeNationCode%252522%3A%252522%252522%2C%252522cusTradeNationCodeName%252522%3A%252522%252522%2C%252522orgCode%252522%3A%252522%252522%2C%252522orgCodeName%252522%3A%252522%252522%2C%252522cusCiqNo%252522%3A%252522%252522%2C%252522entryId%252522%3A%252522%252522%2C%252522cusDecStatus%252522%3A%252522%252522%2C%252522updateTime%252522%3A%252522"+data.get("start_time")+"%252522%2C%252522updateTimeEnd%252522%3A%252522"+data.get("end_time")+"%252522%2C%252522operateDate%252522%3A%2525221%252522%2C%252522billNo%252522%3A%252522%252522%2C%252522isBillNoExactQuery%252522%3A%2525220%252522%2C%252522verifyCode%252522%3A%252522%252522%2C%252522queryPage%252522%3A%252522cusAdvancedQuery%252522%25257D&_="+new Date().getTime());
        }
        System.out.println(urlStr);
        Request request = new Request.Builder().url(urlStr)
                .addHeader("Cookie",cookie)
//                .addHeader("rdtime",rdtime.getCookie())
                .addHeader("host","swapp.singlewindow.cn")
                .addHeader("User-Agent","Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/113.0.0.0 Safari/537.36\",\"Accept-Encoding\": \"gzip, deflate")
                .get().build();

        String jsong = null;
        try (Response response = client.newCall(request).execute()) {
            // 在这里，response.body().string() 会自动关闭 ResponseBody 的内部资源
            jsong = response.body().string();
            // 处理你的 jsong 字符串...
        } catch (IOException e) {
            log.error("HTTP请求失败", e);
        }
        Map result = JSONObject.parseObject(jsong);
        return result;
    }

    // 单一窗口报关列表综合查询
    public static Object customQueryList(Map data) throws Exception {
        // 创建OkHttpClient对象
//        ProxyInfo proxy = new ProxyInfo("1.1.1.1", 8080, "user", "pass");
        try {
//            ProxyContext.set(proxy);
            OkHttpClient client = creteOkHttp();
            String cookie_type = data.get("cookie_type")+"";
            ServiceImpl impl = (ServiceImpl) SpringContextUtils.getBean("sysCookieServiceImpl");
            QueryWrapper<SysCookie> queryWrapper = new QueryWrapper<SysCookie>();
            if(data.get("cookie_type")==null){
                cookie_type = data.get("type")+"";
            }
            queryWrapper.eq("type",cookie_type);
            SysCookie sysCookie =(SysCookie) impl.getOne(queryWrapper);
            if (oConvertUtils.isEmpty(sysCookie)){
                return "400002";
            }
            String cookie = sysCookie.getCookie();
            URL urlStr = null;


            int pageSize = 500;
            int offset = 0;
            String etpsCategory = "A";
            String dcl_trn_rel_flag = "0";
            if(oConvertUtils.isNotEmpty(data.get("offset"))){
                offset = (int) data.get("offset");
            };
            if(oConvertUtils.isNotEmpty(data.get("etps_category"))){
                etpsCategory = data.get("etps_category")+"";
            }
            if(oConvertUtils.isNotEmpty(data.get("dcl_trn_rel_flag"))){
                dcl_trn_rel_flag = data.get("dcl_trn_rel_flag")+"";
            }
            if(oConvertUtils.isNotEmpty(data.get("pageSize"))){
                pageSize = (int) data.get("pageSize");
            }
            if("出口".equals(data.get("cusIEFlag")) && "是".equals(data.get("tableFlag"))){
                urlStr = new URL("https://swapp.singlewindow.cn/decserver/sw/dec/merge/cusQueryNew?limit="+data.get("pageSize")+"&offset="+offset+"&stName=updateTime&stOrder=desc&decStatusInfo=%25257B%252522cusCiqNoHidden%252522%3A%252522%252522%2C%252522dclTrnRelFlagHidden%252522%3A%252522%252522%2C%252522transPreNoHidden%252522%3A%252522%252522%2C%252522cusIEFlagHidden%252522%3A%252522%252522%2C%252522cusOrgCode%252522%3A%252522%252522%2C%252522operType%252522%3A%2525220%252522%2C%252522dclTrnRelFlag%252522%3A%252522"+dcl_trn_rel_flag+"%252522%2C%252522etpsCategory%252522%3A%252522"+etpsCategory+"%252522%2C%252522cusIEFlag%252522%3A%252522E%252522%2C%252522cusTradeNationCode%252522%3A%252522%252522%2C%252522cusTradeNationCodeName%252522%3A%252522%252522%2C%252522orgCode%252522%3A%252522%252522%2C%252522orgCodeName%252522%3A%252522%252522%2C%252522cusCiqNo%252522%3A%252522%252522%2C%252522entryId%252522%3A%252522%252522%2C%252522cusDecStatus%252522%3A%25252210%252522%2C%252522updateTime%252522%3A%252522"+data.get("start_time")+"%252522%2C%252522updateTimeEnd%252522%3A%252522"+data.get("end_time")+"%252522%2C%252522operateDate%252522%3A%2525221%252522%2C%252522billNo%252522%3A%252522%252522%2C%252522isBillNoExactQuery%252522%3A%2525220%252522%2C%252522verifyCode%252522%3A%252522%252522%2C%252522queryPage%252522%3A%252522cusAdvancedQuery%252522%25257D&_="+new Date().getTime());
            }else if("出口".equals(data.get("cusIEFlag")) && "否".equals(data.get("tableFlag"))){
                urlStr = new URL("https://swapp.singlewindow.cn/decserver/sw/dec/merge/cusQueryNew?limit="+data.get("pageSize")+"&offset="+offset+"&stName=updateTime&stOrder=desc&decStatusInfo=%25257B%252522cusCiqNoHidden%252522%3A%252522%252522%2C%252522dclTrnRelFlagHidden%252522%3A%252522%252522%2C%252522transPreNoHidden%252522%3A%252522%252522%2C%252522cusIEFlagHidden%252522%3A%252522%252522%2C%252522cusOrgCode%252522%3A%252522%252522%2C%252522operType%252522%3A%2525220%252522%2C%252522dclTrnRelFlag%252522%3A%252522"+dcl_trn_rel_flag+"%252522%2C%252522etpsCategory%252522%3A%252522"+etpsCategory+"%252522%2C%252522cusIEFlag%252522%3A%252522E%252522%2C%252522cusTradeNationCode%252522%3A%252522%252522%2C%252522cusTradeNationCodeName%252522%3A%252522%252522%2C%252522orgCode%252522%3A%252522%252522%2C%252522orgCodeName%252522%3A%252522%252522%2C%252522cusCiqNo%252522%3A%252522%252522%2C%252522entryId%252522%3A%252522%252522%2C%252522cusDecStatus%252522%3A%252522%252522%2C%252522updateTime%252522%3A%252522"+data.get("start_time")+"%252522%2C%252522updateTimeEnd%252522%3A%252522"+data.get("end_time")+"%252522%2C%252522operateDate%252522%3A%2525221%252522%2C%252522billNo%252522%3A%252522%252522%2C%252522isBillNoExactQuery%252522%3A%2525220%252522%2C%252522verifyCode%252522%3A%252522%252522%2C%252522queryPage%252522%3A%252522cusAdvancedQuery%252522%25257D&_="+new Date().getTime());
            }else if("进口".equals(data.get("cusIEFlag")) && "是".equals(data.get("tableFlag"))){
                urlStr = new URL("https://swapp.singlewindow.cn/decserver/sw/dec/merge/cusQueryNew?limit="+data.get("pageSize")+"&offset="+offset+"&stName=updateTime&stOrder=desc&decStatusInfo=%25257B%252522cusCiqNoHidden%252522%3A%252522%252522%2C%252522dclTrnRelFlagHidden%252522%3A%252522%252522%2C%252522transPreNoHidden%252522%3A%252522%252522%2C%252522cusIEFlagHidden%252522%3A%252522%252522%2C%252522cusOrgCode%252522%3A%252522%252522%2C%252522operType%252522%3A%2525220%252522%2C%252522dclTrnRelFlag%252522%3A%252522"+dcl_trn_rel_flag+"%252522%2C%252522etpsCategory%252522%3A%252522"+etpsCategory+"%252522%2C%252522cusIEFlag%252522%3A%252522I%252522%2C%252522cusTradeNationCode%252522%3A%252522%252522%2C%252522cusTradeNationCodeName%252522%3A%252522%252522%2C%252522orgCode%252522%3A%252522%252522%2C%252522orgCodeName%252522%3A%252522%252522%2C%252522cusCiqNo%252522%3A%252522%252522%2C%252522entryId%252522%3A%252522%252522%2C%252522cusDecStatus%252522%3A%25252210%252522%2C%252522updateTime%252522%3A%252522"+data.get("start_time")+"%252522%2C%252522updateTimeEnd%252522%3A%252522"+data.get("end_time")+"%252522%2C%252522operateDate%252522%3A%2525221%252522%2C%252522billNo%252522%3A%252522%252522%2C%252522isBillNoExactQuery%252522%3A%2525220%252522%2C%252522verifyCode%252522%3A%252522%252522%2C%252522queryPage%252522%3A%252522cusAdvancedQuery%252522%25257D&_="+new Date().getTime());
            }else if("进口".equals(data.get("cusIEFlag")) && "否".equals(data.get("tableFlag"))){
                urlStr = new URL("https://swapp.singlewindow.cn/decserver/sw/dec/merge/cusQueryNew?limit="+data.get("pageSize")+"&offset="+offset+"&stName=updateTime&stOrder=desc&decStatusInfo=%25257B%252522cusCiqNoHidden%252522%3A%252522%252522%2C%252522dclTrnRelFlagHidden%252522%3A%252522%252522%2C%252522transPreNoHidden%252522%3A%252522%252522%2C%252522cusIEFlagHidden%252522%3A%252522%252522%2C%252522cusOrgCode%252522%3A%252522%252522%2C%252522operType%252522%3A%2525220%252522%2C%252522dclTrnRelFlag%252522%3A%252522"+dcl_trn_rel_flag+"%252522%2C%252522etpsCategory%252522%3A%252522"+etpsCategory+"%252522%2C%252522cusIEFlag%252522%3A%252522I%252522%2C%252522cusTradeNationCode%252522%3A%252522%252522%2C%252522cusTradeNationCodeName%252522%3A%252522%252522%2C%252522orgCode%252522%3A%252522%252522%2C%252522orgCodeName%252522%3A%252522%252522%2C%252522cusCiqNo%252522%3A%252522%252522%2C%252522entryId%252522%3A%252522%252522%2C%252522cusDecStatus%252522%3A%252522%252522%2C%252522updateTime%252522%3A%252522"+data.get("start_time")+"%252522%2C%252522updateTimeEnd%252522%3A%252522"+data.get("end_time")+"%252522%2C%252522operateDate%252522%3A%2525221%252522%2C%252522billNo%252522%3A%252522%252522%2C%252522isBillNoExactQuery%252522%3A%2525220%252522%2C%252522verifyCode%252522%3A%252522%252522%2C%252522queryPage%252522%3A%252522cusAdvancedQuery%252522%25257D&_="+new Date().getTime());
            }else if("进口".equals(data.get("cusIEFlag"))){
                urlStr = new URL("https://swapp.singlewindow.cn/decserver/sw/dec/merge/cusQueryNew?limit="+data.get("pageSize")+"&offset="+offset+"&stName=updateTime&stOrder=desc&decStatusInfo=%25257B%252522cusCiqNoHidden%252522%3A%252522%252522%2C%252522dclTrnRelFlagHidden%252522%3A%252522%252522%2C%252522transPreNoHidden%252522%3A%252522%252522%2C%252522cusIEFlagHidden%252522%3A%252522%252522%2C%252522cusOrgCode%252522%3A%252522%252522%2C%252522operType%252522%3A%2525220%252522%2C%252522dclTrnRelFlag%252522%3A%252522"+dcl_trn_rel_flag+"%252522%2C%252522etpsCategory%252522%3A%252522"+etpsCategory+"%252522%2C%252522cusIEFlag%252522%3A%252522I%252522%2C%252522cusTradeNationCode%252522%3A%252522%252522%2C%252522cusTradeNationCodeName%252522%3A%252522%252522%2C%252522orgCode%252522%3A%252522%252522%2C%252522orgCodeName%252522%3A%252522%252522%2C%252522cusCiqNo%252522%3A%252522%252522%2C%252522entryId%252522%3A%252522%252522%2C%252522cusDecStatus%252522%3A%252522"+data.get("tableFlag")+"%252522%2C%252522updateTime%252522%3A%252522"+data.get("start_time")+"%252522%2C%252522updateTimeEnd%252522%3A%252522"+data.get("end_time")+"%252522%2C%252522operateDate%252522%3A%2525221%252522%2C%252522billNo%252522%3A%252522%252522%2C%252522isBillNoExactQuery%252522%3A%2525220%252522%2C%252522verifyCode%252522%3A%252522%252522%2C%252522queryPage%252522%3A%252522cusAdvancedQuery%252522%25257D&_="+new Date().getTime());
            }else if("出口".equals(data.get("cusIEFlag"))){
                urlStr = new URL("https://swapp.singlewindow.cn/decserver/sw/dec/merge/cusQueryNew?limit="+data.get("pageSize")+"&offset="+offset+"&stName=updateTime&stOrder=desc&decStatusInfo=%25257B%252522cusCiqNoHidden%252522%3A%252522%252522%2C%252522dclTrnRelFlagHidden%252522%3A%252522%252522%2C%252522transPreNoHidden%252522%3A%252522%252522%2C%252522cusIEFlagHidden%252522%3A%252522%252522%2C%252522cusOrgCode%252522%3A%252522%252522%2C%252522operType%252522%3A%2525220%252522%2C%252522dclTrnRelFlag%252522%3A%252522"+dcl_trn_rel_flag+"%252522%2C%252522etpsCategory%252522%3A%252522"+etpsCategory+"%252522%2C%252522cusIEFlag%252522%3A%252522E%252522%2C%252522cusTradeNationCode%252522%3A%252522%252522%2C%252522cusTradeNationCodeName%252522%3A%252522%252522%2C%252522orgCode%252522%3A%252522%252522%2C%252522orgCodeName%252522%3A%252522%252522%2C%252522cusCiqNo%252522%3A%252522%252522%2C%252522entryId%252522%3A%252522%252522%2C%252522cusDecStatus%252522%3A%252522"+data.get("tableFlag")+"%252522%2C%252522updateTime%252522%3A%252522"+data.get("start_time")+"%252522%2C%252522updateTimeEnd%252522%3A%252522"+data.get("end_time")+"%252522%2C%252522operateDate%252522%3A%2525221%252522%2C%252522billNo%252522%3A%252522%252522%2C%252522isBillNoExactQuery%252522%3A%2525220%252522%2C%252522verifyCode%252522%3A%252522%252522%2C%252522queryPage%252522%3A%252522cusAdvancedQuery%252522%25257D&_="+new Date().getTime());
            }
            queryWrapper.clear();
//        SysCookie rdtime = new SysCookie();
//        if("1".equals(cookie_type)){
//            queryWrapper.eq("type","21");
//        }else if("2".equals(cookie_type)){
//            queryWrapper.eq("type","22");
//        }else if("3".equals(cookie_type)){
//            queryWrapper.eq("type","23");
//        }else if("24".equals(cookie_type)){
//            rdtime.setCookie(sysCookie.getUpdateBy());
//        }else{
//            URL c = new URL("https://swapp.singlewindow.cn/splserver/sw/spl/para/getUserinfo");
//            FormBody.Builder formBody = new FormBody.Builder();//创建表单请求体
//            Request request = new Request.Builder().url(c).
//                    addHeader("Cookie",cookie)
//                    .addHeader("User-Agent","Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/113.0.0.0 Safari/537.36\",\"Accept-Encoding\": \"gzip, deflate")
//                    .post(formBody.build()).build();
//            Response response = null;
//            response = client.newCall(request).execute();
//            String dd = response.body().string();
//            JSONObject ddMap = JSONObject.parseObject(dd);
//            if("100".equals(ddMap.get("errCode"))) {
//                Map unSafeBusiness = (Map) ddMap.get("unSafeBusinessData");
//                Map unSafeBusinessData = (Map) unSafeBusiness.get("data");
//                rdtime.setCookie((String) unSafeBusinessData.get("rdtime"));
//            }else{
//                return null;
//            }
//        }
//        if(oConvertUtils.isEmpty(rdtime.getCookie())){
//            rdtime =(SysCookie) impl.getOne(queryWrapper);
//        }

            System.out.println(urlStr);
            Request request = new Request.Builder().url(urlStr)
                    .addHeader("Cookie",cookie)
//                .addHeader("rdtime",rdtime.getCookie())
                    .addHeader("host","swapp.singlewindow.cn")
                    .addHeader("User-Agent","Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/113.0.0.0 Safari/537.36\",\"Accept-Encoding\": \"gzip, deflate")
                    .get().build();

            String jsong = null;
            try (Response response = client.newCall(request).execute()) {
                // 在这里，response.body().string() 会自动关闭 ResponseBody 的内部资源
                jsong = response.body().string();
                // 处理你的 jsong 字符串...
            } catch (IOException e) {
                log.error("HTTP请求失败", e);
            }
//        log.info("+++++++++++++++++++++++++++++", jsong);
            if (jsong.contains("<title>中国国际贸易单一窗口登录管理</title>")){
                return "400002";
            }
            Map result = JSONObject.parseObject(jsong);
            if(result == null){
                return jsong;
            }
            int total = Integer.valueOf(result.get("total")+"") ;
            if (oConvertUtils.isNotEmpty(data.get("only_total"))){
                return total;
            }
            List<Map> rows = (List) result.get("rows");

            if(offset+500<total){
                data.put("offset",offset+500);
                common.waitRandom(150,250);
                List vv = (List) customQueryList(data);
                rows.addAll(vv);
            }
            return rows;

        } finally {
//            ProxyContext.clear();
        }
    }
    // 自定义拦截器类，处理重试逻辑，加入重试间隔
    public static class RetryInterceptor implements Interceptor {
        private final int maxRetries;
        private final int retryIntervalMs;  // 重试间隔时间，单位毫秒

        public RetryInterceptor(int maxRetries, int retryIntervalMs) {
            this.maxRetries = maxRetries;
            this.retryIntervalMs = retryIntervalMs;
        }

        @Override
        public Response intercept(Chain chain) throws IOException {
            Request request = chain.request();
            Response response = null;
            IOException lastException = null;
            int tryCount = 0;

            // 重试机制
            while (tryCount < maxRetries) {
                try {
                    response = chain.proceed(request);

                    // 如果响应成功或响应码不是 417，结束重试
                    if (response.isSuccessful() || response.code() != 417) {
                        return response;
                    }
                } catch (IOException e) {
                    lastException = e;
                }

                tryCount++;
                System.out.println("重试次数：" + tryCount);

                // 如果还未达到最大重试次数，等待设定的时间再重试
                if (tryCount < maxRetries) {
                    try {
                        System.out.println("等待 " + retryIntervalMs + " 毫秒后重试...");
                        Thread.sleep(retryIntervalMs);  // 等待指定的时间
                    } catch (InterruptedException interruptedException) {
                        Thread.currentThread().interrupt();  // 恢复线程的中断状态
                        throw new IOException("重试等待期间被中断", interruptedException);
                    }
                }
            }

            // 如果超过重试次数，抛出最后的异常或返回最后的响应
            if (response != null) {
                return response;
            } else {
                throw lastException != null ? lastException : new IOException("请求失败且超过重试次数");
            }
        }
    }
    // 单一窗口报关详情查询
    public static String customDetailQuery(Map data) throws Exception {
        // 创建OkHttpClient对象
        OkHttpClient client = creteOkHttp();
        String cookie_type = data.get("cookie_type")+"";
        String urlStr = data.get("url")+"";
        ServiceImpl impl = (ServiceImpl) SpringContextUtils.getBean("sysCookieServiceImpl");
        QueryWrapper<SysCookie> queryWrapper = new QueryWrapper<SysCookie>();
        queryWrapper.eq("type",cookie_type);
        SysCookie sysCookie =(SysCookie) impl.getOne(queryWrapper);
        String cookie = sysCookie.getCookie();
        MediaType mediaType = MediaType.parse("application/json");
        JSONObject jsonObject = new JSONObject();
        jsonObject.put("cusCiqNo",data.get("main_no")+"");
        jsonObject.put("encryptString",data.get("encryptString")+"");
        RequestBody requestBody = RequestBody.create(mediaType,jsonObject.toString());
        Request request = new Request.Builder().url(urlStr)
                .addHeader("Cookie",cookie)
                .addHeader("User-Agent","Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/113.0.0.0 Safari/537.36\",\"Accept-Encoding\": \"gzip, deflate")
                .post(requestBody).build();
        String jsong = null;
        try (Response response = client.newCall(request).execute()) {
            // 在这里，response.body().string() 会自动关闭 ResponseBody 的内部资源
            jsong = response.body().string();
            // 处理你的 jsong 字符串...
        } catch (IOException e) {
            log.error("HTTP请求失败", e);
        }
        return jsong;
    }

    // 邮政快递
    public static Map youzhengkuaidi(JSONObject data) throws Exception {
        // 创建OkHttpClient对象
        OkHttpClient client = creteOkHttp();
        URL urlStr = new URL("https://webapis.ups.com/track/api/Track/GetStatus?loc=zh_CN");
        FormBody.Builder formBody = new FormBody.Builder();//创建表单请求体
        Request request = new Request.Builder().url(urlStr)
                .addHeader("User-Agent","Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/113.0.0.0 Safari/537.36")
                .post(formBody.build()).build();
        String jsong = null;
        try (Response response = client.newCall(request).execute()) {
            // 在这里，response.body().string() 会自动关闭 ResponseBody 的内部资源
            jsong = response.body().string();
            // 处理你的 jsong 字符串...
        } catch (IOException e) {
            log.error("HTTP请求失败", e);
        }
        JSONObject img = JSONObject.parseObject(jsong);
        JSONObject val= img.getJSONObject("value");
        String capcode = val.getString("capcode");
        String slidingImage = val.getString("slidingImage");
        String backImage = val.getString("backImage");
        // 计算距离
        String fileTwo = common.base64ToFile("data:image/jpeg;base64,"+backImage,"c:\\ocrTwo.png");
        Map d = (Map) common.ocrDistance(fileTwo,3);
        List<Integer> target = (List<Integer>) d.get("target");
        int distance = target.get(0)-6;
        urlStr = new URL("https://www.ems.com.cn/ems-web/mailTrack/queryTrack");
        MediaType mediaType = MediaType.parse("application/json");
        JSONObject jsonObject = new JSONObject();
        jsonObject.put("value",new HashMap(){{
            put("capcode",new ArrayList(){{
                add(new HashMap(){{
                    put("capcode",capcode);
                    put("orderType","1");
                    put("mailStatus","a");
                    put("xpos",distance);
                    put("orderNum",new String[]{data.getString("main_no")});
                }});
            }});
            put("list",new String[]{data.getString("main_no")});
        }});
        RequestBody requestBody = RequestBody.create(mediaType,jsonObject.toString());
        request = new Request.Builder().url(urlStr)
                .addHeader("User-Agent","Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/113.0.0.0 Safari/537.36\",\"Accept-Encoding\": \"gzip, deflate")
                .post(requestBody).build();
        try (Response response = client.newCall(request).execute()) {
            // 在这里，response.body().string() 会自动关闭 ResponseBody 的内部资源
            jsong = response.body().string();
            // 处理你的 jsong 字符串...
        } catch (IOException e) {
            log.error("HTTP请求失败", e);
        }
        val = JSONObject.parseObject(jsong);
        JSONObject c = val.getJSONObject("value");
        List domesticMailResultDtoList = c.getJSONArray("domesticMailResultDtoList");
        JSONObject D = (JSONObject) domesticMailResultDtoList.get(0);
        // 进港代理
        Map result = new HashMap(){{
            put("basic",D.get("postman"));
            put("line",D.get("resObj"));
        }};
        return result;
    }
    // 海关总署
    public static List haiguan(JSONObject data) throws IOException {
        // 创建OkHttpClient对象
        OkHttpClient client = creteOkHttp();
        URL urlStr = new URL("http://query.customs.gov.cn/MNFTQ/MQuery.aspx");
        FormBody.Builder formBody = new FormBody.Builder();//创建表单请求体
        formBody
                .add("__VIEWSTATE","/wEPDwUKLTY2MjA2NzM3Mw9kFgICAw9kFgICAQ9kFgICFw88KwALAGRkx+w0GHPFqtcvMWQzw/Qq0wAAAAA=")
                .add("__EVENTVALIDATION","/wEWDQLwj+TCAQK09+OzDgKm1Kf+AQKj1Kf+AQLppdzsBQKOpdzsBQKypdzsBQKFl6q0DgK5vazAAgLv5aisCAKulvzrDALXlO2uCAL67orJBY8wVlumOuDocOVl17HjkhgAAAAA")
                .add("ScrollTop","")
                .add("__essVariable","")
                .add("MQueryCtrl1$ddlCustomCode",data.get("code")+"")
                .add("MQueryCtrl1$ddlTransport",data.get("second_type")+"")
                .add("MQueryCtrl1$ddlBillType"," ")
                .add("MQueryCtrl1$txtConveyance","")
                .add("MQueryCtrl1$txtVoyage","")
                .add("MQueryCtrl1$txtParentNo","")
                .add("MQueryCtrl1$txtChildNo",data.get("main_no")+"")
                .add("MQueryCtrl1$txtCode","")
                .add("MQueryCtrl1$btQuery","");
        Request request = new Request.Builder().url(urlStr).
                addHeader("Content-Type", "application/x-www-form-urlencoded").addHeader("Host","query.customs.gov.cn")
                .addHeader("Origin","http://query.customs.gov.cn")
                .addHeader("Referer","http://query.customs.gov.cn/MNFTQ/MQuery.aspx")
                .addHeader("User-Agent","Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/113.0.0.0 Safari/537.36\",\"Accept-Encoding\": \"gzip, deflate")
                .post(formBody.build()).build();
        String jsong = null;
        try (Response response = client.newCall(request).execute()) {
            // 在这里，response.body().string() 会自动关闭 ResponseBody 的内部资源
            jsong = response.body().string();
            // 处理你的 jsong 字符串...
        } catch (IOException e) {
            log.error("HTTP请求失败", e);
        }
        Document document = Jsoup.parse(jsong);
        Element divLemmaSummary = document.getElementById("MQueryCtrl1_dgView");
        //根据 div 标签来划分，得到数据数组
        Elements div = divLemmaSummary.select("tr");
        // 最后得到的okhttp数据信息
        List list = new ArrayList();
        if(div.size()>0){
            for (int i = 1; i < div.size(); i++) {
                list.add(div.get(i).text().split(" "));
            }
        }
        return list;
    }

    // 单一窗口-保证金
    public static Map baozhengjin(JSONObject data) throws IOException {
        // 创建OkHttpClient对象
        QueryWrapper<SysCookie> queryWrapper = new QueryWrapper<SysCookie>();
        queryWrapper.eq("type",data.get("type"));
        ServiceImpl impl = (ServiceImpl) SpringContextUtils.getBean("sysCookieServiceImpl");
        SysCookie cookie =(SysCookie) impl.getOne(queryWrapper);
        OkHttpClient client = creteOkHttp();

        Response response = null;
        queryWrapper.clear();
        SysCookie rdtime = new SysCookie();
        if("1".equals(data.get("type"))){
            queryWrapper.eq("type","21");
        }else if("2".equals(data.get("type"))){
            queryWrapper.eq("type","22");
        }else if("3".equals(data.get("type"))){
            queryWrapper.eq("type","23");
        }else{
            URL u = new URL("https://swapp.singlewindow.cn/splserver/sw/spl/para/getUserinfo");
            FormBody.Builder formBody = new FormBody.Builder();//创建表单请求体
            Request request = new Request.Builder().url(u).
                    addHeader("Cookie",cookie.getCookie())
                    .addHeader("User-Agent","Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/113.0.0.0 Safari/537.36\",\"Accept-Encoding\": \"gzip, deflate")
                    .post(formBody.build()).build();
            String dd = null;
            try (Response response1 = client.newCall(request).execute()) {
                // 在这里，response.body().string() 会自动关闭 ResponseBody 的内部资源
                dd = response1.body().string();
                // 处理你的 jsong 字符串...
            } catch (IOException e) {
                log.error("HTTP请求失败", e);
            }
            JSONObject ddMap = JSONObject.parseObject(dd);
            if("100".equals(ddMap.get("errCode"))) {
                Map unSafeBusiness = (Map) ddMap.get("unSafeBusinessData");
                Map unSafeBusinessData = (Map) unSafeBusiness.get("data");
                rdtime.setCookie((String) unSafeBusinessData.get("rdtime"));
            }else{
                return null;
            }
        }
        if(oConvertUtils.isEmpty(rdtime.getCookie())){
            rdtime =(SysCookie) impl.getOne(queryWrapper);
        }
        URL urlStr = new URL("https://swapp.singlewindow.cn/splserver/spl/guaCase/queryPreGuaCase?limit=10&offset=0&guaranteeCaseNo=&entryId="+data.get("main_no")+"&status=&addTimeStart="+data.get("start_time")+"&addTimeEnd="+data.get("end_time")+"&guaranteeNo=&declPort=&gCaseType=&_="+new Date().getTime());
        Request request = new Request.Builder().url(urlStr).
                addHeader("Content-Type", "application/json; charset=utf-8")
                .addHeader("cookie",cookie.getCookie())
                .addHeader("rdtime",rdtime.getCookie())
                .addHeader("user-agent","Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/113.0.0.0 Safari/537.36\",\"Accept-Encoding\": \"gzip, deflate")
                .get().build();
        String jsong = null;
        try (Response response1 = client.newCall(request).execute()) {
            // 在这里，response.body().string() 会自动关闭 ResponseBody 的内部资源
            jsong = response1.body().string();
            // 处理你的 jsong 字符串...
        } catch (IOException e) {
            log.error("HTTP请求失败", e);
        }
        jsong = jsong.substring(1,jsong.length()-1);
        jsong = jsong.replace("\\\"","\"");
        Map dataCode = JSONObject.parseObject(jsong);
        if("100".equals(dataCode.get("errCode"))){
            Map dataMap = (Map) dataCode.get("unSafeBusinessData");
            List<Map> cc = (List) dataMap.get("rows");
            if(cc.size()!=0){
                Map d = cc.get(0);
                String status = d.get("status")+"";
                Map result = new HashMap(){{
                    put("appGuarEndStr",d.get("appGuarEndStr"));
                    put("note",d.get("note"));
                    put("main_no",data.get("main_no")+"");
                    put("formType","");
                }};
                String formtypeCode = d.get("formtypeCode")+"";
                if (status!=null) {
                    switch (status.substring(0, 1)) {
                        case "N":
                            result.put("formType","暂存");
                            break;
                        case "P":
                            result.put("formType","处理中");
                            break;
                        case "X":
                            if("1".equals(formtypeCode)){
                                result.put("formType","备案失败");
                            }
                            if("2".equals(formtypeCode)){
                                result.put("formType","变更失败");
                            }
                            if("3".equals(formtypeCode)){
                                result.put("formType","销案失败");
                            }
                            break;
                        case "S":
                            if("1".equals(formtypeCode)){
                                result.put("formType","备案成功");
                            }
                            if("2".equals(formtypeCode)){
                                result.put("formType","变更成功");
                            }
                            if("3".equals(formtypeCode)){
                                result.put("formType","销案成功");
                            }
                            break;
                        case "D":
                            result.put("formType","已销案");
                            break;
                        case "R":
                            result.put("formType","人工删除");
                            break;
                        default:
                            break;
                    }
                }
                return result;
            }
        }
        return null;
    }

    // 单一窗口-报关回执
    public static Object baoguanhuizhi(JSONObject data) throws IOException {
        // 创建OkHttpClient对象
        QueryWrapper<SysCookie> queryWrapper = new QueryWrapper<SysCookie>();
        queryWrapper.eq("type",data.get("type"));
        int pageSize = 0;
        if (oConvertUtils.isNotEmpty(data.get("pageSize"))){
            pageSize = (int) data.get("pageSize");
        }
        ServiceImpl impl = (ServiceImpl) SpringContextUtils.getBean("sysCookieServiceImpl");
        SysCookie cookie =(SysCookie) impl.getOne(queryWrapper);
        OkHttpClient client = creteOkHttp();
        URL urlStr = new URL("https://swapp.singlewindow.cn/decserver/sw/dec/common/queryCusDecRet?cusCiqNo="+data.get("main_no")+"&cusRemark=00000&limit=5&offset="+pageSize*5+"&stName=noticeDate&stOrder=desc&_="+new Date().getTime());
        Request request = new Request.Builder().url(urlStr).
                addHeader("Cookie",cookie.getCookie())
                .addHeader("User-Agent","Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/113.0.0.0 Safari/537.36\",\"Accept-Encoding\": \"gzip, deflate")
                .get().build();
        String dd = null;
        try (Response response = client.newCall(request).execute()) {
            // 在这里，response.body().string() 会自动关闭 ResponseBody 的内部资源
            dd = response.body().string();
            // 处理你的 jsong 字符串...
        } catch (IOException e) {
            log.error("HTTP请求失败", e);
        }
        JSONObject ddMap = JSONObject.parseObject(dd);
        System.out.println("查询报关回执");
        List rows = null;
        if(oConvertUtils.isEmpty(ddMap.get("message"))){
            rows = (List) ddMap.get("rows");
            int total = Integer.valueOf(ddMap.get("total")+"");
            if ((pageSize+1)*5<total){
                data.put("pageSize",pageSize+1);
                common.waitRandom(2,5);
                rows.addAll((Collection) baoguanhuizhi(data));
            }
        }
//        urlStr = new URL("https://swapp.singlewindow.cn/decserver/sw/dec/common/queryCusDecDfcRet?cusCiqNo="+data.get("main_no")+"&cusRemark=00000&limit=5&offset=0&stName=noticeDate&stOrder=desc&_="+new Date().getTime());
//        request = new Request.Builder().url(urlStr).
//                addHeader("Cookie",cookie.getCookie())
//                .addHeader("User-Agent","Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/113.0.0.0 Safari/537.36\",\"Accept-Encoding\": \"gzip, deflate")
//                .get().build();
//        response = client.newCall(request).execute();
//        String cc = response.body().string();
//        System.out.println(cc);
        return rows;
    }

    // 单一窗口-新手册
    public static Object xinshouce(JSONObject data) throws IOException, ScriptException, URISyntaxException {
        // 创建OkHttpClient对象
        QueryWrapper<SysCookie> queryWrapper = new QueryWrapper<SysCookie>();
        queryWrapper.eq("type",data.get("type"));
        ServiceImpl impl = (ServiceImpl) SpringContextUtils.getBean("sysCookieServiceImpl");
        SysCookie cookie =(SysCookie) impl.getOne(queryWrapper);
        OkHttpClient client = creteOkHttp();
        URL urlStr = new URL("https://swapp.singlewindow.cn/nptsserver/sw/ems/npts/eml/emlQueryListService");
        MediaType mediaType = MediaType.parse("application/json");
        JSONObject jsonObject = new JSONObject();
        jsonObject.put("selTradeCode",data.get("second_main_no")+"");
        jsonObject.put("emlNo",data.get("main_no")+"");
        jsonObject.put("inputTimeStart","20200101");
        jsonObject.put("inputTimeEnd", DateUtil.format(new Date(), DatePattern.PURE_DATE_PATTERN));
        jsonObject.put("inputCode","3206980081");
        jsonObject.put("curPage","1");
        jsonObject.put("pageSize","15");
        RequestBody requestBody = RequestBody.create(mediaType,jsonObject.toString());
        Request request = new Request.Builder().url(urlStr).
                addHeader("Cookie",cookie.getCookie())
                .addHeader("Content-Type","application/json")
                .addHeader("user-agent","Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Safari/537.36")
                .post(requestBody).build();
        String dd = null;
        try (Response response = client.newCall(request).execute()) {
            // 在这里，response.body().string() 会自动关闭 ResponseBody 的内部资源
            dd = response.body().string();
            // 处理你的 jsong 字符串...
        } catch (IOException e) {
            log.error("HTTP请求失败", e);
        }
        ServiceImpl simpl = (ServiceImpl) SpringContextUtils.getBean("sysCookieServiceImpl");
        QueryWrapper<SysCookie> squeryWrapper = new QueryWrapper<SysCookie>();
        squeryWrapper.eq("type", "13");
        SysCookie sysCookie = (SysCookie) simpl.getOne(squeryWrapper);
        String key = sysCookie.getCookie();
        String res = CommonCipher.decryptWithFixedKey(dd,key);
        Map cd = JSONObject.parseObject(res);
        if ("".equals(cd.get("rows"))){
            return "";
        }
        List rows = (List) cd.get("rows");
        if(rows.size()>0){
            return rows.get(0);
        }
        return null;
    }
    static Map qryEntTypeMap = new HashMap(){{
        put("A","经营单位");
        put("B","加工单位");
        put("C","申报单位");
        put("D","录入单位");
    }};
    static Map impExpMarkCdMap = new HashMap(){{
        put("I","进口");
        put("E","出口");
    }};
    public static String decodeURL(String encodedText) {
        try {
            // URL 解码，指定字符集为 UTF-8
            return URLDecoder.decode(encodedText, StandardCharsets.UTF_8.name());
        } catch (UnsupportedEncodingException e) {
            e.printStackTrace();
            return encodedText; // 如果出错返回原文本
        }
    }
    /**
     * URL 编码
     * @param plainText 原始字符串
     * @return URL 编码后的字符串
     */
    public static String encodeURL(String plainText) {
        try {
            // URL 编码，指定字符集为 UTF-8
            return URLEncoder.encode(plainText, StandardCharsets.UTF_8.name());
        } catch (UnsupportedEncodingException e) {
            e.printStackTrace();
            return plainText; // 如果出错返回原文本
        }
    }

    // 单一窗口-核注
    public static Map hezhu(JSONObject data) throws IOException, ScriptException, URISyntaxException {
        // 创建OkHttpClient对象
        QueryWrapper<SysCookie> queryWrapper = new QueryWrapper<SysCookie>();
        queryWrapper.eq("type",data.get("type"));
        ServiceImpl impl = (ServiceImpl) SpringContextUtils.getBean("sysCookieServiceImpl");
        SysCookie cookie =(SysCookie) impl.getOne(queryWrapper);
        OkHttpClient client = creteOkHttp();
        URL urlStr = new URL("https://swapp.singlewindow.cn/invtwebserver/sw/ems/invt/biz/Npts/list");
        if ("账册".equals(data.get("putrecName"))){
            urlStr = new URL("https://swapp.singlewindow.cn/invtwebserver/sw/ems/invt/biz/Nems/list");
        }
        MediaType mediaType = MediaType.parse("application/json");
        JSONObject jsonObject = new JSONObject();
//        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyyMMdd");
        // 假设 jsonObject 是一个已初始化的 JSONObject 对象
        jsonObject.put("impExpMarkCd", "E");
        jsonObject.put("impExpMarkCdName", "出口");
        if (oConvertUtils.isNotEmpty(data.get("impExpMarkCd"))){
            jsonObject.put("impExpMarkCd", data.get("impExpMarkCd")+"");
            jsonObject.put("impExpMarkCdName", impExpMarkCdMap.get(data.get("impExpMarkCd")+""));
        }

        jsonObject.put("bizopEtpsNo", "");
        jsonObject.put("bondInvtNo", "");
        jsonObject.put("dclDateEnd", "");
        jsonObject.put("dclDateStart", "");
        jsonObject.put("dclTypecd", "");
        jsonObject.put("dclTypecdName", "");
        jsonObject.put("etpsInnerInvtNo", "");

        jsonObject.put("inputDateEnd", DateUtil.format(new Date(),"yyyyMMdd"));
        jsonObject.put("inputDateStart", calculate90DaysBeforeFromDate(new Date()));
        jsonObject.put("invtType", "");
        jsonObject.put("invtTypeName", "");
        jsonObject.put("order", "desc");

        // 处理嵌套的 page 对象
        JSONObject pageObject = new JSONObject();
        pageObject.put("curPage", 1);
        pageObject.put("pageSize", 100);
        jsonObject.put("page", pageObject);

        jsonObject.put("putrecNo", "");
        jsonObject.put("qryEntType", "C");
        //企业类型 经营单位 加工单位 申报单位 录入单位
        jsonObject.put("qryEntTypeName", "申报单位");
        if (oConvertUtils.isNotEmpty(data.get("qryEntType"))){
            jsonObject.put("qryEntType", data.get("qryEntType")+"");
            jsonObject.put("qryEntTypeName", qryEntTypeMap.get(data.get("qryEntType")+""));
        }
        //企业海关编码
        jsonObject.put("selTradeCode", "3206980081");
        if (oConvertUtils.isNotEmpty(data.get("selTradeCode"))){
            jsonObject.put("selTradeCode", data.get("selTradeCode")+"");
        }
        if (oConvertUtils.isNotEmpty(data.get("second_main_no"))){
            jsonObject.put("selTradeCode", data.get("second_main_no")+"");
        }
        //预录入统一编号
        jsonObject.put("seqNo", "");
        if (oConvertUtils.isNotEmpty(data.get("seqNo"))){
            jsonObject.put("seqNo", data.get("seqNo")+"");
        }
        if (oConvertUtils.isNotEmpty(data.get("main_no"))){
            jsonObject.put("seqNo", data.get("main_no")+"");
        }
        jsonObject.put("sort", "seqNo");
        jsonObject.put("status", " ");
        jsonObject.put("statusName", "全部");
        jsonObject.put("vrfdedMarkcd", "");
        jsonObject.put("vrfdedMarkcdName", "");
        String type = data.get("type") + "";
        SysCookie c = new SysCookie();
        if (type.equals("1") || type.equals("2") || type.equals("3")){
            queryWrapper.clear();
            queryWrapper.eq("type","2"+data.get("type"));
            c =(SysCookie) impl.getOne(queryWrapper);
        }else{
            URL u = new URL("https://swapp.singlewindow.cn/splserver/sw/spl/para/getUserinfo");
            FormBody.Builder formBody = new FormBody.Builder();//创建表单请求体
            Request request = new Request.Builder().url(u).
                    addHeader("Cookie",cookie.getCookie())
                    .addHeader("User-Agent","Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/113.0.0.0 Safari/537.36\",\"Accept-Encoding\": \"gzip, deflate")
                    .post(formBody.build()).build();
            Response response = null;
            response = client.newCall(request).execute();
            String dd = response.body().string();
            if (dd.contains("<title>中国国际贸易单一窗口登录管理</title>")){
                Map res = new HashMap();
                res.put("e_code", "400002");
                return res;
            }
            JSONObject ddMap = JSONObject.parseObject(dd);
            if("100".equals(ddMap.get("errCode"))) {
                Map unSafeBusiness = (Map) ddMap.get("unSafeBusinessData");
                Map unSafeBusinessData = (Map) unSafeBusiness.get("data");
                c.setCookie((String) unSafeBusinessData.get("rdtime"));
            }else{
                return null;
            }
        }
        RequestBody requestBody = RequestBody.create(mediaType,jsonObject.toString());
        Request request = new Request.Builder().url(urlStr).
                addHeader("Cookie",cookie.getCookie())
                .addHeader("Rdtime",c.getCookie())
                .addHeader("Content-Type","application/json")
                .addHeader("user-agent","Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Safari/537.36")
                .post(requestBody).build();
        String dd = null;
        try (Response response = client.newCall(request).execute()) {
            // 在这里，response.body().string() 会自动关闭 ResponseBody 的内部资源
            dd = response.body().string();
            // 处理你的 jsong 字符串...
        } catch (IOException e) {
            log.error("HTTP请求失败", e);
        }
        if (dd.contains("<title>中国国际贸易单一窗口登录管理</title>")){
            Map res = new HashMap();
            res.put("e_code", "400002");
            return res;
        }
        QueryWrapper<SysCookie> squeryWrapper = new QueryWrapper<SysCookie>();
        squeryWrapper.eq("type", "28"); // 核注解密参数
        SysCookie sysCookie = (SysCookie) impl.getOne(squeryWrapper);
        String key = sysCookie.getCookie();
        String res = HezhuCipher.decryptWithFixedKey(dd,key);
        Map cd = JSONObject.parseObject(res);
        // page totalRecords curPage pageSize
        if (oConvertUtils.isNotEmpty(cd)&&oConvertUtils.isNotEmpty(cd.get("data"))){
            Map cg = (Map) cd.get("data");
            List rows = (List) cg.get("resultList");
            Map cu = null;
            if(rows.size()>0){
                cu = (Map) rows.get(0);
            }
            if (oConvertUtils.isNotEmpty(cu)){
                // 查询详细信息
                waitRandom(3,6);
                // 查询 getRdtime
                urlStr = new URL("https://swapp.singlewindow.cn/invtwebserver/session/getRdtime");
                requestBody = RequestBody.create(mediaType,new JSONObject().toString());
                request = new Request.Builder().url(urlStr).
                        addHeader("Cookie",cookie.getCookie())
//                        .addHeader("Rdtime",c.getCookie())
//                        .addHeader("Content-Type","application/json")
                        .addHeader("user-agent","Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Safari/537.36")
                        .post(requestBody).build();
                try (Response response = client.newCall(request).execute()) {
                    // 在这里，response.body().string() 会自动关闭 ResponseBody 的内部资源
                    dd = response.body().string();
                    // 处理你的 jsong 字符串...
                } catch (IOException e) {
                    log.error("HTTP请求失败", e);
                }
                res = HezhuCipher.decryptWithFixedKey(dd,key);
                Map rad = JSONObject.parseObject(res);
                // 查询清单类型
                urlStr = new URL("https://swapp.singlewindow.cn/invtwebserver/sw/base/para/depParaList");
                requestBody = RequestBody.create(mediaType,new JSONObject().toString());
                request = new Request.Builder().url(urlStr).
                        addHeader("Cookie",cookie.getCookie())
//                        .addHeader("Rdtime",c.getCookie())
                        .addHeader("Content-Type","application/json")
                        .addHeader("user-agent","Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Safari/537.36")
                        .get().build();
                try (Response response = client.newCall(request).execute()) {
                    // 在这里，response.body().string() 会自动关闭 ResponseBody 的内部资源
                    dd = response.body().string();
                    // 处理你的 jsong 字符串...
                } catch (IOException e) {
                    log.error("HTTP请求失败", e);
                }
                //查询核注信息
                urlStr = new URL("https://swapp.singlewindow.cn/invtwebserver/sw/ems/invt/biz/details/Npts/"+cu.get("seqNo")+"/view");
                requestBody = RequestBody.create(mediaType,new JSONObject().toString());
                request = new Request.Builder().url(urlStr).
                        addHeader("Cookie",cookie.getCookie())
                        .addHeader("Rdtime",rad.get("userrdtime")+"")
                        .addHeader("Content-Type","application/json")
                        .addHeader("user-agent","Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Safari/537.36")
                        .post(requestBody).build();
                try (Response response = client.newCall(request).execute()) {
                    // 在这里，response.body().string() 会自动关闭 ResponseBody 的内部资源
                    dd = response.body().string();
                    // 处理你的 jsong 字符串...
                } catch (IOException e) {
                    log.error("HTTP请求失败", e);
                }
                res = HezhuCipher.decryptWithFixedKey(dd,key);
                cd = JSONObject.parseObject(res);
                Map detail = (Map) cd.get("data");
                cu.put("detail",detail);
                //查询 经营单位
                urlStr = new URL("https://swapp.singlewindow.cn/invtwebserver/sw/ems/pub/common/EmsHeadQuery/Npts/emsno/"+cu.get("putrecNo"));
                requestBody = RequestBody.create(mediaType,new JSONObject().toString());
                request = new Request.Builder().url(urlStr).
                        addHeader("Cookie",cookie.getCookie())
                        .addHeader("Rdtime",rad.get("userrdtime")+"")
                        .addHeader("Content-Type","application/json")
                        .addHeader("user-agent","Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Safari/537.36")
                        .get().build();
                try (Response response = client.newCall(request).execute()) {
                    // 在这里，response.body().string() 会自动关闭 ResponseBody 的内部资源
                    dd = response.body().string();
                    // 处理你的 jsong 字符串...
                } catch (IOException e) {
                    log.error("HTTP请求失败", e);
                }
                //查询 附件
                JSONObject cj = new JSONObject();
                cj.put("blsType", "4");
                cj.put("operCusRegCode", jsonObject.get("selTradeCode"));
                cj.put("seqNo", cu.get("seqNo"));
                urlStr = new URL("https://swapp.singlewindow.cn/invtwebserver/sw/ems/pub/acmp/nemsAcmpRLQueryService");
                requestBody = RequestBody.create(mediaType,cj.toString());
                request = new Request.Builder().url(urlStr).
                        addHeader("Cookie",cookie.getCookie())
                        .addHeader("Rdtime",rad.get("userrdtime")+"")
                        .addHeader("Content-Type","application/json")
                        .addHeader("user-agent","Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Safari/537.36")
                        .post(requestBody).build();
                try (Response response = client.newCall(request).execute()) {
                    // 在这里，response.body().string() 会自动关闭 ResponseBody 的内部资源
                    dd = response.body().string();
                    // 处理你的 jsong 字符串...
                } catch (IOException e) {
                    log.error("HTTP请求失败", e);
                }
                res = HezhuCipher.decryptWithFixedKey(dd,key);
                cd = JSONObject.parseObject(res);
                Map file = (Map) cd.get("data");
                cu.put("attachment",file);
                return cu;
            }
        }

        return null;
    }
    // 单一窗口-核注详情
    public static Object hezhuDetail(Map data) throws IOException, ScriptException, URISyntaxException {
        // 创建OkHttpClient对象
        ServiceImpl impl = (ServiceImpl) SpringContextUtils.getBean("sysCookieServiceImpl");
        OkHttpClient client = creteOkHttp();
        MediaType mediaType = MediaType.parse("application/json");
        QueryWrapper<SysCookie> queryWrapper = new QueryWrapper<SysCookie>();
        if(oConvertUtils.isNotEmpty(data.get("cookie_type"))){
            data.put("type",data.get("cookie_type"));
        }
        queryWrapper.eq("type",data.get("type"));
        SysCookie cookie =(SysCookie) impl.getOne(queryWrapper);

        QueryWrapper<SysCookie> squeryWrapper = new QueryWrapper<SysCookie>();
        squeryWrapper.eq("type", "28"); // 核注解密参数
        SysCookie sysCookie = (SysCookie) impl.getOne(squeryWrapper);
        String key = sysCookie.getCookie();
        if (oConvertUtils.isNotEmpty(data)){
            // 查询详细信息
            // 查询 getRdtime
            String dd = "";
            URL urlStr = new URL("https://swapp.singlewindow.cn/invtwebserver/session/getRdtime");
            RequestBody requestBody = RequestBody.create(mediaType,new JSONObject().toString());
            Request request = new Request.Builder().url(urlStr).
                    addHeader("Cookie",cookie.getCookie())
                    .addHeader("user-agent","Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Safari/537.36")
                    .post(requestBody).build();
            try (Response response = client.newCall(request).execute()) {
                // 在这里，response.body().string() 会自动关闭 ResponseBody 的内部资源
                dd = response.body().string();
                // 处理你的 jsong 字符串...
            } catch (IOException e) {
                log.error("HTTP请求失败", e);
            }
            String res = HezhuCipher.decryptWithFixedKey(dd,key);
            Map rad = JSONObject.parseObject(res);
            // 查询清单类型
            urlStr = new URL("https://swapp.singlewindow.cn/invtwebserver/sw/base/para/depParaList");
            requestBody = RequestBody.create(mediaType,new JSONObject().toString());
            request = new Request.Builder().url(urlStr).
                    addHeader("Cookie",cookie.getCookie())
                    .addHeader("Content-Type","application/json")
                    .addHeader("user-agent","Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Safari/537.36")
                    .get().build();
            try (Response response = client.newCall(request).execute()) {
                // 在这里，response.body().string() 会自动关闭 ResponseBody 的内部资源
                dd = response.body().string();
                // 处理你的 jsong 字符串...
            } catch (IOException e) {
                log.error("HTTP请求失败", e);
            }
            //查询核注信息
            urlStr = new URL("https://swapp.singlewindow.cn/invtwebserver/sw/ems/invt/biz/details/Npts/"+data.get("seqNo")+"/view");
            requestBody = RequestBody.create(mediaType,new JSONObject().toString());
            request = new Request.Builder().url(urlStr).
                    addHeader("Cookie",cookie.getCookie())
                    .addHeader("Rdtime",rad.get("userrdtime")+"")
                    .addHeader("Content-Type","application/json")
                    .addHeader("user-agent","Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Safari/537.36")
                    .post(requestBody).build();
            try (Response response = client.newCall(request).execute()) {
                // 在这里，response.body().string() 会自动关闭 ResponseBody 的内部资源
                dd = response.body().string();
                // 处理你的 jsong 字符串...
            } catch (IOException e) {
                log.error("HTTP请求失败", e);
            }
            res = HezhuCipher.decryptWithFixedKey(dd,key);
            JSONObject cd = JSONObject.parseObject(res);
            Map detail = (Map) cd.get("data");
            data.put("detail",detail);
            //查询 经营单位
            urlStr = new URL("https://swapp.singlewindow.cn/invtwebserver/sw/ems/pub/common/EmsHeadQuery/Npts/emsno/"+data.get("putrecNo"));
            requestBody = RequestBody.create(mediaType,new JSONObject().toString());
            request = new Request.Builder().url(urlStr).
                    addHeader("Cookie",cookie.getCookie())
                    .addHeader("Rdtime",rad.get("userrdtime")+"")
                    .addHeader("Content-Type","application/json")
                    .addHeader("user-agent","Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Safari/537.36")
                    .get().build();
            try (Response response = client.newCall(request).execute()) {
                // 在这里，response.body().string() 会自动关闭 ResponseBody 的内部资源
                dd = response.body().string();
                // 处理你的 jsong 字符串...
            } catch (IOException e) {
                log.error("HTTP请求失败", e);
            }
            //查询 附件
            JSONObject cj = new JSONObject();
            cj.put("blsType", "4");
            cj.put("operCusRegCode", data.get("selTradeCode"));
            cj.put("seqNo", data.get("seqNo"));
            urlStr = new URL("https://swapp.singlewindow.cn/invtwebserver/sw/ems/pub/acmp/nemsAcmpRLQueryService");
            requestBody = RequestBody.create(mediaType,cj.toString());
            request = new Request.Builder().url(urlStr).
                    addHeader("Cookie",cookie.getCookie())
                    .addHeader("Rdtime",rad.get("userrdtime")+"")
                    .addHeader("Content-Type","application/json")
                    .addHeader("user-agent","Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Safari/537.36")
                    .post(requestBody).build();
            try (Response response = client.newCall(request).execute()) {
                // 在这里，response.body().string() 会自动关闭 ResponseBody 的内部资源
                dd = response.body().string();
                // 处理你的 jsong 字符串...
            } catch (IOException e) {
                log.error("HTTP请求失败", e);
            }
            res = HezhuCipher.decryptWithFixedKey(dd,key);
            cd = JSONObject.parseObject(res);
            Map file = (Map) cd.get("data");
            data.put("attachment",file);
            return data;
        }
        return null;
    }

    // 单一窗口-核注
    public static Object hezhuQueryList(Map data) throws IOException, ScriptException, URISyntaxException {
        // 创建OkHttpClient对象
        QueryWrapper<SysCookie> queryWrapper = new QueryWrapper<SysCookie>();
        if(oConvertUtils.isNotEmpty(data.get("cookie_type"))){
            data.put("type",data.get("cookie_type"));
        }
        queryWrapper.eq("type",data.get("type"));
        ServiceImpl impl = (ServiceImpl) SpringContextUtils.getBean("sysCookieServiceImpl");
        SysCookie cookie =(SysCookie) impl.getOne(queryWrapper);
        OkHttpClient client = creteOkHttp();
        URL urlStr = new URL("https://swapp.singlewindow.cn/invtwebserver/sw/ems/invt/biz/Npts/list");
        if ("账册".equals(data.get("putrecName"))){
            urlStr = new URL("https://swapp.singlewindow.cn/invtwebserver/sw/ems/invt/biz/Nems/list");
        }
        MediaType mediaType = MediaType.parse("application/json");
        JSONObject jsonObject = new JSONObject();
//        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyyMMdd");
        // 假设 jsonObject 是一个已初始化的 JSONObject 对象
        jsonObject.put("impExpMarkCd", "E");
        jsonObject.put("impExpMarkCdName", "出口");
        if (oConvertUtils.isNotEmpty(data.get("impExpMarkCd"))){
            jsonObject.put("impExpMarkCd", data.get("impExpMarkCd")+"");
            jsonObject.put("impExpMarkCdName", impExpMarkCdMap.get(data.get("impExpMarkCd")+""));
        }

        jsonObject.put("bizopEtpsNo", "");
        jsonObject.put("bondInvtNo", "");
        jsonObject.put("dclDateEnd", "");
        jsonObject.put("dclDateStart", "");
        jsonObject.put("dclTypecd", "");
        jsonObject.put("dclTypecdName", "");
        jsonObject.put("etpsInnerInvtNo", "");

//        jsonObject.put("inputDateEnd", DateUtil.format(new Date(),"yyyyMMdd"));
//        jsonObject.put("inputDateStart", calculate90DaysBeforeFromDate(new Date()));
//        if(oConvertUtils.isNotEmpty(data.get("start_time"))){
//            jsonObject.put("inputDateStart", data.get("start_time"));
//        }
//        if(oConvertUtils.isNotEmpty(data.get("end_time"))){
//            jsonObject.put("inputDateEnd", data.get("end_time"));
//        }
        jsonObject.put("dclDateEnd", DateUtil.format(new Date(),"yyyyMMdd"));
        jsonObject.put("dclDateStart", calculate90DaysBeforeFromDate(new Date()));
        if(oConvertUtils.isNotEmpty(data.get("start_time"))){
            jsonObject.put("dclDateStart", data.get("start_time"));
        }
        if(oConvertUtils.isNotEmpty(data.get("end_time"))){
            jsonObject.put("dclDateEnd", data.get("end_time"));
        }
        jsonObject.put("invtType", "");
        jsonObject.put("invtTypeName", "");
        jsonObject.put("order", "desc");

        // 处理嵌套的 page 对象
        JSONObject pageObject = new JSONObject();
        pageObject.put("curPage", 1);
        if(oConvertUtils.isNotEmpty(data.get("curPage"))){
            jsonObject.put("curPage", data.get("curPage"));
        }
        pageObject.put("pageSize", 100);
        if(oConvertUtils.isNotEmpty(data.get("pageSize"))){
            jsonObject.put("pageSize", data.get("pageSize"));
        }
        jsonObject.put("page", pageObject);

        jsonObject.put("putrecNo", "");
        jsonObject.put("qryEntType", "C");
        //企业类型 经营单位 加工单位 申报单位 录入单位
        jsonObject.put("qryEntTypeName", "申报单位");
        if (oConvertUtils.isNotEmpty(data.get("qryEntType"))){
            jsonObject.put("qryEntType", data.get("qryEntType")+"");
            jsonObject.put("qryEntTypeName", qryEntTypeMap.get(data.get("qryEntType")+""));
        }
        //企业海关编码
        jsonObject.put("selTradeCode", "3206980081");
        if (oConvertUtils.isNotEmpty(data.get("selTradeCode"))){
            jsonObject.put("selTradeCode", data.get("selTradeCode")+"");
        }
        if (oConvertUtils.isNotEmpty(data.get("second_main_no"))){
            jsonObject.put("selTradeCode", data.get("second_main_no")+"");
        }
        //预录入统一编号
        jsonObject.put("seqNo", "");
        if (oConvertUtils.isNotEmpty(data.get("seqNo"))){
            jsonObject.put("seqNo", data.get("seqNo")+"");
        }
        if (oConvertUtils.isNotEmpty(data.get("main_no"))){
            jsonObject.put("seqNo", data.get("main_no")+"");
        }
        jsonObject.put("sort", "seqNo");
        jsonObject.put("status", " ");
        jsonObject.put("statusName", "全部");
        jsonObject.put("vrfdedMarkcd", "");
        jsonObject.put("vrfdedMarkcdName", "");
        String type = data.get("type") + "";
        SysCookie c = new SysCookie();
        if (type.equals("1") || type.equals("2") || type.equals("3")){
            queryWrapper.clear();
            queryWrapper.eq("type","2"+data.get("type"));
            c =(SysCookie) impl.getOne(queryWrapper);
        }else{
            URL u = new URL("https://swapp.singlewindow.cn/splserver/sw/spl/para/getUserinfo");
            FormBody.Builder formBody = new FormBody.Builder();//创建表单请求体
            Request request = new Request.Builder().url(u).
                    addHeader("Cookie",cookie.getCookie())
                    .addHeader("User-Agent","Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/113.0.0.0 Safari/537.36\",\"Accept-Encoding\": \"gzip, deflate")
                    .post(formBody.build()).build();
            Response response = null;
            response = client.newCall(request).execute();
            String dd = response.body().string();
            JSONObject ddMap = JSONObject.parseObject(dd);
            if("100".equals(ddMap.get("errCode"))) {
                Map unSafeBusiness = (Map) ddMap.get("unSafeBusinessData");
                Map unSafeBusinessData = (Map) unSafeBusiness.get("data");
                c.setCookie((String) unSafeBusinessData.get("rdtime"));
            }else{
                return null;
            }
        }
        RequestBody requestBody = RequestBody.create(mediaType,jsonObject.toString());
        Request request = new Request.Builder().url(urlStr).
                addHeader("Cookie",cookie.getCookie())
                .addHeader("Rdtime",c.getCookie())
                .addHeader("Content-Type","application/json")
                .addHeader("user-agent","Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Safari/537.36")
                .post(requestBody).build();
        String dd = null;
        try (Response response = client.newCall(request).execute()) {
            // 在这里，response.body().string() 会自动关闭 ResponseBody 的内部资源
            dd = response.body().string();
            // 处理你的 jsong 字符串...
        } catch (IOException e) {
            log.error("HTTP请求失败", e);
        }
        ServiceImpl simpl = (ServiceImpl) SpringContextUtils.getBean("sysCookieServiceImpl");
        QueryWrapper<SysCookie> squeryWrapper = new QueryWrapper<SysCookie>();
        squeryWrapper.eq("type", "28"); // 核注解密参数
        SysCookie sysCookie = (SysCookie) simpl.getOne(squeryWrapper);
        String key = sysCookie.getCookie();
        String res = HezhuCipher.decryptWithFixedKey(dd,key);
        Map cd = JSONObject.parseObject(res);
        // page totalRecords curPage pageSize
        if (oConvertUtils.isNotEmpty(cd)&&oConvertUtils.isNotEmpty(cd.get("data"))){
            Map cg = (Map) cd.get("data");
            int totalRecords = Integer.valueOf(((Map) cg.get("page")).get("totalRecords")+"") ;
            if (oConvertUtils.isNotEmpty(data.get("only_total"))){
                return totalRecords;
            }else{
                List rows = (List) cg.get("resultList");
                int curPage = Integer.valueOf(((Map) cg.get("page")).get("curPage")+"");
                if(curPage*Integer.valueOf(pageObject.get("pageSize")+"") < totalRecords){
                    curPage += 1;
                    data.put("curPage",curPage);
                    common.waitRandom(150,250);
                    List vv = (List) hezhuQueryList(data);
                    rows.addAll(vv);
                }
                return rows;
            }
        }else if ("1".equals(cd.get("code"))){
            if (oConvertUtils.isNotEmpty(data.get("only_total"))){
                return 0;
            }else{
                return new ArrayList<>();
            }
        }
        return null;
    }
    // 单一窗口-报关所有信息
    public static Object customInformation(JSONObject data) throws Exception {
        JSONObject canshu = new JSONObject() {{
            put("main_no", data.get("main_no"));
            put("cookie_type", data.get("type"));
        }};
        Map c = common.customQuery(canshu);
        if (oConvertUtils.isEmpty(c)){
            return null;
        }
        String encryptString = c.get("encryptString") + "";
        //再查询报关详情
        //先查询详情接口名字
        ServiceImpl cimpl = (ServiceImpl) SpringContextUtils.getBean("sysCookieServiceImpl");
        QueryWrapper<SysCookie> query = new QueryWrapper<SysCookie>();
        query.eq("type", "19");
        SysCookie sysCookie = (SysCookie) cimpl.getOne(query);
        String url = sysCookie.getCookie();
        canshu = new JSONObject() {{
            put("main_no", c.get("cusCiqNo"));
            put("cookie_type", data.get("type"));
            put("encryptString", encryptString);
            put("url", url);
        }};
        common.waitRandom(3,6);
        String ds = common.customDetailQuery(canshu);
        // 解析数据
        ServiceImpl simpl = (ServiceImpl) SpringContextUtils.getBean("sysCookieServiceImpl");
        QueryWrapper<SysCookie> squeryWrapper = new QueryWrapper<SysCookie>();
        squeryWrapper.eq("type", "18");
        sysCookie = (SysCookie) simpl.getOne(squeryWrapper);
        String key = sysCookie.getCookie();
        String res = CommonCipher.decryptWithFixedKey(ds,key);
        Map cd = JSONObject.parseObject(res);
        cd = ((Map)((Map)((Map)cd.get("result")).get("data")).get("preDecHeadVo"));
        // 查询报关回执
        common.waitRandom(3,6);
        canshu = new JSONObject() {{
            put("main_no", c.get("cusCiqNo"));
            put("type", data.get("type"));
        }};
        Object r = common.baoguanhuizhi(canshu);
        cd.put("process",JSONObject.toJSONString(r));
        return cd;
    }

    // 单一窗口-新手册
    public static Object waifajiagong(JSONObject data) throws IOException, ScriptException, URISyntaxException {
        // 创建OkHttpClient对象
        QueryWrapper<SysCookie> queryWrapper = new QueryWrapper<SysCookie>();
        queryWrapper.eq("type",data.get("type"));
        ServiceImpl impl = (ServiceImpl) SpringContextUtils.getBean("sysCookieServiceImpl");
        SysCookie cookie =(SysCookie) impl.getOne(queryWrapper);
        OkHttpClient client = creteOkHttp();
        URL urlStr = new URL("https://swapp.singlewindow.cn/nptsserver/sw/ems/pub/pr/B1/prQueryListService");
        MediaType mediaType = MediaType.parse("application/json");
        JSONObject jsonObject = new JSONObject();
        jsonObject.put("selTradeCode",data.get("second_main_no")+"");
        jsonObject.put("gcdNo",data.get("main_no")+"");
        jsonObject.put("inputTimeStart","20200101");
        jsonObject.put("inputTimeEnd",DateUtil.format(new Date(), DatePattern.PURE_DATE_PATTERN));
        jsonObject.put("inputCode","3206980081");
        jsonObject.put("curPage","1");
        jsonObject.put("pageSize","15");
        RequestBody requestBody = RequestBody.create(mediaType,jsonObject.toString());
        Request request = new Request.Builder().url(urlStr).
                addHeader("Cookie",cookie.getCookie())
                .addHeader("User-Agent","Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/113.0.0.0 Safari/537.36\",\"Accept-Encoding\": \"gzip, deflate")
                .post(requestBody).build();
        String dd = null;
        try (Response response = client.newCall(request).execute()) {
            // 在这里，response.body().string() 会自动关闭 ResponseBody 的内部资源
            dd = response.body().string();
            // 处理你的 jsong 字符串...
        } catch (IOException e) {
            log.error("HTTP请求失败", e);
        }
        ServiceImpl simpl = (ServiceImpl) SpringContextUtils.getBean("sysCookieServiceImpl");
        QueryWrapper<SysCookie> squeryWrapper = new QueryWrapper<SysCookie>();
        squeryWrapper.eq("type", "13");
        SysCookie sysCookie = (SysCookie) simpl.getOne(squeryWrapper);
        String key = sysCookie.getCookie();
        String res = CommonCipher.decryptWithFixedKey(dd,key);
        Map cd = JSONObject.parseObject(res);
        List rows = (List) cd.get("rows");
        if(rows.size()>0){
            return rows.get(0);
        }
        return null;
    }

    // 单一窗口-送核
    public static Object sonhe(JSONObject data) throws IOException, ScriptException, URISyntaxException {
        // 创建OkHttpClient对象
        QueryWrapper<SysCookie> queryWrapper = new QueryWrapper<SysCookie>();
        queryWrapper.eq("type",data.get("type"));
        ServiceImpl impl = (ServiceImpl) SpringContextUtils.getBean("sysCookieServiceImpl");
        SysCookie cookie =(SysCookie) impl.getOne(queryWrapper);
        OkHttpClient client = creteOkHttp();
        URL urlStr = new URL("https://swapp.singlewindow.cn/nptsserver/sw/ems/npts/dcr/B1/dcrQueryListService");
        MediaType mediaType = MediaType.parse("application/json");
        JSONObject jsonObject = new JSONObject();
        jsonObject.put("bizopEtpsSccd","");
        jsonObject.put("bizopEtpsno","");
        jsonObject.put("curPage","1");
        jsonObject.put("emlNo",data.get("main_no")+"");
        jsonObject.put("inputCode","3206980081");
        jsonObject.put("inputDateStart","20200101");
        jsonObject.put("inputDateEnd",DateUtil.format(new Date(), DatePattern.PURE_DATE_PATTERN));
        jsonObject.put("pageSize","15");
        jsonObject.put("selTradeCode",data.get("second_main_no")+"");

        jsonObject.put("seqNo","");
        jsonObject.put("status","");
        jsonObject.put("statusName","全部");

        RequestBody requestBody = RequestBody.create(mediaType,jsonObject.toString());
        Request request = new Request.Builder().url(urlStr).
                addHeader("Origin","https://swapp.singlewindow.cn")
                .addHeader("Host","swapp.singlewindow.cn")
                .addHeader("Cookie",cookie.getCookie())
                .addHeader("User-Agent","Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/113.0.0.0 Safari/537.36\",\"Accept-Encoding\": \"gzip, deflate")
                .post(requestBody).build();
        String dd = null;
        try (Response response = client.newCall(request).execute()) {
            // 在这里，response.body().string() 会自动关闭 ResponseBody 的内部资源
            dd = response.body().string();
            // 处理你的 jsong 字符串...
        } catch (IOException e) {
            log.error("HTTP请求失败", e);
        }
        ServiceImpl simpl = (ServiceImpl) SpringContextUtils.getBean("sysCookieServiceImpl");
        QueryWrapper<SysCookie> squeryWrapper = new QueryWrapper<SysCookie>();
        squeryWrapper.eq("type", "13");
        SysCookie sysCookie = (SysCookie) simpl.getOne(squeryWrapper);
        String key = sysCookie.getCookie();
        String res = CommonCipher.decryptWithFixedKey(dd,key);
        Map cd = JSONObject.parseObject(res);
        if ("".equals(cd.get("rows"))){
            return null;
        }
        List rows = (List) cd.get("rows");
        if(rows.size()>0){
            return rows.get(0);
        }
        return null;
    }


    // 单一窗口-差错统计
    public static Object chacuo(JSONObject data) throws IOException, ScriptException {
        // 创建OkHttpClient对象
        QueryWrapper<SysCookie> queryWrapper = new QueryWrapper<SysCookie>();
        queryWrapper.eq("type",data.get("type"));
        ServiceImpl impl = (ServiceImpl) SpringContextUtils.getBean("sysCookieServiceImpl");
        SysCookie cookie =(SysCookie) impl.getOne(queryWrapper);
        queryWrapper.clear();
        queryWrapper.eq("type","2"+data.get("type"));
        SysCookie c =(SysCookie) impl.getOne(queryWrapper);

        OkHttpClient client = creteOkHttp();
        String startTime = data.get("start_time")+"";
        String endTime = data.get("end_time")+"";
        if("null".equals(startTime) || "null".equals(endTime)){
            return null;
        }
        int offset = 0;
        if (data.get("offset")!=null){
            offset = (int) data.get("offset");
        }
        URL urlStr = new URL("https://swapp.singlewindow.cn/decmmodserver/sw/mmod/queryRevokeList?limit=100&offset="+offset+"&fromCondition=%25257B%252522modAffirmDate%252522%3A%252522"+startTime+"%252522%2C%252522modAffirmDateEnd%252522%3A%252522"+endTime+"%252522%25257D");
        Request request = new Request.Builder().url(urlStr)
                .addHeader("Host","swapp.singlewindow.cn")
                .addHeader("Rdtime",c.getCookie())
                .addHeader("Cookie",cookie.getCookie())
                .addHeader("User-Agent","Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/113.0.0.0 Safari/537.36\",\"Accept-Encoding\": \"gzip, deflate")
                .get().build();
        String dd = null;
        try (Response response = client.newCall(request).execute()) {
            // 在这里，response.body().string() 会自动关闭 ResponseBody 的内部资源
            dd = response.body().string();
            // 处理你的 jsong 字符串...
        } catch (IOException e) {
            log.error("HTTP请求失败", e);
        }
        JSONObject ddMap = JSONObject.parseObject(dd);
        List rows =(List) ddMap.get("rows");
        int total = (int) ddMap.get("total");
        if(offset+100<total){
            data.put("offset",offset+100);
            data.put("offset",offset+500);
//            double m = Math.random();
//            double times = Math.floor(m * (70 - 10) + 10) * 1000;
//            SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
//            System.out.println("延时前 ：" + dateFormat.format(new Date()));
            common.waitRandom(240,400);
            List vv = (List) chacuo(data);
            rows.addAll(vv);
        }
        return rows;
    }


    public static String doPost(String httpUrl, String param, Map<String, String> header) {
        HttpURLConnection connection = null;
        InputStream is = null;
        OutputStream os = null;
        BufferedReader br = null;
        String result = null;
        try {
            URL url = new URL(httpUrl);
            // 经过远程url链接对象打开链接
            connection = (HttpURLConnection) url.openConnection();
            // 设置链接请求方式
            connection.setRequestMethod("POST");
            // 设置链接主机服务器超时时间：15000毫秒
            connection.setConnectTimeout(15000);
            // 设置读取主机服务器返回数据超时时间：600000毫秒
            connection.setReadTimeout(600000);
            // 默认值为：false，当向远程服务器传送数据/写数据时，须要设置为true
            connection.setDoOutput(true);
            // 默认值为：true，当前向远程服务读取数据时，设置为true，该参数无关紧要
            connection.setDoInput(true);
            // 设置传入参数的格式:请求参数应该是 name1=value1&name2=value2 的形式。
            connection.setRequestProperty("Content-Type", "application/json;charset=UTF-8");
            if (header!=null) {
                for (Map.Entry<String, String> entry : header.entrySet()) {
                    connection.setRequestProperty(entry.getKey(), entry.getValue());
                }
            }
            // 经过链接对象获取一个输出流
            os = connection.getOutputStream();
            // 经过输出流对象将参数写出去/传输出去,它是经过字节数组写出的
            os.write(param.getBytes());
            // 经过链接对象获取一个输入流，向远程读取
            if (connection.getResponseCode() == 200) {
                is = connection.getInputStream();
                // 对输入流对象进行包装:charset根据工做项目组的要求来设置
                br = new BufferedReader(new InputStreamReader(is, "UTF-8"));
                StringBuffer sbf = new StringBuffer();
                String temp = null;
                // 循环遍历一行一行读取数据
                while ((temp = br.readLine()) != null) {
                    sbf.append(temp);
                    sbf.append("\r\n");
                }
                result = sbf.toString();
            }
        } catch (MalformedURLException e) {
            e.printStackTrace();
        } catch (IOException e) {
            e.printStackTrace();
        } finally {
            // 关闭资源
            if (null != br) {
                try {
                    br.close();
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
            if (null != os) {
                try {
                    os.close();
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
            if (null != is) {
                try {
                    is.close();
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
            // 断开与远程地址url的链接
            connection.disconnect();
        }
        return result;
    }

    public static InputStream getInputStream(String str) {
        if (str != null && !"".equals(str.trim())) {
            try {
                ByteArrayInputStream inputStream = new ByteArrayInputStream(str.getBytes(StandardCharsets.UTF_8));
                return inputStream;
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return null;
    }

    /**
     *
     * @param httpUrl  请求的url
     * @param param  form表单的参数（key,value形式）
     * @return
     */
    public static String doPostForm(String httpUrl, Map param) {
        HttpURLConnection connection = null;
        InputStream is = null;
        OutputStream os = null;
        BufferedReader br = null;
        String result = null;
        try {
            URL url = new URL(httpUrl);
            // 经过远程url链接对象打开链接
            connection = (HttpURLConnection) url.openConnection();
            // 设置链接请求方式
            connection.setRequestMethod("POST");
            // 设置链接主机服务器超时时间：15000毫秒
            connection.setConnectTimeout(15000);
            // 设置读取主机服务器返回数据超时时间：60000毫秒
            connection.setReadTimeout(60000);

            // 默认值为：false，当向远程服务器传送数据/写数据时，须要设置为true
            connection.setDoOutput(true);
            // 默认值为：true，当前向远程服务读取数据时，设置为true，该参数无关紧要
            connection.setDoInput(true);
            // 设置传入参数的格式:请求参数应该是 name1=value1&name2=value2 的形式。
            connection.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");
            // 经过链接对象获取一个输出流
            os = connection.getOutputStream();
            // 经过输出流对象将参数写出去/传输出去,它是经过字节数组写出的(form表单形式的参数实质也是key,value值的拼接，相似于get请求参数的拼接)
            os.write(createLinkString(param).getBytes());
            // 经过链接对象获取一个输入流，向远程读取
            if (connection.getResponseCode() == 200) {
                is = connection.getInputStream();
                // 对输入流对象进行包装:charset根据工做项目组的要求来设置
                br = new BufferedReader(new InputStreamReader(is, "UTF-8"));
                StringBuffer sbf = new StringBuffer();
                String temp = null;
                // 循环遍历一行一行读取数据
                while ((temp = br.readLine()) != null) {
                    sbf.append(temp);
                    sbf.append("\r\n");
                }
                result = sbf.toString();
            }
        } catch (MalformedURLException e) {
            e.printStackTrace();
        } catch (IOException e) {
            e.printStackTrace();
        } finally {
            // 关闭资源
            if (null != br) {
                try {
                    br.close();
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
            if (null != os) {
                try {
                    os.close();
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
            if (null != is) {
                try {
                    is.close();
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
            // 断开与远程地址url的链接
            connection.disconnect();
        }
        return result;
    }


    /**
     * 把数组全部元素排序，并按照“参数=参数值”的模式用“&”字符拼接成字符串
     * @param params 须要排序并参与字符拼接的参数组
     * @return 拼接后字符串
     */
    public static String createLinkString(Map<String, String> params) {
        List<String> keys = new ArrayList<String>(params.keySet());
        Collections.sort(keys);

        StringBuilder prestr = new StringBuilder();
        for (int i = 0; i < keys.size(); i++) {
            String key = keys.get(i);
            String value = params.get(key);
            if (i == keys.size() - 1) {// 拼接时，不包括最后一个&字符
                prestr.append(key).append("=").append(value);
            } else {
                prestr.append(key).append("=").append(value).append("&");
            }
        }
        return prestr.toString();
    }

    public static List readExcel(MultipartFile file) {
        try {
            // 创建输入流，读取Excel
            InputStream is = file.getInputStream();
            // new FileInputStream(file.getAbsolutePath());
            // jxl提供的Workbook类
            Workbook wb = WorkbookFactory.create(is);
            // Excel的页签数量
            List<List> outerList=new ArrayList<List>();
            for (Sheet sheet : wb) {
                for (Row row : sheet) {
                    List innerList=new ArrayList();
                    int totalCells = row.getLastCellNum();
                    for(int c=0;c<=totalCells-1;c++){
                        Cell cell = row.getCell(c);
                        if(cell==null){
                            innerList.add("N");
                            continue;
                        }
                        innerList.add(cell);
                    }
                    outerList.add(innerList);
                }
            }
            return outerList;
        } catch (EncryptedDocumentException e) {
            e.printStackTrace();
        } catch (IOException e) {
            e.printStackTrace();
        }
        return null;
    }


    public static String ocr(String path,Integer type) throws IOException {
        Map canshu = new HashMap(){{
            put("type",type);
            put("url",path);
        }};
//        String charData = pyexe(Base64.getEncoder().encodeToString(JSONObject.toJSONString(canshu).getBytes("utf-8")),"c:\\pythonSdk\\pythonSdk.exe");
//        if(charData.length()<5){
//            return "";
//        }
//        charData = charData.substring(2,charData.length()-2);
//        charData = new String(Base64.getDecoder().decode(charData), "UTF-8");
        String charData = (String) pyexe(JSONObject.toJSONString(canshu));
        return charData;
    }
    public static Object ocrDistance(String pathOne,Integer type) throws IOException {
        Map canshu = new HashMap(){{
            put("type",type);
            put("url",pathOne);
        }};
//        String charData = pyexe(Base64.getEncoder().encodeToString(JSONObject.toJSONString(canshu).getBytes("utf-8")),"c:\\pythonSdk\\pythonSdk.exe");
//        if(oConvertUtils.isNotEmpty(charData)){
//            List cc = Arrays.asList(charData.split("\\*\\*\\*\\*\\*\\*\\*\\*\\*\\*\n"));
//            charData = (String) cc.get(cc.size()-1);
//            charData = charData.substring(2,charData.length()-2);
//            charData = new String(Base64.getDecoder().decode(charData), "UTF-8");
//            JSONArray data = JSONObject.parseArray(charData);
//            return data;
//        }
        JSONArray charData = (JSONArray) pyexe(JSONObject.toJSONString(canshu));
        return charData;
    }

    public static String base64ToFile(String base64string, String filePath) {
        String path = "C:\\";
        File file = new File(path);
        if (!file.exists()) {
            // 创建文件根目录
            file.mkdirs();
        }
        int index = base64string.indexOf("base64,")+7;
        String newImage = base64string.substring(index, base64string.length());//去除前缀
        //将去除前缀的图片文本转化为byte流
        BASE64Decoder decoder = new BASE64Decoder();
        try{
            // Base64解码
            byte[] b = decoder.decodeBuffer(newImage);
            for (int i = 0; i < b.length; ++i) {
                if (b[i] < 0) {// 调整异常数据
                    b[i] += 256;
                }
            }
            FileOutputStream  out = new FileOutputStream(filePath);
            out.write(b);
            out.flush();
            out.close();
            System.out.println("生成图片结束");
        } catch (Exception e) {

        }
        return filePath;
    }

    public static String base64Ocr(String base64,Integer type) throws IOException {
        String url = "";
        try{
            url = "C:\\"+UUID.randomUUID()+".png";
            String file = common.base64ToFile(base64,url);
            String d = common.ocr(file,type);
            return d;
        }finally {
            deleteFile(url);
        }
    }
    public static void deleteFile(String filePath) {
        if(oConvertUtils.isEmpty(filePath)){
            return;
        }
        File file = new File(filePath);
        if (file.exists()) { // 检查文件是否存在
            if (file.delete()) { // 尝试删除文件
                System.out.println("File deleted successfully.");
            } else {
                System.out.println("Failed to delete the file.");
            } 
        } else {
            System.out.println("File does not exist.");
        }
    }
    public static void deleteFile(List<String> list) {
        for (int i = 0; i < list.size(); i++) {
            if(oConvertUtils.isEmpty(list.get(i))){
                continue;
            }
            File file = new File(list.get(i));
            if (file.exists()) { // 检查文件是否存在
                if (file.delete()) { // 尝试删除文件
                    System.out.println("File deleted successfully.");
                } else {
                    System.out.println("Failed to delete the file.");
                }
            } else {
                System.out.println("File does not exist.");
            }
        }
    }
    public static final List<String> imageExtensions = Arrays.asList(
            ".jpg", ".jpeg", ".png", ".gif", ".bmp", ".tiff", ".tif", ".svg", ".webp", ".ico"
    );
    // 获取文件扩展名的方法
    public static String getFileExtension(File file) {
        String fileName = file.getName();
        int dotIndex = fileName.lastIndexOf('.');

        // 如果文件名中包含 '.' 并且 '.' 不是第一个字符
        if (dotIndex > 0 && dotIndex < fileName.length() - 1) {
            return fileName.substring(dotIndex).toLowerCase(); // 返回扩展名（包括 .）
        }

        // 如果文件没有扩展名
        return null;
    }
    // 重新命名文件将拓展名改为小写
    public static String getFileNewName(String fileName) {
        int dotIndex = fileName.lastIndexOf('.');
        // 如果文件名中包含 '.' 并且 '.' 不是第一个字符
        if (dotIndex > 0 && dotIndex < fileName.length() - 1) {
            String f = fileName.substring(dotIndex);
            return fileName.replaceAll(f,"")+f.toLowerCase(); // 返回扩展名（包括 .）
        }

        // 如果文件没有扩展名
        return null;
    }
    // 重新命名文件将拓展名改为小写
    public static String getFileType(String fileName) {
        int dotIndex = fileName.lastIndexOf('.');
        // 如果文件名中包含 '.' 并且 '.' 不是第一个字符
        if (dotIndex > 0 && dotIndex < fileName.length() - 1) {
            String f = fileName.substring(dotIndex);
            return f.toLowerCase();
        }
        // 如果文件没有扩展名
        return null;
    }
    // 重新命名文件将拓展名改为小写
    public static String getFileNewNameUUid(String fileName) {
        int dotIndex = fileName.lastIndexOf('.');
        // 如果文件名中包含 '.' 并且 '.' 不是第一个字符
        if (dotIndex > 0 && dotIndex < fileName.length() - 1) {
            String f = fileName.substring(dotIndex);
            return fileName.replaceAll(f,"")+UUID.randomUUID()+f.toLowerCase(); // 返回扩展名（包括 .）
        }

        // 如果文件没有扩展名
        return null;
    }
    public static Map loadPythonFile(String file,int distance,int total,String type) throws IOException {
        String u = serverUrl;
        File f = new File(file);
        String fileType = "";
        int dotIndex = file.lastIndexOf(".");
        if(dotIndex == -1){
            return null;
        }
        //获取文件扩展名
        fileType = file.substring(dotIndex+1);
        if (StringUtils.equals(fileType,"doc") ||StringUtils.equals(fileType,"docx") || StringUtils.equals(fileType,"wps") || StringUtils.equals(fileType,"rtf")) {
            u += "getWord";
        }else if (StringUtils.equals(fileType,"xlsx")||StringUtils.equals(fileType,"xls")) {
            u += "getExcel";
        }else if (StringUtils.equals(fileType,"pdf")) {
            u += "getPdf";
        }else if (StringUtils.equals(fileType,"txt")&&file.contains("ceshi")) {
            String contents = FileUtils.readFileToString(new File(file), "UTF-8");
            Map gg = new HashMap();
            gg.put("ceshi",JSONArray.parseArray(contents));
            return gg;
        }else if (imageExtensions.contains(getFileExtension(f)) && file.contains("needocr")||type.equals("12")) {
            u += "getImage";
        }else{
            return null;
        }
        URL url = new URL(u);
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();

        connection.setRequestMethod("POST");
        connection.setDoOutput(true);

        System.out.println(f.getName());
        // 设置请求头
        String lineEnding = "\r\n";
        String boundary = Long.toHexString(System.currentTimeMillis());
        connection.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + boundary);
//        connection.setRequestProperty("Content-Disposition", "attachment; filename=\"" + new File(file).getName() + "\"");
        // 构建请求体
        try (
                OutputStream output = connection.getOutputStream();
                PrintWriter writer = new PrintWriter(new OutputStreamWriter(output, "UTF-8"), true);
                FileInputStream fileInput = new FileInputStream(file)
        ) {
            // 写入文件部分
            writer.println("--" + boundary);
            writer.println("Content-Disposition: form-data; name=\"file\"; filename=\"" + f.getName() + "\"");
            writer.println("Content-Type: application/octet-stream");
            writer.println();
            byte[] buffer = new byte[4096];
            int bytesRead;
            while ((bytesRead = fileInput.read(buffer)) != -1) {
                output.write(buffer, 0, bytesRead);
            }
            output.flush();
            writer.println();
            // 写入其他参数部分
            writer.println("--" + boundary);
            writer.println("Content-Disposition: form-data; name=\"distance\"");
            writer.println();
            writer.println(distance);
            writer.println("--" + boundary);
            writer.println("Content-Disposition: form-data; name=\"total\"");
            writer.println();
            writer.println(total);
            writer.println("--" + boundary + "--");
        }

        int responseCode = connection.getResponseCode();
        System.out.println(responseCode);
        if (responseCode==200){
            // 读取响应数据
            try (InputStream inputStream = connection.getInputStream();
                 BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream))) {
                StringBuilder response = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    response.append(line);
                }
                JSONObject result = JSONObject.parseObject(response.toString());
                if((int)result.get("errorCode") == 200){
                    return (Map) ((Map)result.get("result")).get("data");
                }
            }
        }
        connection.disconnect();
        return null;
    }
    public static Object base64OcrDistance(JSONObject data,Integer type) throws IOException {
        String url = "";
        try{
            url = "C:\\"+UUID.randomUUID()+".png";
            String file = common.base64ToFile(data.get("base64")+"",url);
            Object d = common.ocrDistance(file,type);
            return d;
        }catch (Exception e){
            System.out.println(e.getMessage());
        }finally {
            deleteFile(url);
        }
        return "";
    }

    public static byte[] readInputStream(InputStream inputStream) throws IOException {
        byte[] buffer = new byte[4096]; // 增大缓冲
        int len;
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        while ((len = inputStream.read(buffer)) != -1) {
            bos.write(buffer, 0, len);
        }
        return bos.toByteArray();
    }

    // 南通港
    public static List nantong(JSONObject object) throws IOException {
        // 创建OkHttpClient对象
        QueryWrapper<SysCookie> queryWrapper = new QueryWrapper<SysCookie>();
        queryWrapper.eq("type",object.get("type"));
        ServiceImpl impl = (ServiceImpl) SpringContextUtils.getBean("sysCookieServiceImpl");
        SysCookie sysCookie =(SysCookie) impl.getOne(queryWrapper);
        String cookie = sysCookie.getCookie();
        OkHttpClient client = creteOkHttp();
        URL urlStr = new URL("http://bandan.nttonghaiport.com:7074/webresources/tech/PublicInquiry/vwebportcntrquery");

        JSONObject jsonObject = new JSONObject();
        jsonObject.put("query",new HashMap(){{put("unitNo",object.get("main_no")+"");}});
        jsonObject.put("page",1);
        jsonObject.put("rows",500);
        jsonObject.put("q","");
        jsonObject.put("sort","outCyTim");
        jsonObject.put("order","asc");
        jsonObject.put("doQueryMethod","_thisst.doQuery()");
        List adQueryLs = new ArrayList();
        adQueryLs.add(new HashMap(){{
            put("rel","=");
            put("value",object.get("main_no")+"");
            put("key","billNo");
            put("conn","or");
        }});
        adQueryLs.add(new HashMap(){{
            put("rel","=");
            put("value",object.get("main_no")+"");
            put("key","cntr");
            put("conn","and");
        }});
        jsonObject.put("adQueryLs",adQueryLs);
        jsonObject.put("selRow",null);
        MediaType mediaType = MediaType.parse("application/json");
        RequestBody requestBody = RequestBody.create(mediaType,jsonObject.toString());
        Request request = new Request.Builder().url(urlStr).
                addHeader("Cookie", cookie)
                .addHeader("User-Agent","Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/113.0.0.0 Safari/537.36\",\"Accept-Encoding\": \"gzip, deflate")
                .post(requestBody).build();
        String jsong = null;
        try (Response response = client.newCall(request).execute()) {
            // 在这里，response.body().string() 会自动关闭 ResponseBody 的内部资源
            jsong = response.body().string();
            // 处理你的 jsong 字符串...
        } catch (IOException e) {
            log.error("HTTP请求失败", e);
        }
        JSONObject dd = JSONObject.parseObject(jsong);
        List data = (List) dd.get("rows");
        List list = new ArrayList();
        for (int i = 0; i < data.size(); i++) {
            Map cc = (Map) data.get(i);
            if(object.get("all")!=null){
                if("重箱装船出场".equals(cc.get("outCyStat"))){
                    list.add(cc);;
                }
            }else{
                if("重箱提箱出闸".equals(cc.get("outCyStat"))){
                    list.add(new HashMap(){{
                        put("cntr_no",cc.get("cntr"));
                        put("actual_arrival_time",cc.get("inCyTim"));
                        put("give_up_date","");
                        put("pick_up_date",cc.get("outCyTim"));
                        put("term","通海码头");
                    }});;
                }
            }
        }
        return list;
    }

    // 蛇口港
    public static List shekou(JSONObject object) throws IOException {
        // 创建OkHttpClient对象
        OkHttpClient client = creteOkHttp();
        String main_no = (String) object.get("main_no");
        main_no = main_no.replace("EGLV","");
        URL urlStr = new URL("https://eportapicct.scctcn.com/api/ExportCargoInfo?System=CCT&FullName=&BookingNo="+main_no+"&PageIndex=1&PageSize=2000&SortBy=&IsDescending=false");
        Request request = new Request.Builder().url(urlStr)
                .addHeader("User-Agent","Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/113.0.0.0 Safari/537.36\",\"Accept-Encoding\": \"gzip, deflate")
                .get().build();
        String jsong = null;
        try (Response response = client.newCall(request).execute()) {
            // 在这里，response.body().string() 会自动关闭 ResponseBody 的内部资源
            jsong = response.body().string();
            // 处理你的 jsong 字符串...
        } catch (IOException e) {
            log.error("HTTP请求失败", e);
        }
        JSONObject dd = JSONObject.parseObject(jsong);
        List data = (List) dd.get("InnerList");
        if(data.size()==0){
            urlStr = new URL("https://eportapisct.scctcn.com/api/ExportCargoInfo?System=SCT&FullName=&BookingNo="+main_no+"&PageIndex=1&PageSize=2000&SortBy=&IsDescending=false");
            request = new Request.Builder().url(urlStr)
                    .addHeader("User-Agent","Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/113.0.0.0 Safari/537.36\",\"Accept-Encoding\": \"gzip, deflate")
                    .get().build();
            try (Response response = client.newCall(request).execute()) {
                // 在这里，response.body().string() 会自动关闭 ResponseBody 的内部资源
                jsong = response.body().string();
                // 处理你的 jsong 字符串...
            } catch (IOException e) {
                log.error("HTTP请求失败", e);
            }
            dd = JSONObject.parseObject(jsong);
            data = (List) dd.get("InnerList");
        }
        return data;
    }

    /**
     * 时间戳转换成日期格式字符串
     * @param mills 精确到秒的字符串
     * @param format
     * @return
     */
    public static String timeStamp2Date(String mills,String format) {
        if(mills == null || mills.isEmpty() || mills.equals("null")){
            return "";
        }
        if(format == null || format.isEmpty()){
            format = "yyyy-MM-dd HH:mm:ss";
        }
        SimpleDateFormat sdf = new SimpleDateFormat(format);
        return sdf.format(new Date(Long.valueOf(mills)));
    }

    // 太仓港
    public static List taicang(JSONObject object) throws IOException {
        // 创建OkHttpClient对象
        OkHttpClient client = creteOkHttp();
        URL urlStr = new URL("http://www.3tcport.com/Home/GetContInfo?boxnum=&billNo="+object.get("main_no")+"&pageIndex=0");
        MediaType mediaType = MediaType.parse("application/json");
        JSONObject jsonObject = new JSONObject();

        RequestBody requestBody = RequestBody.create(mediaType,jsonObject.toString());
        Request request = new Request.Builder().url(urlStr)
                .addHeader("User-Agent","Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36")
                .post(requestBody).build();
        String jsong = null;
        try (Response response = client.newCall(request).execute()) {
            // 在这里，response.body().string() 会自动关闭 ResponseBody 的内部资源
            jsong = response.body().string();
            // 处理你的 jsong 字符串...
        } catch (IOException e) {
            log.error("HTTP请求失败", e);
        }
        if("null".equals(jsong)||"".equals(jsong)){
            return new ArrayList();
        }
        JSONObject dd = JSONObject.parseObject(jsong);
        if("null".equals(JSONObject.toJSONString(dd))){
            return new ArrayList();
        }
        List data = (List) dd.get("data");
        List list = new ArrayList();
        for (int i = 0; i < data.size(); i++) {
            Map cc = (Map) data.get(i);
            list.add(cc);
        }
        return list;
    }

    // 太仓港船信息
    public static List taicangBoat(JSONObject object) throws IOException {
        // 创建OkHttpClient对象
        OkHttpClient client = creteOkHttp();
        String main_no = (object.get("main_no")+"").replace(" ","%20");
        URL urlStr = new URL("http://www.3tcport.com/Home/GetShipInfo?shipname="+main_no+"&pageIndex=0");
        MediaType mediaType = MediaType.parse("application/json");
        JSONObject jsonObject = new JSONObject();

        RequestBody requestBody = RequestBody.create(mediaType,jsonObject.toString());
        Request request = new Request.Builder().url(urlStr)
                .addHeader("User-Agent","Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36")
                .post(requestBody).build();
        String jsong = null;
        try (Response response = client.newCall(request).execute()) {
            // 在这里，response.body().string() 会自动关闭 ResponseBody 的内部资源
            jsong = response.body().string();
            // 处理你的 jsong 字符串...
        } catch (IOException e) {
            log.error("HTTP请求失败", e);
        }

        JSONObject dd = JSONObject.parseObject(jsong);
        if("null".equals(JSONObject.toJSONString(dd))){
            return new ArrayList();
        }
        List data = (List) dd.get("data");
        List list = new ArrayList();
        for (int i = 0; i < data.size(); i++) {
            Map cc = (Map) data.get(i);
            list.add(cc);
        }
        return list;
    }

    // 青岛港
    public static List qingdao(JSONObject object) throws IOException {
        // 创建OkHttpClient对象
        QueryWrapper<SysCookie> queryWrapper = new QueryWrapper<SysCookie>();
        queryWrapper.eq("type",object.get("type"));
        ServiceImpl impl = (ServiceImpl) SpringContextUtils.getBean("sysCookieServiceImpl");
        SysCookie sysCookie =(SysCookie) impl.getOne(queryWrapper);
        String cookie = sysCookie.getCookie();
        OkHttpClient client = creteOkHttp();
        URL urlStr = new URL("https://api.qingdao-port.net/oceantally/logistics/wmdp/queryWmdp.do?pageNum=1&pageSize=10&searchMap%5BFS%5D=ZTDH&searchMap%5BDH%5D="+object.get("main_no")+"&searchMap%5BJCK%5D=&searchMap%5Btype%5D=common");
        Request request = new Request.Builder().url(urlStr).
                addHeader("Cookie", cookie)
                .addHeader("User-Agent","Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/113.0.0.0 Safari/537.36\",\"Accept-Encoding\": \"gzip, deflate")
                .get().build();
        String jsong = null;
        try (Response response = client.newCall(request).execute()) {
            // 在这里，response.body().string() 会自动关闭 ResponseBody 的内部资源
            jsong = response.body().string();
            // 处理你的 jsong 字符串...
        } catch (IOException e) {
            log.error("HTTP请求失败", e);
        }
        JSONObject dd = JSONObject.parseObject(jsong);
        List datalist = new ArrayList();
        if("查询成功".equals(dd.get("msg"))){
            List list = (List) dd.get("res");
            Map jj = (Map) list.get(0);
            list = (List) jj.get("data");
            for (int i = 0; i < list.size(); i++) {
                Map cc = (Map) list.get(i);
                datalist.add(new HashMap(){{
                    put("cntr_no",cc.get("XH"));
                    put("actual_arrival_time",cc.get("SJRGSJ"));
                    put("give_up_date","");
                    put("pick_up_date",cc.get("SJCGSJ"));
                    put("term",cc.get("MTMC"));
                }});
            }
        }
        return datalist;
    }

//    // 连云港港
//    public static List lianyungang(JSONObject object) throws IOException {
//        // 创建OkHttpClient对象
//        QueryWrapper<SysCookie> queryWrapper = new QueryWrapper<SysCookie>();
//        queryWrapper.eq("type",object.get("type"));
//        ServiceImpl impl = (ServiceImpl) SpringContextUtils.getBean("sysCookieServiceImpl");
//        SysCookie sysCookie =(SysCookie) impl.getOne(queryWrapper);
//        String cookie = sysCookie.getCookie();
//        URL urlStr = new URL("http://www.lygedi.com/msen/QueryBlno.t");
//        FormBody.Builder formBody = new FormBody.Builder();//创建表单请求体
//        formBody.add("service","direct");
//        formBody.add("service","1");
//        formBody.add("service","$Form");
//        formBody.add("sp","S0");
//        formBody.add("Form0","$Hidden,$Submit");
//        formBody.add("$Hidden",object.get("main_no")+"");
//        formBody.add("querblno",object.get("main_no")+"");
//        formBody.add("$Submit","查询");
//        Request request = new Request.Builder().url(urlStr).
//                addHeader("Cookie", cookie)
//                .addHeader("User-Agent","Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/113.0.0.0 Safari/537.36\",\"Accept-Encoding\": \"gzip, deflate")
//                .post(formBody.build()).build();
//        Response response = null;
//        response = client.newCall(request).execute();
//        String jsong = response.body().string();
//        Document document = Jsoup.parse(jsong);
//        // 基础资料
//        Element blnoall = document.getElementById("blnoall");
//        String blnoallStr = blnoall.text();
//        Map blnoallMap = new HashMap();
//        if(blnoallStr!=null){
//            List blnoallArray = JSONObject.parseArray(blnoallStr);
//            blnoallMap = (Map) blnoallArray.get(0);
//        }
//        //到港时间
//        Element dgtime = document.getElementById("dgtime");
//        String actual_arrival_time = dgtime.text().replace("/","-");
//
//        //箱号
//        Element container = document.getElementById("tally");
//        String jsonContainers = container.text();
//        List list = new ArrayList();
//        if(jsonContainers!=null){
//            List containers = JSONObject.parseArray(jsonContainers);
//            for (int i = 0; i < containers.size(); i++) {
//                Map dd = (Map) containers.get(i);
//                if((dd.get("imo")).equals(blnoallMap.get("imo"))&&(dd.get("voyage")).equals(blnoallMap.get("voyage"))&&dd.get("ctnno")!=null&&dd.get("ctnno")!="null"){
//                    list.add(new HashMap(){{
//                        put("cntr_no",dd.get("ctnno"));
//                        put("actual_arrival_time",actual_arrival_time);
//                        put("actual_type","");
//                        put("pick_up_date","");
//                        put("term","");
//                    }});
//                }
//            }
//        }
//        return list;
//    }


    // 连云港港
    public static List lianyungang(JSONObject object) throws IOException {
        // 创建OkHttpClient对象
        OkHttpClient client = creteOkHttp();
        QueryWrapper<SysCookie> queryWrapper = new QueryWrapper<SysCookie>();
        queryWrapper.eq("type",object.get("type"));
        ServiceImpl impl = (ServiceImpl) SpringContextUtils.getBean("sysCookieServiceImpl");
        SysCookie sysCookie =(SysCookie) impl.getOne(queryWrapper);
        String cookie = sysCookie.getCookie();
        URL urlStr = new URL("http://www.lygedi.com/msen/QueryBlno.t");
        FormBody.Builder  formBody = new FormBody.Builder();//创建表单请求体
        formBody.add("service","direct");
        formBody.add("service","1");
        formBody.add("service","$Form");
        formBody.add("sp","S0");
        formBody.add("Form0","$Hidden,$Submit");
        formBody.add("$Hidden",object.get("main_no")+"");
        formBody.add("querblno",object.get("main_no")+"");
        formBody.add("$Submit","查询");
        Request request = new Request.Builder().url(urlStr).
                addHeader("Cookie", cookie)
                .addHeader("User-Agent","Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/113.0.0.0 Safari/537.36\",\"Accept-Encoding\": \"gzip, deflate")
                .post(formBody.build()).build();
        String jsong = null;
        try (Response response = client.newCall(request).execute()) {
            // 在这里，response.body().string() 会自动关闭 ResponseBody 的内部资源
            jsong = response.body().string();
            // 处理你的 jsong 字符串...
        } catch (IOException e) {
            log.error("HTTP请求失败", e);
        }
        Document document = Jsoup.parse(jsong);
        //到港时间
        Element dgtime = document.getElementById("dgtime");
        String actual_arrival_time = dgtime.text().replace("/","-");

        urlStr = new URL("http://www.lygedi.com/IOInfo_List.html");
        formBody = new FormBody.Builder();//创建表单请求体
        formBody.add("service","direct");
        formBody.add("service","0");
        formBody.add("service","$Form");
        formBody.add("sp","S1");
        formBody.add("Form1","$TextField,$TextField$0,propertySelection,imageSubmit1,$ListEdit");
        formBody.add("$TextField",object.get("main_no")+"");
        formBody.add("propertySelection","2");
        formBody.add("imageSubmit1.x","19");
        formBody.add("imageSubmit1.y","11");
        formBody.add("$TextField$0","");
        request = new Request.Builder().url(urlStr)
                .addHeader("User-Agent","Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/113.0.0.0 Safari/537.36\",\"Accept-Encoding\": \"gzip, deflate")
                .post(formBody.build()).build();
        try (Response response = client.newCall(request).execute()) {
            // 在这里，response.body().string() 会自动关闭 ResponseBody 的内部资源
            jsong = response.body().string();
            // 处理你的 jsong 字符串...
        } catch (IOException e) {
            log.error("HTTP请求失败", e);
        }
        document = Jsoup.parse(jsong);
        Elements trs = document.getElementsByClass("row2");
        Elements trs1 = document.getElementsByClass("row1");
        List list = new ArrayList();
        Map dc = new HashMap();
        for (int i = 0; i < trs.size(); i++) {
            List c = Arrays.asList(trs.get(i).text().split(" "));
            if(dc.get(c.get(0))!=null){
                Map newData = (Map) dc.get(c.get(0));
                if("E".equals(c.get(5))){
                    newData.put("give_up_date",(c.get(9)+"").replace("&nbsp"," "));
                }else{
                    newData.put("pick_up_date",(c.get(9)+"").replace("&nbsp"," "));
                }
                dc.put(c.get(0),newData);
            }else{
                Map newData = new HashMap(){{
                    put("cntr_no",c.get(0));
                    put("give_up_date","");
                    put("term",c.get(7));
                    put("pick_up_date","");
                    put("actual_arrival_time",actual_arrival_time);
                }};
                if("E".equals(c.get(5))){
                    newData.put("give_up_date",(c.get(9)+"").replace("&nbsp"," "));
                }else{
                    newData.put("pick_up_date",(c.get(9)+"").replace("&nbsp"," "));
                }
                dc.put(c.get(0),newData);
            }
        }
        for (int i = 0; i < trs1.size(); i++) {
            List c = Arrays.asList(trs1.get(i).text().split(" "));
            if(dc.get(c.get(0))!=null){
                Map newData = (Map) dc.get(c.get(0));
                if("E".equals(c.get(5))){
                    newData.put("give_up_date",(c.get(9)+"").replace("&nbsp"," "));
                }else{
                    newData.put("pick_up_date",(c.get(9)+"").replace("&nbsp"," "));
                }
                dc.put(c.get(0),newData);
            }else{
                Map newData = new HashMap(){{
                    put("cntr_no",c.get(0));
                    put("give_up_date","");
                    put("term",c.get(7));
                    put("pick_up_date","");
                    put("actual_arrival_time",actual_arrival_time);
                }};
                if("E".equals(c.get(5))){
                    newData.put("give_up_date",(c.get(9)+"").replace("&nbsp"," "));
                }else{
                    newData.put("pick_up_date",(c.get(9)+"").replace("&nbsp"," "));
                }
                dc.put(c.get(0),newData);
            }
        }
        dc.forEach((key,value)->{
            list.add(value);
        });
        return list;
    }

    public static String pyexe(String data,String exePath){
        BufferedReader br = null;
        BufferedReader brError;
        String line = null;
        StringBuilder sb = new StringBuilder();
        try {
            /**
             * String cmd = "D:\\Xftp6\\Xftp.exe";
             * 方式一：使用Runtime.getRuntime().exec()；
             * 执行exe cmd可以为字符串(exe存放路径)也可为数组,
             * 调用exe时需要传入参数时，可以传数组调用(参数有顺序要求)
             * String[] cmd ={"exe绝对路径", "param1", "param2", "param3"};
             * Runtime.getRuntime().exec(cmd);
             */
            //方式二：
            Process p = new ProcessBuilder(exePath,data).start();
            br = new BufferedReader(new InputStreamReader(p.getInputStream()));
            while ((line = br.readLine()) != null) {
                sb.append(line + "\n");
            }
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (br != null) {
                try {
                    br.close();
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }
        return sb.toString();
    }

    public static Object pyexe(String data){
        String d = doPost(serverUrl+"ocr",data,null);
        Map r = JSONObject.parseObject(d);
        return ((Map) r.get("result")).get("data");
    }

    public static List  shanghaiDetail(OkHttpClient client,String cookie,String token,Map data) throws IOException {
        String cntid = data.get("CNTR_TID")+"";
        String TER_SID = data.get("TER_SID")+"";
        String VOY_EXP_SKEY = data.get("VOY_EXP_SKEY")+"";
        String SOURCE_VERSION = data.get("SOURCE_VERSION")+"";
        URL urlStr = new URL("https://www.hb56.com/PublicQuery/ConGoodsDetail.aspx?cntid="+cntid+"&terid="+TER_SID+"&iid="+TER_SID+"&eid="+VOY_EXP_SKEY+"&sv="+SOURCE_VERSION+qr_+"&tk="+token);
        Request request = new Request.Builder().url(urlStr).
                addHeader("Cookie", cookie)
                .addHeader("Host"," www.hb56.com")
                .addHeader("Referer"," https://www.hb56.com/PublicQuery/NewConGoods.aspx")
                .addHeader("User-Agent"," Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/113.0.0.0 Safari/537.36")
                .get().build();
        String jsong = null;
        try (Response response = client.newCall(request).execute()) {
            // 在这里，response.body().string() 会自动关闭 ResponseBody 的内部资源
            jsong = response.body().string();
            // 处理你的 jsong 字符串...
        } catch (IOException e) {
            log.error("HTTP请求失败", e);
        }
        if("荣威".equals(data.get("useTo"))||"箱运".equals(data.get("useTo"))){
            //获取字体编号
            String word = jsong.substring(jsong.indexOf("var fonturl = "),jsong.indexOf("var css"));
            word = word.substring(word.indexOf("= "),word.indexOf("';"));
            word = word.replace("= '","");

            //根据编号获取字体文件
            urlStr = new URL("https://www.hb56.com/fonts/"+word+".woff?v=0.0.1");
            System.out.println("https://www.hb56.com/fonts/"+word+".woff?v=0.0.1");
            request = new Request.Builder().url(urlStr).
                    addHeader("Cookie", cookie)
                    .addHeader("Host"," www.hb56.com")
                    .addHeader("Referer"," https://www.hb56.com/PublicQuery/NewSchdule.aspx")
                    .addHeader("User-Agent"," Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/113.0.0.0 Safari/537.36")
                    .get().build();
            Response response = client.newCall(request).execute();
            ResponseBody body = response.body();
            InputStream is = body.byteStream();
            byte[] getData = readInputStream(is);
            String woff = "C:\\"+UUID.randomUUID()+".woff";
            File newFile = new File(woff);  //空的目标文件
            FileOutputStream os = new FileOutputStream(newFile);
            os.write(getData);
            if (os != null) {
                os.close();
            }
            if (is != null) {
                is.close();
            }
            response.close();

            //调用脚本获取字体转义
            Map canshu = new HashMap(){{
                put("type",1);
                put("url",woff);
            }};
//            String charData = pyexe(Base64.getEncoder().encodeToString(JSONObject.toJSONString(canshu).getBytes("utf-8")),"c:\\pythonSdk\\pythonSdk.exe");
//            if(charData.length()<5){
//                return new ArrayList();
//            }
//            charData = charData.substring(2,charData.length()-2);
//            charData = new String(Base64.getDecoder().decode(charData), "UTF-8");
            JSONObject wordMap = (JSONObject) pyexe(JSONObject.toJSONString(canshu));
            deleteFile(woff);
//            JSONObject wordMap = JSONObject.parseObject(charData);
            final String[] dataFInal = {jsong};
            wordMap.forEach((key,value)->{
                key = key.replace("uni","");
                dataFInal[0] = dataFInal[0].replace("&#x"+key+";", (CharSequence) value);
            });
            jsong = dataFInal[0];
            Document doc = Jsoup.parse(jsong);
            String strData = jsong.substring(jsong.indexOf("var GoodsJson"),jsong.indexOf("$('#tt')"));
            strData = strData.substring(strData.indexOf("\"rows\":"),strData.indexOf("}');"));
            strData = strData.replace("\"rows\":","");
            List<Map> rows = (List) JSONObject.parseArray(strData);
            Element tbody = doc.getElementById("tb_p1").select("tbody").get(0);
            Elements trs = tbody.select("tr");
            String[] main = null;
            if("荣威".equals(data.get("useTo"))){
                main = new String[5];
                for (int i = 0; i < trs.size(); i++) {
                    if(i==0){
                        Element tr = trs.get(i);
                        Elements tds = tr.select("td");
                        main[0] = tds.get(0).text();
                        main[1] = tds.get(1).text();
                    }else if(i==2 || i==3){
                        Element tr = trs.get(i);
                        Elements tds = tr.select("td");
                        main[i] = tds.get(1).text();
                    }else if(i==4){
                        Element tr = trs.get(i);
                        Elements tds = tr.select("td");
                        main[4] = tds.get(0).text();
                    }
                }
                for (int i = 0; i < rows.size(); i++) {
                    ((Map)rows.get(i)).put("main",main);
                }
            }else if ("箱运".equals(data.get("useTo"))){
                Map mainMap = new HashMap<>();
                for (int i = 0; i < trs.size(); i++) {
                    if(i==0){
                        Element tr = trs.get(i);
                        Elements tds = tr.select("td");
                        mainMap.put("container_no",tds.get(0).text());// 箱号
                        mainMap.put("tare_weight",tds.get(2).text());// 箱皮重
                    }else if(i==1){
                        Element tr = trs.get(i);
                        Elements tds = tr.select("td");
                        mainMap.put("box_type",tds.get(0).text());// 箱型
                    }else if(i==2){
                        Element tr = trs.get(i);
                        Elements tds = tr.select("td");
                        mainMap.put("discharging_port",tds.get(1).text());// 卸货港
                    }else if(i==3){
                        Element tr = trs.get(i);
                        Elements tds = tr.select("td");
                        mainMap.put("vgm",tds.get(2).text());// VGM 船公司
                    }else if(i==4){
                        Element tr = trs.get(i);
                        Elements tds = tr.select("td");
                        mainMap.put("seal_no",tds.get(0).text());// 铅封号
                        mainMap.put("vgm_time",tds.get(2).text());// VGM报文接收
                    }
                }
//                rows = rows.stream().filter(s->"E".equals(s.get("VOY_IEFG"))).collect(Collectors.toList());
                for (int i = 0; i < rows.size(); i++) {
                    ((Map)rows.get(i)).put("main",mainMap);
                }
            }

            return rows;
        }else{
            jsong = jsong.substring(jsong.indexOf("var Planjson"),jsong.indexOf("var GoodsJson"));
            jsong = jsong.substring(jsong.indexOf("\"rows\":"),jsong.indexOf("}');"));
            jsong = jsong.replace("\"rows\":","");
        }

        return JSONObject.parseArray(jsong);
    }

    public static List shanghaiBotDetail(Map data) throws IOException {
        QueryWrapper<SysCookie> queryWrapper = new QueryWrapper<SysCookie>();
        queryWrapper.eq("type","4");
        ServiceImpl impl = (ServiceImpl) SpringContextUtils.getBean("sysCookieServiceImpl");
        SysCookie sysCookie =(SysCookie) impl.getOne(queryWrapper);
        String cookie = sysCookie.getCookie();
        OkHttpClient client = creteOkHttp();
        //获取字体编号
        URL urlStr = new URL("https://www.hb56.com/PublicQuery/ConGoodSearch.ashx");
        FormBody.Builder formBody = new FormBody.Builder();//创建表单请求体
        formBody.add("key",data.get("VOY_EXP_PKID")+"");
        formBody.add("TER_SID",data.get("TER_SID")+"");
        formBody.add("method","4");
        Request request = new Request.Builder().url(urlStr).
                addHeader("Cookie", cookie)
                .addHeader("Host"," www.hb56.com")
                .addHeader("Content-Type","text/html; charset=utf-8")
                .addHeader("User-Agent"," Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/113.0.0.0 Safari/537.36")
                .post(formBody.build()).build();
        String jsong = null;
        try (Response response = client.newCall(request).execute()) {
            // 在这里，response.body().string() 会自动关闭 ResponseBody 的内部资源
            jsong = response.body().string();
            // 处理你的 jsong 字符串...
        } catch (IOException e) {
            log.error("HTTP请求失败", e);
        }
        JSONObject dd = JSONObject.parseObject(jsong);
        return (List) dd.get("rows");
    }
    // 出口车队
    public static List bestwaycorpList(Map data) throws IOException {
        QueryWrapper<SysCookie> queryWrapper = new QueryWrapper<SysCookie>();
        queryWrapper.eq("type","14");
        ServiceImpl impl = (ServiceImpl) SpringContextUtils.getBean("sysCookieServiceImpl");
        SysCookie sysCookie =(SysCookie) impl.getOne(queryWrapper);
        String cookie = sysCookie.getCookie();
        OkHttpClient client = creteOkHttp();
        //获取字体编号
        URL urlStr = new URL("https://hsrm.bestwaycorp.com/api/hsrm-docshipping-external/v1/misexport/querySrmCDZGDetl");
        Map formBody = new HashMap();//创建表单请求体
        formBody.put("userId","LD2071");
        formBody.put("zgbegdate",data.get("start_time")+"");
        formBody.put("zgenddate",data.get("end_time")+"");
        formBody.put("unite_inv_no",null);
        formBody.put("tsn",null);
        formBody.put("datetype","z");
        formBody.put("zgStatus","全部");
        formBody.put("bgStatus","全部");
        formBody.put("isPrint","全部");
        formBody.put("private","D");
        RequestBody bo = RequestBody.create(JSON.toJSONString(formBody), application);
        Request request = new Request.Builder().url(urlStr)
                .addHeader("Content-Type", "application/json")
                .addHeader("Host", "hsrm.bestwaycorp.com")
                .addHeader("accept", "*/*")
                .addHeader("authorization", cookie)
                .addHeader("user-agent","Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36")
                .post(bo).build();
        String jsong = null;
        try (Response response = client.newCall(request).execute()) {
            // 在这里，response.body().string() 会自动关闭 ResponseBody 的内部资源
            jsong = response.body().string();
            // 处理你的 jsong 字符串...
        } catch (IOException e) {
            log.error("HTTP请求失败", e);
        }
        JSONObject dd = JSONObject.parseObject(jsong);
        return (List) dd.get("resContent");
    }

    // 出口车队
    public static List bestwaycorpfaList(Map data) throws IOException {
        QueryWrapper<SysCookie> queryWrapper = new QueryWrapper<SysCookie>();
        queryWrapper.eq("type","14");
        ServiceImpl impl = (ServiceImpl) SpringContextUtils.getBean("sysCookieServiceImpl");
        SysCookie sysCookie =(SysCookie) impl.getOne(queryWrapper);
        String cookie = sysCookie.getCookie();
        OkHttpClient client = creteOkHttp();
        //获取字体编号queryBoatagentlist
        URL urlStr = new URL("https://hsrm.bestwaycorp.com/api/hsrm-docshipping-external/v1/misexport/queryBoatagentboxlist");
        Map formBody = new HashMap();//创建表单请求体
        formBody.put("loginName","LD2071");
        formBody.put("zgbegdate",data.get("start_time")+"");
        formBody.put("zgenddate",data.get("end_time")+"");
        formBody.put("unite_inv_no",null);
        formBody.put("tsn",null);
        formBody.put("zgStatus",null);
        formBody.put("bgStatus",null);
        formBody.put("isPrint",null);
        formBody.put("private","D");
        RequestBody bo = RequestBody.create(JSON.toJSONString(formBody), application);
        Request request = new Request.Builder().url(urlStr)
                .addHeader("Content-Type", "application/json")
                .addHeader("Host", "hsrm.bestwaycorp.com")
                .addHeader("Accept", "*/*")
                .addHeader("authorization", cookie)
                .addHeader("User-Agent","Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36")
                .post(bo).build();
        String jsong = null;
        try (Response response = client.newCall(request).execute()) {
            // 在这里，response.body().string() 会自动关闭 ResponseBody 的内部资源
            jsong = response.body().string();
            // 处理你的 jsong 字符串...
        } catch (IOException e) {
            log.error("HTTP请求失败", e);
        }
        JSONObject dd = JSONObject.parseObject(jsong);
        return (List) dd.get("resContent");
    }

    // 出口车队 驳船
    public static List bestwaycorpfabcList(Map data) throws IOException {
        QueryWrapper<SysCookie> queryWrapper = new QueryWrapper<SysCookie>();
        queryWrapper.eq("type","14");
        ServiceImpl impl = (ServiceImpl) SpringContextUtils.getBean("sysCookieServiceImpl");
        SysCookie sysCookie =(SysCookie) impl.getOne(queryWrapper);
        String cookie = sysCookie.getCookie();
        OkHttpClient client = creteOkHttp();
        //获取字体编号queryBoatagentlist
        URL urlStr = new URL("https://hsrm.bestwaycorp.com/api/hsrm-docshipping-external/v1/misexport/queryBoatagentlist");
        Map formBody = new HashMap();//创建表单请求体
        formBody.put("loginName","LD2071");
        formBody.put("zgbegdate",data.get("start_time")+"");
        formBody.put("zgenddate",data.get("end_time")+"");
        formBody.put("unite_inv_no",null);
        formBody.put("tsn",null);
        formBody.put("zgStatus",null);
        formBody.put("bgStatus",null);
        formBody.put("isPrint",null);
        formBody.put("private","D");
        RequestBody bo = RequestBody.create(JSON.toJSONString(formBody), application);
        Request request = new Request.Builder().url(urlStr)
                .addHeader("Content-Type", "application/json")
                .addHeader("Host", "hsrm.bestwaycorp.com")
                .addHeader("Accept", "*/*")
                .addHeader("authorization", cookie)
                .addHeader("User-Agent","Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36")
                .post(bo).build();
        String jsong = null;
        try (Response response = client.newCall(request).execute()) {
            // 在这里，response.body().string() 会自动关闭 ResponseBody 的内部资源
            jsong = response.body().string();
            // 处理你的 jsong 字符串...
        } catch (IOException e) {
            log.error("HTTP请求失败", e);
        }
        JSONObject dd = JSONObject.parseObject(jsong);
        return (List) dd.get("resContent");
    }
    // 出口车队
    public static List bestwaycorpDdetail(Map data) throws IOException {
        QueryWrapper<SysCookie> queryWrapper = new QueryWrapper<SysCookie>();
        queryWrapper.eq("type","14");
        ServiceImpl impl = (ServiceImpl) SpringContextUtils.getBean("sysCookieServiceImpl");
        SysCookie sysCookie =(SysCookie) impl.getOne(queryWrapper);
        String cookie = sysCookie.getCookie();
        OkHttpClient client = creteOkHttp();
        //获取字体编号
        URL urlStr = new URL("https://hsrm.bestwaycorp.com/api/hsrm-docshipping-external/v1/misexport/querySrmCDZGDetlByTsn");
        Map formBody = new HashMap();//创建表单请求体
        formBody.put("tsn",data.get("tsn")+"");
        RequestBody bo = RequestBody.create(JSON.toJSONString(formBody), application);
        Request request = new Request.Builder().url(urlStr)
                .addHeader("Content-Type", "application/json")
                .addHeader("Host", "hsrm.bestwaycorp.com")
                .addHeader("Authorization", cookie)
                .addHeader("User-Agent","Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36")
                .post(bo).build();
        String jsong = null;
        try (Response response = client.newCall(request).execute()) {
            // 在这里，response.body().string() 会自动关闭 ResponseBody 的内部资源
            jsong = response.body().string();
            // 处理你的 jsong 字符串...
        } catch (IOException e) {
            log.error("HTTP请求失败", e);
        }
        JSONObject dd = JSONObject.parseObject(jsong);
        return (List) dd.get("resContent");
    }
    public static String getTempDataID() throws IOException {
        QueryWrapper<SysCookie> queryWrapper = new QueryWrapper<SysCookie>();
        queryWrapper.eq("type","15");
        ServiceImpl impl = (ServiceImpl) SpringContextUtils.getBean("sysCookieServiceImpl");
        SysCookie sysCookie =(SysCookie) impl.getOne(queryWrapper);
        String cookie = sysCookie.getCookie();
        OkHttpClient client = creteOkHttp();
        URL urlStr = new URL("http://ht.sipgl-zj.com/PDPWebManifest/Booking/OutBookingQuery");
        Request request = new Request.Builder().url(urlStr).
                addHeader("Cookie", cookie)
                .addHeader("User-Agent"," Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/113.0.0.0 Safari/537.36")
                .get().build();
        String jsong = null;
        try (Response response = client.newCall(request).execute()) {
            // 在这里，response.body().string() 会自动关闭 ResponseBody 的内部资源
            jsong = response.body().string();
            // 处理你的 jsong 字符串...
        } catch (IOException e) {
            log.error("HTTP请求失败", e);
        }
        Document doc = Jsoup.parse(jsong);
        String tempDataID = doc.getElementById("TempDataID").val();
        return tempDataID;
    }
    // 江苏沪通集装箱码头
    public static Document sipgDetail(String no,String tempDataID) throws IOException {
        QueryWrapper<SysCookie> queryWrapper = new QueryWrapper<SysCookie>();
        queryWrapper.eq("type","15");
        ServiceImpl impl = (ServiceImpl) SpringContextUtils.getBean("sysCookieServiceImpl");
        SysCookie sysCookie =(SysCookie) impl.getOne(queryWrapper);
        String cookie = sysCookie.getCookie();
        OkHttpClient client = creteOkHttp();

        URL urlStr = new URL("http://ht.sipgl-zj.com/PDPWebManifest/Booking/OutBookingQuery");
        FormBody.Builder formBody = new FormBody.Builder();//创建表单请求体
        formBody.add("TempDataID",tempDataID);
        formBody.add("BlNo",no);
        formBody.add("BookingStatus0","1");
        formBody.add("BookingStatus1","1");
        formBody.add("BookingStatus2","1");
        formBody.add("BookingStatus3","1");
        formBody.add("BookingStatus4","1");
        formBody.add("BOOKING_UPDATE_STATUS0","1");
        formBody.add("BOOKING_UPDATE_STATUS1","1");
        formBody.add("BOOKING_UPDATE_STATUS2","1");
        formBody.add("IS_CNT_RELEASE0","1");
        formBody.add("IS_CNT_RELEASE1","1");
        formBody.add("IS_CNT_RELEASE2","1");
        formBody.add("IS_CNT_RELEASE3","1");
        formBody.add("IS_CNT_RELEASE4","1");
        formBody.add("IS_CNT_RELEASE5","1");
        formBody.add("IS_CNT_RELEASE6","1");
        formBody.add("WEB_BOOKING_CHANGE0","1");
        formBody.add("WEB_BOOKING_CHANGE1","1");
        formBody.add("WEB_BOOKING_CHANGE2","1");
        formBody.add("WEB_BOOKING_CHANGE3","1");
        formBody.add("SHUT_OUT_STATUS0","1");
        formBody.add("SHUT_OUT_STATUS1","1");
        formBody.add("SHUT_OUT_STATUS2","1");
        formBody.add("SHUT_OUT_STATUS3","1");
        formBody.add("X-Requested-With","XMLHttpRequest");
        Request request = new Request.Builder().url(urlStr).
                addHeader("Cookie", cookie)
                .addHeader("User-Agent"," Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/113.0.0.0 Safari/537.36")
                .post(formBody.build()).build();
        String jsong = null;
        try (Response response = client.newCall(request).execute()) {
            // 在这里，response.body().string() 会自动关闭 ResponseBody 的内部资源
            jsong = response.body().string();
            // 处理你的 jsong 字符串...
        } catch (IOException e) {
            log.error("HTTP请求失败", e);
        }
        Document doc = Jsoup.parse(jsong);
        Elements trs = doc.getElementsByClass("griddata");
        String id = null;
        for (Element tr : trs){
            if(tr.text().contains("已核准")){
                String b = tr.select(".values").get(0).getElementsByTag("input").val();
                id = b.replace("EditOrder('","").replace("')","");
            }
        }
        if(id==null){
            return null;
        }
        urlStr = new URL("http://ht.sipgl-zj.com/PDPWebManifest/Booking/EditOutBooking?OrderId="+id);
        request = new Request.Builder().url(urlStr).
                addHeader("Cookie", cookie)
                .addHeader("User-Agent"," Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/113.0.0.0 Safari/537.36")
                .get().build();
        try (Response response = client.newCall(request).execute()) {
            // 在这里，response.body().string() 会自动关闭 ResponseBody 的内部资源
            jsong = response.body().string();
            // 处理你的 jsong 字符串...
        } catch (IOException e) {
            log.error("HTTP请求失败", e);
        }
        Document document = Jsoup.parse(jsong);
        return document;
    }

    // 出口车队
    public static List bestwaycorpTidan(String no) throws IOException {
        QueryWrapper<SysCookie> queryWrapper = new QueryWrapper<SysCookie>();
        queryWrapper.eq("type","14");
        ServiceImpl impl = (ServiceImpl) SpringContextUtils.getBean("sysCookieServiceImpl");
        SysCookie sysCookie =(SysCookie) impl.getOne(queryWrapper);
        String cookie = sysCookie.getCookie();
        OkHttpClient client = creteOkHttp();

        URL urlStr = new URL("https://gerp.bestwaycorp.com/hMis_exp_customs/v1/misexportbg/querySrmBgZXByUnite");
        Map formBody = new HashMap();//创建表单请求体
        formBody.put("invNO",no);
        RequestBody bo = RequestBody.create(JSON.toJSONString(formBody), application);
        Request request = new Request.Builder().url(urlStr)
                .addHeader("Content-Type", "application/json")
                .addHeader("Host", "gerp.bestwaycorp.com")
                .addHeader("Authorization", cookie)
                .addHeader("User-Agent"," Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/113.0.0.0 Safari/537.36")
                .post(bo).build();
        String jsong = null;
        try (Response response = client.newCall(request).execute()) {
            // 在这里，response.body().string() 会自动关闭 ResponseBody 的内部资源
            jsong = response.body().string();
            // 处理你的 jsong 字符串...
        } catch (IOException e) {
            log.error("HTTP请求失败", e);
        }
        JSONObject dd = JSONObject.parseObject(jsong);
        return (List) dd.get("resContent");
    }

    // 出口车队
    public static String nodeParse(String url,String data,String key) throws IOException {
        if(url.equals("MuData_KXC_COMMON")){
            return CommonCipher.decryptWithFixedKey(data,key);
        }else if(url.equals("MuData_KXC_HEZHU")){
            return HezhuCipher.decryptWithFixedKey(data,key);
        }else if(url.equals("BoatCipher")){
            return BoatCipher.loadMenuTypeStr(data);
        }else if(url.equals("FeeCipher")){
            return FeeCipher.loadMenuTypeStr(data);
        }else if(url.equals("hex_md5")){
            return Md5SignatureUtils.md5Hex(data);
        }else if(url.equals("abc")){
            return Md5SignatureUtils.abc(data,key);
        }
        return "";
    }

    public static String taxQuery(Map data) throws Exception {
        String cookieType = data.get("cookie_type") + "";
        ServiceImpl impl = (ServiceImpl) SpringContextUtils.getBean("sysCookieServiceImpl");
        QueryWrapper<SysCookie> queryWrapper = new QueryWrapper<SysCookie>();
        queryWrapper.eq("type", cookieType);
        SysCookie sysCookie = (SysCookie) impl.getOne(queryWrapper);
        if (sysCookie == null || StringUtils.isEmpty(sysCookie.getCookie())) {
            throw new IllegalArgumentException("tax cookie not found for type: " + cookieType);
        }

        Object requestUrlValue = data.get("requestUrl");
        String requestUrl = requestUrlValue == null ? "" : requestUrlValue + "";
        if (StringUtils.isEmpty(requestUrl)) {
            TaxQueryTask task = (TaxQueryTask) data.get("task");
            JSONObject fromCondition = (JSONObject) data.get("fromCondition");
            if (fromCondition == null) {
                fromCondition = TaxDataSupport.buildTaxFromCondition(
                        task,
                        data.get("startDate") + "",
                        data.get("endDate") + ""
                );
            }
            long timestamp = data.get("timestamp") == null
                    ? System.currentTimeMillis()
                    : Long.parseLong(data.get("timestamp") + "");
            requestUrl = TaxDataSupport.buildTaxRequestUrl(task, fromCondition, timestamp);
        }

        OkHttpClient client = creteOkHttp();
        String rdtime = fetchSingleWindowRdtime(client, sysCookie.getCookie());
        URL urlStr = new URL(requestUrl);
        Request.Builder requestBuilder = new Request.Builder().url(urlStr)
                .addHeader("Cookie", sysCookie.getCookie())
                .addHeader("Accept", "application/json, text/javascript, */*; q=0.01")
                .addHeader("Accept-Encoding", "gzip, deflate, br, zstd")
                .addHeader("Accept-Language", "zh-CN,zh;q=0.9")
                .addHeader("Content-Type", "application/json")
                .addHeader("Host", "swapp.singlewindow.cn")
                .addHeader("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/113.0.0.0 Safari/537.36");
        if (!StringUtils.isEmpty(rdtime)) {
            requestBuilder.addHeader("Rdtime", rdtime);
        }
        Request request = requestBuilder.get().build();
        try (Response response = client.newCall(request).execute()) {
            ResponseBody body = response.body();
            if (body == null) {
                return null;
            }
            String result = body.string();
            if (result != null && result.contains("<title>中国国际贸易单一窗口登录管理</title>")) {
                return "400002";
            }
            return result;
        }
    }

    private static String fetchSingleWindowRdtime(OkHttpClient client, String cookie) {
        if (StringUtils.isEmpty(cookie)) {
            return null;
        }
        URL userInfoUrl;
        try {
            userInfoUrl = new URL("https://swapp.singlewindow.cn/splserver/sw/spl/para/getUserinfo");
        } catch (MalformedURLException e) {
            log.error("tax rdtime url malformed", e);
            return null;
        }
        FormBody.Builder formBody = new FormBody.Builder();
        Request request = new Request.Builder().url(userInfoUrl)
                .addHeader("Cookie", cookie)
                .addHeader("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/113.0.0.0 Safari/537.36")
                .post(formBody.build()).build();
        try (Response response = client.newCall(request).execute()) {
            ResponseBody responseBody = response.body();
            if (responseBody == null) {
                return null;
            }
            JSONObject ddMap = JSONObject.parseObject(responseBody.string());
            if (ddMap == null || !"100".equals(ddMap.getString("errCode"))) {
                return null;
            }
            JSONObject unSafeBusiness = ddMap.getJSONObject("unSafeBusinessData");
            if (unSafeBusiness == null) {
                return null;
            }
            JSONObject unSafeBusinessData = unSafeBusiness.getJSONObject("data");
            if (unSafeBusinessData == null) {
                return null;
            }
            return unSafeBusinessData.getString("rdtime");
        } catch (Exception e) {
            log.error("tax rdtime query failed", e);
            return null;
        }
    }

    public static String formatNumber(String number) {
        if("0".equals(number.substring(0,1))){
            return number;
        }
        try{
            String[] parts = number.split("\\.");
            String decimalPart = parts[1];
            if(decimalPart.length() > 6){
                BigDecimal bd = new BigDecimal(number);
                bd = bd.setScale(6, RoundingMode.HALF_UP);  // 四舍五入保留六位小数点
                return bd.stripTrailingZeros().toPlainString();  // 去除多余的零并返回字符串表示
            }else{
                return number;
            }
        }catch (Exception e) {
            return number;
        }
    }
    public static boolean isNumeric(String str) {
        if (str == null || str.isEmpty()) {
            return false;
        }
        // Regular expression to match integers, decimals, and negative numbers
        String regex = "^-?\\d*\\.?\\d+$";
        return str.matches(regex);
    }

    public static String zhengze(String str,String z){
        Pattern pattern = Pattern.compile(z);
        Matcher matcher = pattern.matcher(str);

        if (matcher.find()) {
            String match = matcher.group();
            System.out.print(match + " ");
            return match;
        }
        return "";
    }
    public static List shanghai(Boolean detail,JSONObject object) throws IOException, ScriptException, InterruptedException {

        QueryWrapper<SysCookie> queryWrapper = new QueryWrapper<SysCookie>();
        queryWrapper.eq("type",object.get("type"));
        ServiceImpl impl = (ServiceImpl) SpringContextUtils.getBean("sysCookieServiceImpl");
        SysCookie sysCookie =(SysCookie) impl.getOne(queryWrapper);
        String cookie = sysCookie.getCookie();
        cookie = cookie.replace("Statoken=","").replace("Dyntoken=","");
        OkHttpClient client = creteOkHttp();
        //获取userToken
        URL urlStr = new URL("https://www.hb56.com/PublicQuery/NewConGoods.aspx");
        Request request = new Request.Builder().url(urlStr).
                addHeader("Cookie", cookie)
                .addHeader("Host"," www.hb56.com")
                .addHeader("Referer"," https://www.hb56.com/PublicQuery/NewSchdule.aspx")
                .addHeader("User-Agent"," Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/113.0.0.0 Safari/537.36")
                .get().build();
        Response response = null;
        response = client.newCall(request).execute();
        Headers headers = response.headers();
        response.close();
        String statoken = "";
        String dyntoken = "";
        for( Pair<? extends String, ? extends String> element : headers ){
            if("Set-Cookie".equals(element.getFirst()) && element.getSecond().contains("Statoken")&&!element.getSecond().contains("expires")){
                statoken =element.getSecond();
            }else if("Set-Cookie".equals(element.getFirst()) && element.getSecond().contains("Dyntoken")&&!element.getSecond().contains("expires")){
                dyntoken =element.getSecond();
            }
        }
        statoken = statoken.replace("Statoken=","").replace("; path=/","");
        dyntoken = dyntoken.replace("Dyntoken=","").replace("; path=/","");
        cookie = cookie+"Statoken="+statoken+"; "+"Dyntoken="+dyntoken+"; ";

        //获取字体编号
        urlStr = new URL("https://www.hb56.com/PublicQuery/ConGoodSearch.ashx");
        FormBody.Builder formBody = new FormBody.Builder();//创建表单请求体
        formBody.add("method","8");
        request = new Request.Builder().url(urlStr).
                addHeader("Cookie", cookie)
                .addHeader("Host"," www.hb56.com")
                .addHeader("Referer"," https://www.hb56.com/PublicQuery/NewSchdule.aspx")
                .addHeader("User-Agent"," Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/113.0.0.0 Safari/537.36")
                .post(formBody.build()).build();
        String word = null;
        try (Response response1 = client.newCall(request).execute()) {
            // 在这里，response.body().string() 会自动关闭 ResponseBody 的内部资源
            word = response1.body().string();
            // 处理你的 jsong 字符串...
        } catch (IOException e) {
            log.error("HTTP请求失败", e);
        }

        //将数据加密
        String token = "";
        String usertoken = "";
        // 引入js文件
//        ScriptEngineManager manager = new ScriptEngineManager();
//        ScriptEngine script = manager.getEngineByName("JavaScript");
//        ClassPathResource classPathResource = new ClassPathResource("static/md5.js");
//        InputStream stream = classPathResource.getStream();
//        InputStreamReader reader = new InputStreamReader(stream);
//        // 使用 ScriptEngine eval() 方法运行加载的脚本
//        script.eval(reader);
//        reader.close();
        // 调用 JavaScript 文件中的函数
        dyntoken = dyntoken+qr_;
        Object dyntokenObject = Md5SignatureUtils.md5Hex(dyntoken);
        usertoken = dyntokenObject.toString();
        token = statoken+qr_;
        Object tokenObject = Md5SignatureUtils.md5Hex(token);
        token = Md5SignatureUtils.abc((String) tokenObject,statoken);

        //查询数据
        urlStr = new URL("https://www.hb56.com/PublicQuery/ConGoodSearch.ashx?type=1&token="+token+"&Usertoken="+usertoken);
        formBody = new FormBody.Builder();//创建表单请求体
        formBody.add("method","0");
        formBody.add("cid",object.get("main_no")+"");
        formBody.add("cidq","");
        request = new Request.Builder().url(urlStr).
                addHeader("Cookie", cookie)
                .addHeader("Host"," www.hb56.com")
                .addHeader("Referer"," https://www.hb56.com/PublicQuery/NewSchdule.aspx")
                .addHeader("User-Agent"," Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/113.0.0.0 Safari/537.36")
                .post(formBody.build()).build();
        String data = null;
        try (Response response1 = client.newCall(request).execute()) {
            // 在这里，response.body().string() 会自动关闭 ResponseBody 的内部资源
            data = response1.body().string();
            // 处理你的 jsong 字符串...
        } catch (IOException e) {
            log.error("HTTP请求失败", e);
        }
        if("false".equals(data)){
            return new ArrayList();
        }

        //根据编号获取字体文件
        urlStr = new URL("https://www.hb56.com/fonts/"+word+".woff?v=0.0.1");
        request = new Request.Builder().url(urlStr).
                addHeader("Cookie", cookie)
                .addHeader("Host"," www.hb56.com")
                .addHeader("Referer"," https://www.hb56.com/PublicQuery/NewSchdule.aspx")
                .addHeader("User-Agent"," Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/113.0.0.0 Safari/537.36")
                .get().build();
        response = null;
        response = client.newCall(request).execute();
        ResponseBody body = response.body();
        InputStream is = body.byteStream();
        byte[] getData = readInputStream(is);
        String woff = "C:\\"+UUID.randomUUID()+".woff";
        File newFile = new File(woff);  //空的目标文件
        FileOutputStream os = new FileOutputStream(newFile);
        os.write(getData);
        if (os != null) {
            os.close();
        }
        if (is != null) {
            is.close();
        }
        response.close();

        //调用脚本获取字体转义
        Map canshu = new HashMap(){{
            put("type",1);
            put("url", woff);
        }};
//        String charData = pyexe(Base64.getEncoder().encodeToString(JSONObject.toJSONString(canshu).getBytes("utf-8")),"c:\\pythonSdk\\pythonSdk.exe");
//        if(charData.length()<5){
//            return new ArrayList();
//        }
//        charData = charData.substring(2,charData.length()-2);
//        charData = new String(Base64.getDecoder().decode(charData), "UTF-8");
        JSONObject wordMap = (JSONObject) pyexe(JSONObject.toJSONString(canshu));
        deleteFile(woff);
//        JSONObject wordMap = JSONObject.parseObject(charData);
        data = data.split("~~")[0];
        // 转义字符替换
        final String[] dataFInal = {data};
        wordMap.forEach((key,value)->{
            key = key.replace("uni","");
            dataFInal[0] = dataFInal[0].replace("&#x"+key+";", (CharSequence) value);
        });
        Map dataObject = JSONObject.parseObject(dataFInal[0]);
        List list = (List) dataObject.get("rows");
        List dataList = new ArrayList();
        if(detail){
            dyntoken = dyntoken.replace(qr_,"");
            cookie = cookie.replace("Dyntoken="+dyntoken.replace(qr_,"")+"; ","");
            headers = response.headers();
            for( Pair<? extends String, ? extends String> element : headers ){
                if("Set-Cookie".equals(element.getFirst()) && element.getSecond().contains("Dyntoken")&&!element.getSecond().contains("expires")){
                    dyntoken =element.getSecond();
                    break;
                }
            }
            dyntoken = dyntoken.replace("Dyntoken=","").replace("; path=/","");
            cookie = cookie+"Dyntoken="+dyntoken+"; ";
            dyntoken = dyntoken+qr_;
            dyntokenObject = Md5SignatureUtils.md5Hex(dyntoken);
            usertoken = dyntokenObject.toString();
            token = Md5SignatureUtils.abc(usertoken,dyntoken);
            tokenObject = Md5SignatureUtils.md5Hex(token);
        }
        int max = 10;
        int min = 3;
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss ");
        for (int i = 0; i < list.size(); i++) {
            Map ii = (Map) list.get(i);
            Map vv = null;
            if(object.get("all")!=null){
                vv = ii;
            }else {
                vv = new HashMap(){{
                    put("term",ii.get("TERM"));
                    put("cntr_no",ii.get("CNTR_NO"));
                    put("give_up_date","");
                    put("pick_up_date","");
                    put("actual_arrival_time",ii.get("INYARD_DATE_TIME"));
                }};
            }
            if(detail){
//                double m = Math.random();
//                double times = Math.floor(m * (max - min) + min) * 1000;
//                System.out.println("延时前 ：" + dateFormat.format(new Date()));
//                Thread.sleep((long) (times));
                common.waitRandom(min,max);
                System.out.println("延时后 ：" + dateFormat.format(new Date()));
                if("荣威".equals(object.get("useTo"))) {
                    ii.put("useTo", "荣威");
                    List details = shanghaiDetail(client, cookie, tokenObject.toString(), ii);
                    String j = JSONObject.toJSONString(details);
                    final String[] jFInal = {j};
                    wordMap.forEach((key, value) -> {
                        key = key.replace("uni", "");
                        jFInal[0] = jFInal[0].replace("&#x" + key + ";", (CharSequence) value);
                    });
                    List jObject = JSONObject.parseArray(jFInal[0]);
                    vv.put("details", jObject);
                }else if("箱运".equals(object.get("useTo"))){
                        ii.put("useTo","箱运");
                        List details =  shanghaiDetail(client,cookie,tokenObject.toString(), ii);
                        String j = JSONObject.toJSONString(details);
                        final String[] jFInal = {j};
                        wordMap.forEach((key,value)->{
                            key = key.replace("uni","");
                            jFInal[0] = jFInal[0].replace("&#x"+key+";", (CharSequence) value);
                        });
                        List jObject = JSONObject.parseArray(jFInal[0]);
                        vv.put("details",jObject);
                }else{
                    List details =  shanghaiDetail(client,cookie,tokenObject.toString(), ii);
                    for (int j = 0; j < details.size(); j++) {
                        Map jj = (Map) details.get(j);
                        if ("完成".equals(jj.get("INSPECT_COMPLETEFG")) && !(jj.get("PLAN_OPMODE_NAME")+"").contains("危险品")){
                            vv.put("pick_up_date",(jj.get("PLAN_END_TIME")+"").replace("/","-"));
                        }
                    }
                }

            }
            dataList.add(vv);
        }
        return dataList;
    }


    // ne 函数
    public static String ne(String e) {
        int t = 0;
        // ae 函数将输入补齐到 18 位，替换小数点为 "0"，然后拼接随机数
        String tempE = e.replace(".", "0");
        String processedE = ae(tempE, 18);
        String _ = "1" + processedE.substring(3, 18) + fe(10, 99, 2); // 默认调用 case 2

        // 如果长度为 18，计算前 15 位的字符码和并取模
        if (_.length() == 18) {
            for (int n = 0; n < 15; n++) {
                t += (int) _.charAt(n); // charCodeAt 在 Java 中用 charAt 并转为 int
            }
            t %= 1000;
            _ = _.substring(0, 15) + ae(String.valueOf(t), 3);
        }
        return _;
    }

    // ae 函数：补零到指定长度
    public static String ae(String e, int t) {
        String result = e;
        while (result.length() < t) {
            result = "0" + result;
        }
        return result;
    }

    // fe 函数：生成随机数，基于 r 参数
    public static String fe(int e, int t, int r) {
        switch (r) {
            case 1:
                return String.valueOf((int) (Math.random() * e + 1));
            case 2:
                return String.valueOf((int) (Math.random() * (t - e + 1) + e));
            default:
                return "0";
        }
    }

    public static boolean isMoreThanThreeSeconds(Instant initialTime) {
        // 获取当前时间
        Instant currentTime = Instant.now();

        // 计算时间差（单位：毫秒）
        long timeDifferenceMillis = Duration.between(initialTime, currentTime).toMillis();

        // 判断是否超过3000毫秒（3秒）
        return timeDifferenceMillis > 3000;
    }

    // 出口退税率
    public static Object chuKouTuiRuiLv(JSONObject object) throws IOException, ParseException, InterruptedException {
        QueryWrapper<SysCookie> queryWrapper = new QueryWrapper<SysCookie>();
        queryWrapper.eq("type",object.get("type"));// 27 是出口推说率
        ServiceImpl impl = (ServiceImpl) SpringContextUtils.getBean("sysCookieServiceImpl");
        SysCookie sysCookie =(SysCookie) impl.getOne(queryWrapper);
        if(oConvertUtils.isNotEmpty(sysCookie)&&oConvertUtils.isNotEmpty(sysCookie.getSysOrgCode())){
            String targetTimeStr = sysCookie.getSysOrgCode();

            // 定义目标时间 "Wed, 16-Apr-25 01:12:13 GMT"
            SimpleDateFormat sdf = new SimpleDateFormat("EEE, dd-MMM-yy HH:mm:ss z", Locale.ENGLISH);
            sdf.setTimeZone(TimeZone.getTimeZone("GMT")); // 设置为 GMT 时区
            Date targetDate = sdf.parse(targetTimeStr);
            // 当前时间（假设为 2025 年 3 月 17 日）
            Date currentDate = new Date(); // 在实际运行中会是系统当前时间
            // 比较时间
            int comparison = currentDate.compareTo(targetDate);
            if (comparison < 0) {
                System.out.println("当前时间 (" + currentDate + ") 早于目标时间 (" + targetDate + ")");
            } else {
                sysCookie.setCookie(null);
                sysCookie.setSysOrgCode(null);
            }
        }else{
            sysCookie = new SysCookie();
        }
        int page = 0;
        if(oConvertUtils.isNotEmpty(object.get("page"))){
            page = (int) object.get("page");
        }
        OkHttpClient client = creteOkHttp();
        FormBody.Builder formBody = new FormBody.Builder();//创建表单请求体
        if(oConvertUtils.isEmpty(sysCookie.getSysOrgCode())){
            //获取cookie
            URL urlStr = new URL("https://hd.chinatax.gov.cn/nszx2023/cktslcx2023.html");
            Request request = new Request.Builder().url(urlStr).
                    addHeader("origin", "https://hd.chinatax.gov.cn")
                    .addHeader("connection","keep-alive")
                    .addHeader("Host","hd.chinatax.gov.cn")
                    .addHeader("Referer","https://hd.chinatax.gov.cn/nszx2023/cktslcx2023.html")
                    .addHeader("User-Agent","Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/133.0.0.0 Safari/537.36")
                    .post(formBody.build()).build();
            Headers headers = null;
            String data =  null;
            try (Response response = client.newCall(request).execute()) {
                // 在这里，response.body().string() 会自动关闭 ResponseBody 的内部资源
                headers = response.headers();
                data = response.body().string();
                // 处理你的 jsong 字符串...
            } catch (IOException e) {
                log.error("HTTP请求失败", e);
            }
            String cookie = "";
            String dyntoken = "";
            for( Pair<? extends String, ? extends String> element : headers ){
                if("Set-Cookie".equals(element.getFirst()) && element.getSecond().contains("HMF_CI")&&element.getSecond().contains("Expires")){
                    cookie = element.getSecond();
                }
            }
            cookie = cookie.replace("; Path=/","");
            String[] LS= cookie.split("Expires=");
            sysCookie.setCookie(LS[0]);
            sysCookie.setSysOrgCode(LS[1]);
            sysCookie.setType("27");
            impl.saveOrUpdate(sysCookie);
        }
        String cookie = sysCookie.getCookie();
        //获取userToken
        URL urlStr = new URL("https://hd.chinatax.gov.cn/service/findChukou.do");
        formBody.add("page", String.valueOf(page));
        formBody.add("code",object.get("main_no")+"");
        formBody.add("name","");
        formBody.add("cPage","");
        Request request = new Request.Builder().url(urlStr).
                addHeader("origin", "https://hd.chinatax.gov.cn")
                .addHeader("connection","keep-alive")
                .addHeader("cookie",cookie)
                .addHeader("Host","hd.chinatax.gov.cn")
                .addHeader("Referer","https://hd.chinatax.gov.cn/nszx2023/cktslcx2023.html")
                .addHeader("User-Agent","Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/133.0.0.0 Safari/537.36")
                .post(formBody.build()).build();
        String data = null;
        try (Response response = client.newCall(request).execute()) {
            // 在这里，response.body().string() 会自动关闭 ResponseBody 的内部资源
            data = response.body().string();
            // 处理你的 jsong 字符串...
        } catch (IOException e) {
            log.error("HTTP请求失败", e);
        }

        JSONObject dataMap = JSONObject.parseObject(data);
        int totalPages = (int) dataMap.get("totalPages");
        if(page+1!=totalPages && totalPages!=0){
            Instant initialTime = Instant.now(); // 记录初始时间
            while (true){
                if(isMoreThanThreeSeconds(initialTime)){
                    break;
                }
            }
            object.put("page",page+1);
            Map cc = (Map) chuKouTuiRuiLv(object);
            ((List)dataMap.get("content")).addAll((List)cc.get("content"));
            dataMap.put("content",dataMap.get("content"));
        }

        return dataMap;
    }

    public static Map shanghai(JSONObject object) throws IOException, ScriptException {
        QueryWrapper<SysCookie> queryWrapper = new QueryWrapper<SysCookie>();
        queryWrapper.eq("type",object.get("type"));
        ServiceImpl impl = (ServiceImpl) SpringContextUtils.getBean("sysCookieServiceImpl");
        SysCookie sysCookie =(SysCookie) impl.getOne(queryWrapper);
        String cookie = sysCookie.getCookie();
        String vo = "";
        if(object.get("vo")!=null){
            vo = object.get("vo")+"";
        }
        OkHttpClient client = creteOkHttp();
        //获取字体编号
        URL urlStr = new URL("https://www.hb56.com/PublicQuery/ConGoodSearch.ashx");
        FormBody.Builder formBody = new FormBody.Builder();//创建表单请求体
        formBody.add("method","8");
        Request request = new Request.Builder().url(urlStr).
                addHeader("Cookie", cookie)
                .addHeader("Host"," www.hb56.com")
                .addHeader("Referer"," https://www.hb56.com/PublicQuery/NewSchdule.aspx")
                .addHeader("User-Agent"," Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/113.0.0.0 Safari/537.36")
                .post(formBody.build()).build();
        String word = null;
        try (Response response = client.newCall(request).execute()) {
            // 在这里，response.body().string() 会自动关闭 ResponseBody 的内部资源
            word = response.body().string();
            // 处理你的 jsong 字符串...
        } catch (IOException e) {
            log.error("HTTP请求失败", e);
        }

        //查询数据
        urlStr = new URL("https://www.hb56.com/PublicQuery/Schdule.ashx");
        formBody = new FormBody.Builder();//创建表单请求体
        formBody.add("vo",vo);
        formBody.add("shipName","@1278"+object.get("main_no"));
        formBody.add("method","0");
        formBody.add("terid","-1");
        formBody.add("type","0");
        request = new Request.Builder().url(urlStr).
                addHeader("Cookie", cookie)
                .addHeader("Host"," www.hb56.com")
                .addHeader("Referer"," https://www.hb56.com/PublicQuery/NewSchdule.aspx")
                .addHeader("User-Agent"," Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/113.0.0.0 Safari/537.36")
                .post(formBody.build()).build();
        String datas = null;
        try (Response response = client.newCall(request).execute()) {
            // 在这里，response.body().string() 会自动关闭 ResponseBody 的内部资源
            datas = response.body().string();
            // 处理你的 jsong 字符串...
        } catch (IOException e) {
            log.error("HTTP请求失败", e);
        }
        if("false".equals(datas) || "illegal".equals(datas) || "Offline".equals(datas)){
            return null;
        }
        //根据编号获取字体文件
        urlStr = new URL("https://www.hb56.com/fonts/"+word+".woff?v=0.0.1");
        request = new Request.Builder().url(urlStr).
                addHeader("Cookie", cookie)
                .addHeader("Host"," www.hb56.com")
                .addHeader("Referer"," https://www.hb56.com/PublicQuery/NewSchdule.aspx")
                .addHeader("User-Agent"," Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/113.0.0.0 Safari/537.36")
                .get().build();
        Response response = null;
        response = client.newCall(request).execute();
        ResponseBody body = response.body();
        InputStream is = body.byteStream();
        byte[] getData = readInputStream(is);
        String woff = "C:\\"+UUID.randomUUID()+".woff";
        File newFile = new File(woff);  //空的目标文件
        FileOutputStream os = new FileOutputStream(newFile);
        os.write(getData);
        if (os != null) {
            os.close();
        }
        if (is != null) {
            is.close();
        }
        response.close();
        //调用脚本获取字体转义
        Map canshu = new HashMap(){{
            put("type",1);
            put("url", woff);
        }};
//        String charData = pyexe(Base64.getEncoder().encodeToString(JSONObject.toJSONString(canshu).getBytes("utf-8")),"c:\\pythonSdk\\pythonSdk.exe");
//        if(charData.length()<5){
//            return null;
//        }
//        charData = charData.substring(2,charData.length()-2);
//        charData = new String(Base64.getDecoder().decode(charData), "UTF-8");
        JSONObject wordMap = (JSONObject) pyexe(JSONObject.toJSONString(canshu));
        deleteFile(woff);
//        JSONObject wordMap = JSONObject.parseObject(charData);

        List lunci = new ArrayList();
        if(oConvertUtils.isNotEmpty(object.get("lunci"))){
            String lc = (String) object.get("lunci");
            lunci = Arrays.asList(lc.split(","));
        }else{
            lunci.add(2);
        }

        // 转义字符替换
        final String[] dataFInal = {datas};
        wordMap.forEach((key,value)->{
            key = key.replace("uni","");
            dataFInal[0] = dataFInal[0].replace("&#x"+key+";", (CharSequence) value);
        });
        datas = dataFInal[0];
        if(datas.contains("数据加载失败：正在中止线程。")){
            return null;
        }
        List cc = Arrays.asList(datas.split("~~"));
        Map vv = new HashMap();
        vv.put("开港",JSONObject.parseObject(cc.get(2)+"").get("rows"));
        vv.put("靠泊",JSONObject.parseObject(cc.get(1)+"").get("rows"));
        vv.put("船期",JSONObject.parseObject(cc.get(0)+"").get("rows"));

        return vv;
    }

    public static byte[] guojihangxingfilestream(Map data, String cookie) throws IOException, InterruptedException {
        // 创建OkHttpClient对象
        OkHttpClient client = creteOkHttp();
        URL urlStr = new URL("http://singlewindow.jseport.cn:7508/Ship/sys/BusAttach_downLoad.action?attach_id="+data.get("ATTACH_ID"));
        Request request = new Request.Builder().url(urlStr)
                .addHeader("Cookie",cookie)
                .addHeader("User-Agent"," Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/113.0.0.0 Safari/537.36")
                .get().build();
        try (Response response = client.newCall(request).execute()) {
            ResponseBody body = response.body();
            if (body == null) {
                return null;
            }
            return body.bytes();
        }
    }

    // 国际航行船舶进出口岸申报系统 文件获取
    public static List<Map> guojihangxingfile(Map data) throws IOException, InterruptedException {
        // 创建OkHttpClient对象
        QueryWrapper<SysCookie> queryWrapper = new QueryWrapper<SysCookie>();
        queryWrapper.eq("type","11");
        ServiceImpl impl = (ServiceImpl) SpringContextUtils.getBean("sysCookieServiceImpl");
        SysCookie sysCookie =(SysCookie) impl.getOne(queryWrapper);
        String cookie = sysCookie.getCookie();
        OkHttpClient client = creteOkHttp();
        URL urlStr = new URL("http://singlewindow.jseport.cn:7508/Ship/sys/BusAttach_listJson4.action?bus_id="+data.get("id")+"&attach_source=2&modelName=BBusInpOdm&pageIndex=0&pageSize=2000&sortField=ATTACH_NAME&sortOrder=asc&_="+new Date().getTime());
        Request request = new Request.Builder().url(urlStr)
                .addHeader("Cookie",cookie)
                .addHeader("User-Agent"," Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/113.0.0.0 Safari/537.36")
                .get().build();
        String jsonstr = null;
        try (Response response = client.newCall(request).execute()) {
            // 在这里，response.body().string() 会自动关闭 ResponseBody 的内部资源
            jsonstr = response.body().string();
            // 处理你的 jsong 字符串...
        } catch (IOException e) {
            log.error("HTTP请求失败", e);
        }
        JSONObject dd = JSONObject.parseObject(jsonstr);
        List files = (List) dd.get("data");
        List cc = new ArrayList();
        List names = new ArrayList();
        for (int i = 0; i < files.size(); i++) {
            Map c = (Map) files.get(i);
            cc.add(new HashMap(){{
                put("file",new ByteArrayInputStream(guojihangxingfilestream(c,cookie)));
                put("name",(c.get("ATTACH_NAME")+"").split("_")[0]+".pdf");
            }});
        }

        return cc;
    }

    public static byte[] danYiBoatfilestream(Map data, String cookie) throws IOException, InterruptedException {
        // 创建OkHttpClient对象
        OkHttpClient client = creteOkHttp();
        URL urlStr = new URL("https://swapp.singlewindow.cn/cdsserver/sw/cds/water/inforecord/getImg?attachDataId="+data.get("fileId"));
        Request request = new Request.Builder().url(urlStr)
                .addHeader("Cookie",cookie)
                .addHeader("User-Agent"," Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/113.0.0.0 Safari/537.36")
                .get().build();
        try (Response response = client.newCall(request).execute()) {
            ResponseBody body = response.body();
            if (body == null) {
                return null;
            }
            // 直接读取为 byte[]，body 和 response 会自动关闭
            return body.bytes();
        }
    }

    public static List<Map> danYiBoatFiles(Map data) throws IOException, InterruptedException {
        // 创建OkHttpClient对象
        QueryWrapper<SysCookie> queryWrapper = new QueryWrapper<SysCookie>();
        queryWrapper.eq("type","25");
        ServiceImpl impl = (ServiceImpl) SpringContextUtils.getBean("sysCookieServiceImpl");
        SysCookie sysCookie =(SysCookie) impl.getOne(queryWrapper);
        String cookie = sysCookie.getCookie();
        OkHttpClient client = creteOkHttp();
        List<Map> cc = new ArrayList<>();
        URL urlStr = new URL("https://swapp.singlewindow.cn/cdsserver/sw/cds/water/inforecord/queryBAttachHis?limit=10&offset=0&busiName=CUR_CDS_ACCIN_DECLARE%2CCUR_CDS_MAIN_DECLARE&busiId="+data.get("iprtDclId")+"&_="+new Date().getTime());
        Request request = new Request.Builder().url(urlStr)
                .addHeader("Cookie",cookie)
                .addHeader("User-Agent"," Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/113.0.0.0 Safari/537.36")
                .get().build();
        String jsonstr = null;
        try (Response response = client.newCall(request).execute()) {
            // 在这里，response.body().string() 会自动关闭 ResponseBody 的内部资源
            jsonstr = response.body().string();
            // 处理你的 jsong 字符串...
        } catch (IOException e) {
            log.error("HTTP请求失败", e);
        }
        JSONObject dd = JSONObject.parseObject(jsonstr);
        List rows = (List) dd.get("rows");
        for (int i = 0; i < rows.size(); i++) {
            Map c = (Map) rows.get(i);
            if ("1".equals(c.get("attachType"))){// 接收
                waitRandom(7,15);
                cc.add(new HashMap(){{
                    put("file",new ByteArrayInputStream(danYiBoatfilestream(c,cookie)));
                    put("name",c.get("fileName"));
                }});
            }

        }
        return cc;
    }

//    国际航行船舶进出口岸申报系统
    public static List guojihangxing(JSONObject object) throws IOException, ScriptException {
        // type 1 进口岸申请 2 进港预报(2-1 海关 2-2 边防) 3 随船单证进境预报 4 随船单证进境申报 5 进港确报 (5-1 海关 5-2 海事)
        // 6 出港预报 (6-1 海关 6-2 边防) 7 随船单证出境申报 8 结关申报 9 出港确报(9-1 海关运输工具 9-2 海事)
        String url = "";
        String type = (String) object.get("type");
        FormBody.Builder formBody = new FormBody.Builder();//创建表单请求体
        String queryApplNum = (String) object.get("code");
        String queryBeginDate = (String) object.get("start_time");
        String queryEndDate = (String) object.get("end_time");
        Integer pageIndex = 0;
        Integer pageSize = 50;
        if(object.get("code")==null){
            queryApplNum = "";
        }
        if(object.get("pageIndex")!=null){
            pageIndex = (Integer) object.get("pageIndex");
        }
        if(object.get("pageSize")!=null){
            pageSize = (Integer) object.get("pageSize");
        }
        if("1".equals(type)){ // 进口岸申请
            // queryApplNum queryBeginDate queryEndDate
            url = "http://singlewindow.jseport.cn:7508/Ship/inport/BBusInpApplSw_listJson.action?source=1&queryShipZhName=&queryShipEnName=&queryApplNum="+queryApplNum+"&queryImo=&queryMmsi=&queryDeclareStatus=-1&queryApprOrg=-1&queryApplStatus=-1&queryBeginDate="+queryBeginDate+"&queryEndDate="+queryEndDate+"&applType=1";
            formBody.add("pageIndex",String.valueOf(pageIndex));
            formBody.add("pageSize",String.valueOf(pageSize));
            formBody.add("sortField","APPL_NUM");
            formBody.add("sortOrder","desc");
        }else if("2".equals(type)){ // 进港预报
            // queryApplNum queryBeginDate queryEndDate
            url = "http://singlewindow.jseport.cn:7508/Ship/iopinport/inport/BIopInpPdmSW_jsonList.action";
            formBody.add("pageIndex",String.valueOf(pageIndex));
            formBody.add("pageSize",String.valueOf(pageSize));
            formBody.add("sortField","CREATE_TIME");
            formBody.add("sortOrder","desc");
            formBody.add("queryEndDate",queryEndDate);
            formBody.add("queryBeginDate",queryBeginDate);
            formBody.add("queryApplStatus","-1");
            formBody.add("queryApprOrg","-1");
            formBody.add("queryDeclareStatus","-1");
            formBody.add("sql_appl_num",queryApplNum);
        }else if("3".equals(type)) { // 随船单证进境预报
            // queryApplNum queryBeginDate queryEndDate
            url = "http://singlewindow.jseport.cn:7508/Ship/custB_inport/CusInpPSPdm_jsonList.action?source=";
            formBody.add("pageIndex",String.valueOf(pageIndex));
            formBody.add("pageSize",String.valueOf(pageSize));
            formBody.add("sortField","UPDATE_TIME");
            formBody.add("sortOrder","desc");
            formBody.add("queryEndDate",queryEndDate);
            formBody.add("queryBeginDate",queryBeginDate);
            formBody.add("queryApplStatus","-1");
            formBody.add("queryApprOrg","cus");
            formBody.add("queryDeclareStatus","-1");
            formBody.add("queryPdeclNum",queryApplNum);
        }else if("4".equals(type)) { // 随船单证进境申报
            // queryApplNum queryBeginDate queryEndDate
            url = "http://singlewindow.jseport.cn:7508/Ship/custB_inport/CusInpSPdm_jsonList.action?source=";
            formBody.add("pageIndex",String.valueOf(pageIndex));
            formBody.add("pageSize",String.valueOf(pageSize));
            formBody.add("sortField","UPDATE_TIME");
            formBody.add("sortOrder","desc");
            formBody.add("queryEndDate",queryEndDate);
            formBody.add("queryBeginDate",queryBeginDate);
            formBody.add("queryApplStatus","-1");
            formBody.add("queryApprOrg","cus");
            formBody.add("queryDeclareStatus","-1");
            formBody.add("queryPdeclNum",queryApplNum);
        }else if("5".equals(type)){ // 进港确报
            // queryApplNum queryBeginDate queryEndDate
            url = "http://singlewindow.jseport.cn:7508/Ship/iopinport/inport/BIopInpOdmSW_jsonList.action";
            formBody.add("pageIndex",String.valueOf(pageIndex));
            formBody.add("pageSize",String.valueOf(pageSize));
            formBody.add("sortField","CREATE_TIME");
            formBody.add("sortOrder","desc");
            formBody.add("queryEndDate",queryEndDate);
            formBody.add("queryBeginDate",queryBeginDate);
            formBody.add("queryApplStatus","-1");
            formBody.add("queryApprOrg","-1");
            formBody.add("queryDeclareStatus","-1");
            formBody.add("queryBdeclNum",queryApplNum);
        }else if("6".equals(type)){ // 出港预报
            // queryApplNum queryBeginDate queryEndDate
            url = "http://singlewindow.jseport.cn:7508/Ship/iopoutport/outport/BIopOupPdSW_jsonList.action";
            formBody.add("pageIndex",String.valueOf(pageIndex));
            formBody.add("pageSize",String.valueOf(pageSize));
            formBody.add("sortField","CREATE_TIME");
            formBody.add("sortOrder","desc");
            formBody.add("queryEndDate",queryEndDate);
            formBody.add("queryBeginDate",queryBeginDate);
            formBody.add("queryApplStatus","-1");
            formBody.add("queryApprOrg","-1");
            formBody.add("queryDeclareStatus","-1");
            formBody.add("queryBdeclNum",queryApplNum);
        }else if("7".equals(type)) { // 随船单证出境申报
            // queryApplNum queryBeginDate queryEndDate
            url = "http://singlewindow.jseport.cn:7508/Ship/custB_outport/CusOupSCdm_jsonList.action?source=";
            formBody.add("pageIndex",String.valueOf(pageIndex));
            formBody.add("pageSize",String.valueOf(pageSize));
            formBody.add("sortField","UPDATE_TIME");
            formBody.add("sortOrder","desc");
            formBody.add("queryEndDate",queryEndDate);
            formBody.add("queryBeginDate",queryBeginDate);
            formBody.add("queryApplStatus","-1");
            formBody.add("queryApprOrg","cus");
            formBody.add("queryDeclareStatus","-1");
            formBody.add("queryPdeclNum",queryApplNum);
        }else if("8".equals(type)) { // 结关申报
            // queryApplNum queryBeginDate queryEndDate
            url = "http://singlewindow.jseport.cn:7508/Ship/custB_inport/BBusCusJgdm_listJson.action?applyType=1";
            formBody.add("pageIndex",String.valueOf(pageIndex));
            formBody.add("pageSize",String.valueOf(pageSize));
            formBody.add("sortField","B.UPDATE_TIME");
            formBody.add("sortOrder","desc");
            formBody.add("queryEndDate",queryEndDate);
            formBody.add("queryBeginDate",queryBeginDate);
            formBody.add("queryCriteria","");
            formBody.add("queryDeclareStatus","");
            formBody.add("queryPdeclNum",queryApplNum);
        }else if("9".equals(type)) { // 出港确报
            // queryApplNum queryBeginDate queryEndDate
            url = "http://singlewindow.jseport.cn:7508/Ship/iopoutport/outport/BIopOupOdmSW_jsonList.action";
            formBody.add("pageIndex",String.valueOf(pageIndex));
            formBody.add("pageSize",String.valueOf(pageSize));
            formBody.add("sortField","CREATE_TIME");
            formBody.add("sortOrder","desc");
            formBody.add("queryEndDate",queryEndDate);
            formBody.add("queryBeginDate",queryBeginDate);
            formBody.add("queryApplStatus","-1");
            formBody.add("queryApprOrg","-1");
            formBody.add("queryDeclareStatus","-1");
            formBody.add("queryBdeclNum",queryApplNum);
        }

        QueryWrapper<SysCookie> queryWrapper = new QueryWrapper<SysCookie>();
        queryWrapper.eq("type","11");
        ServiceImpl impl = (ServiceImpl) SpringContextUtils.getBean("sysCookieServiceImpl");
        SysCookie sysCookie =(SysCookie) impl.getOne(queryWrapper);
        String cookie = sysCookie.getCookie();
        OkHttpClient client = creteOkHttp();
        //获取字体编号
        URL urlStr = new URL(url);
        Request request = new Request.Builder().url(urlStr).
                    addHeader("Cookie", cookie)
                .addHeader("Host","singlewindow.jseport.cn:7508")
                .addHeader("Content-Type","application/x-www-form-urlencoded")
                .addHeader("User-Agent","Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/113.0.0.0 Safari/537.36")
                .post(formBody.build()).build();
        String jsong = null;
        try (Response response = client.newCall(request).execute()) {
            // 在这里，response.body().string() 会自动关闭 ResponseBody 的内部资源
            jsong = response.body().string();
            // 处理你的 jsong 字符串...
        } catch (IOException e) {
            log.error("HTTP请求失败", e);
        }
        JSONObject dd = JSONObject.parseObject(jsong);
        Integer total = dd.getInteger("total");
        List cc = (List) dd.get("data");
        if((pageIndex+1)*pageSize<total){
            object.put("pageIndex",pageIndex+1);
            List vv = guojihangxing(object);
            cc.addAll(vv);
        }
        return cc;
    }

    //    单一窗口船舶信息
    public static List danYiBoat(JSONObject object) throws IOException, ScriptException {
        // type 1 进口岸申请 2 进港预报(2-1 海关 2-2 边防) 3 随船单证进境预报 4 随船单证进境申报 5 进港确报 (5-1 海关 5-2 海事)
        // 6 出港预报 (6-1 海关 6-2 边防) 7 随船单证出境申报 8 结关申报 9 出港确报(9-1 海关运输工具 9-2 海事)
//        cdsDclType "0131" 进境(港)确报(边检) 0103 抵港确报动态(海关) 0102 抵港预报动态(海关) 0101 抵港航行计划(海关)
//        rcptStatus "060" 已通过 "020" 已申报
        String url = "";
        String type = (String) object.get("type");
        FormBody.Builder formBody = new FormBody.Builder();//创建表单请求体
        String queryApplNum = (String) object.get("code");
        String queryBeginDate = (String) object.get("start_time");
        String queryEndDate = (String) object.get("end_time");
        Integer pageIndex = 0;
        Integer pageSize = 10;
        if(object.get("code")==null){
            queryApplNum = "";
        }
        if(object.get("pageIndex")!=null){
            pageIndex = (Integer) object.get("pageIndex");
        }
        if(object.get("pageSize")!=null){
            pageSize = (Integer) object.get("pageSize");
        }
        Calendar cal = Calendar.getInstance();
        cal.setTime(new Date());
        cal.add(Calendar.DATE, 21);
        queryEndDate = DateUtil.format(cal.getTime(), DatePattern.NORM_DATE_FORMAT);
        cal.setTime(new Date());
        cal.add(Calendar.DATE, -14);
        queryBeginDate = DateUtil.format(cal.getTime(), DatePattern.NORM_DATE_FORMAT);
        if("2".equals(type)){ // 进港预报 进港确报
            // queryApplNum queryBeginDate queryEndDate
            url = "https://swapp.singlewindow.cn/cdsserver/sw/cds/water/querylist/queryOneBIDynamic?limit="+pageSize+"&offset="+(pageIndex*pageSize)+"&vesselnameCn=&vesselnameEn=&imoNo=&voyageIn=&voyageOut=&arrivalStartDate="+queryBeginDate+"&arrivalEndDate="+queryEndDate+"&arvlPortcd=&ioFlag=0&menuId=&cdsDclTypes=0101%2C0102%2C0103%2C0111%2C0112%2C0113%2C0114%2C0121%2C0115%2C0104%2C0123%2C0131%2C0116&_="+new Date().getTime();
        }else if("3".equals(type)) { // 随船单证进境预报 随船单证进境申报
            // queryApplNum queryBeginDate queryEndDate
            url = "https://swapp.singlewindow.cn/cdsserver/sw/cds/water/querylist/queryOneBIDocuments?limit="+pageSize+"&offset="+(pageIndex*pageSize)+"&vesselnameCn=&vesselnameEn=&imoNo=&voyageIn=&voyageOut=&arvlPortcd=&menuId=&arrivalStartDate="+queryBeginDate+"&arrivalEndDate="+queryEndDate+"&_="+new Date().getTime();
        }else if("6".equals(type)){ // 出港预报
            // queryApplNum queryBeginDate queryEndDate
            url = "https://swapp.singlewindow.cn/cdsserver/sw/cds/water/querylist/queryOneBEDynamic?limit="+pageSize+"&offset="+(pageIndex*pageSize)+"&vesselnameCn=&vesselnameEn=&imoNo=&voyageIn=&voyageOut=&arvlPortcd=&departureStartDate="+queryBeginDate+"&departureEndDate="+queryEndDate+"&ioFlag=1&menuId=&cdsDclTypes=0301%2C0302%2C0312%2C0321&_="+new Date().getTime();
        }else if("7".equals(type)) { // 随船单证出境申报
            // queryApplNum queryBeginDate queryEndDate
            url = "https://swapp.singlewindow.cn/cdsserver/sw/cds/water/querylist/queryOneBEDocuments?limit="+pageSize+"&offset="+(pageIndex*pageSize)+"&vesselnameCn=&vesselnameEn=&imoNo=&voyageIn=&voyageOut=&arvlPortcd=&menuId=&departureStartDate="+queryBeginDate+"&departureEndDate="+queryEndDate+"&_="+new Date().getTime();
        }else if("8".equals(type)) { // 结关申报
            // queryApplNum queryBeginDate queryEndDate
            cal.setTime(new Date());
            cal.add(Calendar.DATE, 0);
            queryEndDate = DateUtil.format(cal.getTime(), DatePattern.NORM_DATE_FORMAT);
            cal.setTime(new Date());
            cal.add(Calendar.DATE, -7);
            queryBeginDate = DateUtil.format(cal.getTime(), DatePattern.NORM_DATE_FORMAT);
            url = "https://swapp.singlewindow.cn/cdsserver//sw/cds/water/record/queryClientRecord?limit="+pageSize+"&offset="+(pageIndex*pageSize)+"&objJson=%7B%22imoNo%22%3A%22%22%2C%22indbStartTime%22%3A%22"+queryBeginDate+"%22%2C%22indbEndTime%22%3A%22"+queryEndDate+"%22%7D&_="+new Date().getTime();
        }else if("9".equals(type)) { // 出港确报
            // queryApplNum queryBeginDate queryEndDate
            url = "http://singlewindow.jseport.cn:7508/Ship/iopoutport/outport/BIopOupOdmSW_jsonList.action";
            formBody.add("pageIndex",String.valueOf(pageIndex));
            formBody.add("pageSize",String.valueOf(pageSize));
            formBody.add("sortField","CREATE_TIME");
            formBody.add("sortOrder","desc");
            formBody.add("queryEndDate",queryEndDate);
            formBody.add("queryBeginDate",queryBeginDate);
            formBody.add("queryApplStatus","-1");
            formBody.add("queryApprOrg","-1");
            formBody.add("queryDeclareStatus","-1");
            formBody.add("queryBdeclNum",queryApplNum);
        }

        QueryWrapper<SysCookie> queryWrapper = new QueryWrapper<SysCookie>();
        queryWrapper.eq("type","25");
        ServiceImpl impl = (ServiceImpl) SpringContextUtils.getBean("sysCookieServiceImpl");
        SysCookie sysCookie =(SysCookie) impl.getOne(queryWrapper);
        String cookie = sysCookie.getCookie();
        OkHttpClient client = creteOkHttp();
        //获取字体编号
        URL urlStr = new URL(url);
        Request request = new Request.Builder().url(urlStr).
                addHeader("Cookie", cookie)
                .addHeader("Accept","application/json, text/javascript, */*; q=0.01")
                .addHeader("Accept-Encoding","gzip, deflate, br, zstd")
                .addHeader("Accept-Language","zh-CN,zh;q=0.9")
                .addHeader("Content-Type","application/json")
                .addHeader("Host","swapp.singlewindow.cn")
                .addHeader("User-Agent","Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/113.0.0.0 Safari/537.36")
                .get().build();
        String jj = null;
        try (Response response = client.newCall(request).execute()) {
            // 在这里，response.body().string() 会自动关闭 ResponseBody 的内部资源
            jj = response.body().string();
            // 处理你的 jsong 字符串...
        } catch (IOException e) {
            log.error("HTTP请求失败", e);
        }
        if(!"8".equals(type)){
            jj = BoatCipher.loadMenuTypeStr(jj.substring(1,jj.length()-1));
            // 查询解密参宿和
            queryWrapper.clear();
            queryWrapper.eq("type","26");
            sysCookie =(SysCookie) impl.getOne(queryWrapper);
            jj = jj.replace(sysCookie.getCookie(),"");
        }
        JSONObject dd = JSONObject.parseObject(jj);
        Integer total = dd.getInteger("total");
        List cc = (List) dd.get("rows");
        if((pageIndex+1)*pageSize<total){
            object.put("pageIndex",pageIndex+1);
            List vv = danYiBoat(object);
            cc.addAll(vv);
        }
        return cc;
    }

    // 单一窗口船舶回执信息
    public static List danYiBoatHuiZhi(JSONObject object) throws IOException, ScriptException {
        // type 1 进口岸申请 2 进港预报(2-1 海关 2-2 边防) 3 随船单证进境预报 4 随船单证进境申报 5 进港确报 (5-1 海关 5-2 海事)
        // 6 出港预报 (6-1 海关 6-2 边防) 7 随船单证出境申报 8 结关申报 9 出港确报(9-1 海关运输工具 9-2 海事)
//        cdsDclType "0131" 进境(港)确报(边检) 0103 抵港确报动态(海关) 0102 抵港预报动态(海关) 0101 抵港航行计划(海关)
//        rcptStatus "060" 已通过 "020" 已申报
        String url = "";
        String type = (String) object.get("type");
        String iprtTmpId = (String) object.get("iprtTmpId");
        FormBody.Builder formBody = new FormBody.Builder();//创建表单请求体
        String queryApplNum = (String) object.get("code");
        String queryBeginDate = (String) object.get("start_time");
        String queryEndDate = (String) object.get("end_time");
        Integer pageIndex = 0;
        Integer pageSize = 10;
        if(object.get("code")==null){
            queryApplNum = "";
        }
        if(object.get("pageIndex")!=null){
            pageIndex = (Integer) object.get("pageIndex");
        }
        if(object.get("pageSize")!=null){
            pageSize = (Integer) object.get("pageSize");
        }
        if("2".equals(type)){ // 进港预报 进港确报
            // queryApplNum queryBeginDate queryEndDate
            url = "https://swapp.singlewindow.cn/cdsserver/sw/cds/water/accin/queryBAccinDeclare?limit="+pageSize+"&offset="+(pageIndex*pageSize)+"&iprtTmpId="+iprtTmpId+"&iprtDclId=&cdsDclType=%5B%220101%22%2C%220102%22%2C%220103%22%2C%220111%22%2C%220112%22%2C%220113%22%2C%220114%22%2C%220121%22%2C%220115%22%2C%220104%22%2C%220123%22%2C%220131%22%2C%220116%22%5D&_="+new Date().getTime();
        }else if("3".equals(type)) { // 随船单证进境预报 随船单证进境申报
            // queryApplNum queryBeginDate queryEndDate
            url = "https://swapp.singlewindow.cn/cdsserver/sw/cds/water/documents/queryBDocumentsHistory?limit="+pageSize+"&offset="+(pageIndex*pageSize)+"&iprtTmpId="+iprtTmpId+"&ioFlag=0&cdsDclTypes=%5B%220113%22%2C%220114%22%2C%220105%22%2C%220106%22%2C%220107%22%2C%220121%22%2C%220131%22%2C%220116%22%2C%220108%22%2C%220132%22%5D&_="+new Date().getTime();
        }else if("6".equals(type)){ // 出港预报
            // queryApplNum queryBeginDate queryEndDate
            url = "https://swapp.singlewindow.cn/cdsserver/sw/cds/water/accin/queryBAccinDeclare?limit="+pageSize+"&offset="+(pageIndex*pageSize)+"&iprtTmpId="+iprtTmpId+"&cdsDclType=%5B%220312%22%2C%220301%22%2C%220302%22%2C%220313%22%2C%220316%22%2C%220304%22%2C%220321%22%2C%220331%22%2C%220321%22%5D&_="+new Date().getTime();
        }else if("7".equals(type)) { // 随船单证出境申报
            // queryApplNum queryBeginDate queryEndDate
            url = "https://swapp.singlewindow.cn/cdsserver/sw/cds/water/documents/queryBDocumentsHistory?limit="+pageSize+"&offset="+(pageIndex*pageSize)+"&iprtTmpId="+iprtTmpId+"&ioFlag=1&cdsDclTypes=%5B%220306%22%2C%220307%22%2C%220313%22%2C%220321%22%2C%220331%22%2C%220316%22%2C%220308%22%2C%220332%22%2C%220309%22%5D&_="+new Date().getTime();
        }else if("8".equals(type)) { // 结关申报
            // queryApplNum queryBeginDate queryEndDate
            url = "http://singlewindow.jseport.cn:7508/Ship/custB_inport/BBusCusJgdm_listJson.action?applyType=1";
            formBody.add("pageIndex",String.valueOf(pageIndex));
            formBody.add("pageSize",String.valueOf(pageSize));
            formBody.add("sortField","B.UPDATE_TIME");
            formBody.add("sortOrder","desc");
            formBody.add("queryEndDate",queryEndDate);
            formBody.add("queryBeginDate",queryBeginDate);
            formBody.add("queryCriteria","");
            formBody.add("queryDeclareStatus","");
            formBody.add("queryPdeclNum",queryApplNum);
        }else if("9".equals(type)) { // 出港确报
            // queryApplNum queryBeginDate queryEndDate
            url = "http://singlewindow.jseport.cn:7508/Ship/iopoutport/outport/BIopOupOdmSW_jsonList.action";
            formBody.add("pageIndex",String.valueOf(pageIndex));
            formBody.add("pageSize",String.valueOf(pageSize));
            formBody.add("sortField","CREATE_TIME");
            formBody.add("sortOrder","desc");
            formBody.add("queryEndDate",queryEndDate);
            formBody.add("queryBeginDate",queryBeginDate);
            formBody.add("queryApplStatus","-1");
            formBody.add("queryApprOrg","-1");
            formBody.add("queryDeclareStatus","-1");
            formBody.add("queryBdeclNum",queryApplNum);
        }

        QueryWrapper<SysCookie> queryWrapper = new QueryWrapper<SysCookie>();
        queryWrapper.eq("type","25");
        ServiceImpl impl = (ServiceImpl) SpringContextUtils.getBean("sysCookieServiceImpl");
        SysCookie sysCookie =(SysCookie) impl.getOne(queryWrapper);
        String cookie = sysCookie.getCookie();
        OkHttpClient client = creteOkHttp();
        //获取字体编号
        URL urlStr = new URL(url);
        Request request = new Request.Builder().url(urlStr).
                addHeader("Cookie", cookie)
                .addHeader("Accept","application/json, text/javascript, */*; q=0.01")
                .addHeader("Accept-Encoding","gzip, deflate, br, zstd")
                .addHeader("Accept-Language","zh-CN,zh;q=0.9")
                .addHeader("Content-Type","application/json")
                .addHeader("Host","swapp.singlewindow.cn")
                .addHeader("User-Agent","Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/113.0.0.0 Safari/537.36")
                .get().build();
        String jj = null;
        try (Response response = client.newCall(request).execute()) {
            // 在这里，response.body().string() 会自动关闭 ResponseBody 的内部资源
            jj = response.body().string();
            // 处理你的 jsong 字符串...
        } catch (IOException e) {
            log.error("HTTP请求失败", e);
        }

        JSONObject dd = JSONObject.parseObject(jj);
        Integer total = dd.getInteger("total");
        List cc = (List) dd.get("rows");
        if((pageIndex+1)*pageSize<total){
            object.put("pageIndex",pageIndex+1);
            List vv = danYiBoat(object);
            cc.addAll(vv);
        }
        return cc;
    }

    public static String shanghaiToUtc(String originalTime) {
        // 原始时间（北京时间）
//        String originalTime = "2024-02-03 00:00:00";

        // 定义时间格式
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

        // 解析为 LocalDateTime 对象
        LocalDateTime localDateTime = LocalDateTime.parse(originalTime, formatter);

        // 将 LocalDateTime 转为北京时区的 ZonedDateTime
        ZonedDateTime beijingTime = localDateTime.atZone(ZoneId.of("Asia/Shanghai"));

        // 转换为 UTC 时区
        ZonedDateTime utcTime = beijingTime.withZoneSameInstant(ZoneId.of("UTC"));

        // 格式化为 ISO 8601 格式
        String iso8601Time = utcTime.truncatedTo(ChronoUnit.SECONDS).format(DateTimeFormatter.ISO_INSTANT);

        // 输出结果
        System.out.println("UTC 时间 (ISO 8601): " + iso8601Time);
        return iso8601Time;
    }
    // 通州湾船务
    public static List<Map> tongzhouwan(JSONObject object) throws IOException, ScriptException {
        // type 10 船舶资料 11 我的船舶 12 进港申请 13 出港申请
        String url = "";
        String type = (String) object.get("type");
        String queryBeginDate = (String) object.get("start_time");
        String queryEndDate = (String) object.get("end_time");
        Integer pageNum = 1;
        Integer pageSize = 100;
        if(object.get("pageNum")!=null){
            pageNum = (Integer) object.get("pageNum");
        }
        if(object.get("pageSize")!=null){
            pageSize = (Integer) object.get("pageSize");
        }
        if("10".equals(type)){ // 船舶资料
            // queryApplNum queryBeginDate queryEndDate
            url = "https://tzwnew.ctticyun.com/enterprise/api/form_approval/query?main_form=masterdata_ships&page="+pageNum+"&limit=10&orderby=id&order=desc&org_id=1000094";
        }else if("11".equals(type)){ // 我的船舶
            // queryApplNum queryBeginDate queryEndDate
            url = "https://tzwnew.ctticyun.com/enterprise/api/form_approval/query?main_form=ships_org_rel&page="+pageNum+"&limit=10&orderby=id&order=desc&org_id=1000094";
        }else if("12".equals(type)){ // 进港申请
            // queryApplNum queryBeginDate queryEndDate
            url = "https://tzwnew.ctticyun.com/enterprise/api/sub_navigation/plan/list?page="+pageNum+"&limit=10&orderby=id&order=desc&type=1&ctime_start="+shanghaiToUtc(queryBeginDate+" 00:00:00")+"&ctime_end="+shanghaiToUtc(queryEndDate+" 00:00:00");
        }else if("13".equals(type)){ // 出港申请
            // queryApplNum queryBeginDate queryEndDate
            url = "https://tzwnew.ctticyun.com/enterprise/api/sub_navigation/plan/list?page="+pageNum+"&limit=10&orderby=id&order=desc&type=2&ctime_start="+shanghaiToUtc(queryBeginDate+" 00:00:00")+"&ctime_end="+shanghaiToUtc(queryEndDate+" 00:00:00");
        }

        QueryWrapper<SysCookie> queryWrapper = new QueryWrapper<SysCookie>();
        queryWrapper.eq("type","12");
        ServiceImpl impl = (ServiceImpl) SpringContextUtils.getBean("sysCookieServiceImpl");
        SysCookie sysCookie =(SysCookie) impl.getOne(queryWrapper);
        String cookie = sysCookie.getCookie();
        OkHttpClient client = creteOkHttp();
        //获取字体编号
        URL urlStr = new URL(url);
        Request request = new Request.Builder().url(urlStr).
                addHeader("X-Token", cookie)
                .addHeader("User-Agent","Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/113.0.0.0 Safari/537.36")
                .get().build();
        String jj = null;
        try (Response response = client.newCall(request).execute()) {
            // 在这里，response.body().string() 会自动关闭 ResponseBody 的内部资源
            jj = response.body().string();
            // 处理你的 jsong 字符串...
        } catch (IOException e) {
            log.error("HTTP请求失败", e);
        }
        JSONObject dd = JSONObject.parseObject(jj);
        JSONObject nn = (JSONObject) dd.get("data");
        List cc;
        if(!"10".equals(type)&&!"11".equals(type)){
            Integer totalPages = nn.getInteger("total");
            cc = (List) nn.get("list");
            if(pageNum<totalPages){
                object.put("pageNum",pageNum+1);
                List vv = tongzhouwan(object);
                cc.addAll(vv);
            }
        }else{
            cc = (List) nn.get("data");
        }
        return cc;
    }
    private static String[] appendArguments(String[] command, String[] arguments) {
        String[] result = new String[command.length + arguments.length];
        System.arraycopy(command, 0, result, 0, command.length);
        System.arraycopy(arguments, 0, result, command.length, arguments.length);
        return result;
    }
    public static boolean checkCDriveExists(String c) {
        File cDrive = new File(c+":\\");
        return cDrive.exists() && cDrive.isDirectory();
    }
    public static String MuData_KXC(String fileName,String data,String key) throws ScriptException, IOException, URISyntaxException {
        // 引入js文件
//        ScriptEngineManager manager = new ScriptEngineManager();
//        ScriptEngine script = manager.getEngineByName("JavaScript");
//        ClassPathResource classPathResource = new ClassPathResource("static/hezhu.js");
//        InputStream stream = classPathResource.getStream();
//        InputStreamReader reader = new InputStreamReader(stream);
//        // 使用 ScriptEngine eval() 方法运行加载的脚本
//        script.eval(reader);
//        reader.close();
//        // 调用 JavaScript 文件中的函数
//        Object d = script.eval("MuData_KXC('"+data+"','"+key+"')");
//        return d+"";
        // 方法名和参数
        String filePath = "C:\\"+UUID.randomUUID().toString()+".txt";
        try (FileWriter writer = new FileWriter(filePath)) {
            writer.write(data);
            System.out.println("内容已成功写入文件：" + filePath);
        } catch (IOException e) {
            e.printStackTrace();
        }
        String methodName = "MuData_KXC";
        String[] methodArgs = {filePath,key};
//        ClassPathResource classPathResource = new ClassPathResource("static/"+fileName);
        // 构建Node.js命令行
//        URL url = classPathResource.getUrl();
//        String absolutePath = new File(url.toURI()).getAbsolutePath(); // 转换为 File 对象
        String absolutePath = "D:\\"+fileName;
        if (!checkCDriveExists("D")){
            absolutePath = "C:\\"+fileName;
        }
        String[] command = new String[]{"node", absolutePath, methodName};
        command = appendArguments(command, methodArgs);

        // 启动Node.js进程
        ProcessBuilder processBuilder = new ProcessBuilder(command);
        processBuilder.redirectErrorStream(true);
        Process process = processBuilder.start();

        // 获取Node.js的输出
        StringBuilder linesBuilder = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
            String line;
            while ((line = reader.readLine()) != null) {
                linesBuilder.append(line);
            }
        }
        String lines = linesBuilder.toString(); // 最后一次性生成 String

        StringBuilder errorBuilder = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getErrorStream()))) {
            String line;
            while ((line = reader.readLine()) != null) {
                errorBuilder.append(line);
            }
        }
        String lines1 = errorBuilder.toString(); // 最后一次性生成 String
        deleteFile(filePath);
        return lines;
    }

    public static String generateAuthCode() {
        StringBuilder sb = new StringBuilder(CODE_LENGTH);
        Random random = new Random();
        for (int i = 0; i < CODE_LENGTH; i++) {
            int index = random.nextInt(CHARACTERS.length());
            sb.append(CHARACTERS.charAt(index));
        }
        return sb.toString();
    }



    public static List<List<String>>  getTimeRange(String start_time,String end_time) {
        // 定义起始日期和结束日期
        LocalDate startDate = LocalDate.parse(start_time);
        LocalDate endDate = LocalDate.parse(end_time);

        // 计算区间
        List<LocalDate[]> ranges = new ArrayList<>();
        LocalDate currentDate = startDate;
        while (currentDate.isBefore(endDate)) {
            LocalDate nextDate = currentDate.plusMonths(6);
            if (nextDate.isAfter(endDate)) {
                nextDate = endDate;
            }
            ranges.add(new LocalDate[]{currentDate, nextDate});
            currentDate = nextDate.plusDays(1); // 移动到下一个区间的第一天
        }
        if (currentDate.isEqual(endDate)){
            ranges.add(new LocalDate[]{currentDate, endDate});
        }

        // 打印区间
        List<List<String>> cd = new ArrayList<>();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        for (int i = 0; i < ranges.size(); i++) {
            LocalDate[] range = ranges.get(i);
            List n = new ArrayList();
            n.add(formatter.format(range[0]));
            n.add(formatter.format(range[1]));
            cd.add(n);
            System.out.println("区间 " + (i + 1) + ": " + formatter.format(range[0]) + " 至 " + formatter.format(range[1]));
        }
        return cd;
    }
    public static List<List<String>>  getTimeRange(String start_time,String end_time,int nn) {
        // 定义起始日期和结束日期
        LocalDate startDate = LocalDate.parse(start_time);
        LocalDate endDate = LocalDate.parse(end_time);

        // 计算区间
        List<LocalDate[]> ranges = new ArrayList<>();
        LocalDate currentDate = startDate;
        while (currentDate.isBefore(endDate)) {
            LocalDate nextDate = currentDate.plusMonths(nn);
            if (nextDate.isAfter(endDate)) {
                nextDate = endDate;
            }
            ranges.add(new LocalDate[]{currentDate, nextDate});
            currentDate = nextDate.plusDays(1); // 移动到下一个区间的第一天
        }
        if (currentDate.isEqual(endDate)){
            ranges.add(new LocalDate[]{currentDate, endDate});
        }

        // 打印区间
        List<List<String>> cd = new ArrayList<>();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        for (int i = 0; i < ranges.size(); i++) {
            LocalDate[] range = ranges.get(i);
            List n = new ArrayList();
            n.add(formatter.format(range[0]));
            n.add(formatter.format(range[1]));
            cd.add(n);
            System.out.println("区间 " + (i + 1) + ": " + formatter.format(range[0]) + " 至 " + formatter.format(range[1]));
        }
        return cd;
    }

    public static String getMacAddress() {
        try {
            // 获取所有网络接口
            Enumeration<NetworkInterface> networkInterfaces = NetworkInterface.getNetworkInterfaces();

            while (networkInterfaces.hasMoreElements()) {
                NetworkInterface networkInterface = networkInterfaces.nextElement();

                // 跳过回环接口和虚拟接口
                if (networkInterface.isLoopback() || networkInterface.isVirtual() || !networkInterface.isUp()) {
                    continue;
                }

                // 获取MAC地址字节数组
                byte[] macBytes = networkInterface.getHardwareAddress();
                if (macBytes != null && macBytes.length > 0) {
                    // 将字节数组转换为十六进制字符串
                    StringBuilder macBuilder = new StringBuilder();
                    for (int i = 0; i < macBytes.length; i++) {
                        macBuilder.append(String.format("%02X", macBytes[i]));
                        if (i < macBytes.length - 1) {
                            macBuilder.append("-");
                        }
                    }
                    return macBuilder.toString();
                }
            }
        } catch (SocketException e) {
            e.printStackTrace();
        }

        return "00-00-00-00-00-00"; // 默认返回值
    }

    public static String calculate90DaysBeforeFromDate(Date endDate) {
        // 将java.util.Date转换为java.time.LocalDate
        LocalDate localEndDate = endDate.toInstant()
                .atZone(java.time.ZoneId.systemDefault())
                .toLocalDate();

        // 计算90天前的日期（包含当天：减去89天）
        LocalDate startDate = localEndDate.minusDays(90);

        // 格式化并返回结果
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyyMMdd");
        return startDate.format(formatter);
    }

    public static void main(String[] args) throws ScriptException, IOException, ParseException, URISyntaxException {
//        String data = "IiKLnKR2HZJzHbShawzRa0r6ujZWKevIr7a311m+IG7VWTKr8k/ptYNrEDcMMpUlN/1YDxbVvT0GrmU5gcEkoiEWpmGCQH/k+BXXYmcyWZdZjMJmMrXrb16sdZUQg2+UcUR9DAP75yuqPM30KFGT3IipRnA0sDMPkP2LsckXHPD3P1lXMVzhz86Z+t8wvY3UHA4HS1FT55cG9gwljn+GVYIA9IMhzvRvpYFNvQ3aV17smxxq75B78XqckXm0yM4bBOyxViX9FWFLlMxoumMm5YDwxZ+4p2E1rZ0msJ/r5D1V3z0ElZiV7oQvnvO7eEyPseDVhSAxGwCv0euiV6+l7GtCewiAKGmPQQD+iaQddPVdhW3pjJIA0ix2jQNhimSRm1KaGrRbW7bFSClM4Jbcf87hnHAy1XjgvWbqE5d8meF2C1d1SuidNiK488tJ19mVGiAoXak21gOnTwQwkvpeI8wXbcvU1XJuD4yTuP0rCOVCnV2PukO4QnUIYPgbwFKDb0icEJd49A9V2fpZktrRXK17wXVoYNqk34H+qDQin7CLpCSw186jthLW9cU5yH++IfUXi84LlV0JxRSsFOaCcYhwJZgshr5H0u9DweOeDI5+j8HLkuFBdj8ySC+PaDbSFDHVE4n839I77KKJIui5HAT9dXV8GaJdSzNSqWUr+EA1u1EkpxMP6i+Vf5Q3Wv8Nnb0MuM9EQf+JSXzsvD7z/87pujXA2slNFf2hUgZBilE/MR0a+G3hblpcnqe/HPqz/IjcMImFZ/N3leNDHQYqEGg0eZyf1q0lZmRmzQgnS7aRVd5k3Bl0OYwyzdbtILFjFem5iG/2ZFG2iTfQ2FpTdCTpMO/FgxgiY7n+MC3c4PssYSO9draN3FOn3nBJmk9v";
//        System.out.println(nodeParse("MuData_KXC_HEZHU", data, "Gz4ynghQgGMx92jW"));
//        Object tokenObject = nodeParse("hex_md5","token","");
//        String token = nodeParse("abc", (String) tokenObject,(String) tokenObject);
//        System.out.println(tokenObject);
//        System.out.println(token);
    }
}

