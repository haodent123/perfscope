package org.jeecg.modules.demo.rpa.service.impl;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUnit;
import cn.hutool.core.date.DateUtil;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONException;
import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import io.swagger.util.Json;
import jnr.ffi.annotations.In;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;

import java.io.*;
import java.math.BigDecimal;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import org.apache.commons.io.FileUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.logging.log4j.util.Strings;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.crazycake.shiro.RedisClusterManager;
import org.jeecg.common.system.query.QueryGenerator;
import org.jeecg.common.system.vo.DictModel;
import org.jeecg.common.util.DateUtils;
import org.jeecg.common.util.RedisUtil;
import org.jeecg.common.util.SpringContextUtils;
import org.jeecg.common.util.oConvertUtils;
import org.jeecg.modules.demo.boxtransportation.boxtransportationrecord.entity.BoxTransportationRecord;
import org.jeecg.modules.demo.canadatrade.canadatraderecord.entity.CanadaTradeRecord;
import org.jeecg.modules.demo.commandcenter.entity.CommandCenter;
import org.jeecg.modules.demo.commandcenterrecord.entity.CommandCenterRecord;
import org.jeecg.modules.demo.customs.customsrecord.entity.CustomsRecord;
import org.jeecg.modules.demo.documents.documentrecord.entity.DocumentRecord;
import org.jeecg.modules.demo.file.filetrainingtemplate.entity.FileTrainingTemplate;
import org.jeecg.modules.demo.hezhu.hezhu.entity.Hezhu;
import org.jeecg.modules.demo.hezhu.hezhudetail.entity.HezhuDetail;
import org.jeecg.modules.demo.imports.importrecord.entity.ImportRecord;
import org.jeecg.modules.demo.overseas.agentclassification.entity.AgentClassification;
import org.jeecg.modules.demo.overseas.agentclassification.mapper.AgentClassificationMapper;
import org.jeecg.modules.demo.overseas.agentcontact.entity.AgentContact;
import org.jeecg.modules.demo.overseas.agentemailmanage.entity.AgentEmailManage;
import org.jeecg.modules.demo.overseas.promotionagent.entity.PromotionAgent;
import org.jeecg.modules.demo.overseas.promotionagentconcat.entity.PromotionAgentConcat;
import org.jeecg.modules.demo.overseas.shipping.entity.Shipping;
import org.jeecg.modules.demo.rpa.entity.Rpa;
import org.jeecg.modules.demo.rpa.entity.TaxSyncJob;
import org.jeecg.modules.demo.rpa.entity.TaxSyncRow;
import org.jeecg.modules.demo.rpa.entity.TaxSyncTaskRecord;
import org.jeecg.modules.demo.rpa.mapper.RpaMapper;
import org.jeecg.modules.demo.rpa.mapper.TaxSyncJobMapper;
import org.jeecg.modules.demo.rpa.mapper.TaxSyncRowMapper;
import org.jeecg.modules.demo.rpa.mapper.TaxSyncTaskRecordMapper;
import org.jeecg.modules.demo.rpa.model.tax.TaxDataRequest;
import org.jeecg.modules.demo.rpa.model.tax.TaxDateRange;
import org.jeecg.modules.demo.rpa.model.tax.TaxQueryItemResult;
import org.jeecg.modules.demo.rpa.model.tax.TaxQueryTask;
import org.jeecg.modules.demo.rpa.service.IRpaService;
import org.jeecg.modules.demo.rpa.service.tax.TaxDataSupport;
import org.jeecg.modules.demo.supervise.superviserecord.entity.SuperviseRecord;
import org.jeecg.modules.demo.syscookie.entity.SysCookie;

import org.jeecg.modules.demo.tb.customsdeclaration.entity.CustomsDeclaration;
import org.jeecg.modules.demo.tb.tbdatarecord.entity.TbDataRecord;
import org.jeecg.modules.utils.*;
import org.jeecg.modules.utils.danyi.CommonCipher;
import org.jeecg.modules.utils.danyi.FeeCipher;
import org.python.antlr.ast.Str;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.script.ScriptException;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;
import java.util.stream.Collectors;

import static org.jeecg.modules.utils.common.ip;

/**
 * @Description: 指令中心
 * @Author: jeecg-boot
 * @Date: 2022-10-25
 * @Version: V1.0
 */
@Service
@Slf4j
public class RpaServiceImpl extends ServiceImpl<RpaMapper, Rpa> implements IRpaService {
    static final int TAX_PAGE_SIZE = TaxDataSupport.TAX_PAGE_SIZE;
    private static final int TAX_RESULT_DEFAULT_PAGE_SIZE = 20;
    private static final int TAX_RESULT_MAX_PAGE_SIZE = 200;
    private static final long TAX_DETAIL_MIN_INTERVAL_MS = 5000L;
    private static final int TAX_DETAIL_PROGRESS_LOG_INTERVAL = 20;
    private static final String TAX_JOB_STATUS_QUEUED = "queued";
    private static final String TAX_JOB_STATUS_RUNNING = "running";
    private static final String TAX_JOB_STATUS_SUCCESS = "success";
    private static final String TAX_JOB_STATUS_PARTIAL = "partial";
    private static final String TAX_JOB_STATUS_FAILED = "failed";
    private static final String TAX_TASK_STATUS_QUEUED = "queued";
    private static final String TAX_TASK_STATUS_RUNNING = "running";
    private static final String TAX_TASK_STATUS_MAIN_DONE = "main_done";
    private static final String TAX_TASK_STATUS_SUCCESS = "success";
    private static final String TAX_TASK_STATUS_PARTIAL = "partial";
    private static final String TAX_TASK_STATUS_FAILED = "failed";
    private static final Object TAX_DETAIL_THROTTLE_LOCK = new Object();
    private static long taxDetailLastRequestAtMs = 0L;
    private static final Map<String, String> taxSyncCompanyJobMap = new ConcurrentHashMap<String, String>();
    private static final int TAX_DECRYPT_DEBUG_ATTEMPTS = 3;
    private static final Pattern TAX_UUID_PATTERN = Pattern.compile("(?i)[0-9a-f]{8}-(?:[0-9a-f]{4}-){3}[0-9a-f]{12}");
    private static final Set<String> TAX_UUID_KEEP_FIELDS = new LinkedHashSet<String>(Arrays.asList("requestId", "traceId"));
    private static final String TAX_UUID_TOKEN_PREFIX = "__TAX_UUID_TOKEN_";
    private static final String TAX_UUID_TOKEN_SUFFIX = "__";
    private static final Path FAILED_TAX_PAGE_DIRECTORY = Paths.get("F:/workspace/rpa_control/docs/tax-sync/failed-tax-pages");
    @Autowired
    private RpaMapper rpaMapper;
    @Autowired
    private TaxSyncJobMapper taxSyncJobMapper;
    @Autowired
    private TaxSyncTaskRecordMapper taxSyncTaskRecordMapper;
    @Autowired
    private TaxSyncRowMapper taxSyncRowMapper;
    @Autowired
    private RedisUtil redisUtil;
    @Autowired
    private AgentClassificationMapper agentClassificationMapper;
    private static AgentClassificationMapper agentClassification;
    private static String appid = "20231222001918480";
    private static String appkey = "aYUirDFXQhGTSOjRdZFr";
    private static final String TRANS_API_HOST = "http://api.fanyi.baidu.com/api/trans/vip/translate";

    @Override
    public int commonSaveOrUpdate(String sql) {
        return rpaMapper.commonSaveOrUpdate(sql);
    }

    @Override
    public Object commonList(String sql) {
        return rpaMapper.commonList(sql);
    }

    @Override
    public Object commonOne(String sql) {
        return rpaMapper.commonOne(sql);
    }

    //    public static String ip = "http://127.0.0.1:8080/ld_server/";
    public static String boxTransportaionUrl = ip + "ICommonApi.do?getExportBusiness";
    public static String getLogistics = ip + "ICommonApi.do?getLogistics";

    public static String replaceTLD(String companyName) {
        companyName = companyName.toLowerCase().replace(" ltd.", "");
        companyName = companyName.replace(" ltd", "");
        companyName = companyName.replace("ltd.", "");
        companyName = companyName.replace("ltd", "");
        companyName = companyName.replace("'", "\\'");
        return companyName;
    }

    public static boolean checkSpeed(JSONObject data) {
        if (cardSpeedMap.get(data.get("type")) == null) {
            cardSpeedMap.put(data.get("type") + "", new Date());
        } else {
            Long seconds = DateUtil.between(cardSpeedMap.get(data.get("type")), new Date(), DateUnit.SECOND, false);
            if (seconds < 5) {
                return true;
            }
        }
        return false;
    }
    public static boolean checkSpeed(Map data) {
        if (cardSpeedMap.get(data.get("type")) == null) {
            cardSpeedMap.put(data.get("type") + "", new Date());
        } else {
            Long seconds = DateUtil.between(cardSpeedMap.get(data.get("type")), new Date(), DateUnit.SECOND, false);
            if (seconds < 5) {
                return true;
            }
        }
        return false;
    }
    public static boolean checkSpeedFile(JSONObject data) {
        if (cardSpeedMap.get(data.get("type")) == null) {
            cardSpeedMap.put(data.get("type") + "", new Date());
        } else {
            Long seconds = DateUtil.between(cardSpeedMap.get(data.get("type")), new Date(), DateUnit.SECOND, false);
            if (seconds < 2) {
                return true;
            }
        }
        return false;
    }

    public static boolean crossing(Map current, Map other, String dn, String pcdn) {
        float w = (float) ((dn.indexOf("：") + 0.0) / (dn.length() + 0.0) * Float.valueOf(current.get("width") + ""));
        Map copylocation = JSONObject.parseObject(JSON.toJSONString(current));
        copylocation.put("width", w);

        w = (float) ((pcdn.indexOf("：") + 0.0) / (pcdn.length() + 0.0) * Float.valueOf(other.get("width") + ""));
        Map copyother = JSONObject.parseObject(JSON.toJSONString(other));
        if (pcdn.contains("：")) {
            copyother.put("width", w);
        }
        if (Math.abs(Float.valueOf(copylocation.get("left") + "") - Float.valueOf(copyother.get("left") + "")) < 5) {
            return true;
        } else if (Math.abs(Float.valueOf(copylocation.get("left") + "") + Float.valueOf(copylocation.get("width") + "") - Float.valueOf(copyother.get("left") + "") - Float.valueOf(copyother.get("width") + "")) < 5) {
            return true;
        }
        return false;
    }

    public static boolean contentCrossing(Map current, Map other, String dn, String pcdn) {
        float w = (float) ((dn.indexOf("：") + 0.0) / (dn.length() + 0.0) * Float.valueOf(current.get("width") + ""));
        Map copylocation = JSONObject.parseObject(JSON.toJSONString(current));
        copylocation.put("width", w);

        w = (float) ((pcdn.indexOf("：") + 0.0) / (pcdn.length() + 0.0) * Float.valueOf(other.get("width") + ""));
        Map copyother = JSONObject.parseObject(JSON.toJSONString(other));
        if (pcdn.contains("：")) {
            copyother.put("width", w);
        }
        if (Math.abs(Float.valueOf(copylocation.get("left") + "") - Float.valueOf(copyother.get("left") + "")) < 5) {
            return true;
        }
        return false;
    }


    @Override
    public Object getThirdParties(JSONObject data) throws Exception {
        JSONObject canshu = new JSONObject() {{
            put("type", data.get("type"));
        }};
        if (oConvertUtils.isNotEmpty(data.get("queryType"))){
            canshu.put("type", data.get("type")+" "+data.get("queryType"));
        }
        if (checkSpeed(canshu)) {// 验证速率
            return "400001";
        } else {
            cardSpeedMap.put(canshu.get("type") + "", new Date());
        }
        Object cd = null;
        if ("1".equals(data.get("type")) || "2".equals(data.get("type")) || "3".equals(data.get("type"))) { // 煦伟 伟奕 利达 单一窗口数据
            if ("1".equals(data.get("second_type"))) { // 保证金
                cd = common.baozhengjin(data);
            } else if ("2".equals(data.get("second_type"))) { // 报关回执信息
                cd = common.baoguanhuizhi(data);
            } else if ("3".equals(data.get("second_type"))) { // 手册信息
                cd = common.xinshouce(data);
            } else if ("4".equals(data.get("second_type"))) { // 外发加工信息
                cd = common.waifajiagong(data);
            } else if ("5".equals(data.get("second_type"))) { // 报关信息
                cd = common.customQuery(data);
            } else if ("6".equals(data.get("second_type"))) { // 送核信息
                cd = common.sonhe(data);
            } else if ("7".equals(data.get("second_type"))) { // 单一窗口差错
                cd = common.chacuo(data);
            } else if ("8".equals(data.get("second_type"))) { // 查询核注清单
                cd = common.hezhu(data);
            } else if ("9".equals(data.get("second_type"))) { // 查询报关单详细信息
                cd = common.customInformation(data);
            }
        } else if ("8".equals(data.get("type"))) { // 海关总署
            if ("2".equals(data.get("second_type")) || "5".equals(data.get("second_type"))) { // 海运 空运
                cd = common.haiguan(data);
            }
        } else if ("4".equals(data.get("type"))) { // 上海
            if ("1".equals(data.get("second_type"))) { // 1 为查询提货日，到港日，箱号，码头
                data.put("laiyuan+++++++++++++++++++++++laiyuan", "rpaserviceimpl");
                cd = common.shanghai(true, data);
            }
        } else if ("5".equals(data.get("type"))) { // 连云港
            if ("1".equals(data.get("second_type"))) { // 1 为查询提货日，到港日，箱号，码头
                cd = common.lianyungang(data);
            }
        } else if ("6".equals(data.get("type"))) { // 青岛
            if ("1".equals(data.get("second_type"))) { // 1 为查询提货日，到港日，箱号，码头
                cd = common.qingdao(data);
            }
        } else if ("7".equals(data.get("type"))) { // 南通
            if ("1".equals(data.get("second_type"))) { // 1 为查询提货日，到港日，箱号，码头
                cd = common.nantong(data);
            }
        } else if ("9".equals(data.get("type"))) { // 空运-东方航空
            if ("1".equals(data.get("second_type"))) { // 1 为三字代码，实际到港时间
                cd = common.dongfanghangkong(data);
            }
        } else if ("10".equals(data.get("type"))) { // 快递
            if ("1".equals(data.get("second_type"))) { // 1 义达
                cd = common.yidakuaidi(data);
            } else if ("2".equals(data.get("second_type"))) { // 1 邮政
                cd = common.youzhengkuaidi(data);
            }
        } else if ("27".equals(data.get("type"))) { // 出口退税率
            cd = common.chuKouTuiRuiLv(data);
        } else if ("29".equals(data.get("type"))) { // 长华接口
            if ("1".equals(data.get("second_type"))) { // 1 报价管理
                cd = common.changHuaBaoJiaGuanLi(data);
            } else if ("2".equals(data.get("second_type"))) { // 2 查看报价
                cd = common.changHuaChaKanBaoJia(data);
            } else if ("3".equals(data.get("second_type"))) { // 3 报价中标
                cd = common.changHuaBaoJiaZhongBiao(data);
            }
        }
        if (cd != null) {
            cardSpeedMap.put(data.get("type") + "", new Date());
        }
        return cd;
    }

    @Override
    public Object getTbDataByClient(JSONObject cc) throws Exception {
        String type = cc.get("type") + ""; // type 1 报关
        String company = cc.get("company") + "";
        if ("1".equals(type)) {// 查询报关
            CustomsDeclaration data = cc.toJavaObject(CustomsDeclaration.class);
            if (oConvertUtils.isNotEmpty(data.getStart_time())) {
                data.setStartTime(data.getStart_time());
            }
            if (oConvertUtils.isNotEmpty(data.getEnd_time())) {
                data.setEndTime(data.getEnd_time());
            }
            if (oConvertUtils.isNotEmpty(cardThree.get(data.getCompany()))){
                data.setCompany(null);
            }
            if (oConvertUtils.isNotEmpty(data.getEtpsCategory())){
                if("C".equals(data.getEtpsCategory())){
                    data.setCname(company);
                    data.setCompany(null);
                }else if("A".equals(data.getEtpsCategory())){
                    data.setAgentName(company);
                    data.setCompany(null);
                }
            }
            ServiceImpl impl = (ServiceImpl) SpringContextUtils.getBean("customsDeclarationServiceImpl");
            ServiceImpl implr = (ServiceImpl) SpringContextUtils.getBean("customsRecordServiceImpl");
            QueryWrapper<CustomsDeclaration> queryWrapper = QueryGenerator.initQueryWrapper(data, null);
            if (oConvertUtils.isNotEmpty(data.getStartTime())) {
                queryWrapper.ge("ddate", data.getStartTime());
            }
            if (oConvertUtils.isNotEmpty(data.getEndTime())) {
                queryWrapper.le("ddate", data.getEndTime());
            }
            queryWrapper.first("select cd.*,cr.content from (");
            queryWrapper.last(") cd left join customs_record cr on cr.customs_declaration_id=cd.id");
            List<CustomsDeclaration> lists = impl.list(queryWrapper);
            if (oConvertUtils.isNotEmpty(data.getCusCiqNo()) || oConvertUtils.isNotEmpty(data.getEntryId())) {
                data.setCompany(company);
                if ((lists.size() == 0 || "true".equals(data.getDetail())) && oConvertUtils.isNotEmpty(data.getCompany())) {
                    JSONObject canshu = new JSONObject() {{
                        put("main_no", oConvertUtils.isNotEmpty(data.getCusCiqNo()) ? data.getCusCiqNo() : data.getEntryId());
                        put("cookie_type", getCard(data.getCompany()));
                        put("type", getCard(data.getCompany()));
                    }};
                    if (oConvertUtils.isNotEmpty(data.getQueryType())){
                        canshu.put("type", getCard(data.getCompany())+" "+data.getQueryType());
                    }
                    if (checkSpeed(canshu)) {// 验证速率
                        return "400001";
                    } else {
                        cardSpeedMap.put(canshu.get("type") + "", new Date());
                    }
                    canshu.remove("type");
                    CustomsDeclaration tb = new CustomsDeclaration();
                    Map c = common.customQuery(canshu);
                    if (oConvertUtils.isEmpty(c)) {
                        return null;
                    }else if (oConvertUtils.isNotEmpty(c.get("e_code"))){
                        return c.get("e_code");
                    }
                    if(lists.size()!=0){
                        if((lists.get(0).getStatusName()+"").equals(c.get("cusDecStatusName"))){
                            return lists;
                        }else{
                            tb = lists.get(0);
                        }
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
                        put("cookie_type", getCard(data.getCompany()));
                        put("encryptString", encryptString);
                        put("url", url);
                    }};
                    common.waitRandom(3, 6);
                    String ds = common.customDetailQuery(canshu);
                    // System.out.println(ds);
                    // 解析数据
                    ServiceImpl simpl = (ServiceImpl) SpringContextUtils.getBean("sysCookieServiceImpl");
                    QueryWrapper<SysCookie> squeryWrapper = new QueryWrapper<SysCookie>();
                    squeryWrapper.eq("type", "18");
                    sysCookie = (SysCookie) simpl.getOne(squeryWrapper);
                    String key = sysCookie.getCookie();
                    String res = CommonCipher.decryptWithFixedKey(ds,key);;
                    Map cd = JSONObject.parseObject(res);
                    cd = ((Map)((Map)((Map)cd.get("result")).get("data")).get("preDecHeadVo"));
                    tb.setUpdateTime(new Date());
                    tb.setCompany(data.getCompany());
                    tb.setCusCiqNo(c.get("cusCiqNo") + "");
                    tb.setEntryId(c.get("entryId") + "");
                    if (oConvertUtils.isNotEmpty(c.get("consignorCname"))) {
                        tb.setCname(c.get("consignorCname") + "");
                    } else if (oConvertUtils.isNotEmpty(c.get("consigneeCname"))) {
                        tb.setCname(c.get("consigneeCname") + "");
                    }
                    if (oConvertUtils.isNotEmpty(c.get("cnsnTradeScc"))) {
                        tb.setCcode(c.get("cnsnTradeScc") + "");
                    } else if (oConvertUtils.isNotEmpty(c.get("rcvgdTradeScc"))) {
                        tb.setCcode(c.get("rcvgdTradeScc") + "");
                    }
                    if (c.get("billNo") != null) {
                        tb.setBillNo(c.get("billNo") + "");
                    }
                    if (c.get("iEDate") != null) {
                        tb.setIeDate(c.get("iEDate") + "");
                    }
                    if (c.get("supvModeCddeName") != null) {
                        tb.setCddeName(c.get("supvModeCddeName") + "");
                    }
                    if (c.get("contrNo") != null) {
                        tb.setContrNo(c.get("contrNo") + "");
                    }
                    if (c.get("goodsNum") != null) {
                        tb.setGoodsNum(c.get("goodsNum") + "");
                    }
                    if (c.get("trafName") != null) {
                        tb.setTrafName(c.get("trafName") + "");
                    }
                    if (c.get("cusVoyageNo") != null) {
                        tb.setCusVoNo(c.get("cusVoyageNo") + "");
                    }
                    if (c.get("cusDecStatusName") != null) {
                        tb.setStatusName(c.get("cusDecStatusName") + "");
                    }
                    if (c.get("chktstFlagName") != null) {
                        tb.setChFlagName(c.get("chktstFlagName") + "");
                    }
                    if (c.get("agentName") != null) {
                        tb.setAgentName(c.get("agentName") + "");
                    }
                    if (c.get("cusIEFlagName") != null) {
                        tb.setCusIeFlagName(c.get("cusIEFlagName") + "");
                    }
                    if (c.get("customMasterName") != null) {
                        tb.setCustomMasterName(c.get("customMasterName") + "");
                    }
                    if (c.get("despPortCodeName") != null) {
                        tb.setPortName(c.get("despPortCodeName") + "");
                    }
                    if (c.get("contaCount") != null) {
                        tb.setContaCount(c.get("contaCount") + "");
                    }
                    if (c.get("dDate") != null) {
                        tb.setDdate(DateUtils.parseDatetime(c.get("dDate") + " 00:00:00"));
                    }
                    if ("10".equals(c.get("cusDecStatus"))) {//结关
                        tb.setStatus("1");
                    }


                    // 查询报关回执
                    common.waitRandom(3, 6);
                    canshu = new JSONObject() {{
                        put("main_no", c.get("cusCiqNo"));
                        put("type", getCard(data.getCompany()));
                    }};
                    Object r = common.baoguanhuizhi(canshu);
                    cd.put("process", JSONObject.toJSONString(r));

                    if (!"8".equals(c.get("cusDecStatus"))&&!"6".equals(c.get("cusDecStatus"))&&!"1".equals(c.get("cusDecStatus"))&&oConvertUtils.isNotEmpty(c.get("entryId"))){
                        tb.setActionTime(new Date());
                        impl.saveOrUpdate(tb);
                        QueryWrapper<CustomsRecord> queryRec = new QueryWrapper<CustomsRecord>();
                        queryRec.eq("customs_declaration_id", tb.getId());
                        CustomsRecord re = (CustomsRecord) implr.getOne(queryRec);
                        if (re == null){
                            re = new CustomsRecord();
                        }
                        re.setCustomsDeclarationId(tb.getId());
                        re.setContent(JSONObject.toJSONString(cd));
                        implr.saveOrUpdate(re);
                    }
                    tb.setContent(JSONObject.toJSONString(cd));
                    lists.add(tb);
                }
            }
            return lists;
        }else if ("2".equals(type)) {// 查询核注
            Hezhu data = cc.toJavaObject(Hezhu.class);
            if (oConvertUtils.isNotEmpty(data.getStart_time())) {
                data.setStartTime(data.getStart_time().replace("-",""));
            }
            if (oConvertUtils.isNotEmpty(data.getEnd_time())) {
                data.setEndTime(data.getEnd_time().replace("-",""));
            }
            if (oConvertUtils.isNotEmpty(data.getQryEntType())){
                if("C".equals(data.getQryEntType())){
                    data.setDclEtpsNm(company);
                }else if("A".equals(data.getQryEntType())){
                    data.setBizopEtpsNm(company);
                }
            }
            ServiceImpl impl = (ServiceImpl) SpringContextUtils.getBean("hezhuServiceImpl");
            ServiceImpl implr = (ServiceImpl) SpringContextUtils.getBean("hezhuDetailServiceImpl");
            QueryWrapper<Hezhu> queryWrapper = QueryGenerator.initQueryWrapper(data, null);
            if (oConvertUtils.isNotEmpty(data.getStartTime())) {
                queryWrapper.ge("invt_dcl_time", data.getStartTime());
            }
            if (oConvertUtils.isNotEmpty(data.getEndTime())) {
                queryWrapper.le("invt_dcl_time", data.getEndTime());
            }
            queryWrapper.first("select cd.*,cr.detail,cr.attachment from (");
            queryWrapper.last(") cd left join hezhu_detail cr on cr.hezhu_id=cd.id");
            List<Hezhu> lists = impl.list(queryWrapper);
            if(oConvertUtils.isNotEmpty(data.getSelTradeCode()) && oConvertUtils.isNotEmpty(data.getEtpsCategory()) && oConvertUtils.isNotEmpty(data.getImpExpMarkCd())){
                if (oConvertUtils.isNotEmpty(data.getBondInvtNo()) || oConvertUtils.isNotEmpty(data.getSeqNo())) {
                    if ((lists.size() == 0 || "true".equals(data.getDetail())) && oConvertUtils.isNotEmpty(company)) {
                        JSONObject canshu = new JSONObject() {{
                            put("impExpMarkCd", data.getImpExpMarkCd());
                            put("type", company);
                            put("putrecName", data.getPutrecName());
                            put("qryEntType", data.getQryEntType());
                            put("selTradeCode", data.getSelTradeCode());
                        }};
                        if (oConvertUtils.isNotEmpty(data.getQueryType())){
                            canshu.put("type", getCard(company+" "+data.getQueryType()));
                        }
                        if (checkSpeed(canshu)) {// 验证速率
                            return "400001";
                        } else {
                            cardSpeedMap.put(canshu.get("type") + "", new Date());
                        }
                        canshu.remove("type");
                        Object rs = common.hezhuQueryList(canshu);
                        Map c = null;
                        if (rs instanceof String) {
                            return rs;
                        }else if (rs != null){
                            c = (Map) ((List) rs).get(0);
                        }
                        if (oConvertUtils.isEmpty(c)) {
                            return null;
                        }else if (oConvertUtils.isNotEmpty(c.get("e_code"))){
                            return c.get("e_code");
                        }
                        Hezhu tb = new Hezhu();
                        if(lists.size()!=0){
                            if((lists.get(0).getListStat()+"").equals(c.get("listStat"))){
                                return lists;
                            }else{
                                tb = lists.get(0);
                            }
                        }
                        // 一一 set 进去
                        tb.setSeqNo((String) c.get("seqNo"));
                        tb.setBondInvtNo((String) c.get("bondInvtNo"));
                        tb.setBondInvtTypeName((String) c.get("bondInvtTypeName"));
                        tb.setPutrecNo((String) c.get("putrecNo"));
                        tb.setDclTypecdName((String) c.get("dclTypecdName"));
                        tb.setListStatName((String) c.get("listStatName"));
                        tb.setVrfdedMarkcdName((String) c.get("vrfdedMarkcdName"));
                        tb.setBizopEtpsNm((String) c.get("bizopEtpsNM"));
                        tb.setImpExpMarkCd((String) c.get("impExpMarkCd"));
                        tb.setRcvgdEtpsNm((String) c.get("rcvgdEtpsNM"));
                        tb.setImpexpPortCdName((String) c.get("impexpPortCDName"));
                        tb.setSupvModeCdName((String) c.get("supvModeCDName"));
                        tb.setDclcusFlagName((String) c.get("dclcusFlagName"));
                        tb.setInvtDclTime((String) c.get("invtDclTime"));
                        tb.setBondInvtType((String) c.get("bondInvtType"));
                        tb.setDclTypecd((String) c.get("dclTypecd"));
                        tb.setListStat((String) c.get("listStat"));
                        tb.setVrfdedMarkcd((String) c.get("vrfdedMarkcd"));
                        tb.setImpexpPortCd((String) c.get("impexpPortCD"));
                        tb.setSupvModeCd((String) c.get("supvModeCD"));
                        tb.setDclcusFlag((String) c.get("dclcusFlag"));
                        try{
                            impl.saveOrUpdate(tb);
                        }finally {

                        }
                        // 查询核注详情
                        canshu.clear();
                        canshu.put("type",company);
                        canshu.put("seqNo",c.get("seqNo"));
                        canshu.put("putrecNo",c.get("putrecNo"));
                        canshu.put("selTradeCode",data.getSelTradeCode());
                        common.waitRandom(3,6);
                        Map detail = (Map) common.hezhuDetail(canshu);
                        QueryWrapper<HezhuDetail> queryRec = new QueryWrapper<HezhuDetail>();
                        queryRec.eq("hezhu_id", tb.getId());
                        HezhuDetail re = (HezhuDetail) implr.getOne(queryRec);
                        if (re == null){
                            re = new HezhuDetail();
                        }
                        re.setHezhuId(tb.getId());
                        tb.setDclEtpsNm(((Map) ((Map) detail.get("detail")).get("invtHeadType")).get("dclEtpsNm")+"");
                        re.setDetail(JSONObject.toJSONString(detail.get("detail")));
                        if(oConvertUtils.isNotEmpty(detail.get("attachment"))){
                            re.setAttachment(JSONObject.toJSONString(detail.get("attachment")));
                        }
                        try{
                            impl.saveOrUpdate(tb);
                            implr.saveOrUpdate(re);
                        }finally {

                        }
                        tb.setDetail(re.getDetail());
                        tb.setAttachment(re.getAttachment());
                        lists.add(tb);
                    }
                }
            }
            return lists;
        }
        return null;
    }

    // 控制每个卡的速度
    private static Map<String, Date> cardSpeedMap = new HashMap();
    private static final Map<String, Date> taxSyncSpeedMap = new ConcurrentHashMap<String, Date>();

    public static boolean containsChineseStrict(String str) {
        String regex = ".*[\\u4e00-\\u9fa5\\u3400-\\u4DBF\\uF900-\\uFAFF].*";
        return str.matches(regex);
    }
    @Override
    public Object getThirdFile(JSONObject data) throws IOException {
        //单一窗口下载  1煦伟 2伟奕 3利达 24 中石油 如果存在 第三方客户公司名字

        JSONObject canshu = new JSONObject() {{
            put("type", data.get("type"));
        }};
        if (oConvertUtils.isNotEmpty(data.get("queryType"))){
            canshu.put("type", data.get("type")+" "+data.get("queryType"));
        }
        if (checkSpeedFile(canshu)) {// 验证速率
            return "400001";
        } else {
            cardSpeedMap.put(canshu.get("type") + "", new Date());
        }
        Object is = null;
        if (containsChineseStrict(data.get("type")+"") || "1".equals(data.get("type")) || "2".equals(data.get("type")) || "3".equals(data.get("type")) || "24".equals(data.get("type"))) {
            // 1-1 报关单 1-2 目的地查验 1-3 口岸查验 1-4 放行单 1-5 手册pdf 1-6 手册excel 1-7 外发加工pdf 1-8 商检危险品pdf 1-9 商检非危险品pdf 1-10 报关单随附单证 (preDecDocVo attEdocId) 1-11 送核结案通知 1-12 报关单随附单证代理报关委托协议（电子） (preDecDocVo attEdocNo)
            // 先查询cookie
            QueryWrapper<SysCookie> queryWrapper = new QueryWrapper<SysCookie>();
            queryWrapper.eq("type", data.get("type"));
            ServiceImpl impl = (ServiceImpl) SpringContextUtils.getBean("sysCookieServiceImpl");
            SysCookie cookie = (SysCookie) impl.getOne(queryWrapper);
            String pdf = "";
            if ("1".equals(data.get("second_type"))) {
                pdf = "https://swapp.singlewindow.cn/decserver/sw/dec/  printCluster/entries/ftl/1/0/0/" + data.get("main_no") + ".pdf";
            } else if ("2".equals(data.get("second_type")) || "3".equals(data.get("second_type")) || "4".equals(data.get("second_type"))) {//202300000000555372
                pdf = "https://swapp.singlewindow.cn/decserver/sw/dec/printCluster/ftlNotice/ftl/" + data.get("main_no") + ".pdf";
            } else if ("5".equals(data.get("second_type"))) {//202300000000555372
                pdf = "https://swapp.singlewindow.cn/nptsserver/sw/ems/npts/eml/printService?seqNo=" + data.get("main_no") + "&isExport=N";
            } else if ("6".equals(data.get("second_type"))) {//202300000000554714
                pdf = "https://swapp.singlewindow.cn/nptsserver/sw/ems/npts/eml/printService?seqNo=" + data.get("main_no") + "&isExport=Y";
            } else if ("7".equals(data.get("second_type"))) {//202300000000243806
                pdf = "https://swapp.singlewindow.cn/nptsserver/sw/ems/pub/pr/B1/printService/" + data.get("main_no") + ".pdf";
            } else if ("8".equals(data.get("second_type"))) {//202300000403946901
                pdf = "https://swapp.singlewindow.cn/decserver/sw/dec/printCluster/entries/ciqReceipts/ciq/" + data.get("main_no") + ",.pdf";
            } else if ("9".equals(data.get("second_type"))) {//202300000404780331
                pdf = "https://swapp.singlewindow.cn/tecwebserver//sw/tec/print/ciqReceipts/ciq/" + data.get("main_no") + ",.pdf";
            } else if ("10".equals(data.get("second_type"))) {//202300000404780331
                pdf = "https://swapp.singlewindow.cn/decserver/sw/doc/cus/download/" + data.get("main_no");
            } else if ("11".equals(data.get("second_type"))) {//C230224A1130
                pdf = "https://swapp.singlewindow.cn/nptsserver/sw/ems/npts/dcr/printNotice/" + data.get("main_no") + ".pdf";
            } else if ("12".equals(data.get("second_type"))) {//202300000404780331
                pdf = "https://swapp.singlewindow.cn/decserver/sw/dec/acdPrint/agrInfoPrintView/" + data.get("main_no") + ".pdf";
            }
            if (pdf == null) {
                return null;
            }
            is = common.OkHttpPostFileStream(pdf, "{‘ResponseType’:‘blob’}", new HashMap() {{
                put("Cookie", cookie.getCookie());
            }});
        }
        return is;
    }

    @Override
    public List<DictModel> queryDictItemsByCode(String code) {
        List<DictModel> list = agentClassificationMapper.queryDictItemsByCode(code);
        return list;
    }

    public static Map<String, String> card = new HashMap() {{
        put("2", "91310000071172141L");
        put("1", "91320600MA1MH7FP0H");
        put("3", "9132069171856004X5");
    }};
    public static String getCard(String c){
        String v = cardThree.get(c);
        if (oConvertUtils.isNotEmpty(v)){
            return v;
        }
        return c;
    }
    public static Map<String, String> cardThree = new HashMap() {{
        put("91310000071172141L", "2");
        put("91320600MA1MH7FP0H", "1");
        put("9132069171856004X5", "3");
    }};

    @Override
    @Transactional
    public List getTbData(String cardType, String type, String company) {
        if ("1".equals(type)) {// 报关
            CustomsDeclaration data = new CustomsDeclaration();
            if (oConvertUtils.isNotEmpty(company)) {
                data.setCname(company);
            }
            data.setStatus("0,1");
            Map cs = new HashMap() {{
                put("2", "91310000071172141L"); // 伟奕
                put("1", "91320600MA1MH7FP0H"); // 煦伟
                put("3", "9132069171856004X5"); // 利达
            }};
            if (oConvertUtils.isNotEmpty(cardType)) {
                data.setCompany(cs.get(cardType) + "");
            }
            ServiceImpl impl = (ServiceImpl) SpringContextUtils.getBean("customsDeclarationServiceImpl");
            QueryWrapper<CustomsDeclaration> queryWrapper = QueryGenerator.initQueryWrapper(data, null);
//            "id","identity","result","content","status"
            queryWrapper.first("select cd.id,entry_id identity,cr.content result,status from (");
            queryWrapper.last(") cd left join customs_record cr on cr.customs_declaration_id=cd.id");
            List<CustomsDeclaration> lists = impl.list(queryWrapper);
            return lists;
        }
        return null;
    }

    @Override
    @Transactional
    public List getTbDataNew(CustomsDeclaration c) {
        ServiceImpl impl = (ServiceImpl) SpringContextUtils.getBean("customsDeclarationServiceImpl");
        QueryWrapper<CustomsDeclaration> queryWrapper = QueryGenerator.initQueryWrapper(c, null);
        queryWrapper.select("id");

        if (oConvertUtils.isNotEmpty(c.getStatus())) {
            queryWrapper.in("status", c.getStatus().split(","));
        }
        List<CustomsDeclaration> list = impl.list(queryWrapper);
        String ids = "";
        for (int i = 0; i < list.size(); i++) {
            ids += "'" + list.get(i).getId() + "',";
        }
        if ("".equals(ids)) {
            return null;
        }
        String sql = "select cd.*,cr.content result from (select * from customs_declaration where id in (" + ids.substring(0, ids.length() - 1) + ")) cd left join customs_record cr";
        sql += " on cr.customs_declaration_id=cd.id";
        List ls = rpaMapper.commonList(sql);
        return ls;
    }

    @SneakyThrows
    @Override
    @Transactional
    public Object getTbDataByIdentity(String identity,String type) throws Exception {
//        ServiceImpl impl = (ServiceImpl) SpringContextUtils.getBean("tbDataRecordServiceImpl");
//        QueryWrapper<TbDataRecord> queryWrapper = new QueryWrapper<TbDataRecord>();
//        queryWrapper.select("id","identity","result","content","status");
//        queryWrapper.last("where and identity='"+identity+"'");
//        List<TbDataRecord> list = impl.list(queryWrapper);
//        return list;

        CustomsDeclaration data = new CustomsDeclaration();

        ServiceImpl impl = (ServiceImpl) SpringContextUtils.getBean("customsDeclarationServiceImpl");
        ServiceImpl implr = (ServiceImpl) SpringContextUtils.getBean("customsRecordServiceImpl");
        QueryWrapper<CustomsDeclaration> queryWrapper = QueryGenerator.initQueryWrapper(data, null);
        queryWrapper.eq("cus_ciq_no", identity);
        queryWrapper.or().eq("entry_id", identity);
        queryWrapper.first("select cd.id,entry_id identity,cr.content result,status from (");
        queryWrapper.last(") cd left join customs_record cr on cr.customs_declaration_id=cd.id");
        List<CustomsDeclaration> lists = impl.list(queryWrapper);
        if (oConvertUtils.isNotEmpty(identity)){
            if ("E".equals(identity.substring(0,1)) || "I".equals(identity.substring(0,1))) {
                data.setCusCiqNo(identity);
            }else{
                data.setEntryId(identity);
            }
        }
        if (oConvertUtils.isNotEmpty(data.getCusCiqNo()) || oConvertUtils.isNotEmpty(data.getEntryId())) {
            if (lists.size() == 0 && oConvertUtils.isNotEmpty(type)) {
                JSONObject canshu = new JSONObject() {{
                    put("main_no", oConvertUtils.isNotEmpty(data.getCusCiqNo()) ? data.getCusCiqNo() : data.getEntryId());
                    put("cookie_type", type);
                    put("type", type);
                }};
                if (checkSpeed(canshu)) {// 验证速率
                    return "400001";
                } else {
                    cardSpeedMap.put(canshu.get("type") + "", new Date());
                }
                canshu.remove("type");
                CustomsDeclaration tb = new CustomsDeclaration();
                Map c = common.customQuery(canshu);
                if (oConvertUtils.isEmpty(c)) {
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
                    put("cookie_type", type);
                    put("encryptString", encryptString);
                    put("url", url);
                }};
                common.waitRandom(3, 6);
                String ds = common.customDetailQuery(canshu);
                // 解析数据
                ServiceImpl simpl = (ServiceImpl) SpringContextUtils.getBean("sysCookieServiceImpl");
                QueryWrapper<SysCookie> squeryWrapper = new QueryWrapper<SysCookie>();
                squeryWrapper.eq("type", "18");
                sysCookie = (SysCookie) simpl.getOne(squeryWrapper);
                String key = sysCookie.getCookie();
                String res = CommonCipher.decryptWithFixedKey(ds,key);;
                Map cd = JSONObject.parseObject(res);
                cd = ((Map)((Map)((Map)cd.get("result")).get("data")).get("preDecHeadVo"));
                tb.setUpdateTime(new Date());
                tb.setCompany(data.getCompany());
                tb.setCusCiqNo(c.get("cusCiqNo") + "");
                tb.setEntryId(c.get("entryId") + "");
                if (oConvertUtils.isNotEmpty(c.get("consignorCname"))) {
                    tb.setCname(c.get("consignorCname") + "");
                } else if (oConvertUtils.isNotEmpty(c.get("consigneeCname"))) {
                    tb.setCname(c.get("consigneeCname") + "");
                }
                if (oConvertUtils.isNotEmpty(c.get("cnsnTradeScc"))) {
                    tb.setCcode(c.get("cnsnTradeScc") + "");
                } else if (oConvertUtils.isNotEmpty(c.get("rcvgdTradeScc"))) {
                    tb.setCcode(c.get("rcvgdTradeScc") + "");
                }
                if (c.get("billNo") != null) {
                    tb.setBillNo(c.get("billNo") + "");
                }
                if (c.get("iEDate") != null) {
                    tb.setIeDate(c.get("iEDate") + "");
                }
                if (c.get("supvModeCddeName") != null) {
                    tb.setCddeName(c.get("supvModeCddeName") + "");
                }
                if (c.get("contrNo") != null) {
                    tb.setContrNo(c.get("contrNo") + "");
                }
                if (c.get("goodsNum") != null) {
                    tb.setGoodsNum(c.get("goodsNum") + "");
                }
                if (c.get("trafName") != null) {
                    tb.setTrafName(c.get("trafName") + "");
                }
                if (c.get("cusVoyageNo") != null) {
                    tb.setCusVoNo(c.get("cusVoyageNo") + "");
                }
                if (c.get("cusDecStatusName") != null) {
                    tb.setStatusName(c.get("cusDecStatusName") + "");
                }
                if (c.get("chktstFlagName") != null) {
                    tb.setChFlagName(c.get("chktstFlagName") + "");
                }
                if (c.get("agentName") != null) {
                    tb.setAgentName(c.get("agentName") + "");
                }
                if (c.get("cusIEFlagName") != null) {
                    tb.setCusIeFlagName(c.get("cusIEFlagName") + "");
                }
                if (c.get("customMasterName") != null) {
                    tb.setCustomMasterName(c.get("customMasterName") + "");
                }
                if (c.get("despPortCodeName") != null) {
                    tb.setPortName(c.get("despPortCodeName") + "");
                }
                if (c.get("contaCount") != null) {
                    tb.setContaCount(c.get("contaCount") + "");
                }
                if (c.get("dDate") != null) {
                    tb.setDdate(DateUtils.parseDatetime(c.get("dDate") + " 00:00:00"));
                }
                if ("10".equals(c.get("cusDecStatus"))) {//结关
                    tb.setStatus("1");
                }


                // 查询报关回执
                common.waitRandom(3, 6);
                canshu = new JSONObject() {{
                    put("main_no", c.get("cusCiqNo"));
                    put("type", type);
                }};
                Object r = common.baoguanhuizhi(canshu);
                cd.put("process", JSONObject.toJSONString(r));
                if (!"8".equals(c.get("cusDecStatus"))&&!"6".equals(c.get("cusDecStatus"))&&!"1".equals(c.get("cusDecStatus"))&&oConvertUtils.isNotEmpty(c.get("entryId"))){
                    tb.setActionTime(new Date());
                    impl.saveOrUpdate(tb);
                    CustomsRecord re = new CustomsRecord();
                    re.setCustomsDeclarationId(tb.getId());
                    re.setContent(JSONObject.toJSONString(cd));
                    implr.saveOrUpdate(re);
                }
                tb.setResult(JSONObject.toJSONString(cd));
                lists.add(tb);
            }
        }
        return lists;
    }

    // 定义工作线程类
    static class Worker implements Callable<Map> {
        private final CountDownLatch latch;
        private String file;
        private String type;
        private int distance;
        private int total;

        public Worker(CountDownLatch latch, String file, int distance, int total, String type) {
            this.latch = latch;
            this.file = file;
            this.type = type;
            this.distance = distance;
            this.total = total;
        }

        @SneakyThrows
        @Override
        public Map call() {
            // 执行需要同时执行的方法
            Map d = doWork();
            // 计数器减一
            latch.countDown();
            return d;
        }

        private Map doWork() throws IOException {
            // 要同时执行的方法内容
            return common.loadPythonFile(file, distance, total, type);
        }
    }

    public static boolean end(List goodEndStr, String dn) {
        for (int l = 0; l < goodEndStr.size(); l++) {
            if ("".equals(goodEndStr.get(l))) {
                continue;
            }
            if (contains(dn, goodEndStr.get(l) + "")) {
                return true;
            }
        }
        return false;
    }

    public static boolean end(List goodEndStr, String dn, List cWords, List clfsList, List fsnrList, int k, String jsjs, int valIndex) {
        if (!prefieldEnd(cWords, clfsList, fsnrList, k, jsjs, valIndex)) {// 前置字段 特殊处理
            return false;
        }
        for (int l = 0; l < goodEndStr.size(); l++) {
            if ("".equals(goodEndStr.get(l))) {
                continue;
            }
            if (contains(dn, goodEndStr.get(l) + "")) {
                return true;
            }
        }
        return false;
    }

    public static List tables(List list) {
        List new_list = new ArrayList();
        for (int i = 0; i < list.size(); i++) {
            String val = (String) list.get(i);
//            if (val.contains(">=<=")||val.contains("<=>=>")) {
//                new_list.add(val.substring(4));
//            } else if (val.contains("<=")||val.contains(">=")) {
//                new_list.add(val.substring(2));
//            }else
            if (val.contains(">") || val.contains("<")) {
                new_list.add(val.substring(1));
            }
        }
        return new_list;
    }

    public static List<String> wordChar = Arrays.asList(":", "：");


    public static void replaceGoodsWu(Map content, int mm) {
        if (containswu("无", content.get("jsks" + mm) + "")) {
            content.put("jskstwo" + mm, "无");
            content.put("jsks" + mm, (content.get("jsks" + mm) + "").replace("\\|\\|无", "").replace("无\\|\\|", "").replace("无", ""));
        } else if (containswu("无", content.get("jsjs" + mm) + "")) {
            content.put("jsjstwo" + mm, "无");
            content.put("jsjs" + mm, (content.get("jsjs" + mm) + "").replace("\\|\\|无", "").replace("无\\|\\|", "").replace("无", ""));
        }
    }

    public static int parseFraction(String s) {
        // 去掉正负号后，提取小数点后的部分
        String[] parts = s.replace("-", "").split("\\.");
        return Integer.parseInt(parts[1]);
    }

    public static List<Integer> findAllSubstringPositions(String text, String substring) {
        List<Integer> positions = new ArrayList<>();
        int index = text.indexOf(substring);
        while (index != -1) {
            positions.add(index);
            index = text.indexOf(substring, index + 1); // 从下一个位置继续查找
        }
        return positions;
    }

    public static boolean isNegative(String s) {
        return s.trim().startsWith("-");
    }

    public static List<Integer> extractDecimalRange(String input) {
        // 拆分字符串
        String[] parts = input.split("-(?=[^-]*$)");
        if (parts.length != 2) throw new IllegalArgumentException("格式错误");

        String startRaw = parts[0].trim();
        String endRaw = parts[1].trim();

        int start = parseFraction(startRaw);
        int end = parseFraction(endRaw);

        if (isNegative(startRaw)) start = -start;
        if (isNegative(endRaw)) end = -end;

        int min = Math.min(start, end);
        int max = Math.max(start, end);

        List<Integer> result = new ArrayList<>();
        for (int i = min; i <= max; i++) {
            result.add(i);
        }

        return result;
    }

    private static final String CRLF = "\r\n";
    private static final String BOUNDARY = "----WebKitFormBoundary7MA4YWxkTrZu0gW";

    public static Map deepseekPost(String targetUrl, List<String> files, String system_prompt, String model, List pdfDeeps) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL(targetUrl).openConnection();
        connection.setDoOutput(true);
        connection.setRequestMethod("POST");
        connection.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + BOUNDARY);
        connection.setConnectTimeout(3600000);
        connection.setReadTimeout(3600000);
        try (OutputStream output = connection.getOutputStream();
             PrintWriter writer = new PrintWriter(new OutputStreamWriter(output, "UTF-8"), true)) {

            // 添加 height 参数
            writer.append("--").append(BOUNDARY).append(CRLF);
            writer.append("Content-Disposition: form-data; name=\"system_prompt\"").append(CRLF);
            writer.append(CRLF);
            writer.append(system_prompt).append(CRLF);
            writer.flush();

            // 添加 pdfDeeps 参数
            writer.append("--").append(BOUNDARY).append(CRLF);
            writer.append("Content-Disposition: form-data; name=\"pdfDeeps\"").append(CRLF);
            writer.append(CRLF);
            writer.append(JSONObject.toJSONString(pdfDeeps)).append(CRLF);
            writer.flush();

            if (oConvertUtils.isNotEmpty(model)) {
                // 添加 model 参数
                writer.append("--").append(BOUNDARY).append(CRLF);
                writer.append("Content-Disposition: form-data; name=\"model\"").append(CRLF);
                writer.append(CRLF);
                writer.append(model).append(CRLF);
                writer.flush();
            }

            // 为每个文件添加部分
            for (String f : files) {
                File file = new File(f);
                // 开始文件部分
                writer.append("--").append(BOUNDARY).append(CRLF);
                writer.append("Content-Disposition: form-data; name=\"files\"; filename=\"")
                        .append(file.getName()).append("\"").append(CRLF);
                writer.append("Content-Type: ").append(Files.probeContentType(file.toPath())).append(CRLF);
                writer.append("Content-Transfer-Encoding: binary").append(CRLF);
                writer.append(CRLF).flush();

                // 写入文件内容
                Files.copy(file.toPath(), output);
                output.flush();

                writer.append(CRLF).flush();
            }

            // 结束请求
            writer.append("--").append(BOUNDARY).append("--").append(CRLF).flush();
        }
        Map json = new HashMap();
        // 检查响应
        int responseCode = connection.getResponseCode();
        if (responseCode == HttpURLConnection.HTTP_OK) {
            // 读取响应数据
            try (InputStream inputStream = connection.getInputStream();
                 BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream))) {
                StringBuilder response = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    response.append(line);
                }
                JSONObject result = JSONObject.parseObject(response.toString());
                if ((int) result.get("errorCode") == 200) {
                    json = result;
                }
            }
        } else {
            System.out.println("文件上传失败，响应码: " + responseCode);
            return null;
        }
        Map result = (Map) json.get("result");
        Map dataNode = (Map) result.get("data");
        return dataNode;
    }

    public static List parseWordFile(JSONObject content,List wordContent,List words,Map mainData){
        int goodStart = 0;
        int goodStep = 0;
        List goodEndStr = new ArrayList();
        List goodsMuBan = new ArrayList();
        List goods = new ArrayList();
        String xuHao = "";
        Map<String, Integer> xuhao = new HashMap();
        //excel处理
        for (int i = 0; i < wordContent.size(); i++) {
            int m = (int) wordContent.get(i);
            boolean stop = false;
            String fsnr = content.get("fsnr" + m) == null ? "" : (String) content.get("fsnr" + m);
            List fsnrList = Arrays.asList(fsnr.split("\\|\\|"));
            String clfs = (String) content.get("clfs" + m);// 处理方式
            List clfsList = Arrays.asList(clfs.split(","));
            for (int j = 0; j < words.size(); j++) {
                Map n = (Map) words.get(j);
                if (n.get("words_result") != null) {
                    List cWords = (List) n.get("words_result");
                    for (int k = 0; k < cWords.size(); k++) {
                        String dn = (String) cWords.get(k);
                        dn = dn.trim();
                        dn = StringUtils.strip(dn, "\n");
//                            dn = JSON.toJSONString(dn);
//                            dn = dn.substring(1,dn.length()-1);
                        if ("15".equals(content.get("gz" + m))) {// word 表格
                            if (clfsList.contains("6") || clfsList.contains("12")) {// 处理方式是商品 箱号 代表接下来要循环拿取
                                if (contains(dn, content.get("jsks" + m) + "")) {
                                    if (!prefield(cWords, clfsList, fsnrList, k, content.get("jsks" + m) + "", k)) {// 前置字段 特殊处理
                                        continue;
                                    }
                                    // 索引
                                    Boolean suoyin = true;
                                    if (!prefieldIndex(cWords, clfsList, fsnrList, k, content.get("jsks" + m) + "", k)) {
                                        suoyin = false;
                                    }
                                    goodStart = k + Integer.valueOf(content.get("gznr" + m) + "");
                                    goodEndStr = Arrays.asList((content.get("jsjs" + m) + "").split("\\|\\|"));
                                    goodStep = Integer.valueOf(content.get("fsnr" + m) + "");
                                    goodsMuBan.clear();
                                    for (int ii = i + 1; ii < wordContent.size(); ii++) {
                                        int mm = (int) wordContent.get(ii);
                                        if (containswu("无", content.get("jsks" + mm) + "") || containswu("无", content.get("jsjs" + mm) + "") ||
                                                containswu("无", content.get("jskstwo" + mm) + "") || containswu("无", content.get("jsjstwo" + mm) + "")) {
                                            replaceGoodsWu(content, mm);
                                            goodsMuBan.add(mm);
                                        } else {
                                            break;
                                        }
                                    }
                                    if(suoyin){
                                        if (xuhao.get(content.get("jsks" + m) + "") == null) {
                                            xuhao.put(content.get("jsks" + m) + "", 0);
                                            xuHao = content.get("jsks" + m) + "";
                                        } else {
                                            xuhao.put(content.get("jsks" + m) + "", xuhao.get(content.get("jsks" + m) + "") + 1);
                                        }
                                    }
                                } else if (!"".equals(dn) && end(goodEndStr, dn, cWords, clfsList, fsnrList, k, content.get("jsjs" + m) + "", k)) {
                                    goodStart = 0;
                                } else if (k > goodStart) {
                                    goodStart = 0;
                                } else if (goodStart != 0 && goodStart == k) {
                                    if ("".equals(dn)) {
                                        goodStart = 0;
                                        continue;
                                    }
                                    Map gg = new HashMap();
                                    for (int l = 0; l < goodsMuBan.size(); l++) {
                                        int g = (int) goodsMuBan.get(l);
                                        if ("1".equals(content.get("gz" + g))) {//间隔
                                            List<String> gznrList = Arrays.asList(((String) content.get("gznr" + g)).split(","));
                                            List<String> ysmcList = Arrays.asList(((String) content.get("ysmc" + g)).split(","));
                                            String cclfs = (String) content.get("clfs" + g);
                                            List cclfsList = Arrays.asList(cclfs.split(","));
                                            for (int o = 0; o < gznrList.size(); o++) {
                                                if (k + Integer.valueOf(gznrList.get(o)) < cWords.size()) {
                                                    String v = cWords.get(k + Integer.valueOf(gznrList.get(o))) + "";
                                                    v = v.trim();
                                                    if (oConvertUtils.isEmpty(gg.get(ysmcList.get(o)))) {
                                                        if (!"".equals(v)) {
                                                            String cfsnr = content.get("fsnr" + g) == null ? "" : (String) content.get("fsnr" + g);
                                                            List cfsnrList = Arrays.asList(cfsnr.split("\\|\\|"));
                                                            v = handleData(cclfsList, cfsnrList, v, true);
                                                            gg.put(ysmcList.get(o), v);
                                                        } else {
                                                            gg.put(ysmcList.get(o), v);
                                                        }
                                                    }
                                                }
                                            }
                                            if (cclfsList.contains("15")) {// 非空
                                                for (int o = 0; o < gznrList.size(); o++) {
                                                    if (oConvertUtils.isEmpty(gg.get(ysmcList.get(o)))) {
                                                        stop = true;
                                                        break;
                                                    }
                                                }
                                                if (stop) {
                                                    break;
                                                }
                                            }
                                        } else if ("6".equals(content.get("gz" + g))) {// word 无规则
                                            List<String> ysmcList = Arrays.asList(((String) content.get("ysmc" + g)).split(","));
                                            if ("5".equals(content.get("clfs" + g))) {// 默认
                                                for (int ll = 0; ll < ysmcList.size(); ll++) {
                                                    if (oConvertUtils.isEmpty(mainData.get(ysmcList.get(ll)))) {
                                                        gg.put(ysmcList.get(ll), content.get("fsnr" + g));
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    if (stop) {
                                        stop = false;
                                        continue;
                                    }
                                    goodStart = goodStart + goodStep;
                                    if (!gg.isEmpty()) {
                                        gg.put("n", xuhao.get(xuHao));
                                        gg.put("p",j);
                                        goods.add(gg);
                                    }

                                }
                            }
                        } else if ("1".equals(content.get("gz" + m))) {// word 间隔
                            if (containswu("无", content.get("jsks" + m) + "") || containswu("无", content.get("jsjs" + m) + "")
                                    || containswu("无", content.get("jskstwo" + m) + "") || containswu("无", content.get("jsjstwo" + m) + "")) {
                                continue;
                            }
                            if (contains(dn, content.get("jsks" + m) + "")) {
                                if (!prefield(cWords, clfsList, fsnrList, k, content.get("jsks" + m) + "", k)) {// 前置字段 特殊处理
                                    continue;
                                }
                                List<String> gznrList = Arrays.asList(((String) content.get("gznr" + m)).split(","));
                                List<String> ysmcList = Arrays.asList(((String) content.get("ysmc" + m)).split(","));
                                for (int l = 0; l < gznrList.size(); l++) {
                                    if (k + Integer.valueOf(gznrList.get(l)) < cWords.size()) {
                                        String v = cWords.get(k + Integer.valueOf(gznrList.get(l))) + "";
                                        v = v.trim();
                                        if (!"".equals(v)) {
                                            if (oConvertUtils.isEmpty(mainData.get(ysmcList.get(l)))) {
                                                mainData.put(ysmcList.get(l), handleData(clfsList, fsnrList, v, true));
                                            }
                                        } else {
                                            mainData.put(ysmcList.get(l), v);
                                        }
                                    }
                                }
                                stop = true;
                            }
                        } else if ("6".equals(content.get("gz" + m))) {// word 无规则
                            if (containswu("无", content.get("jsks" + m) + "") || containswu("无", content.get("jsjs" + m) + "")
                                    || containswu("无", content.get("jskstwo" + m) + "") || containswu("无", content.get("jsjstwo" + m) + "")) {
                                continue;
                            }
                            List<String> ysmcList = Arrays.asList(((String) content.get("ysmc" + m)).split(","));
                            if ("5".equals(clfs)) {// 默认
                                for (int l = 0; l < ysmcList.size(); l++) {
                                    if (oConvertUtils.isEmpty(mainData.get(ysmcList.get(l)))) {
                                        mainData.put(ysmcList.get(l), fsnr);
                                    }
                                }
                            }
                            stop = true;
                        } else if ("9".equals(content.get("gz" + m))) {// word 行
                            if (containswu("无", content.get("jsks" + m) + "") || containswu("无", content.get("jsjs" + m) + "")
                                    || containswu("无", content.get("jskstwo" + m) + "") || containswu("无", content.get("jsjstwo" + m) + "")) {
                                continue;
                            }
                            if (contains(dn, content.get("jsks" + m) + "")) {
                                if (!prefield(cWords, clfsList, fsnrList, k, content.get("jsks" + m) + "", k)) {// 前置字段 特殊处理
                                    continue;
                                }
                                List<String> ysmcList = Arrays.asList(((String) content.get("ysmc" + m)).split(","));
                                for (int l = 0; l < ysmcList.size(); l++) {
                                    if ("5".equals(clfs)) {// 默认
                                        mainData.put(ysmcList.get(l), fsnr);
                                    } else {
                                        if (oConvertUtils.isEmpty(mainData.get(ysmcList.get(l)))) {
                                            mainData.put(ysmcList.get(l), handleData(clfsList, fsnrList, dn, true));
                                        }
                                    }

                                }
                                stop = true;
                            }
                        } else if ("14".equals(content.get("gz" + m))) {// word 关键字
                            if (clfsList.contains("6") || clfsList.contains("12")) {// 处理方式是商品 箱号 代表接下来要循环拿取
                                boolean can = false;
                                if (contains(dn, content.get("jsks" + m) + "")) {
                                    if (!prefield(cWords, clfsList, fsnrList, k, content.get("jsks" + m) + "", k)) {// 前置字段 特殊处理
                                        continue;
                                    }
                                    can = true;
                                    goodEndStr = Arrays.asList((content.get("jsjs" + m) + "").split("\\|\\|"));
                                }
                                if (!can) {
                                    continue;
                                }
                                if (xuhao.get(content.get("jsks" + m) + "") == null) {
                                    xuhao.put(content.get("jsks" + m) + "", 0);
                                    xuHao = content.get("jsks" + m) + "";
                                } else {
                                    xuhao.put(content.get("jsks" + m) + "", xuhao.get(content.get("jsks" + m) + "") + 1);
                                }
                                // 获取模板
                                goodsMuBan.clear();
                                for (int ii = i + 1; ii < wordContent.size(); ii++) {
                                    int mm = (int) wordContent.get(ii);
                                    if (containswu("无", content.get("jsks" + mm) + "") || containswu("无", content.get("jsjs" + mm) + "")
                                            || containswu("无", content.get("jskstwo" + mm) + "") || containswu("无", content.get("jsjstwo" + mm) + "")) {
                                        replaceGoodsWu(content, mm);
                                        goodsMuBan.add(mm);
                                    } else {
                                        break;
                                    }
                                }

                                Map gg = new HashMap();
                                for (int l = 0; l < goodsMuBan.size(); l++) {
                                    int io = (int) goodsMuBan.get(l);
                                    String cfsnr = content.get("fsnr" + io) == null ? "" : (String) content.get("fsnr" + io);
                                    List cfsnrList = Arrays.asList(cfsnr.split("\\|\\|"));
                                    String cclfs = (String) content.get("clfs" + io);// 处理方式
                                    List cclfsList = Arrays.asList(cclfs.split(","));
                                    for (int o = k; o < cWords.size(); o++) {
                                        String cdn = (String) cWords.get(o);
                                        // 是否到了结束位置
                                        // 是否触碰到了结束字段
                                        if (!"".equals(cdn) && end(goodEndStr, cdn, cWords, clfsList, fsnrList, o, content.get("jsjs" + m) + "", o)) {
                                            break;
                                        }
                                        // 是否到了下一个关键字
                                        if (o != k && contains(cdn, content.get("jsks" + m) + "")) {
                                            if (prefield(cWords, clfsList, fsnrList, o, content.get("jsks" + m) + "", o)) {// 前置字段 特殊处理
                                                break;
                                            }
                                        }
                                        if ("1".equals(content.get("gz" + io))) {// word 间隔
                                            if (contains(cdn, content.get("jsks" + io) + "")) {
                                                if (!prefield(cWords, cclfsList, cfsnrList, o, content.get("jsks" + io) + "", o)) {// 前置字段 特殊处理
                                                    continue;
                                                }
                                                List<String> gznrList = Arrays.asList(((String) content.get("gznr" + io)).split(","));
                                                List<String> ysmcList = Arrays.asList(((String) content.get("ysmc" + io)).split(","));
                                                for (int rm = 0; rm < gznrList.size(); rm++) {
                                                    if (o + Integer.valueOf(gznrList.get(rm)) < cWords.size()) {
                                                        String v = cWords.get(o + Integer.valueOf(gznrList.get(rm))) + "";
                                                        v = v.trim();
                                                        if (oConvertUtils.isEmpty(gg.get(ysmcList.get(rm)))) {
                                                            if (!"".equals(v)) {
                                                                v = handleData(cclfsList, cfsnrList, v, true);
                                                                gg.put(ysmcList.get(rm), v);
                                                            } else {
                                                                gg.put(ysmcList.get(rm), v);
                                                            }
                                                        }
                                                    }
                                                }
                                                if (cclfsList.contains("15")) {// 非空
                                                    for (int rm = 0; rm < gznrList.size(); rm++) {
                                                        if (oConvertUtils.isEmpty(gg.get(ysmcList.get(rm)))) {
                                                            stop = true;
                                                            break;
                                                        }
                                                    }
                                                    if (stop) {
                                                        break;
                                                    }
                                                }
                                                break;
                                            }
                                        } else if ("6".equals(content.get("gz" + io))) {// word 无规则
                                            List<String> ysmcList = Arrays.asList(((String) content.get("ysmc" + io)).split(","));
                                            if ("5".equals(cclfs)) {// 默认
                                                for (int rm = 0; rm < ysmcList.size(); rm++) {
                                                    if (oConvertUtils.isEmpty(mainData.get(ysmcList.get(rm)))) {
                                                        gg.put(ysmcList.get(rm), cfsnr);
                                                    }
                                                }
                                            }
                                            break;
                                        } else if ("9".equals(content.get("gz" + io))) {// word 行
                                            if (contains(cdn, content.get("jsks" + io) + "")) {
                                                if (!prefield(cWords, cclfsList, cfsnrList, o, content.get("jsks" + io) + "", o)) {// 前置字段 特殊处理
                                                    continue;
                                                }
                                                List<String> ysmcList = Arrays.asList(((String) content.get("ysmc" + io)).split(","));
                                                for (int rm = 0; rm < ysmcList.size(); rm++) {
                                                    String v = "";
                                                    if ("5".equals(cclfs)) {// 默认
                                                        v = cfsnr;
                                                        gg.put(ysmcList.get(rm), cfsnr);
                                                    } else {
                                                        if (oConvertUtils.isEmpty(gg.get(ysmcList.get(rm)))) {
                                                            v = handleData(cclfsList, cfsnrList, cdn, true);
                                                            gg.put(ysmcList.get(rm), v);
                                                        }

                                                    }
                                                }
                                                if (cclfsList.contains("15")) {// 非空
                                                    for (int rm = 0; rm < ysmcList.size(); o++) {
                                                        if (oConvertUtils.isEmpty(gg.get(ysmcList.get(rm)))) {
                                                            stop = true;
                                                            break;
                                                        }
                                                    }
                                                    if (stop) {
                                                        break;
                                                    }
                                                }
                                                break;
                                            }
                                        }
                                    }
                                    if (stop) {
                                        stop = false;
                                        break;
                                    }
                                    if (l == goodsMuBan.size() - 1) {
                                        if (!gg.isEmpty()) {
                                            gg.put("n", xuhao.get(xuHao));
                                            gg.put("p",j);
                                            goods.add(gg);
                                        }

                                    }
                                }
                            }

                        }
                        if (stop) {
                            break;
                        }
                    }
                }
                if (stop) {
                    break;
                }
            }
        }

        return goods;
    }
    public static List parsePdfFile(JSONObject content,List pdfContent,List pdfs,Map mainData){
        int goodStart = 0;
        float fgoodStart = 0;
        float goodBottom = 0;
        List goodEndStr = new ArrayList();
        List goods = new ArrayList();
        // pdf处理
        List goodStepList = new ArrayList();
        List goodStepMapList = new ArrayList();
        List goodsMuBanPdf = new ArrayList();
        List goodsTwo = new ArrayList();
        int startNum = 0;
        String xuHao = "";
        Map<String, Integer> xuhao = new HashMap();
        //excel处理
        List goodsThree = new ArrayList();
        List<String> ksValues = new ArrayList<>();
        for (int i = 0; i < pdfContent.size(); i++) {
            int m = (int) pdfContent.get(i);
            String mm = (String) content.get("jsks" + m);
            if (oConvertUtils.isNotEmpty(mm)){
                ksValues.addAll(Arrays.asList(mm.split("\\|\\|")));
            }else{
            }
        }
        for (int j = 0; j < pdfs.size(); j++) {
            Map n = (Map) pdfs.get(j);
            if (n.get("words_result") != null) {
                List cWords = (List) n.get("words_result");
                for (int k = 0; k < cWords.size(); k++) {
                    Map dnMap = (Map) cWords.get(k);
                    if (oConvertUtils.isEmpty(dnMap.get("way"))) {
                        dnMap.put("way", "pdf");
                    }
                    Map location = (Map) dnMap.get("location");
                    location.put("x0", Float.valueOf(location.get("left") + ""));
                    location.put("page", dnMap.get("page"));
                    location.put("x1", Float.valueOf(location.get("left") + "") + Float.valueOf(location.get("width") + ""));
                }
            }
        }
        for (int i = 0; i < pdfContent.size(); i++) {
            int m = (int) pdfContent.get(i);
            boolean stop = false;
            startNum = 0;
//                    content.get("jsks" + m)
            for (int j = 0; j < pdfs.size(); j++) {
                Map n = (Map) pdfs.get(j);
                String dFinal = "";
                Map maxlocation = null;
                Map minlocation = null;
                Boolean start = false;
                String clfs = (String) content.get("clfs" + m);// 处理方式
                String fsnr = content.get("fsnr" + m) == null ? "" : (String) content.get("fsnr" + m);
                List fsnrList = Arrays.asList(fsnr.split("\\|\\|"));
                List clfsList = Arrays.asList(clfs.split(","));
                Map jsksLocation = null;
                Map goodStartLocatin = null;
                Map previous = null;
                float trHeight = 0;
                if (n.get("words_result") != null) {
                    List cWords = (List) JSONArray.parse(JSONObject.toJSONString(n.get("words_result")));
                    for (int k = 0; k < cWords.size(); k++) {
                        Map dnMap = (Map) cWords.get(k);
                        String dn = (String) dnMap.get("words");
                        dn = dn.trim();
                        dn = StringUtils.strip(dn, "\n");
//                            dn = JSON.toJSONString(dn);
//                            dn = dn.substring(1,dn.length()-1);
                        Map location = (Map) dnMap.get("location");
                        float ltop = Float.valueOf(location.get("top") + "");
                        float lbottom = ltop + Float.valueOf(location.get("height") + "");
                        if ("13".equals(content.get("gz" + m)) || "12".equals(content.get("gz" + m))) {// pdf 关键字  pdf 表格
                            if (clfsList.contains("6") || clfsList.contains("12")) {// 处理方式是商品 箱号 代表接下来要循环拿取
                                if ("12".equals(content.get("gz" + m))) {// pdf 表格
                                    if (contains(dn, content.get("jsks" + m) + "")) {
                                        if (!prefield(cWords, clfsList, fsnrList, k, content.get("jsks" + m) + "", k)) {// 前置字段 特殊处理
                                            continue;
                                        }
                                        Boolean suoyin = true;
//                                        if (clfsList.contains("23")) {// 索引字段
                                        if (!prefieldIndex(cWords, clfsList, fsnrList, k, content.get("jsks" + m) + "", k)) {
                                            suoyin = false;
                                        }
//                                        }
                                        if (suoyin) {
                                            if (xuhao.get(content.get("jsks" + m) + "") == null) {
                                                xuhao.put(content.get("jsks" + m) + "", 0);
                                                xuHao = content.get("jsks" + m) + "";
                                            } else {
                                                xuhao.put(content.get("jsks" + m) + "", xuhao.get(content.get("jsks" + m) + "") + 1);
                                            }
                                        }
                                        // 先找商品开始的位置
//                                        goodStart = k + Integer.valueOf(content.get("gznr" + m) + "");
                                        fgoodStart = 0;
                                        goodBottom = 0;
                                        jsksLocation = null;
                                        goodStartLocatin = null;
                                        previous = null;
                                        trHeight = 0;
                                        goodStepList.clear();
                                        goodEndStr = Arrays.asList((content.get("jsjs" + m) + "").split("\\|\\|"));
                                        String goodsStart = Arrays.asList((content.get("fsnr" + m) + "").split("\\|\\|")).get(clfsList.indexOf("6")) + "";
                                        goodStepMapList.clear();
                                        goodsMuBanPdf.clear();

//                                        for (int ii = i + 1; ii < pdfContent.size(); ii++) {// 获取商品模板
//                                            int mm = (int) pdfContent.get(ii);
//                                            if (containswu("无", content.get("jsks" + mm) + "") || containswu("无", content.get("jsjs" + mm) + "")
//                                                    || containswu("无", content.get("jskstwo" + mm) + "") || containswu("无", content.get("jsjstwo" + mm) + "")) {
//                                                replaceGoodsWu(content, mm);
//                                                goodsMuBanPdf.add(mm);
//                                                String fsnrFour = (String) content.get("fsnr" + mm);
//                                                String cclfs = (String) content.get("clfs" + mm);
//                                                List cclfsList = Arrays.asList(cclfs.split(","));
//                                                if (cclfsList.indexOf("9") != -1) {
//                                                    List infsnrList = Arrays.asList(Arrays.asList(fsnrFour.split("\\|\\|")).get(cclfsList.indexOf("9")).split("~~"));
//                                                    List tableList = tables(infsnrList);
//                                                    for (int l = 0; l < tableList.size(); l++) {
//                                                        if (!goodStepList.contains(tableList.get(l))) {
//                                                            goodStepList.add(tableList.get(l));
//                                                        }
//                                                    }
//                                                }
//                                            } else {
//                                                break;
//                                            }
//                                        }
//                                        for (int l = 0; l < goodStepList.size(); l++) {
//                                            goodStepMapList.add(1);
//                                        }
                                        int newK = k;
                                        int newE = cWords.size();
                                        int startPosition = 0;
                                        boolean endFlag = false;
                                        boolean startFlag = false;
                                        for (int o = newK; o < newE; o++) {// 获取起始位置
                                            if (newK - (o - newK) - 1 >= 0 && !startFlag) {
                                                Map cdnMap = (Map) cWords.get(newK - (o - newK) - 1);
                                                String cdn = (String) cdnMap.get("words");
                                                Map cdnLocal = (Map) cdnMap.get("location");
                                                // 是否触碰到了结束字段
                                                if (!"".equals(cdn) && end(goodEndStr, cdn, cWords, clfsList, fsnrList, newK - (o - newK) - 1, content.get("jsjs" + m) + "", newK - (o - newK) - 1)) {
                                                    startFlag = true;
                                                }
                                                // 是否触碰到了开始
//                                                    if (!"".equals(cdn) && o!=newK&&contains(dn, content.get("jsks" + m) + "")) {
//                                                        if (!prefield(cWords, clfsList, fsnrList, newK-(o-newK)-1, content.get("jsks" + m) + "", newK-(o-newK)-1)) {// 前置字段 特殊处理
//                                                            break;
//                                                        }
//                                                    }
                                                String valc = containStr(cdn, goodsStart);
                                                if (Strings.isNotEmpty(valc)) {
                                                    goodStartLocatin = JSONObject.parseObject(JSONObject.toJSONString((Map) cdnMap.get("location")));
                                                    startPosition = newK - (o - newK) - 1;
                                                    float w = (float) ((cdn.indexOf(valc) + 0.0) / (cdn.length() + 0.0) * Float.valueOf(goodStartLocatin.get("width") + ""));
                                                    float width = (float) ((valc.length() + 0.0) / (cdn.length() + 0.0) * Float.valueOf(goodStartLocatin.get("width") + ""));
                                                    goodStartLocatin.put("width", width);
                                                    goodStartLocatin.put("left", Float.valueOf(goodStartLocatin.get("left") + "") + w);
                                                } else if (contains(cdn, goodsStart)) {// 获取商品表格起始列
                                                    goodStartLocatin = (Map) cdnMap.get("location");
                                                    startPosition = newK - (o - newK) - 1;
                                                }
                                                if (goodStartLocatin != null) {
                                                    break;
                                                }
                                            }
                                            if (!endFlag) {
                                                Map cdnMap = (Map) cWords.get(o);
                                                String cdn = (String) cdnMap.get("words");
                                                Map cdnLocal = (Map) cdnMap.get("location");
                                                // 是否触碰到了结束字段
                                                if (!"".equals(cdn) && end(goodEndStr, cdn, cWords, clfsList, fsnrList, o, content.get("jsjs" + m) + "", o)) {
                                                    endFlag = true;
                                                }
                                                // 是否触碰到了开始
//                                                if (!"".equals(cdn) && o!=newK&&contains(dn, content.get("jsks" + m) + "")) {
//                                                    if (!prefield(cWords, clfsList, fsnrList, o, content.get("jsks" + m) + "", o)) {// 前置字段 特殊处理
//                                                        break;
//                                                    }
//                                                }
                                                String valc = containStr(cdn, goodsStart);
                                                if (Strings.isNotEmpty(valc)) {
                                                    goodStartLocatin = JSONObject.parseObject(JSONObject.toJSONString((Map) cdnMap.get("location")));
                                                    startPosition = o;
                                                    float w = (float) ((cdn.indexOf(valc) + 0.0) / (cdn.length() + 0.0) * Float.valueOf(goodStartLocatin.get("width") + ""));
                                                    float width = (float) ((valc.length() + 0.0) / (cdn.length() + 0.0) * Float.valueOf(goodStartLocatin.get("width") + ""));
                                                    goodStartLocatin.put("width", width);
                                                    goodStartLocatin.put("left", Float.valueOf(goodStartLocatin.get("left") + "") + w);
                                                } else if (contains(cdn, goodsStart)) {// 获取商品表格起始列
                                                    goodStartLocatin = (Map) cdnMap.get("location");
                                                    startPosition = o;
                                                }
                                            }
                                            if (goodStartLocatin != null || (startFlag && endFlag)) {
                                                break;
                                            }
                                        }
                                        float height = 50;
                                        if (goodStartLocatin != null) {
                                            height = Math.abs(Float.valueOf(goodStartLocatin.get("top") + "") - Float.valueOf(location.get("top") + "")) + 1;
                                            if (height < 50) {
                                                height = 50;
                                            }
                                        }
                                        float h = Math.abs(Float.valueOf(location.get("top") + "") - Float.valueOf(location.get("top") + "")) + 1;
                                        if (h > height) {
                                            height = h;
                                        }
                                        boolean gFlag = true;
                                        boolean lFlag = true;

                                        for (int ii = i + 1; ii < pdfContent.size(); ii++) {// 获取商品模板
                                            int mm = (int) pdfContent.get(ii);
                                            if (containswu("无", content.get("jsks" + mm) + "") || containswu("无", content.get("jsjs" + mm) + "")
                                                    || containswu("无", content.get("jskstwo" + mm) + "") || containswu("无", content.get("jsjstwo" + mm) + "")) {
                                                replaceGoodsWu(content, mm);
                                                goodsMuBanPdf.add(mm);
                                                String fsnrFour = (String) content.get("fsnr" + mm);
                                                String cclfs = (String) content.get("clfs" + mm);
                                                List cclfsList = Arrays.asList(cclfs.split(","));

                                                if (cclfsList.indexOf("9") != -1) {
                                                    List infsnrList = Arrays.asList(Arrays.asList(fsnrFour.split("\\|\\|")).get(cclfsList.indexOf("9")).split("~~"));
                                                    List tableList = tables(infsnrList);
                                                    goodStepList.add(tableList);
                                                    List nns = new ArrayList();
                                                    for (int l = 0; l < tableList.size(); l++) {
                                                        nns.add(1);
                                                    }
                                                    goodStepMapList.add(nns);
//                                                    for (int l = 0; l < tableList.size(); l++) {
//                                                        if (!goodStepList.contains(tableList.get(l))) {
//                                                            goodStepList.add(tableList.get(l));
//                                                        }
//                                                    }
                                                }else{
                                                    goodStepMapList.add(new ArrayList<>());
                                                    goodStepList.add(1);
                                                }
                                            } else {
                                                break;
                                            }
                                        }
//                                        for (int l = 0; l < goodStepList.size(); l++) {
//                                            goodStepMapList.add(1);
//                                        }

                                        for (int o = startPosition; o < newE; o++) {// 获取大小位置
                                            Map cdnMap = (Map) cWords.get(o);
                                            String cdn = (String) cdnMap.get("words");
                                            Map cdnLocal = (Map) cdnMap.get("location");
                                            // 是否触碰到了结束字段
                                            if (!"".equals(cdn) && end(goodEndStr, cdn, cWords, clfsList, fsnrList, o, content.get("jsjs" + m) + "", o)) {
                                                break;
                                            }
                                            for (int co = 0; co < goodStepList.size(); co++) {// 正向获取
                                                if (!"1".equals(goodStepList.get(co)+"")){
                                                    List cs = (List) goodStepMapList.get(co);
                                                    List ts = (List) goodStepList.get(co);
                                                    for (int l = 0; l < ts.size(); l++) {
                                                        if (contains(cdn, ts.get(l) + "") && "1".equals(cs.get(l)+"")) {
                                                            List clfsc = Arrays.asList((content.get("clfs" + goodsMuBanPdf.get(co)) + "").split(","));
                                                            if (!prefield(cWords, clfsc, prefieldBetween(clfsc,Arrays.asList((content.get("fsnr" + goodsMuBanPdf.get(co)) + "").split("\\|\\|")),l), o, ts.get(l)+"", o)) {// 前置字段 特殊处理
                                                                continue;
                                                            }
                                                            if (clfsList.contains("27")){// pdf表格表头自动撑开
                                                                Map cos = JSONObject.parseObject(JSONObject.toJSONString(cdnMap));
                                                                Map cdnPos = (Map) cos.get("location");
                                                                if (oConvertUtils.isNotEmpty(cdnPos.get("cell"))){
                                                                    List<BigDecimal> cellList = (List<BigDecimal>) cdnPos.get("cell");
                                                                    cdnPos.put("left",cellList.get(0).add(new BigDecimal(1)));
                                                                    cdnPos.put("x0",cellList.get(0).add(new BigDecimal(1)));
                                                                    cdnPos.put("x1",cellList.get(2).subtract(new BigDecimal(1)));
                                                                    cdnPos.put("width",cellList.get(2).subtract(cellList.get(0)).subtract(new BigDecimal(3)));
                                                                    cdnPos.put("height",cellList.get(3).subtract(cellList.get(1)).subtract(new BigDecimal(3)));
                                                                    cs.set(l, cos);
                                                                }else{
                                                                    cs.set(l, cdnMap);
                                                                }
                                                            }else{
                                                                cs.set(l, cdnMap);
                                                            }
                                                        }
                                                    }
                                                }
//                                                if (contains(cdn, goodStepList.get(co) + "") && goodStepMapList.get(co).equals(1)) {
//                                                    goodStepMapList.set(co, cdnMap);
//                                                }

                                            }
                                            boolean csStop = true;
                                            for (int l = 0; l < goodStepMapList.size(); l++) {
                                                List cs = (List) goodStepMapList.get(l);
                                                if (cs.contains(1)){
                                                    csStop = false;
                                                    break;
                                                }
                                            }
                                            if(csStop){
                                                break;
                                            }
//                                            if (!goodStepMapList.contains(1)) {
//                                                break;
//                                            }
                                            if (goodStartLocatin != null && gFlag) {
                                                if (Math.abs(Float.valueOf(goodStartLocatin.get("top") + "") - Float.valueOf(cdnLocal.get("top") + "")) > ((cdnMap.get("way") + "").equals("pdf") ? height * 2 : height)) {
                                                    gFlag = false;
                                                }
                                            }
                                            if (Math.abs(Float.valueOf(location.get("top") + "") - Float.valueOf(cdnLocal.get("top") + "")) > ((cdnMap.get("way") + "").equals("pdf") ? height * 2 : height)) {
                                                lFlag = false;
                                            }
                                            if (!gFlag && !lFlag) {
                                                break;
                                            }
                                        }
                                        gFlag = true;
                                        lFlag = true;
                                        for (int o = startPosition; o > 0; o--) {// 获取大小位置
                                            Map cdnMap = (Map) cWords.get(o);
                                            String cdn = (String) cdnMap.get("words");
                                            Map cdnLocal = (Map) cdnMap.get("location");
                                            for (int co = 0; co < goodStepList.size(); co++) {// 逆向获取
                                                if (!"1".equals(goodStepList.get(co)+"")){
                                                    List cs = (List) goodStepMapList.get(co);
                                                    List ts = (List) goodStepList.get(co);
                                                    for (int l = 0; l < ts.size(); l++) {
                                                        if (contains(cdn, ts.get(l) + "") && "1".equals(cs.get(l)+"")) {
                                                            List clfsc = Arrays.asList((content.get("clfs" + goodsMuBanPdf.get(co)) + "").split(","));
                                                            if (!prefield(cWords, clfsc, prefieldBetween(clfsc,Arrays.asList((content.get("fsnr" + goodsMuBanPdf.get(co)) + "").split("\\|\\|")),l), o, ts.get(l)+"", o)) {// 前置字段 特殊处理
                                                                continue;
                                                            }
                                                            if (clfsList.contains("27")){// pdf表格表头自动撑开
                                                                Map cos = JSONObject.parseObject(JSONObject.toJSONString(cdnMap));
                                                                Map cdnPos = (Map) cos.get("location");
                                                                if (oConvertUtils.isNotEmpty(cdnPos.get("cell"))){
                                                                    List<BigDecimal> cellList = (List<BigDecimal>) cdnPos.get("cell");
                                                                    cdnPos.put("left",cellList.get(0).add(new BigDecimal(1)));
                                                                    cdnPos.put("x0",cellList.get(0).add(new BigDecimal(1)));
                                                                    cdnPos.put("x1",cellList.get(2).subtract(new BigDecimal(1)));
                                                                    cdnPos.put("width",cellList.get(2).subtract(cellList.get(0)).subtract(new BigDecimal(3)));
                                                                    cdnPos.put("height",cellList.get(3).subtract(cellList.get(1)).subtract(new BigDecimal(3)));
                                                                    cs.set(l, cos);
                                                                }else{
                                                                    cs.set(l, cdnMap);
                                                                }
                                                            }else{
                                                                cs.set(l, cdnMap);
                                                            }
                                                        }
                                                    }
                                                }
//                                                if (contains(cdn, goodStepList.get(co) + "") && goodStepMapList.get(co).equals(1)) {
//                                                    goodStepMapList.set(co, cdnMap);
//                                                }
                                            }
                                            boolean csStop = true;
                                            for (int l = 0; l < goodStepMapList.size(); l++) {
                                                List cs = (List) goodStepMapList.get(l);
                                                if (cs.contains(1)){
                                                    csStop = false;
                                                    break;
                                                }
                                            }
                                            if(csStop){
                                                break;
                                            }
//                                            if (!goodStepMapList.contains(1)) {
//                                                break;
//                                            }
                                            if (goodStartLocatin != null) {
                                                if (Math.abs(Float.valueOf(goodStartLocatin.get("top") + "") - Float.valueOf(cdnLocal.get("top") + "")) > ((cdnMap.get("way") + "").equals("pdf") ? height * 2 : height)) {
                                                    gFlag = false;
                                                }
                                            }
                                            if (Math.abs(Float.valueOf(location.get("top") + "") - Float.valueOf(cdnLocal.get("top") + "")) > ((cdnMap.get("way") + "").equals("pdf") ? height * 2 : height)) {
                                                lFlag = false;
                                            }
                                            if (!gFlag && !lFlag) {
                                                break;
                                            }
                                        }


                                        if (clfsList.contains("21") && goodStartLocatin != null) {// 偏移
                                            String pianyi = (String) fsnrList.get(clfsList.indexOf("21"));
                                            goodStartLocatin = JSONObject.parseObject(JSONObject.toJSONString(goodStartLocatin));

                                            goodStartLocatin.put("left", Float.valueOf(goodStartLocatin.get("left") + "") + Integer.valueOf(pianyi) * ((dnMap.get("way") + "").equals("pdf") ? 2 : 1));
                                        }

                                        if (startPosition > 0) {
                                            boolean findTop15 = false;
                                            boolean findBottom15 = false;
                                            for (int o = startPosition; o < newE; o++) {// 获取起始多余字段
                                                if (o + 1 < cWords.size()){
                                                    Map cc = (Map) ((Map) cWords.get(o + 1)).get("location");
                                                    Object vv = ((Map) cWords.get(o + 1)).get("words");
                                                    if (!findBottom15) {
                                                        if (Math.abs(Float.valueOf(goodStartLocatin.get("top") + "").floatValue() - Float.valueOf(cc.get("top") + "").floatValue()) < ((dnMap.get("way") + "").equals("pdf") ? 14 : 7)) {
                                                            if (Float.valueOf(goodStartLocatin.get("left") + "") > Float.valueOf(cc.get("left") + "") + Float.valueOf(cc.get("width") + "")) {
                                                                if (previous == null || Float.valueOf(cc.get("left") + "") + Float.valueOf(cc.get("width") + "") > Float.valueOf(previous.get("left") + "") + Float.valueOf(previous.get("width") + "")) {
                                                                    previous = cc;
                                                                }
                                                            }
                                                        } else {
                                                            findBottom15 = true;
                                                        }
                                                    }
                                                }
                                                if (!findTop15 && startPosition - (o - startPosition) -1 >= 0) {
                                                    Map cc = (Map) ((Map) cWords.get(startPosition - (o - startPosition) - 1)).get("location");
                                                    Object vv = ((Map) cWords.get(o - 1)).get("words");
                                                    if (Math.abs(Float.valueOf(goodStartLocatin.get("top") + "").floatValue() - Float.valueOf(cc.get("top") + "").floatValue()) < ((dnMap.get("way") + "").equals("pdf") ? 14 : 7)) {
                                                        if (Float.valueOf(goodStartLocatin.get("left") + "") > Float.valueOf(cc.get("left") + "") + Float.valueOf(cc.get("width") + "")) {
                                                            if (previous == null || Float.valueOf(cc.get("left") + "") + Float.valueOf(cc.get("width") + "") > Float.valueOf(previous.get("left") + "") + Float.valueOf(previous.get("width") + "")) {
                                                                previous = cc;
                                                            }
                                                        }
                                                    } else {
                                                        findTop15 = true;
                                                    }
                                                }
                                                if (findTop15 && findBottom15) {
                                                    break;
                                                }
                                            }
                                        }
                                        if (clfsList.contains("20") && goodStartLocatin != null) {
                                            trHeight = Float.valueOf(fsnrList.get(clfsList.indexOf("20")) + "");
                                            for (int o = startPosition+1; o < newE; o++) {// pdf起始位置拔高
                                                Map cdnMap = (Map) cWords.get(o);
                                                String cdn = (String) cdnMap.get("words");
                                                Map cdnLocal = (Map) cdnMap.get("location");
                                                // 是否触碰到了结束字段
                                                if (!"".equals(cdn) && end(goodEndStr, cdn, cWords, clfsList, fsnrList, o, content.get("jsjs" + m) + "", o)) {
                                                    break;
                                                }
                                                float top = 0;
                                                if (Float.valueOf(cdnLocal.get("left") + "") < Float.valueOf(goodStartLocatin.get("left") + "") + Float.valueOf(goodStartLocatin.get("width") + "") && oConvertUtils.isEmpty(cdnLocal.get("oldtop"))) {
                                                    if (clfsList.contains("7")) {
                                                        if (oConvertUtils.isNotEmpty(common.zhengze(cdn, fsnrList.get(clfsList.indexOf("7")) + ""))) {
                                                            if ((cdnMap.get("way") + "").equals("pdf")) {// 属于图片
                                                                top = Float.valueOf(cdnLocal.get("top") + "") + trHeight * 2;
                                                            } else {// 属于纸质可读写的
                                                                top = Float.valueOf(cdnLocal.get("top") + "") + trHeight;
                                                            }
                                                            cdnLocal.put("oldtop", cdnLocal.get("top"));
                                                            cdnLocal.put("top", top);
                                                            cdnLocal.put("left", Float.valueOf(cdnLocal.get("left") + "") - ((cdnMap.get("way") + "").equals("pdf") ? 60 : 30));
                                                        }
                                                    } else {
                                                        if ((cdnMap.get("way") + "").equals("pdf")) {
                                                            top = Float.valueOf(cdnLocal.get("top") + "") + trHeight * 2;
                                                        } else {// 属于纸质可读写的
                                                            top = Float.valueOf(cdnLocal.get("top") + "") + trHeight;
                                                        }
                                                        cdnLocal.put("oldtop", cdnLocal.get("top"));
                                                        cdnLocal.put("top", top);
                                                        cdnLocal.put("left", Float.valueOf(cdnLocal.get("left") + "") - ((cdnMap.get("way") + "").equals("pdf") ? 60 : 30));

                                                    }
                                                }
                                                if (top != 0) {
                                                    for (int oo = o - 1; oo >= 0; oo--) {// pdf起始位置拔高
                                                        Map cdnMapTwo = (Map) cWords.get(oo);
                                                        Map cdnLocalTwo = (Map) cdnMapTwo.get("location");
                                                        if (Float.valueOf(cdnLocalTwo.get("top") + "") < top || oConvertUtils.isNotEmpty(cdnMapTwo.get("page")) && Float.valueOf(cdnMapTwo.get("page") + "") < Float.valueOf(cdnMap.get("page") + "")) {
                                                            if (Math.abs(Float.valueOf(cdnLocalTwo.get("top") + "") - Float.valueOf(cdnLocal.get("top") + "")) <= ((cdnMap.get("way") + "").equals("pdf") ? 6 : 3)) { // 排除同一行都处于商品起始的下面
                                                                cdnLocal.put("top", top + ((cdnMap.get("way") + "").equals("pdf") ? 8 : 5));
                                                            }
                                                            cWords.add(oo + 1, cdnMap);
                                                            cWords.remove(o + 1);
                                                            break;
                                                        }
                                                    }
                                                }
                                            }
                                            if (oConvertUtils.isEmpty(goodStartLocatin.get("oldtop"))) {
                                                goodStartLocatin.put("oldtop", goodStartLocatin.get("top"));
                                                goodStartLocatin.put("left", Float.valueOf(goodStartLocatin.get("left") + "") - ((dnMap.get("way") + "").equals("pdf") ? 60 : 30));
                                            }
                                        }
                                        if (clfsList.contains("27")&&previous != null){// pdf表格表头自动撑开
                                            previous = JSONObject.parseObject(JSONObject.toJSONString(previous));
                                            if (oConvertUtils.isNotEmpty(previous.get("cell"))){
                                                List<BigDecimal> cellList = (List<BigDecimal>) previous.get("cell");
                                                previous.put("left",cellList.get(0).add(new BigDecimal(1)));
                                                previous.put("x0",cellList.get(0).add(new BigDecimal(1)));
                                                previous.put("x1",cellList.get(2).subtract(new BigDecimal(1)));
                                                previous.put("width",cellList.get(2).subtract(cellList.get(0)).subtract(new BigDecimal(3)));
                                                previous.put("height",cellList.get(3).subtract(cellList.get(1)).subtract(new BigDecimal(3)));
                                            }
                                        }
                                        if (goodStartLocatin != null) {
                                            for (int o = startPosition; o < newE; o++) {// 获取商品位置
                                                Map cdnMap = (Map) cWords.get(o);
                                                Map local = (Map) cdnMap.get("location");
                                                if (oConvertUtils.isNotEmpty(goodStartLocatin.get("cellBottom")) && oConvertUtils.isNotEmpty(local.get("cellBottom")) && (Float.valueOf(goodStartLocatin.get("cellBottom") + "") - Float.valueOf(goodStartLocatin.get("cellTop") + "")) < 100&&oConvertUtils.isNotEmpty(local.get("cellBottom")) && (Float.valueOf(local.get("cellBottom") + "") - Float.valueOf(local.get("cellTop") + "")) < 150) {
                                                    if (Float.valueOf(local.get("top") + "") >= Float.valueOf(goodStartLocatin.get("cellBottom") + "")) {
                                                        if (previous != null) {
                                                            if ((Float.valueOf(local.get("left") + "") > (Float.valueOf(previous.get("left") + "") + Float.valueOf(previous.get("width") + "")))) {
                                                                if (Float.valueOf(local.get("top") + "") >= goodBottom) {
                                                                    goodBottom = Float.valueOf(local.get("cellBottom") + "");
                                                                    fgoodStart = Float.valueOf(local.get("cellTop") + "");
                                                                    break;
                                                                } else {
                                                                    goodBottom = 0;
                                                                }
                                                            }
                                                        } else {
                                                            if (Float.valueOf(local.get("top") + "") >= goodBottom) {
                                                                goodBottom = Float.valueOf(local.get("cellBottom") + "");
                                                                fgoodStart = Float.valueOf(local.get("cellTop") + "");
                                                                break;
                                                            } else {
                                                                goodBottom = 0;
                                                            }
                                                        }
                                                    }else if(local.get("page")!=null&&goodStartLocatin.get("page")!=null&&local.get("page")!=goodStartLocatin.get("page")){
                                                        if (previous != null) {
                                                            if ((Float.valueOf(local.get("left") + "") > (Float.valueOf(previous.get("left") + "") + Float.valueOf(previous.get("width") + "")))) {
                                                                goodBottom = Float.valueOf(local.get("cellBottom") + "");
                                                                fgoodStart = Float.valueOf(local.get("cellTop") + "");
                                                                break;
                                                            }
                                                        } else {
                                                            goodBottom = Float.valueOf(local.get("cellBottom") + "");
                                                            fgoodStart = Float.valueOf(local.get("cellTop") + "");
                                                            break;
                                                        }
                                                    }
                                                } else {
                                                    if (Math.abs(Float.valueOf(local.get("top") + "").floatValue() - Float.valueOf(goodStartLocatin.get("top") + "").floatValue())> ((cdnMap.get("way") + "").equals("pdf") ? 5 : 2.5) && (Float.valueOf(local.get("left") + "") < (Float.valueOf(goodStartLocatin.get("left") + "") + Float.valueOf(goodStartLocatin.get("width") + "")))) {
                                                        if (previous != null) {
                                                            if ((Float.valueOf(local.get("left") + "") > (Float.valueOf(previous.get("left") + "") + Float.valueOf(previous.get("width") + "")))) {
                                                                if (k < o) {
                                                                    goodStart = o;
                                                                    break;
                                                                }
                                                            } else {
                                                                if (Float.valueOf(goodStartLocatin.get("left") + "") < (Float.valueOf(local.get("left") + "") + Float.valueOf(local.get("width") + ""))) {
                                                                    if (k < o) {
                                                                        goodStart = o;
                                                                        break;
                                                                    }
                                                                }
                                                            }
                                                        } else {
                                                            if (k < o) {
                                                                goodStart = o;
                                                                break;
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                    } else if (!"".equals(dn) && end(goodEndStr, dn, cWords, clfsList, fsnrList, k, content.get("jsjs" + m) + "", k)) {
                                        goodStart = 0;
                                        fgoodStart = 0;
                                        goodBottom = 0;
                                        continue;
                                    } else if (goodBottom == 0 && k > goodStart) {
                                        goodStart = 0;
                                        fgoodStart = 0;
                                        goodBottom = 0;
                                    } else if ((goodBottom != 0 && ltop >= fgoodStart && lbottom <= goodBottom) || (goodStart != 0 && goodBottom == 0 && goodStart == k)) {
                                        if ("".equals(dn) || goodStartLocatin == null) {
                                            goodStart = 0;
                                            fgoodStart = 0;
                                            goodBottom = 0;
                                            continue;
                                        }

                                        Map gg = new HashMap();
                                        int stepIndex = k;
                                        float goodBottomTwo = goodBottom;
                                        boolean hasStop = false;
                                        List emp = new ArrayList();
                                        boolean hebing = false;
                                        for (int l = 0; l < goodsMuBanPdf.size(); l++) {
                                            int g = (int) goodsMuBanPdf.get(l);
                                            if ("4".equals(content.get("gz" + g))) {//pdf 行
                                                String cfsnr = content.get("fsnr" + g) == null ? "" : (String) content.get("fsnr" + g);
                                                String cclfs = (String) content.get("clfs" + g);
                                                List cfsnrList = Arrays.asList(cfsnr.split("\\|\\|"));
                                                List cclfsList = Arrays.asList(cclfs.split(","));
                                                String v = "";
                                                boolean noFind = false;
                                                List<String> pianyi = new ArrayList();
                                                if (cclfsList.contains("21")) {// 偏移
                                                    pianyi = Arrays.asList(((String) cfsnrList.get(cclfsList.indexOf("21"))).split("~~"));
                                                }
                                                if (cclfsList.contains("9")) {
                                                    fsnr = (String) cfsnrList.get(cclfsList.indexOf("9"));
                                                    List infsnrList = Arrays.asList(fsnr.split("~~"));
                                                    maxlocation = null;
                                                    minlocation = null;
                                                    for (int o = 0; o < infsnrList.size(); o++) {// 比大小来寻找值
                                                        String val = (String) infsnrList.get(o);
                                                        if (val.contains(">")) {
//                                                            int index = goodStepList.indexOf(val.substring(1));
//                                                            if (goodStepMapList.get(index).equals(1)) {
//                                                                noFind = true;
//                                                                break;
//                                                            }
//                                                            String cdnTwo = ((Map) goodStepMapList.get(index)).get("words") + "";
//                                                            minlocation = (Map) ((Map) goodStepMapList.get(index)).get("location");
                                                            List ff = (List) goodStepMapList.get(l);
                                                            Object vf = ff.get(o);
                                                            if ((vf+"").equals("1")) {
                                                                noFind = true;
                                                                break;
                                                            }
                                                            Map cf = (Map) vf;
                                                            String cdnTwo = cf.get("words") + "";
                                                            minlocation = (Map) cf.get("location");
                                                            String valc = containStr(cdnTwo, val.substring(1));

                                                            if (Strings.isNotEmpty(valc)) {
                                                                Map cminlocation = JSONObject.parseObject(JSONObject.toJSONString(minlocation));
                                                                float w = (float) ((cdnTwo.indexOf(valc) + valc.length()) / (cdnTwo.length() + 0.0) * Float.valueOf(cminlocation.get("width") + ""));
                                                                cminlocation.put("width", w);
                                                                minlocation = cminlocation;
                                                            }
                                                            minlocation = JSONObject.parseObject(JSONObject.toJSONString(minlocation));
//                                                                for (int p = 0; p < pianyi.size(); p++) {
//                                                                    String ps  = pianyi.get(p);
//                                                                    if(ps.contains("-")){
//                                                                        minlocation.put("width", Float.valueOf(minlocation.get("width")+"")+Integer.valueOf(ps));
//                                                                    }
//                                                                }
                                                            if (pianyi.size() != 0) {
                                                                String ps = pianyi.get(o);
                                                                minlocation.put("width", Float.valueOf(minlocation.get("width") + "") + Integer.valueOf(ps) * ((dnMap.get("way") + "").equals("pdf") ? 2 : 1));
                                                            }
                                                        } else if (val.contains("<")) {
//                                                            int index = goodStepList.indexOf(val.substring(1));
//                                                            if (goodStepMapList.get(index).equals(1)) {
//                                                                noFind = true;
//                                                                break;
//                                                            }
//                                                            maxlocation = (Map) ((Map) goodStepMapList.get(index)).get("location");
//                                                            String cdnTwo = ((Map) goodStepMapList.get(index)).get("words") + "";
                                                            List ff = (List) goodStepMapList.get(l);
                                                            Object vf = ff.get(o);
                                                            if ((vf+"").equals("1")) {
                                                                noFind = true;
                                                                break;
                                                            }
                                                            Map cf = (Map) vf;
                                                            String cdnTwo = cf.get("words") + "";
                                                            maxlocation = (Map) cf.get("location");
                                                            String valc = containStr(cdnTwo, val.substring(1));
                                                            if (Strings.isNotEmpty(valc)) {
                                                                Map cmaxlocation = JSONObject.parseObject(JSONObject.toJSONString(maxlocation));
                                                                float w = (float) ((cdnTwo.indexOf(valc) + 0.0) / (cdnTwo.length() + 0.0) * Float.valueOf(cmaxlocation.get("width") + ""));
                                                                cmaxlocation.put("width", Float.valueOf(cmaxlocation.get("width") + "") - w);
                                                                cmaxlocation.put("left", Float.valueOf(cmaxlocation.get("left") + "") + w);
                                                                maxlocation = cmaxlocation;
                                                            }
                                                            maxlocation = JSONObject.parseObject(JSONObject.toJSONString(maxlocation));
//                                                                for (int p = 0; p < pianyi.size(); p++) {
//                                                                    String ps  = pianyi.get(p);
//                                                                    if(!ps.contains("-")){
//                                                                        maxlocation.put("left", Float.valueOf(maxlocation.get("left")+"")+Integer.valueOf(ps));
//                                                                    }
//                                                                }
                                                            if (pianyi.size() != 0) {
                                                                String ps = pianyi.get(o);
                                                                maxlocation.put("left", Float.valueOf(maxlocation.get("left") + "") + Integer.valueOf(ps) * ((dnMap.get("way") + "").equals("pdf") ? 2 : 1));
                                                            }
                                                        }
                                                    }
                                                    if (noFind) {
                                                        continue;
                                                    }
                                                    boolean step = false;
                                                    int cu = 0;
                                                    for (int oo = k; oo < cWords.size(); oo++) {

                                                        Map cdnMap = (Map) cWords.get(oo);
                                                        String cdn = (String) cdnMap.get("words");
                                                        if (cdn.equals("US$72,100.00")){
                                                            int vvv = 1;
                                                        }
                                                        Map clocation = (Map) cdnMap.get("location");
                                                        // 是否触碰到了结束字段
                                                        if (cdn.contains("AMOUNT")) {
                                                            int a = 1;
                                                        }
                                                        if (!"".equals(cdn) && end(goodEndStr, cdn, cWords, clfsList, fsnrList, oo, content.get("jsjs" + m) + "", oo)) {
                                                            goodStart = 0;
                                                            fgoodStart = 0;
                                                            goodBottom = 0;
                                                            break;
                                                        }

                                                        // 是否到了下一个商品检索头部
                                                        if (oo != k && contains(cdn, content.get("jsks" + m) + "")) {
                                                            if (prefield(cWords, clfsList, fsnrList, oo, content.get("jsks" + m) + "", oo)) {// 前置字段 特殊处理
                                                                goodStart = 0;
                                                                fgoodStart = 0;
                                                                goodBottom = 0;
                                                                break;
                                                            }
                                                        }
                                                        // 判断是否到了下一个商品
                                                        if (goodBottomTwo != 0) {
                                                            if (l == goodsMuBanPdf.size() - 1 && oo == cWords.size() - 1) {
                                                                k = cWords.size() - 2;
                                                                goodStart = 0;
                                                                fgoodStart = 0;
                                                                goodBottom = 0;
//                                                                    break;
                                                            }
                                                            if (previous != null) {
                                                                if ((Float.valueOf(clocation.get("left") + "") > (Float.valueOf(previous.get("left") + "") + Float.valueOf(previous.get("width") + "")))) {
                                                                    if (clocation.get("cellTop") != null) {
                                                                        if (Float.valueOf(clocation.get("cellTop") + "")==fgoodStart && goodBottom<Float.valueOf(clocation.get("cellBottom") + "")){
                                                                            hebing = true;
                                                                        }
                                                                    }
                                                                    if (Float.valueOf(clocation.get("top") + "") >= goodBottomTwo || (oConvertUtils.isNotEmpty(clocation.get("cellBottom"))&&goodBottomTwo < Float.valueOf(clocation.get("cellBottom") + ""))) {
                                                                        if (clocation.get("cellTop") != null) {
                                                                            fgoodStart = Float.valueOf(clocation.get("cellTop") + "");
                                                                            goodBottom = Float.valueOf(clocation.get("cellBottom") + "");
                                                                            break;
                                                                        }
                                                                    } else {
                                                                        if (oo != k && cdnMap.get("page") != null && Integer.valueOf(cdnMap.get("page") + "") != Integer.valueOf(((Map) cWords.get(oo - 1)).get("page") + "")) {
                                                                            if (l == goodsMuBanPdf.size() - 1) {
                                                                                for (int ooo = oo; ooo < cWords.size(); ooo++) {
                                                                                    Map bdnMap = (Map) cWords.get(ooo);
                                                                                    Map blocation = (Map) bdnMap.get("location");
                                                                                    if (blocation.get("cellTop") != null) {
                                                                                        fgoodStart = Float.valueOf(blocation.get("cellTop") + "");
                                                                                        goodBottom = Float.valueOf(blocation.get("cellBottom") + "");
                                                                                        goodBottomTwo = goodBottom;
                                                                                        break;
                                                                                    }
                                                                                }
                                                                            }
                                                                            break;
                                                                        }
                                                                    }
                                                                } else {
                                                                    continue;
                                                                }
                                                            } else {
                                                                if (clocation.get("cellTop") != null) {
                                                                    if (Float.valueOf(clocation.get("cellTop") + "")==fgoodStart && goodBottom<Float.valueOf(clocation.get("cellBottom") + "")){
                                                                        hebing = true;
                                                                    }
                                                                }
                                                                if (Float.valueOf(clocation.get("top") + "") >= goodBottomTwo || (oConvertUtils.isNotEmpty(clocation.get("cellBottom"))&&goodBottomTwo < Float.valueOf(clocation.get("cellBottom") + ""))) {
                                                                    if (clocation.get("cellTop") != null) {
                                                                        fgoodStart = Float.valueOf(clocation.get("cellTop") + "");
                                                                        goodBottom = Float.valueOf(clocation.get("cellBottom") + "");
                                                                        break;
                                                                    }else{
                                                                        if (clfsList.contains("28")){
                                                                            // pdf表格主体自动补充
                                                                            fgoodStart = goodBottomTwo;
                                                                            goodBottom = 0;
                                                                            for (int ooo = oo; ooo < cWords.size(); ooo++) {
                                                                                Map bdnMap = (Map) cWords.get(ooo);
                                                                                Map blocation = (Map) bdnMap.get("location");
                                                                                if (blocation.get("cellTop") != null) {
                                                                                    goodBottom = Float.valueOf(blocation.get("cellTop") + "");
                                                                                    break;
                                                                                }
                                                                            }
                                                                            if (goodBottom==0){
                                                                                goodBottom = 10000;
                                                                            }
                                                                            goodBottomTwo = goodBottom;
                                                                            break;
                                                                        }else{
                                                                            continue;
                                                                        }
                                                                    }
                                                                } else {
                                                                    if (oo != k && cdnMap.get("page") != null && Integer.valueOf(cdnMap.get("page") + "") != Integer.valueOf(((Map) cWords.get(oo - 1)).get("page") + "")) {
                                                                        if (l == goodsMuBanPdf.size() - 1) {
                                                                            fgoodStart = 0;
                                                                            goodBottom = 0;
                                                                            goodBottomTwo = 0;
                                                                            for (int ooo = oo; ooo < cWords.size(); ooo++) {
                                                                                Map bdnMap = (Map) cWords.get(ooo);
                                                                                Map blocation = (Map) bdnMap.get("location");
                                                                                if (blocation.get("cellTop") != null) {
                                                                                    fgoodStart = Float.valueOf(blocation.get("cellTop") + "");
                                                                                    goodBottom = Float.valueOf(blocation.get("cellBottom") + "");
                                                                                    goodBottomTwo = goodBottom;
                                                                                    break;
                                                                                }
                                                                            }
                                                                            if (clfsList.contains("28")){
                                                                                // pdf表格主体自动补充
                                                                                Map bdnMap = (Map) cWords.get(oo);
                                                                                Map blocation = (Map) bdnMap.get("location");
                                                                                if (blocation.get("cellTop") == null) {
                                                                                    goodBottom = fgoodStart;
                                                                                    fgoodStart = 0;
                                                                                }
                                                                                if (goodBottom==0){
                                                                                    goodBottom = 10000;
                                                                                }
                                                                                goodBottomTwo = goodBottom;
                                                                            }
                                                                        }
                                                                        break;
                                                                    }
                                                                }
                                                            }
                                                        } else {
                                                            if (oo != k && (Float.valueOf(clocation.get("left") + "") < (Float.valueOf(goodStartLocatin.get("left") + "") + Float.valueOf(goodStartLocatin.get("width") + "")))) {
                                                                // 排除同一行
                                                                Map pdnMap = (Map) cWords.get(oo - 1);
                                                                Map plocation = (Map) pdnMap.get("location");
                                                                // 设置新的商品起始点
                                                                if (previous != null) {
                                                                    if ((Float.valueOf(clocation.get("left") + "") > (Float.valueOf(previous.get("left") + "") + Float.valueOf(previous.get("width") + "")))) {
                                                                        if (pdnMap.get("start") != null || Math.abs(Float.valueOf(clocation.get("top") + "") - Float.valueOf(plocation.get("top") + ""))> ((cdnMap.get("way") + "").equals("pdf") ? 5 : 2.5)) { // 排除同一行都处于商品起始的下面
                                                                            goodStart = oo;
                                                                            break;
                                                                        }
                                                                    } else {
                                                                        // 因为距离最近的标题 只需要排除一次
                                                                        cdnMap.put("start", false);
                                                                        if (Float.valueOf(goodStartLocatin.get("left") + "") < (Float.valueOf(clocation.get("left") + "") + Float.valueOf(clocation.get("width") + ""))) {
                                                                            goodStart = oo;
                                                                            break;
                                                                        }
                                                                        continue;
                                                                    }
                                                                } else {
                                                                    if (Math.abs(Float.valueOf(clocation.get("top") + "") - Float.valueOf(plocation.get("top") + ""))> ((cdnMap.get("way") + "").equals("pdf") ? 5 : 2.5)) { // 排除同一行都处于商品起始的下面
                                                                        goodStart = oo;
                                                                        break;
                                                                    }
                                                                }

                                                            }
                                                        }

                                                        if (minlocation != null && maxlocation != null) {
                                                            if (Float.valueOf(clocation.get("left") + "") >= (Float.valueOf(minlocation.get("left") + "") + Float.valueOf(minlocation.get("width") + "")) && (Float.valueOf(clocation.get("left") + "") + Float.valueOf(clocation.get("width") + "")) <= Float.valueOf(maxlocation.get("left") + "")) {
                                                                v = v + (v.equals("") ? "" : "\n") + cdn;
                                                            }
                                                        } else if (minlocation != null) {
                                                            if (Float.valueOf(clocation.get("left") + "") >= (Float.valueOf(minlocation.get("left") + "") + (Float.valueOf(minlocation.get("width") + "")))) {
                                                                v = v + (v.equals("") ? "" : "\n") + cdn;
                                                            }
                                                        } else if (maxlocation != null) {
                                                            if ((Float.valueOf(clocation.get("left") + "") + Float.valueOf(clocation.get("width") + "")) <= Float.valueOf(maxlocation.get("left") + "")) {
                                                                v = v + (v.equals("") ? "" : "\n") + cdn;
                                                            }
                                                        }
                                                        if (oo == cWords.size() - 1) {
                                                            goodStart = 0;
                                                            fgoodStart = 0;
                                                            goodBottom = 0;
                                                            break;
                                                        }
                                                    }
                                                }
                                                String ysmc = content.get("ysmc" + g) + "";
                                                List ysmcList = Arrays.asList(ysmc.split(","));
                                                for (int ll = 0; ll < ysmcList.size(); ll++) {
                                                    v = handleData(cclfsList, cfsnrList, v, true);
                                                    if (oConvertUtils.isEmpty(gg.get(ysmcList.get(ll)))) {
                                                        gg.put(ysmcList.get(ll), v);
                                                    }
                                                }
                                                if (cclfsList.contains("15")) {// 非空
                                                    for (int ll = 0; ll < ysmcList.size(); ll++) {
                                                        if (oConvertUtils.isEmpty(gg.get(ysmcList.get(ll)))) {
//                                                                stop = true;
                                                            emp.add(ysmcList.get(ll));
                                                            break;
                                                        }
                                                    }
//                                                        if(stop){
//                                                            break;
//                                                        }
                                                }
                                            } else if ("7".equals(content.get("gz" + g))) {// pdf 无规则
                                                List<String> ysmcList = Arrays.asList(((String) content.get("ysmc" + g)).split(","));
                                                if ("5".equals(content.get("clfs" + g))) {// 默认
                                                    for (int ll = 0; ll < ysmcList.size(); ll++) {
                                                        if (oConvertUtils.isEmpty(mainData.get(ysmcList.get(ll)))) {
                                                            gg.put(ysmcList.get(ll), content.get("fsnr" + g));
                                                        }
                                                    }
                                                }
                                            }

                                        }
                                        if (hebing){
                                            gg.clear();
                                        }
                                        if (!gg.isEmpty()) {
                                            for (int l = 0; l < emp.size(); l++) {
                                                if (oConvertUtils.isEmpty(gg.get(emp.get(l) + ""))) {
                                                    stop = true;
                                                    break;
                                                }
                                            }
                                        }

                                        if (stop) {
                                            stop = false;
                                            continue;
                                        }

                                        if (!gg.isEmpty()) {
                                            gg.put("n", xuhao.get(xuHao));
                                            gg.put("p",j+"_"+dnMap.get("page"));
                                            goodsTwo.add(gg);
                                        }

                                    }
                                } else if ("13".equals(content.get("gz" + m))) {// pdf 关键字
                                    if (!start && contains(dn, content.get("jsks" + m) + "")) {
                                        if (!prefield(cWords, clfsList, fsnrList, k, content.get("jsks" + m) + "", k)) {// 前置字段 特殊处理
                                            continue;
                                        }
                                        if (xuhao.get(content.get("jsks" + m) + "") == null) {
                                            xuhao.put(content.get("jsks" + m) + "", 0);
                                            xuHao = content.get("jsks" + m) + "";
                                        } else {
                                            xuhao.put(content.get("jsks" + m) + "", xuhao.get(content.get("jsks" + m) + "") + 1);
                                        }
                                        goodEndStr = Arrays.asList((content.get("jsjs" + m) + "").split("\\|\\|"));
                                        goodsMuBanPdf.clear();
                                        goodStepList.clear();
                                        goodStepMapList.clear();
                                        for (int ii = i + 1; ii < pdfContent.size(); ii++) {// 获取商品模板
                                            int mm = (int) pdfContent.get(ii);
                                            String mmEndStr = content.get("jsjs" + mm) + "";
                                            String mmgStartStr = content.get("jsks" + mm) + "";
                                            if (containswu("无", mmgStartStr) || containswu("无", mmEndStr)
                                                    || containswu("无", content.get("jskstwo" + mm) + "") || containswu("无", content.get("jsjstwo" + mm) + "")) {
                                                replaceGoodsWu(content, mm);
                                                goodsMuBanPdf.add(mm);
                                            } else {
                                                break;
                                            }
                                        }
                                        start = true;
                                        if (goodStepList.size() == 0) {
                                            k = k - 1;
                                            goodStepList.add(1);
                                        }
                                    } else if (!"".equals(dn) && end(goodEndStr, dn, cWords, clfsList, fsnrList, k, content.get("jsjs" + m) + "", k)) {
                                        continue;
                                    } else if (start) {
                                        Map gg = new HashMap();

                                        for (int l = 0; l < goodsMuBanPdf.size(); l++) {
                                            int g = (int) goodsMuBanPdf.get(l);
                                            // 开始寻找值
                                            Boolean can = false;
                                            String cfsnr = content.get("fsnr" + g) == null ? "" : (String) content.get("fsnr" + g);
                                            String cclfs = (String) content.get("clfs" + g);
                                            List cfsnrList = Arrays.asList(cfsnr.split("\\|\\|"));
                                            List cclfsList = Arrays.asList(cclfs.split(","));
                                            List goodsEndStr = Arrays.asList((content.get("jsjs" + g) + "").split("\\|\\|"));
                                            List<String> pianyi = new ArrayList();
                                            if (cclfsList.contains("21")) {// 偏移
                                                pianyi = Arrays.asList(((String) cfsnrList.get(cclfsList.indexOf("21"))).split("~~"));
                                            }
                                            maxlocation = null;
                                            minlocation = null;
                                            boolean mm = false;
                                            boolean mi = false;
                                            if ("4".equals(content.get("gz" + g))) {//pdf 行
                                                String v = "";
                                                if (cclfsList.contains("9")) {
                                                    fsnr = (String) cfsnrList.get(cclfsList.indexOf("9"));
                                                    List infsnrList = Arrays.asList(fsnr.split("~~"));
                                                    for (int o = 0; o < infsnrList.size(); o++) {
                                                        String val = (String) infsnrList.get(o);
                                                        if (val.contains(">")) {
                                                        } else if (val.contains("<")) {
                                                            mm = true;
                                                        }
                                                    }
                                                    if (!"".equals(fsnr)){
                                                        for (int h = k; h < cWords.size(); h++) {
                                                            Map fdnMap = (Map) cWords.get(h);
                                                            String fdn = (String) fdnMap.get("words");
                                                            Map clocation = (Map) fdnMap.get("location");
                                                            if (contains(fdn, content.get("jsks" + g) + "")) {
                                                                if (!prefield(cWords, cclfsList, cfsnrList, h, content.get("jsks" + g) + "", h)) {// 前置字段 特殊处理
                                                                    continue;
                                                                }
                                                                for (int o = 0; o < infsnrList.size(); o++) {// 比大小来寻找值
                                                                    String val = (String) infsnrList.get(o);
//                                                                    for (int oo = h; oo < cWords.size(); oo++) {
                                                                    for (int oo = k; oo < cWords.size(); oo++) {
                                                                        Map cdnMap = (Map) cWords.get(oo);
                                                                        String cdn = (String) cdnMap.get("words");
                                                                        Map local = (Map) cdnMap.get("location");
                                                                        boolean hasData = false;
                                                                        if (contains(cdn, val.substring(1))) {
                                                                            hasData = true;
                                                                        } else if (k - (oo - k) >= 0) {
                                                                            cdnMap = (Map) cWords.get(k - (oo - k));
                                                                            cdn = (String) cdnMap.get("words");
                                                                            local = (Map) cdnMap.get("location");
                                                                            if (contains(cdn, val.substring(1))) {
                                                                                hasData = true;
                                                                            }
                                                                        }
                                                                        if (hasData) {
                                                                            if (val.contains(">")) {
                                                                                mi = true;
                                                                                if (local.toString().equals(clocation.toString())) {// 如果比较的是自己本身，需要特殊处理
                                                                                    String valc = containStr(cdn, val.substring(1));
                                                                                    if (Strings.isNotEmpty(valc)) {
                                                                                        boolean pinjie = true;
                                                                                        for (int p = 0; p < wordChar.size(); p++) {
                                                                                            if (cdn.contains(wordChar.get(p))) {
                                                                                                pinjie = false;
                                                                                                break;
                                                                                            }
                                                                                        }
                                                                                        if (pinjie) {
                                                                                            v = v + cdn.substring((cdn + " ").indexOf(valc) + valc.length());
                                                                                        }
                                                                                        Map cminlocation = JSONObject.parseObject(JSONObject.toJSONString(local));
                                                                                        float w = (float) ((cdn.indexOf(valc)) / (cdn.length() + 0.0) * Float.valueOf(cminlocation.get("width") + ""));
                                                                                        cminlocation.put("width", w - 10);
                                                                                        minlocation = cminlocation;
                                                                                    } else {
                                                                                        minlocation = JSONObject.parseObject(JSON.toJSONString(local));
                                                                                        minlocation.put("width", -10);
                                                                                    }

                                                                                } else {
                                                                                    String valc = containStr(cdn, val.substring(1));
                                                                                    if (Strings.isNotEmpty(valc)) {
                                                                                        Map cminlocation = JSONObject.parseObject(JSONObject.toJSONString(local));
                                                                                        float w = (float) ((cdn.indexOf(valc) + valc.length()) / (cdn.length() + 0.0) * Float.valueOf(cminlocation.get("width") + ""));
                                                                                        cminlocation.put("width", w);
                                                                                        minlocation = cminlocation;
                                                                                    } else {
                                                                                        minlocation = local;
                                                                                    }
                                                                                }

                                                                                if (pianyi.size() != 0) {
                                                                                    String fd = pianyi.get(o);
                                                                                    minlocation.put("width", Float.valueOf(minlocation.get("width") + "") + Integer.valueOf(fd) * ((dnMap.get("way") + "").equals("pdf") ? 2 : 1));
                                                                                }
                                                                                break;
                                                                            } else if (val.contains("<")) {
                                                                                mm = true;
                                                                                if (local.toString().equals(clocation.toString())) {// 如果比较的是自己本身，需要特殊处理
                                                                                    maxlocation = JSONObject.parseObject(JSON.toJSONString(local));
                                                                                    maxlocation.put("left", Float.valueOf(maxlocation.get("width") + "") + Float.valueOf(maxlocation.get("left") + "") + 10);
                                                                                } else {
                                                                                    String valc = containStr(cdn, val.substring(1));
                                                                                    if (Strings.isNotEmpty(valc)) {
                                                                                        Map cmaxlocation = JSONObject.parseObject(JSONObject.toJSONString(local));
                                                                                        float w = (float) ((cdn.indexOf(valc) + 0.0) / (cdn.length() + 0.0) * Float.valueOf(cmaxlocation.get("width") + ""));
                                                                                        cmaxlocation.put("width", Float.valueOf(cmaxlocation.get("width") + "") - w);
                                                                                        cmaxlocation.put("left", Float.valueOf(cmaxlocation.get("left") + "") + w);
                                                                                        maxlocation = cmaxlocation;

                                                                                    } else {
                                                                                        maxlocation = local;

                                                                                    }
                                                                                }
                                                                                if (pianyi.size() != 0) {
                                                                                    String fd = pianyi.get(o);
                                                                                    maxlocation.put("left", Float.valueOf(maxlocation.get("left") + "") + Integer.valueOf(fd) * ((dnMap.get("way") + "").equals("pdf") ? 2 : 1));
                                                                                }
                                                                                break;
                                                                            }
                                                                        }
                                                                    }
                                                                }
                                                                break;
                                                            }
                                                        }
                                                    }
                                                    if((mm&&maxlocation==null) || (mi&&minlocation==null)){
                                                        v = "";
                                                    }else{
                                                        for (int oo = k; oo < cWords.size(); oo++) {
                                                            Map cdnMap = (Map) cWords.get(oo);
                                                            String cdn = (String) cdnMap.get("words");
                                                            Map clocation = (Map) cdnMap.get("location");
                                                            // 是否到了下一个关键字
                                                            if (oo != k && contains(cdn, content.get("jsks" + m) + "")) {
                                                                if (prefield(cWords, clfsList, fsnrList, oo, content.get("jsks" + m) + "", oo)) {// 前置字段 特殊处理
                                                                    break;
                                                                }
                                                            }
                                                            // 是否触碰到了结束字段
                                                            if (!"".equals(cdn) && end(goodsEndStr, cdn, cWords, clfsList, fsnrList, oo, content.get("jsjs" + m) + "", oo)) {
                                                                break;
                                                            }

                                                            // 判断是否到了检索字段
                                                            if (contains(cdn, content.get("jsks" + g) + "")) {
                                                                can = true;
                                                                // 默认将检索开始符合符号的自动累加字符串
//                                                                if (ziji) {
                                                                for (int lo = 0; lo < wordChar.size(); lo++) {// 自动去除头部
                                                                    int colonIndex = cdn.indexOf(wordChar.get(lo));
                                                                    if (colonIndex != -1 && colonIndex < cdn.length() - 1) {
                                                                        v = v + cdn.substring(colonIndex + 1).trim(); // 使用 trim() 方法去除前后的空白字符
                                                                    }
                                                                }
//                                                                }
                                                                continue;
                                                            }
                                                            if (!can) {
                                                                continue;
                                                            }else{
                                                                // 是否触碰到了结束字段
                                                                if (end(goodEndStr, cdn, cWords, clfsList, fsnrList, oo, content.get("jsjs" + m) + "", oo)) {
                                                                    break;
                                                                }
                                                            }


                                                            if (minlocation != null && maxlocation != null) {
                                                                if (Float.valueOf(clocation.get("left") + "") >= (Float.valueOf(minlocation.get("left") + "") + Float.valueOf(minlocation.get("width") + "")) && (Float.valueOf(clocation.get("left") + "") + Float.valueOf(clocation.get("width") + "")) <= Float.valueOf(maxlocation.get("left") + "")) {
                                                                    v = v + (v.equals("") ? "" : "\n") + cdn;
                                                                }
                                                            } else if (minlocation != null) {
                                                                if (Float.valueOf(clocation.get("left") + "") >= (Float.valueOf(minlocation.get("left") + "") + Float.valueOf(minlocation.get("width") + ""))) {
                                                                    v = v + (v.equals("") ? "" : "\n") + cdn;
                                                                }
                                                            } else if (maxlocation != null) {
                                                                if ((Float.valueOf(clocation.get("left") + "") + Float.valueOf(clocation.get("width") + "")) <= Float.valueOf(maxlocation.get("left") + "")) {
                                                                    v = v + (v.equals("") ? "" : "\n") + cdn;
                                                                }
                                                            }else if ("".equals(fsnr)){
                                                                v = v + (v.equals("") ? "" : "\n") + cdn;
                                                            }

                                                        }
                                                    }
                                                }
                                                String ysmc = content.get("ysmc" + g) + "";
                                                List ysmcList = Arrays.asList(ysmc.split(","));
                                                for (int ll = 0; ll < ysmcList.size(); ll++) {
                                                    v = handleData(cclfsList, cfsnrList, v, true);
                                                    if (oConvertUtils.isEmpty(gg.get(ysmcList.get(ll)))) {
                                                        gg.put(ysmcList.get(ll), v);
                                                    }
                                                }
                                                if(((mm&&maxlocation==null) || (mi&&minlocation==null))){
                                                    v = "";
                                                }else{
                                                    if (cclfsList.contains("15")) {// 非空
                                                        for (int ll = 0; ll < ysmcList.size(); ll++) {
                                                            if (oConvertUtils.isEmpty(gg.get(ysmcList.get(ll)))) {
                                                                stop = true;
                                                                break;
                                                            }
                                                        }
//                                                    if (stop) {
//                                                        break;
//                                                    }
                                                    }
                                                }
                                            } else if ("7".equals(content.get("gz" + g))) {// pdf 无规则
                                                List<String> ysmcList = Arrays.asList(((String) content.get("ysmc" + g)).split(","));
                                                if ("5".equals(content.get("clfs" + g))) {// 默认
                                                    for (int ll = 0; ll < ysmcList.size(); ll++) {
                                                        if (oConvertUtils.isEmpty(mainData.get(ysmcList.get(ll)))) {
                                                            gg.put(ysmcList.get(ll), content.get("fsnr" + g));
                                                        }
                                                    }
                                                }

                                            } else if ("2".equals(content.get("gz" + g))) {// pdf 间隔
                                                // 开始寻找值
                                                for (int oo = k; oo < cWords.size(); oo++) {
                                                    Map cdnMap = (Map) cWords.get(oo);
                                                    String cdn = (String) cdnMap.get("words");
                                                    // 是否到了下一个关键字
                                                    if (oo != k && contains(cdn, content.get("jsks" + m) + "")) {
                                                        if (prefield(cWords, clfsList, fsnrList, oo, content.get("jsks" + m) + "", oo)) {// 前置字段 特殊处理
                                                            break;
                                                        }
                                                    }
                                                    // 是否触碰到了结束字段
                                                    if (!"".equals(cdn) && end(goodEndStr, cdn, cWords, clfsList, fsnrList, oo, content.get("jsjs" + m) + "", oo)) {
                                                        break;
                                                    }
                                                    if (contains(cdn, content.get("jsks" + g) + "")) {
                                                        if (!prefield(cWords, cclfsList, cfsnrList, oo, content.get("jsks" + g) + "", oo)) {// 前置字段 特殊处理
                                                            continue;
                                                        }

                                                        String gznr = (String) content.get("gznr" + g);
                                                        List<String> gznrList = Arrays.asList(gznr.split(","));
                                                        String ysmc = (String) content.get("ysmc" + g);
                                                        List<String> ysmcList = Arrays.asList(ysmc.split(","));
                                                        for (int ll = 0; ll < gznrList.size(); ll++) {
                                                            Map glocation = JSONObject.parseObject(JSONObject.toJSONString((Map) cdnMap.get("location")));
                                                            gznr = gznrList.get(ll);
                                                            String v = "";
                                                            if (gznr.contains("-0.") && gznr.substring(0, 3).equals("-0.")) {// 获取上面整行
                                                                List vv = new ArrayList();
                                                                int gi = Integer.valueOf(gznr.replace("-0.", ""));
                                                                for (int p = oo - 1; p >= 0; p--) {
                                                                    Map pdnMap = (Map) cWords.get(p);
                                                                    String pdn = (String) pdnMap.get("words");
                                                                    pdn = pdn.trim();
                                                                    pdn = StringUtils.strip(pdn, "\n");
                                                                    Map clocation = (Map) pdnMap.get("location");
                                                                    if (gi != 0 && Float.valueOf(clocation.get("top") + "").floatValue() + Float.valueOf(clocation.get("height") + "").floatValue() - ((cdnMap.get("way") + "").equals("pdf") ? 6 : 3) > Float.valueOf(glocation.get("top") + "").floatValue()) {
                                                                        continue;
                                                                    } else if (Float.valueOf(clocation.get("top") + "").floatValue() + Float.valueOf(clocation.get("height") + "").floatValue() - ((cdnMap.get("way") + "").equals("pdf") ? 6 : 3) < Float.valueOf(glocation.get("top") + "").floatValue()) {
                                                                        if (gi == 0){
                                                                            if(Float.valueOf(clocation.get("top") + "").floatValue() + Float.valueOf(clocation.get("height") + "").floatValue() - ((cdnMap.get("way") + "").equals("pdf") ? 6 : 3) + 20 < Float.valueOf(glocation.get("top") + "").floatValue()){
                                                                                break;
                                                                            }else{
                                                                                continue;
                                                                            }
                                                                        }else{
                                                                            gi--;
                                                                            glocation = clocation;
                                                                            if (gi < 0) {
                                                                                break;
                                                                            }
                                                                        }
                                                                    } else if (Float.valueOf(clocation.get("top") + "").floatValue() < Float.valueOf(glocation.get("top") + "").floatValue()) {
                                                                        glocation = clocation;
                                                                    } else if (Float.valueOf(clocation.get("top") + "").floatValue() > Float.valueOf(((Map) ((Map) cWords.get(p + 1)).get("location")).get("top") + "").floatValue()) {
                                                                        if (oConvertUtils.isNotEmpty(cdnMap.get("page")) && !cdnMap.get("page").equals(((Map) cWords.get(p + 1)).get("page"))) {
                                                                            break;
                                                                        }
                                                                    }
                                                                    if (gi == 0) {
                                                                        vv.add(pdn);
                                                                    }
                                                                }
                                                                Collections.reverse(vv);
                                                                v = String.join("\n", vv);
                                                            } else if (gznr.contains("0.") && gznr.substring(0, 2).equals("0.")) {// 获取下面整行
                                                                List vv = new ArrayList();
                                                                int gi = Integer.valueOf(gznr.replace("0.", ""));
                                                                if (gi == 0) {
                                                                    Map glc = null;
                                                                    Object glcPage = null;
                                                                    int kk = 0;
                                                                    for (int cl = oo + 1; cl < cWords.size(); cl++) {
                                                                        Map gCdnMap = (Map) cWords.get(cl);
                                                                        Map clocation = (Map) gCdnMap.get("location");
                                                                        if (Float.valueOf(clocation.get("top") + "").floatValue() + ((cdnMap.get("way") + "").equals("pdf") ? 6 : 3) > Float.valueOf(((Map) cdnMap.get("location")).get("top") + "").floatValue() + Float.valueOf(((Map) cdnMap.get("location")).get("height") + "").floatValue()) {
                                                                            kk = cl;
                                                                            glocation = clocation;
                                                                            glc = clocation;
                                                                            glcPage = gCdnMap.get("page");
                                                                            gi = 1;
                                                                            break;
                                                                        }
                                                                    }
                                                                    for (int cl = kk; cl >= 0; cl--) {
                                                                        Map gCdnMap = (Map) cWords.get(cl);
                                                                        String gCdn = (String) gCdnMap.get("words");
                                                                        gCdn = gCdn.trim();
                                                                        gCdn = StringUtils.strip(gCdn, "\n");
                                                                        Map clocation = (Map) gCdnMap.get("location");
                                                                        if (gi != 0 && Float.valueOf(clocation.get("top") + "").floatValue() + Float.valueOf(clocation.get("height") + "").floatValue() > Float.valueOf(glocation.get("top") + "").floatValue() + ((cdnMap.get("way") + "").equals("pdf") ? 6 : 3)) {
                                                                            continue;
                                                                        } else if (Float.valueOf(clocation.get("top") + "").floatValue() + Float.valueOf(clocation.get("height") + "").floatValue() < Float.valueOf(glocation.get("top") + "").floatValue() + ((cdnMap.get("way") + "").equals("pdf") ? 6 : 3)) {
                                                                            if (gi == 0){
                                                                                if(Float.valueOf(clocation.get("top") + "").floatValue() + Float.valueOf(clocation.get("height") + "").floatValue() + 20 < Float.valueOf(glocation.get("top") + "").floatValue() + ((cdnMap.get("way") + "").equals("pdf") ? 6 : 3)){
                                                                                    break;
                                                                                }else{
                                                                                    continue;
                                                                                }
                                                                            }else{
                                                                                gi--;
                                                                                glocation = clocation;
                                                                                if (gi < 0) {
                                                                                    break;
                                                                                }
                                                                            }
                                                                        } else if (Float.valueOf(clocation.get("top") + "").floatValue() < Float.valueOf(glocation.get("top") + "").floatValue()) {
                                                                            glocation = clocation;
                                                                        } else if (Float.valueOf(clocation.get("top") + "").floatValue() > Float.valueOf(glc.get("top") + "").floatValue()) {
                                                                            if (oConvertUtils.isNotEmpty(gCdnMap.get("page")) && !gCdnMap.get("page").equals(glcPage)) {
                                                                                break;
                                                                            }
                                                                        }
                                                                        if (gi == 0) {
                                                                            vv.add(gCdn);
                                                                        }
                                                                    }
                                                                    Collections.reverse(vv);
                                                                } else {
                                                                    for (int p = oo + 1; l < cWords.size(); p++) {
                                                                        Map pdnMap = (Map) cWords.get(p);
                                                                        String pdn = (String) pdnMap.get("words");
                                                                        pdn = pdn.trim();
                                                                        pdn = StringUtils.strip(pdn, "\n");
                                                                        Map clocation = (Map) pdnMap.get("location");
                                                                        if (gi != 0 && Float.valueOf(clocation.get("top") + "").floatValue() + ((cdnMap.get("way") + "").equals("pdf") ? 6 : 3) < Float.valueOf(glocation.get("top") + "").floatValue() + Float.valueOf(glocation.get("height") + "").floatValue()) {
                                                                            continue;
                                                                        } else if (Float.valueOf(clocation.get("top") + "").floatValue() + ((cdnMap.get("way") + "").equals("pdf") ? 6 : 3) > Float.valueOf(glocation.get("top") + "").floatValue() + Float.valueOf(glocation.get("height") + "").floatValue()) {
                                                                            gi--;
                                                                            glocation = clocation;
                                                                            if (gi < 0) {
                                                                                break;
                                                                            }

                                                                        } else if (Float.valueOf(clocation.get("top") + "").floatValue() > Float.valueOf(glocation.get("top") + "").floatValue()) {
                                                                            glocation = clocation;
                                                                        } else if (Float.valueOf(clocation.get("top") + "").floatValue() < Float.valueOf(((Map) cdnMap.get("location")).get("top") + "").floatValue()) {
                                                                            if (oConvertUtils.isNotEmpty(pdnMap.get("page")) && !cdnMap.get("page").equals(pdnMap.get("page"))) {
                                                                                break;
                                                                            }
                                                                        }
                                                                        if (gi == 0) {
                                                                            vv.add(pdn);
                                                                        }
                                                                    }
                                                                }
                                                                v = String.join("\n", vv);
                                                            } else {
                                                                if (oo + Integer.valueOf(gznr) < cWords.size()) {
                                                                    cdnMap = (Map) cWords.get(oo + Integer.valueOf(gznr));
                                                                    v = cdnMap.get("words") + "";
                                                                }
                                                            }
                                                            v = v.trim();
                                                            if (oConvertUtils.isEmpty(gg.get(ysmcList.get(ll)))) {
                                                                if (!"".equals(v)) {
                                                                    gg.put(ysmcList.get(ll), handleData(cclfsList, cfsnrList, v, true));
                                                                } else {
                                                                    gg.put(ysmcList.get(ll), v);
                                                                }
                                                            }

                                                        }
                                                        if (cclfsList.contains("15")) {// 非空
                                                            for (int ll = 0; ll < gznrList.size(); ll++) {
                                                                if (oConvertUtils.isEmpty(gg.get(ysmcList.get(ll)))) {
                                                                    stop = true;
                                                                    break;
                                                                }
                                                            }
                                                            if (stop) {
                                                                break;
                                                            }
                                                        }
                                                        break;
                                                    }


                                                }
                                            }
                                            if (stop) {
                                                stop = false;
                                                start = false;
                                                break;
                                            }
                                            if (l == goodsMuBanPdf.size() - 1) {

                                                if (!gg.isEmpty()) {
                                                    gg.put("n", xuhao.get(xuHao));
                                                    gg.put("p",j+"_"+dnMap.get("page"));
                                                    goodsTwo.add(gg);
                                                }

                                                start = false;
                                            }
                                        }
                                    }
                                }
                            }
                        } else if ("2".equals(content.get("gz" + m))) {// pdf 间隔
                            if (containswu("无", content.get("jsks" + m) + "") || containswu("无", content.get("jsjs" + m) + "")
                                    || containswu("无", content.get("jskstwo" + m) + "") || containswu("无", content.get("jsjstwo" + m) + "")) {
                                continue;
                            }
                            String ysmc = (String) content.get("ysmc" + m);
                            List<String> ysmcList = Arrays.asList(ysmc.split(","));
                            for (int l = 0; l < ysmcList.size(); l++) {
                                if (oConvertUtils.isEmpty(mainData.get(ysmcList.get(l)))) {
                                    mainData.put(ysmcList.get(l), "");
                                }
                            }
                            if (contains(dn, content.get("jsks" + m) + "")) {
                                if (dn.contains("Total")) {
                                    int ff = 1;
                                }
                                if (!prefield(cWords, clfsList, fsnrList, k, content.get("jsks" + m) + "", k)) {// 前置字段 特殊处理
                                    continue;
                                }

                                String gznr = (String) content.get("gznr" + m);
                                List<String> gznrList = Arrays.asList(gznr.split(","));

                                for (int p = 0; p < gznrList.size(); p++) {
                                    gznr = gznrList.get(p);
                                    String v = "";
                                    Map glocation = JSONObject.parseObject(JSONObject.toJSONString((Map) dnMap.get("location")));
                                    if (gznr.contains("-0.") && gznr.substring(0, 3).equals("-0.")) {// 获取上面整行
                                        List vv = new ArrayList();
                                        int gi = Integer.valueOf(gznr.replace("-0.", ""));
                                        for (int l = k - 1; l >= 0; l--) {
                                            Map cdnMap = (Map) cWords.get(l);
                                            String cdn = (String) cdnMap.get("words");
                                            cdn = cdn.trim();
                                            cdn = StringUtils.strip(cdn, "\n");
                                            Map clocation = (Map) cdnMap.get("location");
                                            if (gi != 0 && Float.valueOf(clocation.get("top") + "").floatValue() + Float.valueOf(clocation.get("height") + "").floatValue() - ((cdnMap.get("way") + "").equals("pdf") ? 6 : 3) > Float.valueOf(glocation.get("top") + "").floatValue()) {
                                                continue;
                                            } else if (Float.valueOf(clocation.get("top") + "").floatValue() + Float.valueOf(clocation.get("height") + "").floatValue() - ((cdnMap.get("way") + "").equals("pdf") ? 6 : 3) < Float.valueOf(glocation.get("top") + "").floatValue()) {
                                                if (gi == 0){
                                                    if(Float.valueOf(clocation.get("top") + "").floatValue() + Float.valueOf(clocation.get("height") + "").floatValue() - ((cdnMap.get("way") + "").equals("pdf") ? 6 : 3) + 20 < Float.valueOf(glocation.get("top") + "").floatValue()){
                                                        break;
                                                    }else{
                                                        continue;
                                                    }
                                                }else{
                                                    gi--;
                                                    glocation = clocation;
                                                    if (gi < 0) {
                                                        break;
                                                    }
                                                }
                                            } else if (Float.valueOf(clocation.get("top") + "").floatValue() < Float.valueOf(glocation.get("top") + "").floatValue()) {
                                                glocation = clocation;
                                            } else if (Float.valueOf(clocation.get("top") + "").floatValue() > Float.valueOf(((Map) ((Map) cWords.get(l + 1)).get("location")).get("top") + "").floatValue()) {
                                                if (oConvertUtils.isNotEmpty(cdnMap.get("page")) && !cdnMap.get("page").equals(((Map) cWords.get(l + 1)).get("page"))) {
                                                    break;
                                                }
                                            }
                                            if (gi == 0) {
                                                vv.add(cdn);
                                            }
                                        }
                                        Collections.reverse(vv);
                                        v = String.join("\n", vv);
                                    } else if (gznr.contains("0.") && gznr.substring(0, 2).equals("0.")) {// 获取下面整行
                                        List vv = new ArrayList();
                                        int gi = Integer.valueOf(gznr.replace("0.", ""));
                                        int kk = 0;
                                        if (gi == 0) {
                                            Map glc = null;
                                            Object glcPage = null;
                                            for (int l = k + 1; l < cWords.size(); l++) {
                                                Map cdnMap = (Map) cWords.get(l);
                                                Map clocation = (Map) cdnMap.get("location");
                                                if (Float.valueOf(clocation.get("top") + "").floatValue() + ((cdnMap.get("way") + "").equals("pdf") ? 6 : 3) > Float.valueOf(((Map) dnMap.get("location")).get("top") + "").floatValue() + Float.valueOf(((Map) dnMap.get("location")).get("height") + "").floatValue()) {
                                                    kk = l;
                                                    glocation = clocation;
                                                    glc = clocation;
                                                    glcPage = cdnMap.get("page");
                                                    gi = 1;
                                                    break;
                                                }
                                            }
                                            for (int l = kk; l >= 0; l--) {
                                                Map cdnMap = (Map) cWords.get(l);
                                                String cdn = (String) cdnMap.get("words");
                                                cdn = cdn.trim();
                                                cdn = StringUtils.strip(cdn, "\n");
                                                Map clocation = (Map) cdnMap.get("location");
                                                if (gi != 0 && Float.valueOf(clocation.get("top") + "").floatValue() + Float.valueOf(clocation.get("height") + "").floatValue() > Float.valueOf(glocation.get("top") + "").floatValue() + ((cdnMap.get("way") + "").equals("pdf") ? 6 : 3)) {
                                                    continue;
                                                } else if (Float.valueOf(clocation.get("top") + "").floatValue() + Float.valueOf(clocation.get("height") + "").floatValue() < Float.valueOf(glocation.get("top") + "").floatValue() + ((cdnMap.get("way") + "").equals("pdf") ? 6 : 3)) {
                                                    if (gi == 0){
                                                        if(Float.valueOf(clocation.get("top") + "").floatValue() + Float.valueOf(clocation.get("height") + "").floatValue() + 20 < Float.valueOf(glocation.get("top") + "").floatValue() + ((cdnMap.get("way") + "").equals("pdf") ? 6 : 3)){
                                                            break;
                                                        }else{
                                                            continue;
                                                        }
                                                    }else{
                                                        gi--;
                                                        glocation = clocation;
                                                        if (gi < 0) {
                                                            break;
                                                        }
                                                    }

                                                } else if (Float.valueOf(clocation.get("top") + "").floatValue() < Float.valueOf(glocation.get("top") + "").floatValue()) {
                                                    glocation = clocation;
                                                } else if (Float.valueOf(clocation.get("top") + "").floatValue() > Float.valueOf(glc.get("top") + "").floatValue()) {
                                                    if (oConvertUtils.isNotEmpty(cdnMap.get("page")) && !cdnMap.get("page").equals(glcPage)) {
                                                        break;
                                                    }
                                                }
                                                if (gi == 0) {
                                                    vv.add(cdn);
                                                }
                                            }
                                            Collections.reverse(vv);
                                        } else {
                                            for (int l = k + 1; l < cWords.size(); l++) {
                                                Map cdnMap = (Map) cWords.get(l);
                                                String cdn = (String) cdnMap.get("words");
                                                cdn = cdn.trim();
                                                cdn = StringUtils.strip(cdn, "\n");
                                                Map clocation = (Map) cdnMap.get("location");
                                                if (gi != 0 && Float.valueOf(clocation.get("top") + "").floatValue() + ((cdnMap.get("way") + "").equals("pdf") ? 6 : 3) < Float.valueOf(glocation.get("top") + "").floatValue() + Float.valueOf(glocation.get("height") + "").floatValue()) {
                                                    continue;
                                                } else if (Float.valueOf(clocation.get("top") + "").floatValue() + ((cdnMap.get("way") + "").equals("pdf") ? 6 : 3) > Float.valueOf(glocation.get("top") + "").floatValue() + Float.valueOf(glocation.get("height") + "").floatValue()) {
                                                    gi--;
                                                    glocation = clocation;
                                                    if (gi < 0) {
                                                        break;
                                                    }

                                                } else if (Float.valueOf(clocation.get("top") + "").floatValue() > Float.valueOf(glocation.get("top") + "").floatValue()) {
                                                    glocation = clocation;
                                                } else if (Float.valueOf(clocation.get("top") + "").floatValue() < Float.valueOf(((Map) dnMap.get("location")).get("top") + "").floatValue()) {
                                                    if (oConvertUtils.isNotEmpty(cdnMap.get("page")) && !cdnMap.get("page").equals(dnMap.get("page"))) {
                                                        break;
                                                    }
                                                }
                                                if (gi == 0) {
                                                    vv.add(cdn);
                                                }
                                            }
                                        }

                                        v = String.join("\n", vv);
                                    } else if (k + Integer.valueOf(gznr) < cWords.size() && k + Integer.valueOf(gznr) >= 0) {
                                        Map cdnMap = (Map) cWords.get(k + Integer.valueOf(gznr));
                                        v = cdnMap.get("words") + "";
                                    }
                                    v = v.trim();
                                    if (oConvertUtils.isEmpty(mainData.get(ysmcList.get(p)))) {
                                        if (!"".equals(v)) {
                                            mainData.put(ysmcList.get(p), handleData(clfsList, fsnrList, v, true));
                                        } else {
                                            mainData.put(ysmcList.get(p), v);
                                        }
                                    }
                                }
                                stop = true;
                            }
                        } else if ("4".equals(content.get("gz" + m))) {// pdf 行
                            if (containswu("无", content.get("jsks" + m) + "") || containswu("无", content.get("jsjs" + m) + "")
                                    || containswu("无", content.get("jskstwo" + m) + "") || containswu("无", content.get("jsjstwo" + m) + "")) {
                                continue;
                            }
                            String ysmc = content.get("ysmc" + m) + "";
                            List ysmcList = Arrays.asList(ysmc.split(","));
                            for (int l = 0; l < ysmcList.size(); l++) {
                                if (oConvertUtils.isEmpty(mainData.get(ysmcList.get(l)))) {
                                    mainData.put(ysmcList.get(l), "");
                                }
                            }
                            boolean cans = true;
                            if (contains(dn, content.get("jsks" + m) + "")) {
                                if (dn.contains("申报要素")){
                                    int dd = 1;
                                }
                                if (!prefield(cWords, clfsList, fsnrList, k, content.get("jsks" + m) + "", k)) {// 前置字段 特殊处理
                                    cans = false;
                                }
                            }
                            if (contains(dn, content.get("jsks" + m) + "") && cans) {
                                if (!prefield(cWords, clfsList, fsnrList, k, content.get("jsks" + m) + "", k)) {// 前置字段 特殊处理
                                    continue;
                                }

                                jsksLocation = JSONObject.parseObject(JSONObject.toJSONString(location));
                                boolean ziji = false;
                                String jsjs = content.get("jsjs" + m) + "";
                                List<String> pianyi = new ArrayList();
                                if (clfsList.contains("21")) {// 偏移
                                    pianyi = Arrays.asList(((String) fsnrList.get(clfsList.indexOf("21"))).split("~~"));
                                }
                                Boolean daxiao = false;
                                if (clfsList.contains("9")) {// 位置比较 特殊处理
                                    int index = clfsList.indexOf("9");
                                    String infsnr = "";
                                    List infsnrList = null;
                                    if (index < fsnrList.size()) {
                                        infsnr = (String) fsnrList.get(index);
                                        infsnrList = Arrays.asList(infsnr.split("~~"));
                                    } else {
                                        infsnrList = new ArrayList();
                                    }
                                    int jieshu = 0;
                                    for (int l = 0; l < infsnrList.size(); l++) {
                                        String val = (String) infsnrList.get(l);
                                        int newK = k;
                                        int newE = cWords.size();

                                        for (int o = newK; o < newE; o++) {
                                            Map cdnMap = (Map) cWords.get(o);
                                            String cdn = (String) cdnMap.get("words");
                                            Map local = (Map) cdnMap.get("location");
                                            if (o != newK && contains(cdn, content.get("jsks" + m) + "")) {// 下一个开始字段了，就停止
                                                break;
                                            }
                                            if (contains(cdn, jsjs)) {
                                                jieshu++;
                                            }
                                            if (val.contains(">")) {
                                                daxiao = true;
                                                if (contains(cdn, val.substring(1))) {
                                                    if (local.toString().equals(location.toString())) {// 如果比较的是自己本身，需要特殊处理
                                                        String valc = containStr(cdn, val.substring(1));
                                                        if (Strings.isNotEmpty(valc)) {
                                                            boolean pinjie = true;
                                                            for (int p = 0; p < wordChar.size(); p++) {
                                                                if (cdn.contains(wordChar.get(p))) {
                                                                    pinjie = false;
                                                                    break;
                                                                }
                                                            }
                                                            if (pinjie) {
                                                                dFinal = dFinal + cdn.substring((cdn + " ").indexOf(valc) + valc.length());
                                                            }
                                                            Map cminlocation = JSONObject.parseObject(JSONObject.toJSONString(local));
                                                            float w = (float) ((cdn.indexOf(valc)) / (cdn.length() + 0.0) * Float.valueOf(cminlocation.get("width") + ""));
                                                            cminlocation.put("width", w - 10);
                                                            minlocation = cminlocation;
                                                        } else {
                                                            minlocation = JSONObject.parseObject(JSON.toJSONString(local));
                                                            minlocation.put("width", -10);
                                                        }
                                                        break;
                                                    } else {
                                                        String valc = containStr(cdn, val.substring(1));
                                                        if (Strings.isNotEmpty(valc)) {
                                                            Map cminlocation = JSONObject.parseObject(JSONObject.toJSONString(local));
                                                            float w = (float) ((cdn.indexOf(valc) + valc.length()) / (cdn.length() + 0.0) * Float.valueOf(cminlocation.get("width") + ""));
                                                            cminlocation.put("width", w);
                                                            if ((Float.valueOf(cminlocation.get("left") + "") + Float.valueOf(cminlocation.get("width") + "")) <= Float.valueOf(location.get("left") + "")) {
                                                                if (minlocation == null || (jieshu == 0 && (Float.valueOf(minlocation.get("left") + "") + Float.valueOf(minlocation.get("width") + "")) < (Float.valueOf(cminlocation.get("left") + "") + Float.valueOf(cminlocation.get("width") + "")))) {
                                                                    minlocation = cminlocation;
                                                                }
                                                                if (minlocation != null && jieshu != 0) {
                                                                    break;
                                                                }
                                                            }
                                                        } else {
                                                            if ((Float.valueOf(local.get("left") + "") + Float.valueOf(local.get("width") + "")) <= Float.valueOf(location.get("left") + "")) {
                                                                if (minlocation == null || (jieshu == 0 && (Float.valueOf(minlocation.get("left") + "") + Float.valueOf(minlocation.get("width") + "")) < (Float.valueOf(local.get("left") + "") + Float.valueOf(local.get("width") + "")))) {
                                                                    minlocation = local;
                                                                }
                                                                if (minlocation != null && jieshu != 0) {
                                                                    break;
                                                                }
                                                            }else{
                                                                if (Math.abs(Float.valueOf(local.get("left") + "")-Float.valueOf(location.get("left") + ""))<=10) {
                                                                    if (minlocation == null || (jieshu == 0 && (Float.valueOf(minlocation.get("left") + "") + Float.valueOf(minlocation.get("width") + "")) < (Float.valueOf(local.get("left") + "") + Float.valueOf(local.get("width") + "")))) {
                                                                        minlocation = local;
                                                                    }
                                                                    if (minlocation != null && jieshu != 0) {
                                                                        break;
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
//                                                    if (pianyi.size() != 0) {
//                                                        String ps = pianyi.get(l);
//                                                        minlocation.put("width", Float.valueOf(minlocation.get("width") + "") + Integer.valueOf(ps) * ((dnMap.get("way") + "").equals("pdf") ? 2 : 1));
//                                                    }
                                                }
                                            } else if (val.contains("<")) {
                                                daxiao = true;
                                                if (contains(cdn, val.substring(1))) {
                                                    if (local.toString().equals(location.toString())) {// 如果比较的是自己本身，需要特殊处理
                                                        maxlocation = JSONObject.parseObject(JSON.toJSONString(local));
                                                        maxlocation.put("left", Float.valueOf(maxlocation.get("left") + "") + Float.valueOf(maxlocation.get("width") + "") + 10);
                                                        ziji = true;
                                                        break;
                                                    } else {
                                                        String valc = containStr(cdn, val.substring(1));
                                                        if (Strings.isNotEmpty(valc)) {
                                                            Map cmaxlocation = JSONObject.parseObject(JSONObject.toJSONString(local));
                                                            float w = (float) ((cdn.indexOf(valc) + 0.0) / (cdn.length() + 0.0) * Float.valueOf(cmaxlocation.get("width") + ""));
                                                            cmaxlocation.put("width", Float.valueOf(cmaxlocation.get("width") + "") - w);
                                                            cmaxlocation.put("left", Float.valueOf(cmaxlocation.get("left") + "") + w);
                                                            if ((Float.valueOf(location.get("left") + "") + Float.valueOf(location.get("width") + "")) <= Float.valueOf(cmaxlocation.get("left") + "")) {
                                                                if (maxlocation == null || (jieshu == 0 && Float.valueOf(maxlocation.get("left") + "") > Float.valueOf(cmaxlocation.get("left") + ""))) {
                                                                    maxlocation = cmaxlocation;
                                                                }
                                                                if (maxlocation != null && jieshu != 0) {
                                                                    break;
                                                                }
                                                            }
                                                        } else {
                                                            if ((Float.valueOf(location.get("left") + "") + Float.valueOf(location.get("width") + "")) <= Float.valueOf(local.get("left") + "")) {
                                                                if (maxlocation == null || (jieshu == 0 && Float.valueOf(maxlocation.get("left") + "") > Float.valueOf(local.get("left") + ""))) {
                                                                    maxlocation = local;
                                                                }
                                                                if (maxlocation != null && jieshu != 0) {
                                                                    break;
                                                                }
                                                            }
                                                        }
                                                    }
//                                                    if (pianyi.size() != 0) {
//                                                        String ps = pianyi.get(l);
//                                                        maxlocation.put("left", Float.valueOf(maxlocation.get("left") + "") + Integer.valueOf(ps) * ((dnMap.get("way") + "").equals("pdf") ? 2 : 1));
//                                                    }
                                                }
                                            }
                                            int newt = newK - (o - newK) - 1;
                                            if (newt >= 0) {
                                                cdnMap = (Map) cWords.get(newt);
                                                cdn = (String) cdnMap.get("words");
                                                local = (Map) cdnMap.get("location");
                                                if (val.contains(">")) {
                                                    if (contains(cdn, val.substring(1))) {
                                                        String valc = containStr(cdn, val.substring(1));
                                                        if (Strings.isNotEmpty(valc)) {
                                                            Map cminlocation = JSONObject.parseObject(JSONObject.toJSONString(local));
                                                            float w = (float) ((cdn.indexOf(valc) + valc.length()) / (cdn.length() + 0.0) * Float.valueOf(cminlocation.get("width") + ""));
                                                            cminlocation.put("width", w);
                                                            if (minlocation == null && (Float.valueOf(cminlocation.get("left") + "") + Float.valueOf(cminlocation.get("width") + "")) <= Float.valueOf(location.get("left") + "")) {
                                                                minlocation = cminlocation;
                                                                if (jieshu != 0) {
                                                                    break;
                                                                }
                                                            }
                                                        } else {
                                                            if (minlocation == null && (Float.valueOf(local.get("left") + "") + Float.valueOf(local.get("width") + "")) <= Float.valueOf(location.get("left") + "")) {
                                                                minlocation = local;
                                                                if (jieshu != 0) {
                                                                    break;
                                                                }
                                                            }
                                                        }
//                                                        if (pianyi.size() != 0) {
//                                                            String ps = pianyi.get(l);
//                                                            minlocation.put("width", Float.valueOf(minlocation.get("width") + "") + Integer.valueOf(ps) * ((dnMap.get("way") + "").equals("pdf") ? 2 : 1));
//                                                        }
                                                    }
                                                } else if (val.contains("<")) {
                                                    if (contains(cdn, val.substring(1))) {
                                                        String valc = containStr(cdn, val.substring(1));
                                                        if (Strings.isNotEmpty(valc)) {
                                                            Map cmaxlocation = JSONObject.parseObject(JSONObject.toJSONString(local));
                                                            float w = (float) ((cdn.indexOf(valc) + 0.0) / (cdn.length() + 0.0) * Float.valueOf(cmaxlocation.get("width") + ""));
                                                            cmaxlocation.put("width", Float.valueOf(cmaxlocation.get("width") + "") - w);
                                                            cmaxlocation.put("left", Float.valueOf(cmaxlocation.get("left") + "") + w);
                                                            if (maxlocation == null && (Float.valueOf(location.get("left") + "") + Float.valueOf(location.get("width") + "")) <= Float.valueOf(cmaxlocation.get("left") + "")) {
                                                                maxlocation = cmaxlocation;
                                                                if (jieshu != 0) {
                                                                    break;
                                                                }
                                                            }
                                                        } else {
                                                            if (maxlocation == null && (Float.valueOf(location.get("left") + "") + Float.valueOf(location.get("width") + "")) <= Float.valueOf(local.get("left") + "")) {
                                                                maxlocation = local;
                                                                if (jieshu != 0) {
                                                                    break;
                                                                }
                                                            }
                                                        }
//                                                        if (pianyi.size() != 0) {
//                                                            String ps = pianyi.get(l);
//                                                            maxlocation.put("left", Float.valueOf(maxlocation.get("left") + "") + Integer.valueOf(ps) * ((dnMap.get("way") + "").equals("pdf") ? 2 : 1));
//                                                        }
                                                    }
                                                }
                                            }
                                        }
                                        if (pianyi.size() != 0) {
                                            String ps = pianyi.get(l);
                                            if (oConvertUtils.isNotEmpty(minlocation)&&val.contains(">")){
                                                minlocation.put("width", Float.valueOf(minlocation.get("width") + "") + Integer.valueOf(ps) * ((dnMap.get("way") + "").equals("pdf") ? 2 : 1));
                                            }
                                            if (oConvertUtils.isNotEmpty(maxlocation)&&val.contains("<")){
                                                maxlocation.put("left", Float.valueOf(maxlocation.get("left") + "") + Integer.valueOf(ps) * ((dnMap.get("way") + "").equals("pdf") ? 2 : 1));
                                            }
                                        }
                                    }
                                    if (daxiao) {
                                        if (maxlocation == null && minlocation == null) {
                                            continue;
                                        }
                                    } else {
                                        if (maxlocation == null || minlocation == null) {// 位置不对，再次校验
                                            String val = "";
                                            int newK = k;
                                            int newE = cWords.size();
                                            for (int o = newK; o < newE; o++) {
                                                Map cdnMap = (Map) cWords.get(o);
                                                String cdn = (String) cdnMap.get("words");
                                                Map local = (Map) cdnMap.get("location");
                                                if (o != newK && contains(cdn, content.get("jsks" + m) + "")) {// 下一个开始字段了，就停止
                                                    break;
                                                }
                                                if (minlocation == null) {
                                                    val = ">" + content.get("jsks" + m);
                                                    String valc = containStr(cdn, val.substring(1));
                                                    if (contains(cdn, val.substring(1))) {
                                                        if (local.toString().equals(location.toString())) {// 如果比较的是自己本身，需要特殊处理
                                                            minlocation = JSONObject.parseObject(JSON.toJSONString(local));
                                                            float w = (float) ((cdn.indexOf(valc) / (cdn.length() + 0.0) * Float.valueOf(local.get("width") + "")));
                                                            minlocation.put("left", Float.valueOf(minlocation.get("left") + "") - w);
                                                            minlocation.put("width", -10);
                                                        }
                                                    }
                                                }
                                                boolean zFLag = false;
                                                if (maxlocation == null) {//
                                                    String jk = content.get("jsks" + m) + "";
                                                    String[] jks = jk.split("\\|\\|");
                                                    dnMap.put("oldwords", dn);
                                                    dn = dn.replace(":", "：");

                                                    for (int l = 0; l < jks.length; l++) {
                                                        jk = jks[l];
                                                        if (dn.contains(jk)) {
                                                            if (jk.substring(jk.length() - 1).equals(".")) {
                                                                String[] cds = dn.split(jk);
                                                                if (cds.length > 1) {
                                                                    String cd = dn.split(jk)[1].trim();
                                                                    if ("：".equals(cd.substring(0, 1))) {
                                                                        dn = dn.replace(jk, jk.substring(0, jk.length() - 1));
                                                                    } else {
                                                                        dn = dn.replace(jk, jk.substring(0, jk.length() - 1) + "：");
                                                                    }
                                                                } else {
                                                                    dn = dn.replace(jk, jk.substring(0, jk.length() - 1) + "：");
                                                                }
                                                                content.put("jsks" + m, jk.substring(0, jk.length() - 1));

                                                                dnMap.put("words", dn);
                                                            }
                                                        }
                                                    }
                                                    Map copylocation = JSONObject.parseObject(JSON.toJSONString(location));
                                                    if (k + 1 < cWords.size()) {
                                                        Map kMap = (Map) cWords.get(k + 1);
                                                        String kCdn = (String) kMap.get("words");
                                                        kCdn = kCdn.replace(":", "：");
                                                        if (kCdn.contains("：") && "：".equals(kCdn.substring(0, 1))) {
                                                            dn = dn + "：";
                                                            kMap.put("words", kCdn.substring(1));
                                                        }
                                                    }
                                                    if (dn.contains("：")) {
                                                        Map pclocal = null;
                                                        boolean flag = false;
                                                        for (int p = k; p < newE; p++) {
                                                            Map pcdnMap = (Map) cWords.get(p);
                                                            String pcdn = (String) pcdnMap.get("words");
                                                            String oldwords = (String) pcdnMap.get("oldwords");
                                                            String pcdnOld = (String) pcdnMap.get("words");
                                                            if (p != k) {
                                                                if (!"".equals(pcdn) && ".".equals(pcdn.substring(pcdn.length() - 1))) {
                                                                    pcdn = pcdn.substring(0, pcdn.length() - 1) + "：";
                                                                }
                                                            }
                                                            Map plocal = (Map) pcdnMap.get("location");
                                                            pcdn = pcdn.replace(":", "：");

                                                            List<Integer> positions = findAllSubstringPositions(pcdn, "：");
                                                            if (p == k) {
                                                                Integer cu = containsIndex(oldwords, content.get("jsks" + m) + "");
                                                                if (oConvertUtils.isNotEmpty(cu)) {
                                                                    for (int l = 0; l < positions.size(); l++) {
                                                                        int dnIndex = dn.indexOf("：");
                                                                        if (dnIndex < cu + 1) {
                                                                            dn = dn.substring(0, dnIndex) + " " + dn.substring(dnIndex + 1);
                                                                        }

                                                                        dnIndex = pcdn.indexOf("：");
                                                                        if (dnIndex < cu + 1) {
                                                                            pcdn = pcdn.substring(0, dnIndex) + " " + pcdn.substring(dnIndex + 1);
                                                                            positions = findAllSubstringPositions(pcdn, "：");
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                            if (!(pcdnMap.get("page") + "").equals(dnMap.get("page") + "")) {
                                                                if (oConvertUtils.isEmpty(content.get("jsjs" + m))) {
                                                                    content.put("jsjs" + m, ((Map) cWords.get(p)).get("words"));
                                                                    String jsjsTwo = content.get("jsjs" + m) + "";
                                                                    for (int l = 0; l < jks.length; l++) {
                                                                        if (jsjsTwo.contains(jks[l])) {
                                                                            content.put("jsjs" + m, "xxxxxxxxxx");
                                                                            pcdnMap.put("words", "xxxxxxxxxx");
                                                                            break;
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                            if (p == k) {// 连在一起的特殊处理 比如 name:json address:nantong
                                                                float w = (float) ((dn.indexOf("：") + 0.0) / (dn.length() + 0.0) * Float.valueOf(location.get("width") + ""));
                                                                if (dn.indexOf("：") == dn.length() - 1) {
                                                                    location.put("height", Float.valueOf(location.get("height") + "") + ("pdf".equals(dnMap.get("way")) ? 8 : 4));
                                                                }

                                                                Map copylocal = JSONObject.parseObject(JSON.toJSONString(location));
                                                                if (oConvertUtils.isEmpty(dn.substring(dn.indexOf("：") + 1).trim())) {
                                                                    if (!(((Map) cWords.get(p+1)).get("words") + "").replace(":", "：").contains("：")){
                                                                        copylocal.put("drop", "drop");
                                                                    }
                                                                }
                                                                copylocal.put("width", Float.valueOf(copylocal.get("width") + "") - w);
                                                                copylocal.put("left", Float.valueOf(copylocal.get("left") + "") + w);
                                                                pclocal = copylocal;
                                                                copylocation.put("width", w);

                                                                if (positions.size() > 1) {
                                                                    Integer vc = positions.get(1);
                                                                    String bc = pcdn.substring(0, vc + 1);
                                                                    String valc = "";
                                                                    for (int q = bc.length() - 1; q >= 0; q--) {// 截取字符串
                                                                        if (oConvertUtils.isNotEmpty(bc.substring(q, q + 1)) && !" ".equals(bc.substring(q, q + 1))) {
                                                                            valc += bc.substring(q, q + 1);
                                                                        } else {
                                                                            break;
                                                                        }
                                                                    }
                                                                    valc = new StringBuilder(valc).reverse().toString();
                                                                    dn = dn.substring(0, dn.lastIndexOf(valc));
                                                                    Map cmaxlocation = JSONObject.parseObject(JSONObject.toJSONString(plocal));
                                                                    w = (float) ((pcdn.indexOf(valc) + 0.0) / (pcdn.length() + 0.0) * Float.valueOf(cmaxlocation.get("width") + ""));
                                                                    cmaxlocation.put("width", Float.valueOf(cmaxlocation.get("width") + "") - w);
                                                                    cmaxlocation.put("left", Float.valueOf(cmaxlocation.get("left") + "") + w);
                                                                    maxlocation = cmaxlocation;
                                                                    pclocal.put("width", Float.valueOf(pclocal.get("width") + "") - w);
                                                                }
                                                            } else {// 不连在一起的特殊处理 比如 name:json         address:nantong
                                                                if (oConvertUtils.isNotEmpty(pclocal.get("drop"))) {
                                                                    if (Float.valueOf(plocal.get("left") + "") >= Float.valueOf(copylocation.get("left") + "") - 10) {// 大于位置必须大于起始检索的地方
                                                                        pclocal = plocal;
                                                                    }
                                                                    continue;
                                                                }
                                                                if (positions.size() != 0) {
                                                                    if (pclocal != null && (Float.valueOf(plocal.get("top") + "") - Float.valueOf(pclocal.get("height") + "") - Float.valueOf(pclocal.get("top") + "")) > ("pdf".equals(pcdnMap.get("way")) ? 8 : 4) && Math.abs(Float.valueOf(pclocal.get("top") + "") - Float.valueOf(plocal.get("top") + "")) > ((cdnMap.get("way") + "").equals("pdf") ? 6 : 3)) { // 大于120的间隔的连续空白 就是结束
                                                                        if (oConvertUtils.isEmpty(content.get("jsjs" + m))) {
                                                                            content.put("jsjs" + m, pcdnOld);
                                                                            String jsjsTwo = content.get("jsjs" + m) + "";
                                                                            for (int l = 0; l < jks.length; l++) {
                                                                                if (jsjsTwo.contains(jks[l])) {
                                                                                    content.put("jsjs" + m, "xxxxxxxxxx");
                                                                                    pcdnMap.put("words", "xxxxxxxxxx");
                                                                                    break;
                                                                                }
                                                                            }
                                                                        }
                                                                        zFLag = true;
                                                                        break;
                                                                    } else {
                                                                        if (crossing(location, plocal, dn, pcdn)) { // 即为同一列
                                                                            pcdn = pcdn.replace(":", "：");
                                                                            if (pcdn.contains("：")) {// 找到结束标志
                                                                                if (oConvertUtils.isEmpty(content.get("jsjs" + m))) {
                                                                                    content.put("jsjs" + m, pcdnOld);
                                                                                    String jsjsTwo = content.get("jsjs" + m) + "";
                                                                                    for (int l = 0; l < jks.length; l++) {
                                                                                        if (jsjsTwo.contains(jks[l])) {
                                                                                            content.put("jsjs" + m, "xxxxxxxxxx");
                                                                                            pcdnMap.put("words", "xxxxxxxxxx");
                                                                                            break;
                                                                                        }
                                                                                    }
                                                                                }
                                                                                zFLag = true;
                                                                            }

                                                                        } else {
                                                                            if (Float.valueOf(plocal.get("left") + "") >= Float.valueOf(copylocation.get("left") + "") - 10) {// 大于位置必须大于起始检索的地方
                                                                                if (maxlocation == null) { // 找到最近的右侧范围
                                                                                    if (pclocal != null) {
                                                                                        if (!contentCrossing(pclocal, plocal, "", pcdn)) {
                                                                                            maxlocation = plocal;
                                                                                        } else {
                                                                                            pclocal = plocal;
                                                                                        }
                                                                                    } else {
                                                                                        maxlocation = plocal;
                                                                                    }
                                                                                } else {
                                                                                    if (Float.valueOf(plocal.get("left") + "") + Float.valueOf(plocal.get("width") + "") < Float.valueOf(maxlocation.get("left") + "")) {
                                                                                        pclocal = plocal;
                                                                                    }
                                                                                }
                                                                            }
                                                                        }
                                                                    }
                                                                } else {
                                                                    if (crossing(location, plocal, dn, pcdn)) { // 即为同一列
                                                                        if ((Float.valueOf(plocal.get("top") + "") - Float.valueOf(location.get("top") + "") - Float.valueOf(location.get("height") + "")) > ("pdf".equals(pcdnMap.get("way")) ? 8 : 4) && Math.abs(Float.valueOf(location.get("top") + "") - Float.valueOf(plocal.get("top") + "")) > ((cdnMap.get("way") + "").equals("pdf") ? 6 : 3)) { // 大于120的间隔的连续空白 就是结束
                                                                            if (!contentCrossing(pclocal, plocal, "", pcdn)) {
                                                                                if (oConvertUtils.isEmpty(content.get("jsjs" + m))) {
                                                                                    content.put("jsjs" + m, pcdnOld);
                                                                                    String jsjsTwo = content.get("jsjs" + m) + "";
                                                                                    for (int l = 0; l < jks.length; l++) {
                                                                                        if (jsjsTwo.contains(jks[l])) {
                                                                                            content.put("jsjs" + m, "xxxxxxxxxx");
                                                                                            pcdnMap.put("words", "xxxxxxxxxx");
                                                                                            break;
                                                                                        }
                                                                                    }
                                                                                }
                                                                                zFLag = true;
                                                                                break;
                                                                            } else {
                                                                                if (Float.valueOf(plocal.get("left") + "") >= Float.valueOf(copylocation.get("left") + "") - 10) {// 大于位置必须大于起始检索的地方
                                                                                    if ((Float.valueOf(plocal.get("top") + "") - Float.valueOf(pclocal.get("top") + "") - Float.valueOf(pclocal.get("height") + "")) <= ("pdf".equals(pcdnMap.get("way")) ? 8 : 4)) { // 小于120的间隔的连续空白 就是一组数据
                                                                                        if (maxlocation != null) {
                                                                                            if (Float.valueOf(plocal.get("left") + "") < Float.valueOf(maxlocation.get("left") + "")) {
                                                                                                pclocal = plocal;
                                                                                            }
                                                                                        } else {
                                                                                            pclocal = plocal;
                                                                                        }
                                                                                    }
                                                                                }
                                                                            }
                                                                        } else {
                                                                            if (Float.valueOf(plocal.get("left") + "") >= Float.valueOf(copylocation.get("left") + "") - 10) {// 大于位置必须大于起始检索的地方
                                                                                if ((Float.valueOf(plocal.get("top") + "") - Float.valueOf(pclocal.get("top") + "") - Float.valueOf(pclocal.get("height") + "")) <= ("pdf".equals(pcdnMap.get("way")) ? 8 : 4)) { // 小于120的间隔的连续空白 就是一组数据
                                                                                    if (maxlocation != null) {
                                                                                        if (Float.valueOf(plocal.get("left") + "") < Float.valueOf(maxlocation.get("left") + "")) {
                                                                                            pclocal = plocal;
                                                                                        }
                                                                                    } else {
                                                                                        pclocal = plocal;
                                                                                    }
                                                                                }
                                                                            }
                                                                        }
                                                                    } else if (pclocal != null && (Float.valueOf(plocal.get("top") + "") - Float.valueOf(pclocal.get("height") + "") - Float.valueOf(pclocal.get("top") + "")) > ("pdf".equals(pcdnMap.get("way")) ? 8 : 4) && Math.abs(Float.valueOf(pclocal.get("top") + "") - Float.valueOf(plocal.get("top") + "")) > ((cdnMap.get("way") + "").equals("pdf") ? 6 : 3)) { // 大于120的间隔的连续空白 就是结束
                                                                        if (oConvertUtils.isEmpty(content.get("jsjs" + m))) {
                                                                            content.put("jsjs" + m, pcdnOld);
                                                                            String jsjsTwo = content.get("jsjs" + m) + "";
                                                                            for (int l = 0; l < jks.length; l++) {
                                                                                if (jsjsTwo.contains(jks[l])) {
                                                                                    content.put("jsjs" + m, "xxxxxxxxxx");
                                                                                    pcdnMap.put("words", "xxxxxxxxxx");
                                                                                    break;
                                                                                }
                                                                            }
                                                                        }
                                                                        zFLag = true;
                                                                        break;
                                                                    } else {
                                                                        if (Float.valueOf(plocal.get("left") + "") >= Float.valueOf(copylocation.get("left") + "") - 10) {// 大于位置必须大于起始检索的地方
                                                                            if ((Float.valueOf(plocal.get("top") + "") - Float.valueOf(pclocal.get("top") + "") - Float.valueOf(pclocal.get("height") + "")) <= ("pdf".equals(pcdnMap.get("way")) ? 8 : 4)) { // 小于120的间隔的连续空白 就是一组数据
                                                                                if (maxlocation != null) {
                                                                                    if (Float.valueOf(plocal.get("left") + "") < Float.valueOf(maxlocation.get("left") + "")) {
                                                                                        pclocal = plocal;
                                                                                    }
                                                                                } else {
                                                                                    pclocal = plocal;
                                                                                }
                                                                            }
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                            if (p == cWords.size() - 1) {
                                                                if (oConvertUtils.isEmpty(content.get("jsjs" + m))) {
                                                                    content.put("jsjs" + m, pcdnOld);
                                                                }
                                                                zFLag = true;
                                                                break;
                                                            }
                                                            if (zFLag) {
                                                                break;
                                                            }
                                                        }

                                                    } else {
                                                        Map pclocal = null;
                                                        List<Map> ms = new ArrayList();
                                                        boolean flagTop = false;
                                                        boolean flagBottom = false;

                                                        for (int p = k + 1; p < newE; p++) {
                                                            Map pcdnMap = (Map) cWords.get(p);
                                                            String pcdn = (String) pcdnMap.get("words");
                                                            Map plocal = (Map) pcdnMap.get("location");
                                                            if (!flagTop && !plocal.equals("")) {
                                                                if (k - (p - k) >= 0) {
                                                                    Map kpcdnMap = (Map) cWords.get(k - (p - k));
                                                                    String kpcdn = (String) kpcdnMap.get("words");
                                                                    Map kplocal = (Map) kpcdnMap.get("location");
                                                                    if (Math.abs(Float.valueOf(location.get("top") + "") - Float.valueOf(kplocal.get("top") + "")) < ((cdnMap.get("way") + "").equals("pdf") ? 100 : 50)) {
                                                                        for (int l = 0; l < ksValues.size(); l++) {
                                                                            String kl = ksValues.get(l);
                                                                            if (contains(kpcdn, kl)) {
                                                                                if (Float.valueOf(kplocal.get("left") + "") > Float.valueOf(location.get("x1") + "")) {
                                                                                    ms.add(kpcdnMap);
                                                                                }
                                                                            }
                                                                        }
                                                                    } else {
                                                                        flagTop = true;
                                                                    }
                                                                }
                                                            }
                                                            if (!flagBottom && !pcdn.equals("")) {
                                                                if (Math.abs(Float.valueOf(location.get("top") + "") - Float.valueOf(plocal.get("top") + "")) < ((cdnMap.get("way") + "").equals("pdf") ? 100 : 50)) {
                                                                    for (int l = 0; l < ksValues.size(); l++) {
                                                                        String kl = ksValues.get(l);
                                                                        if (contains(pcdn, kl)) {
                                                                            if (Float.valueOf(plocal.get("left") + "") > Float.valueOf(location.get("x1") + "")) {
                                                                                ms.add(pcdnMap);
                                                                            }
                                                                        }
                                                                    }
                                                                } else {
                                                                    flagBottom = true;
                                                                }
                                                            }
                                                            if (flagBottom && flagTop) {
                                                                break;
                                                            }
                                                        }
                                                        ms.sort(Comparator.comparing(mm -> Float.valueOf(((Map) mm.get("location")).get("left") + "")));
                                                        for (int p = k + 1; p < newE; p++) {
                                                            Map pcdnMap = (Map) cWords.get(p);
                                                            String pcdn = (String) pcdnMap.get("words");
                                                            Map plocal = (Map) pcdnMap.get("location");
                                                            if (oConvertUtils.isNotEmpty(content.get("jsjs" + m)) && contains(pcdn, content.get("jsjs" + m) + "")) {
                                                                zFLag = true;
                                                            }
                                                            if (Math.abs(Float.valueOf(location.get("top") + "") - Float.valueOf(plocal.get("top") + "")) <= ((cdnMap.get("way") + "").equals("pdf") ? 6 : 3) || Float.valueOf(location.get("top") + "") > Float.valueOf(plocal.get("top") + "") && (dnMap.get("page") + "").equals(pcdnMap.get("page") + "")) {
//                                                                if((Float.valueOf(location.get("top") + "")>Float.valueOf(plocal.get("top") + "")&&Float.valueOf(location.get("top") + "")<Float.valueOf(plocal.get("top") + "")+Float.valueOf(plocal.get("height") + "")) || (Float.valueOf(plocal.get("top") + "")>Float.valueOf(location.get("top") + "")&&Float.valueOf(plocal.get("top") + "")<Float.valueOf(location.get("top") + "")+Float.valueOf(location.get("height") + ""))||Math.abs(Float.valueOf(location.get("top") + "")-Float.valueOf(plocal.get("top") + ""))<=3.2){
                                                                ms.add(pcdnMap);
                                                                ms.sort(Comparator.comparing(mm -> Float.valueOf(((Map) mm.get("location")).get("left") + "")));
                                                            } else {
                                                                boolean ksValuesFlag = false;// 如果遇到所有的开始字段，自动作为比较位置的字段,只存放ms是空的情况
//                                                                    if (ms.size()==0){
//                                                                    for (int l = 0; l < ksValues.size(); l++) {
//                                                                        String kl = ksValues.get(l);
//                                                                        if(contains(pcdn,kl)){
//                                                                            if(Float.valueOf(plocal.get("left") + "")>Float.valueOf(location.get("x1") + "")){
//                                                                                ms.add(pcdnMap);
//                                                                                ms.sort(Comparator.comparing(mm -> Float.valueOf(((Map) mm.get("location")).get("left")+"") ));
//                                                                                ksValuesFlag = true;
//                                                                                if(maxlocation!=null){
//                                                                                    for (int q = 0; q < ms.size(); q++) {
//                                                                                        Map lpcdnMap = ms.get(q);
//                                                                                        Map lplocal = (Map) lpcdnMap.get("location");
//                                                                                        if(Float.valueOf(lplocal.get("left")+"") < Float.valueOf(maxlocation.get("left")+"")){// 找到符合条件的最大位置
//                                                                                            maxlocation = lplocal;
//                                                                                            break;
//                                                                                        }
//                                                                                    }
//                                                                                }
//                                                                                break;
//                                                                            }
//                                                                        }
//                                                                    }
//                                                                    if(ksValuesFlag){
//                                                                        continue;
//                                                                    }
//                                                                    }
                                                                // 如果当前值距离起始左侧大于600或者300 就默认不是他得值，并作为右侧最大范围
                                                                if (Float.valueOf(plocal.get("left") + "") - Float.valueOf(location.get("left") + "") > ((cdnMap.get("way") + "").equals("pdf") ? 600 : 300)) {
                                                                    ms.add(pcdnMap);
                                                                    ms.sort(Comparator.comparing(mm -> Float.valueOf(((Map) mm.get("location")).get("left") + "")));
                                                                    if (maxlocation != null) {
                                                                        for (int l = 0; l < ms.size(); l++) {
                                                                            Map lpcdnMap = ms.get(l);
                                                                            Map lplocal = (Map) lpcdnMap.get("location");
                                                                            if (oConvertUtils.isEmpty(lpcdnMap.get("drop"))) {
                                                                                if (Float.valueOf(maxlocation.get("left") + "") > Float.valueOf(lplocal.get("left") + "")) {// 找到符合条件的最大位置
                                                                                    maxlocation = lplocal;
                                                                                }
                                                                                break;
                                                                            }
                                                                        }
                                                                    }
                                                                    continue;
                                                                }
                                                                if (pclocal == null) {
                                                                    if (Float.valueOf(plocal.get("x1") + "") > Float.valueOf(location.get("left") + "")) {
                                                                        if (Float.valueOf(plocal.get("left") + "") > Float.valueOf(location.get("x1") + "")) {
                                                                            for (int l = 0; l < ms.size(); l++) {
                                                                                Map lpcdnMap = ms.get(l);
                                                                                Map lplocal = (Map) lpcdnMap.get("location");
                                                                                if (oConvertUtils.isEmpty(lpcdnMap.get("drop"))) {
                                                                                    if ((Float.valueOf(plocal.get("left") + "") > Float.valueOf(lplocal.get("left") + "") && Float.valueOf(plocal.get("left") + "") < Float.valueOf(lplocal.get("x1") + "")) || (Float.valueOf(plocal.get("x1") + "") > Float.valueOf(lplocal.get("left") + "") && Float.valueOf(plocal.get("x1") + "") < Float.valueOf(lplocal.get("x1") + ""))) {// 找到符合条件的最大位置
                                                                                        System.out.println("不符合");
                                                                                    } else {
                                                                                        pclocal = plocal;
                                                                                    }
                                                                                    break;
                                                                                }
                                                                            }
                                                                        } else {
                                                                            pclocal = plocal;
                                                                        }
                                                                    }
//                                                                        if (clfsList.contains("24")) {// 值不包含
//                                                                            String gz = (String) fsnrList.get(clfsList.indexOf("24"));
//                                                                            List gzList = Arrays.asList(gz.split("~~"));
//                                                                            for (int ii = 0; ii < gzList.size(); ii++) {
//                                                                                gz = (String) gzList.get(ii);
//                                                                                if(isValidRegex(gz)){
//                                                                                    String zv = common.zhengze(pcdn, gz);
//                                                                                    if(oConvertUtils.isNotEmpty(zv)){
//                                                                                        pclocal=null;
//                                                                                        break;
//                                                                                    }
//                                                                                }else{
//                                                                                    if (pcdn.contains(gz) && !"".equals(gz)){
//                                                                                        pclocal=null;
//                                                                                        break;
//                                                                                    }
//                                                                                }
//                                                                            }
//                                                                        }
//                                                                        if (clfsList.contains("25")) {// 值包含
//                                                                            String gz = (String) fsnrList.get(clfsList.indexOf("25"));
//                                                                            List gzList = Arrays.asList(gz.split("~~"));
//                                                                            for (int ii = 0; ii < gzList.size(); ii++) {
//                                                                                gz = (String) gzList.get(ii);
//                                                                                if(isValidRegex(gz)){
//                                                                                    String zv = common.zhengze(pcdn, gz);
//                                                                                    if(oConvertUtils.isEmpty(zv)){
//                                                                                        pclocal=null;
//                                                                                        break;
//                                                                                    }
//                                                                                }else{
//                                                                                    if (pcdn.contains(gz) && !"".equals(gz)){
//                                                                                        pclocal=null;
//                                                                                        break;
//                                                                                    }
//                                                                                }
//                                                                            }
//                                                                        }
                                                                    if (ms.size() != 0 && pclocal != null) {
                                                                        for (int l = 0; l < ms.size(); l++) {
                                                                            Map lpcdnMap = ms.get(l);
                                                                            Map lplocal = (Map) lpcdnMap.get("location");
                                                                            if (oConvertUtils.isEmpty(lpcdnMap.get("drop"))) {
                                                                                if (Math.abs(Float.valueOf(lplocal.get("left") + "") - Float.valueOf(pclocal.get("left") + "")) < ((cdnMap.get("way") + "").equals("pdf") ? 20 : 10)) {
                                                                                    pclocal = null;
                                                                                    break;
                                                                                }
                                                                            }
                                                                        }
                                                                    }
                                                                    if (pclocal == null) {
                                                                        continue;
                                                                    }
                                                                }
                                                                if (!"".equals(pcdn) && Float.valueOf(plocal.get("left") + "") - Float.valueOf(pclocal.get("x1") + "") > ((cdnMap.get("way") + "").equals("pdf") ? 40 : 20)) {// 如果值不连续就 作为右侧最大范围
                                                                    ms.add(pcdnMap);
                                                                    ms.sort(Comparator.comparing(mm -> Float.valueOf(((Map) mm.get("location")).get("left") + "")));
                                                                    if (maxlocation != null) {
                                                                        for (int l = 0; l < ms.size(); l++) {
                                                                            Map lpcdnMap = ms.get(l);
                                                                            Map lplocal = (Map) lpcdnMap.get("location");
                                                                            if (oConvertUtils.isEmpty(lpcdnMap.get("drop"))) {
                                                                                if (Float.valueOf(maxlocation.get("left") + "") > Float.valueOf(lplocal.get("left") + "")) {// 找到符合条件的最大位置
                                                                                    maxlocation = lplocal;
                                                                                }
                                                                                break;
                                                                            }
                                                                        }
                                                                    }
                                                                    continue;
                                                                }
                                                                if (Math.abs(Float.valueOf(plocal.get("top") + "") - Float.valueOf(pclocal.get("top") + "")) > ((cdnMap.get("way") + "").equals("pdf") ? 6 : 3) || !(plocal.get("page") + "").equals(pclocal.get("page") + "")) {
                                                                    if (maxlocation != null && Math.abs(Float.valueOf(plocal.get("left") + "") - Float.valueOf(maxlocation.get("left") + "")) < ((cdnMap.get("way") + "").equals("pdf") ? 20 : 10)) {
                                                                        continue;
                                                                    }
                                                                    if (oConvertUtils.isEmpty(content.get("jsjs" + m))) {
                                                                        content.put("jsjs" + m, pcdn);
                                                                        zFLag = true;
                                                                    } else if (contains(pcdn, content.get("jsjs" + m) + "")) {
                                                                        zFLag = true;
                                                                    }

                                                                    if (maxlocation == null) {
                                                                        for (int l = 0; l < ms.size(); l++) {
                                                                            Map lpcdnMap = ms.get(l);
                                                                            Map lplocal = (Map) lpcdnMap.get("location");
                                                                            if (oConvertUtils.isEmpty(lpcdnMap.get("drop"))) {
                                                                                if (Float.valueOf(plocal.get("left") + "") + Float.valueOf(plocal.get("width") + "") <= Float.valueOf(lplocal.get("left") + "")) {// 找到符合条件的最大位置
                                                                                    maxlocation = lplocal;
                                                                                    break;
                                                                                } else {
                                                                                    lpcdnMap.put("drop", "drop");
                                                                                    if (Math.abs(Float.valueOf(location.get("top") + "") - Float.valueOf(lplocal.get("top") + "")) < ((cdnMap.get("way") + "").equals("pdf") ? 6 : 3)) {
                                                                                        lpcdnMap.put("words", "");
                                                                                    }
                                                                                }
                                                                            }
                                                                        }
                                                                    }
                                                                    if (zFLag) {
                                                                        break;
                                                                    }
                                                                } else {
                                                                    for (int l = 0; l < ms.size(); l++) {
                                                                        Map lpcdnMap = ms.get(l);
                                                                        Map lplocal = (Map) lpcdnMap.get("location");
                                                                        if (oConvertUtils.isEmpty(lpcdnMap.get("drop"))) {
                                                                            if (Float.valueOf(plocal.get("left") + "") + Float.valueOf(plocal.get("width") + "") <= Float.valueOf(lplocal.get("left") + "")) {// 找到符合条件的最大位置
                                                                                maxlocation = lplocal;
                                                                                break;
                                                                            } else {
                                                                                lpcdnMap.put("drop", "drop");
                                                                                if (Math.abs(Float.valueOf(location.get("top") + "") - Float.valueOf(lplocal.get("top") + "")) < ((cdnMap.get("way") + "").equals("pdf") ? 6 : 3)) {
                                                                                    lpcdnMap.put("words", "");
                                                                                }
                                                                            }
                                                                        }
                                                                    }
                                                                    if (Float.valueOf(pclocal.get("left") + "") < Float.valueOf(location.get("left") + "") && Float.valueOf(pclocal.get("x1") + "") > Float.valueOf(location.get("left") + "")) {
                                                                        minlocation.put("left", Float.valueOf(pclocal.get("left") + ""));
                                                                    }
                                                                }
                                                            }
                                                            if (p == cWords.size() - 1 && oConvertUtils.isEmpty(content.get("jsjs" + m))) {
                                                                content.put("jsjs" + m, "~~~");
                                                                zFLag = true;
                                                                break;
                                                            }
                                                            if (zFLag) {
                                                                break;
                                                            }
                                                        }
                                                    }
                                                }
                                                if (zFLag) {
                                                    break;
                                                }
                                            }
                                        }
                                    }

                                }
                                if (clfsList.contains("14")) {// 是否存在开始行数
                                    startNum = Integer.valueOf(fsnrList.get(clfsList.indexOf("14")) + "");
                                }
                                // 默认将检索开始符合符号的自动累加字符串
                                for (int l = 0; l < wordChar.size(); l++) {//  自动去除头部
                                    int colonIndex = dn.indexOf(wordChar.get(l));
                                    if (colonIndex != -1 && colonIndex < dn.length() - 1) {
                                        dFinal = dFinal + dn.substring(colonIndex + 1).trim(); // 使用 trim() 方法去除前后的空白字符
                                    }
                                }
                                start = true;
                            } else if (start && contains(dn, content.get("jsjs" + m) + "")) {
                                if (start && cWords.size() - 1 == k && contains(content.get("jsjs" + m) + "", "~~~")) {
                                    dFinal = dFinal + ("".equals(dFinal) ? "" : "\n") + dn;
                                }
                                dFinal = handleData(clfsList, fsnrList, dFinal, true);
                                if ("".equals(dFinal)) {
                                    if (clfsList.contains("24") || clfsList.contains("25")) {// 值不包含 值包含
                                        maxlocation = null;
                                        minlocation = null;
                                        content.put("jsjs" + m, "");
                                        start = false;
                                        continue;
                                    }
                                }

                                for (int l = 0; l < ysmcList.size(); l++) {
                                    if (oConvertUtils.isEmpty(mainData.get(ysmcList.get(l)))) {
                                        mainData.put(ysmcList.get(l), dFinal.trim());
                                    }
                                }
                                dFinal = "";
                                maxlocation = null;
                                minlocation = null;
                                stop = true;
//                                    jsksLocation = null;
                            } else if (start) {// 比较位置获取pdf值
                                if (minlocation != null && maxlocation != null) {
                                    if (Float.valueOf(location.get("left") + "") >= (Float.valueOf(minlocation.get("left") + "") + Float.valueOf(minlocation.get("width") + "")) && (Float.valueOf(location.get("left") + "") + Float.valueOf(location.get("width") + "")) <= Float.valueOf(maxlocation.get("left") + "")) {
                                        if (startNum != 0) {
                                            if (Float.valueOf(location.get("top") + "").floatValue() - Float.valueOf(jsksLocation.get("left") + "").floatValue() > 10) {
                                                startNum--;
                                                if (startNum == 0) {
                                                    dFinal = dFinal + ("".equals(dFinal) ? "" : "\n") + dn;
                                                }
                                            }
                                        } else {
                                            dFinal = dFinal + ("".equals(dFinal) ? "" : "\n") + dn;
                                        }
                                    }
                                } else if (minlocation != null) {
                                    if (Float.valueOf(location.get("left") + "") >= (Float.valueOf(minlocation.get("left") + "") + Float.valueOf(minlocation.get("width") + ""))) {
                                        if (startNum != 0) {
                                            if (Float.valueOf(location.get("top") + "").floatValue() - Float.valueOf(jsksLocation.get("left") + "").floatValue() > 10) {
                                                startNum--;
                                                if (startNum == 0) {
                                                    dFinal = dFinal + ("".equals(dFinal) ? "" : "\n") + dn;
                                                }
                                            }
                                        } else {
                                            dFinal = dFinal + ("".equals(dFinal) ? "" : "\n") + dn;
                                        }
                                    }
                                } else if (maxlocation != null) {
                                    if ((Float.valueOf(location.get("left") + "") + Float.valueOf(location.get("width") + "")) <= Float.valueOf(maxlocation.get("left") + "")) {
                                        if (startNum != 0) {
                                            if (Float.valueOf(location.get("top") + "").floatValue() - Float.valueOf(jsksLocation.get("left") + "").floatValue() > 10) {
                                                startNum--;
                                                if (startNum == 0) {
                                                    dFinal = dFinal + ("".equals(dFinal) ? "" : "\n") + dn;
                                                }
                                            }
                                        } else {
                                            dFinal = dFinal + ("".equals(dFinal) ? "" : "\n") + dn;
                                        }
                                    }
                                } else {
                                    if (startNum != 0) {
                                        if (Float.valueOf(location.get("top") + "").floatValue() - Float.valueOf(jsksLocation.get("left") + "").floatValue() > 10) {
                                            startNum--;
                                            if (startNum == 0) {
                                                dFinal = dFinal + ("".equals(dFinal) ? "" : "\n") + dn;
                                            }
                                        }
                                    } else {
                                        dFinal = dFinal + ("".equals(dFinal) ? "" : "\n") + dn;
                                    }
                                }
                                start = true;
                                if (start && cWords.size() - 1 == k && contains(content.get("jsjs" + m) + "", "~~~")) {
                                    dFinal = handleData(clfsList, fsnrList, dFinal, true);
                                    for (int l = 0; l < ysmcList.size(); l++) {
                                        if (oConvertUtils.isEmpty(mainData.get(ysmcList.get(l)))) {
                                            mainData.put(ysmcList.get(l), dFinal.trim());
                                        }
                                    }
                                    dFinal = "";
                                    maxlocation = null;
                                    minlocation = null;
                                    stop = true;
                                }
                            }
                        } else if ("7".equals(content.get("gz" + m))) {// pdf 无规则
                            if (containswu("无", content.get("jsks" + m) + "") || containswu("无", content.get("jsjs" + m) + "")
                                    || containswu("无", content.get("jskstwo" + m) + "") || containswu("无", content.get("jsjstwo" + m) + "")) {
                                continue;
                            }
                            List<String> ysmcList = Arrays.asList(((String) content.get("ysmc" + m)).split(","));
                            if ("5".equals(clfs)) {// 默认
                                for (int l = 0; l < ysmcList.size(); l++) {
                                    if (oConvertUtils.isEmpty(mainData.get(ysmcList.get(l)))) {
                                        mainData.put(ysmcList.get(l), fsnr);
                                    }
                                }
                            }
                            stop = true;
                        }
                        if (stop) {
                            break;
                        }
                    }
                }
                if (stop) {
                    break;
                }

            }
        }

        return goodsTwo;
    }
    public static List parseExcelFile(JSONObject content,List excelContent,List excels,Map mainData){
        int goodStart = 0;
        List goodEndStr = new ArrayList();
        List goodsMuBan = new ArrayList();
        List goods = new ArrayList();

        List goodsTwo = new ArrayList();
        String xuHao = "";
        Map<String, Integer> xuhao = new HashMap();
        //excel处理
        List goodsThree = new ArrayList();
        //excel处理
        for (int i = 0; i < excelContent.size(); i++) {
            int m = (int) excelContent.get(i);
            boolean stop = false;
            String fsnr = content.get("fsnr" + m) == null ? "" : (String) content.get("fsnr" + m);
            List fsnrList = Arrays.asList(fsnr.split("\\|\\|"));
            String clfs = (String) content.get("clfs" + m);// 处理方式
            List clfsList = Arrays.asList(clfs.split(","));
            for (int j = 0; j < excels.size(); j++) {
                Map n = (Map) excels.get(j);
                if (n.get("words_result") != null) {
                    List cWords = (List) n.get("words_result");
                    for (int k = 0; k < cWords.size(); k++) {
                        List dnList = (List) cWords.get(k);
                        for (int w = 0; w < dnList.size(); w++) {
                            String dn = (String) (dnList.get(w) + "");
                            dn = dn.trim();
                            dn = StringUtils.strip(dn, "\n");
//                                dn = JSON.toJSONString(dn);
//                                dn = dn.substring(1,dn.length()-1);
                            if ("5".equals(content.get("gz" + m)) || "10".equals(content.get("gz" + m))) {// excel 表格 ,excel 关键字
                                if (clfsList.contains("6") || clfsList.contains("12")) {// 处理方式是商品 箱号 代表接下来要循环拿取
                                    if (contains(dn, content.get("jsks" + m) + "")) {
                                        if (!prefield(cWords, clfsList, fsnrList, k, content.get("jsks" + m) + "", w)) {// 前置字段 特殊处理
                                            continue;
                                        }
                                        // 索引
                                        Boolean suoyin = true;
                                        if (!prefieldIndex(cWords, clfsList, fsnrList, k, content.get("jsks" + m) + "", w)) {
                                            suoyin = false;
                                        }
                                        if(suoyin){
                                            if (xuhao.get(content.get("jsks" + m) + "") == null) {
                                                xuhao.put(content.get("jsks" + m) + "", 0);
                                                xuHao = content.get("jsks" + m) + "";
                                            } else {
                                                xuhao.put(content.get("jsks" + m) + "", xuhao.get(content.get("jsks" + m) + "") + 1);
                                            }
                                        }
                                        goodStart = w;
                                        goodsMuBan.clear();
                                        goodEndStr = Arrays.asList((content.get("jsjs" + m) + "").split("\\|\\|"));
                                        List wList = new ArrayList();
                                        for (int ii = i + 1; ii < excelContent.size(); ii++) {
                                            int mm = (int) excelContent.get(ii);
                                            if (containswu("无", content.get("jsks" + mm) + "") || containswu("无", content.get("jsjs" + mm) + "")
                                                    || containswu("无", content.get("jskstwo" + mm) + "") || containswu("无", content.get("jsjstwo" + mm) + "")) {
                                                replaceGoodsWu(content, mm);
                                                goodsMuBan.add(mm);
                                                if ("3".equals(content.get("gz" + mm))) {//在间隔的情况下，判断是中文还是数字
                                                    String gznr = content.get("gznr" + mm) + "";
                                                    if (content.get("gznrCopy" + mm) == null) {
                                                        content.put("gznrCopy" + mm, gznr);
                                                    } else {
                                                        content.put("gznr" + mm, content.get("gznrCopy" + mm));
                                                        gznr = content.get("gznrCopy" + mm) + "";
                                                    }
                                                    List gznrs = Arrays.asList(gznr.split(","));
                                                    for (int l = 0; l < gznrs.size(); l++) {
                                                        gznr = gznrs.get(l) + "";
                                                        List gznrList = Arrays.asList(gznr.split("~"));
                                                        if (!common.isNumeric(gznrList.get(0) + "")) {// 如果是中文,转为具体的位置
                                                            int local = -1;
                                                            for (int ww = 0; ww < dnList.size(); ww++) {
                                                                String wdn = dnList.get(ww) + "";
                                                                if (contains(wdn, gznrList.get(0) + "")) {
                                                                    if (!prefield(cWords, Arrays.asList((content.get("clfs" + mm) + "").split(",")), Arrays.asList((content.get("fsnr" + mm) + "").split("\\|\\|")), k, gznrList.get(0) + "", ww)) {// 前置字段 特殊处理
                                                                        continue;
                                                                    }
                                                                    local = ww;
                                                                    if (!wList.contains(local)) {
                                                                        wList.add(ww);
                                                                        break;
                                                                    }
                                                                }
                                                            }
                                                            if (local != -1) {
                                                                if (gznrList.size() == 2) {
                                                                    gznrs.set(l, (local - w + Integer.valueOf(gznrList.get(1) + "")) + "");
                                                                } else {
                                                                    gznrs.set(l, (local - w) + "");
                                                                }
                                                            }
                                                        }

                                                    }
                                                    content.put("gznr" + mm, String.join(",", gznrs));
                                                }
                                            } else {
                                                break;
                                            }
                                        }
                                        Map gg = new HashMap();
                                        int st = ("5".equals(content.get("gz" + m)) ? 1 : 0);
                                        if  (clfsList.contains("29")){ // 保留excel表格头部
                                            st = 0;
                                        }
                                        for (int q = k + st; q < cWords.size(); q++) {
                                            dnList = (List) cWords.get(q);
                                            if ("10".equals(content.get("gz" + m))) {
                                                for (int l = 0; l < dnList.size(); l++) {
                                                    if (contains(dnList.get(l) + "", content.get("jsks" + m) + "") && k != q) {
                                                        if (!prefield(cWords, clfsList, fsnrList, q, content.get("jsks" + m) + "", l)) {// 前置字段 特殊处理
                                                            continue;
                                                        }
                                                        if (!gg.isEmpty()) {
                                                            gg.put("n", xuhao.get(xuHao));
                                                            gg.put("p",j);
                                                            goodsThree.add(gg);
                                                        }
                                                        xuhao.put(content.get("jsks" + m) + "", xuhao.get(content.get("jsks" + m) + "") + 1);
                                                        gg = new HashMap();
                                                        break;
                                                    }
                                                }
                                                k = q;
                                            } else if ("5".equals(content.get("gz" + m))) {// excel 表格

                                                gg = new HashMap();
                                                for (int l = 0; l < dnList.size(); l++) {
                                                    if (contains(dnList.get(l) + "", content.get("jsks" + m) + "") && k != q) {
                                                        if (!prefield(cWords, clfsList, fsnrList, q, content.get("jsks" + m) + "", l)) {// 前置字段 特殊处理
                                                            continue;
                                                        }
//                                                        xuhao.put(content.get("jsks" + m) + "", xuhao.get(content.get("jsks" + m) + "") + 1);
                                                        stop = true;
                                                        k = q - 1;
                                                        break;
                                                    }
                                                }
                                                if (!stop) {
                                                    k = q;
                                                }
                                            }
                                            for (int l = 0; l < dnList.size(); l++) {// 判断结束标志是否到了
                                                if (!"".equals(dnList.get(l))) {
                                                    if (end(goodEndStr, dnList.get(l) + "", cWords, clfsList, fsnrList, q, content.get("jsjs" + m) + "", l)) {
                                                        stop = true;
                                                        if (!gg.isEmpty()) {
                                                            gg.put("n", xuhao.get(xuHao));
                                                            gg.put("p",j);
                                                            goodsThree.add(gg);
                                                        }
                                                    }
                                                }
                                                if (stop) {
                                                    break;
                                                }
                                            }
                                            if (stop) {
                                                break;
                                            }

                                            for (int l = 0; l < goodsMuBan.size(); l++) {
                                                int g = (int) goodsMuBan.get(l);
                                                if ("5".equals(content.get("gz" + m))) {// excel 表格
                                                    List<String> ysmcList = Arrays.asList((content.get("ysmc" + g)+"").split(","));
                                                    List<String> gznrList = Arrays.asList((content.get("gznr" + g)+"").split(","));
                                                    String cclfs = content.get("clfs" + g)+"";
                                                    List cclfsList = Arrays.asList(cclfs.split(","));
                                                    if ("3".equals(content.get("gz" + g))) {//excel 间隔
                                                        for (int o = 0; o < gznrList.size(); o++) {
                                                            if (common.isNumeric(gznrList.get(o))) {// 数字判断
                                                                if ("5".equals(content.get("clfs" + g))) {// 默认
                                                                    for (int ll = 0; ll < ysmcList.size(); ll++) {
                                                                        gg.put(ysmcList.get(o), content.get("fsnr" + g));
                                                                    }
                                                                } else {
                                                                    if (goodStart + Integer.valueOf(gznrList.get(o)) <= dnList.size() - 1) {
                                                                        String v = dnList.get(Integer.valueOf(goodStart + "") + Integer.valueOf(gznrList.get(o))) + "";
                                                                        v = v.trim();
                                                                        if (!"".equals(v)) {
                                                                            String cfsnr = content.get("fsnr" + g) == null ? "" : (String) content.get("fsnr" + g);
                                                                            List cfsnrList = Arrays.asList(cfsnr.split("\\|\\|"));
                                                                            v = handleData(cclfsList, cfsnrList, v, true);
                                                                        }
                                                                        if (oConvertUtils.isEmpty(gg.get(ysmcList.get(o)))) {
                                                                            gg.put(ysmcList.get(o), v);
                                                                        }

                                                                    }
                                                                }
                                                            }
                                                        }

                                                        if (cclfsList.contains("15")) {// 非空
                                                            for (int o = 0; o < gznrList.size(); o++) {
                                                                if (oConvertUtils.isEmpty(gg.get(ysmcList.get(o))) && common.isNumeric(gznrList.get(o))) {
                                                                    stop = true;
                                                                    break;
                                                                }
                                                            }
                                                            if (stop) {
                                                                break;
                                                            }
                                                        }
                                                    } else if ("8".equals(content.get("gz" + g))) {// excel 无规则
                                                        if ("5".equals(content.get("clfs" + g))) {// 默认
                                                            for (int ll = 0; ll < ysmcList.size(); ll++) {
                                                                if (oConvertUtils.isEmpty(mainData.get(ysmcList.get(ll)))) {
                                                                    gg.put(ysmcList.get(ll), content.get("fsnr" + g));
                                                                }
                                                            }
                                                        }
                                                    }else if ("11".equals(content.get("gz" + g))) {//excel 行
                                                        String v =JSONObject.toJSONString(dnList);;
                                                        if (!"".equals(v)) {
                                                            String cfsnr = content.get("fsnr" + g) == null ? "" : (String) content.get("fsnr" + g);
                                                            List cfsnrList = Arrays.asList(cfsnr.split("\\|\\|"));
                                                            v = handleData(cclfsList, cfsnrList, v, true);
                                                        }
                                                        for (int o = 0; o < ysmcList.size(); o++) {
                                                            if (oConvertUtils.isEmpty(gg.get(ysmcList.get(o)))) {
                                                                gg.put(ysmcList.get(o), v);
                                                            }
                                                        }
                                                        if (cclfsList.contains("15")) {// 非空
                                                            for (int p = 0; p < ysmcList.size(); p++) {
                                                                if (oConvertUtils.isEmpty(gg.get(ysmcList.get(p)))) {
                                                                    stop = true;
                                                                    break;
                                                                }
                                                            }
                                                            if (stop) {
                                                                break;
                                                            }
                                                        }
                                                    }
                                                } else if ("10".equals(content.get("gz" + m))) {// excel 关键字
                                                    if ("3".equals(content.get("gz" + g))) {//excel 间隔
                                                        List<String> gznrList = Arrays.asList(((String) content.get("gznr" + g)).split(","));
                                                        List<String> ysmcList = Arrays.asList(((String) content.get("ysmc" + g)).split(","));
                                                        for (int o = 0; o < dnList.size(); o++) {
                                                            String v = dnList.get(o) + "";
                                                            if (contains(v, content.get("jsks" + g) + "")) {
                                                                String cclfs = (String) content.get("clfs" + g);
                                                                List cclfsList = Arrays.asList(cclfs.split(","));
                                                                String cfsnr = content.get("fsnr" + g) == null ? "" : (String) content.get("fsnr" + g);
                                                                List cfsnrList = Arrays.asList(cfsnr.split("\\|\\|"));
                                                                if (!prefield(cWords, cclfsList, cfsnrList, k, content.get("jsks" + g) + "", o)) {// 前置字段 特殊处理
                                                                    continue;
                                                                }
                                                                for (int p = 0; p < ysmcList.size(); p++) {
                                                                    String gznr = gznrList.get(p);
                                                                    if (gznr.contains("0.") && (gznr.substring(0, 2).equals("0.") || gznr.substring(0, 3).equals("-0."))) {
                                                                        if (gznr.substring(0, 2).equals("-0.")) {
                                                                            gznr = gznr.replace("-0.", "");
                                                                            if (k + Integer.valueOf(gznr) < cWords.size()) {
                                                                                List cdnList = (List) cWords.get(k - Integer.valueOf(gznr));
                                                                                v = cdnList.get(o) + "";
                                                                            }
                                                                        } else {
                                                                            gznr = gznr.replace("0.", "");
                                                                            if (k + Integer.valueOf(gznr) < cWords.size()) {
                                                                                List cdnList = (List) cWords.get(k + Integer.valueOf(gznr));
                                                                                v = cdnList.get(o) + "";
                                                                            }
                                                                        }
                                                                    } else {
                                                                        if (o + Integer.valueOf(gznrList.get(p)) < dnList.size()) {
                                                                            v = (String) dnList.get(o + Integer.valueOf(gznrList.get(p)));
                                                                        }
                                                                    }
                                                                    v = v.trim();

                                                                    if (!"".equals(v)) {


                                                                        v = handleData(cclfsList, cfsnrList, v, true);

                                                                    }
                                                                    if (oConvertUtils.isEmpty(gg.get(ysmcList.get(p)))) {
                                                                        gg.put(ysmcList.get(p), v);
                                                                    }
                                                                }
                                                                if (cclfsList.contains("15")) {// 非空
                                                                    for (int p = 0; p < gznrList.size(); p++) {
                                                                        if (oConvertUtils.isEmpty(gg.get(ysmcList.get(p)))) {
                                                                            stop = true;
                                                                            gg.clear();
                                                                            break;
                                                                        }
                                                                    }
                                                                    if (stop) {
                                                                        break;
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    } else if ("11".equals(content.get("gz" + g))) {//excel 行
                                                        List<String> gznrList = new ArrayList<>();
                                                        if (oConvertUtils.isNotEmpty(content.get("gznr" + g))) {
                                                            gznrList = Arrays.asList(((String) content.get("gznr" + g)).split(","));
                                                        }
                                                        List<String> ysmcList = Arrays.asList(((String) content.get("ysmc" + g)).split(","));
                                                        if (gznrList.size() == 0) {
                                                            for (int o = 0; o < dnList.size(); o++) {
                                                                String v = dnList.get(o) + "";
                                                                v = v.trim();
                                                                if (contains(v, content.get("jsks" + g) + "")) {
                                                                    String cclfs = (String) content.get("clfs" + g);
                                                                    List cclfsList = Arrays.asList(cclfs.split(","));
                                                                    String cfsnr = content.get("fsnr" + g) == null ? "" : (String) content.get("fsnr" + g);
                                                                    List cfsnrList = Arrays.asList(cfsnr.split("\\|\\|"));
                                                                    if (!prefield(cWords, cclfsList, cfsnrList, k, content.get("jsks" + g) + "", o)) {// 前置字段 特殊处理
                                                                        continue;
                                                                    }
                                                                    for (int p = 0; p < ysmcList.size(); p++) {
                                                                        if (!"".equals(v)) {
                                                                            v = handleData(cclfsList, cfsnrList, v, true);
                                                                        } else {
                                                                        }
                                                                        if (oConvertUtils.isEmpty(gg.get(ysmcList.get(p)))) {
                                                                            gg.put(ysmcList.get(p), v);
                                                                        }
                                                                    }
                                                                    if (cclfsList.contains("15")) {// 非空
                                                                        for (int p = 0; p < ysmcList.size(); p++) {
                                                                            if (oConvertUtils.isEmpty(gg.get(ysmcList.get(p)))) {
                                                                                stop = true;
                                                                                break;
                                                                            }
                                                                        }
                                                                        if (stop) {
                                                                            break;
                                                                        }
                                                                    }

                                                                }
                                                            }
                                                        } else {
                                                            for (int o = 0; o < dnList.size(); o++) {
                                                                String v = dnList.get(o) + "";
                                                                v = v.trim();
                                                                if (contains(v, content.get("jsks" + g) + "")) {
                                                                    String cclfs = (String) content.get("clfs" + g);
                                                                    List cclfsList = Arrays.asList(cclfs.split(","));
                                                                    String cfsnr = content.get("fsnr" + g) == null ? "" : (String) content.get("fsnr" + g);
                                                                    List cfsnrList = Arrays.asList(cfsnr.split("\\|\\|"));
                                                                    if (!prefield(cWords, cclfsList, cfsnrList, k, content.get("jsks" + g) + "", o)) {// 前置字段 特殊处理
                                                                        continue;
                                                                    }
                                                                    for (int p = 0; p < ysmcList.size(); p++) {
                                                                        String gznr = gznrList.get(p);
                                                                        if (gznr.contains("0.") && (gznr.substring(0, 2).equals("0.") || gznr.substring(0, 3).equals("-0."))) {
                                                                            if (gznr.substring(0, 2).equals("-0.")) {
                                                                                gznr = gznr.replace("-0.", "");
                                                                                if (k + Integer.valueOf(gznr) < cWords.size()) {
                                                                                    List cdnList = (List) cWords.get(k - Integer.valueOf(gznr));
                                                                                    v = JSONObject.toJSONString(cdnList);
                                                                                }
                                                                            } else {
                                                                                gznr = gznr.replace("0.", "");
                                                                                if (k + Integer.valueOf(gznr) < cWords.size()) {
                                                                                    List cdnList = (List) cWords.get(k + Integer.valueOf(gznr));
                                                                                    v = JSONObject.toJSONString(cdnList);
                                                                                }
                                                                            }
                                                                        }
                                                                        v = v.trim();
                                                                        if (!"".equals(v)) {

                                                                            v = handleData(cclfsList, cfsnrList, v, true);
                                                                        }
                                                                        if (oConvertUtils.isEmpty(gg.get(ysmcList.get(p)))) {
                                                                            gg.put(ysmcList.get(p), v);
                                                                        }
                                                                    }
                                                                    if (cclfsList.contains("15")) {// 非空
                                                                        for (int p = 0; p < ysmcList.size(); p++) {
                                                                            if (oConvertUtils.isEmpty(gg.get(ysmcList.get(p)))) {
                                                                                stop = true;
                                                                                break;
                                                                            }
                                                                        }
                                                                        if (stop) {
                                                                            break;
                                                                        }
                                                                    }

                                                                }
                                                            }
                                                        }
                                                    } else if ("8".equals(content.get("gz" + g))) {// excel 无规则
                                                        List<String> ysmcList = Arrays.asList(((String) content.get("ysmc" + g)).split(","));
                                                        if ("5".equals(content.get("clfs" + g))) {// 默认
                                                            for (int ll = 0; ll < ysmcList.size(); ll++) {
                                                                if (oConvertUtils.isEmpty(mainData.get(ysmcList.get(ll)))) {
                                                                    gg.put(ysmcList.get(ll), content.get("fsnr" + g));
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                            if (stop) {
                                                stop = false;
                                                if (q == cWords.size() - 1) {
                                                    stop = true;
                                                    break;
                                                }
                                                continue;
                                            }
                                            if (!gg.isEmpty()) {
                                                if ("5".equals(content.get("gz" + m))) {// excel 表格
                                                    gg.put("n", xuhao.get(xuHao));
                                                    gg.put("p",j);
                                                    goodsThree.add(gg);
                                                } else if ("10".equals(content.get("gz" + m)) && q == cWords.size() - 1) {// excel 关键字
                                                    gg.put("n", xuhao.get(xuHao));
                                                    gg.put("p",j);
                                                    goodsThree.add(gg);
                                                }
                                            }
                                            if (q == cWords.size() - 1) {
                                                stop = true;
                                            }
                                        }
                                    }
                                }
                            } else if ("3".equals(content.get("gz" + m))) {// excel 间隔
                                if (containswu("无", content.get("jsks" + m) + "") || containswu("无", content.get("jsjs" + m) + "")
                                        || containswu("无", content.get("jskstwo" + m) + "") || containswu("无", content.get("jsjstwo" + m) + "")) {
                                    continue;
                                }
                                if (contains(dn, content.get("jsks" + m) + "")) {
                                    if (!prefield(cWords, clfsList, fsnrList, k, content.get("jsks" + m) + "", w)) {// 前置字段 特殊处理
                                        continue;
                                    }
                                    List<String> gznrList = Arrays.asList(((String) content.get("gznr" + m)).split(","));
                                    List<String> ysmcList = Arrays.asList(((String) content.get("ysmc" + m)).split(","));
                                    for (int l = 0; l < gznrList.size(); l++) {
                                        String gznr = gznrList.get(l);
                                        String v = "";
                                        if (gznr.contains("0.") && (gznr.substring(0, 2).equals("0.") || gznr.substring(0, 3).equals("-0."))) {
                                            if (gznr.substring(0, 2).equals("-0.")) {// 从当前位置向上
                                                gznr = gznr.replace("-0.", "");
                                                if (k + Integer.valueOf(gznr) < cWords.size()) {
                                                    List cdnList = (List) cWords.get(k - Integer.valueOf(gznr));
                                                    v = cdnList.get(w) + "";
                                                }
                                            } else {
                                                gznr = gznr.replace("0.", "");// 从当前位置向下
                                                if (k + Integer.valueOf(gznr) < cWords.size() && k + Integer.valueOf(gznr) >= 0) {
                                                    List cdnList = (List) cWords.get(k + Integer.valueOf(gznr));
                                                    v = cdnList.get(w) + "";
                                                }
                                            }
                                            dnList = (List) cWords.get(k);
                                        } else {
                                            if (w + Integer.valueOf(gznrList.get(l)) < dnList.size()) {
                                                v = dnList.get(w + Integer.valueOf(gznrList.get(l))) + "";
                                            }
                                        }
                                        v = v.trim();
                                        if (oConvertUtils.isEmpty(mainData.get(ysmcList.get(l)))) {
                                            if (!"".equals(v)) {
                                                mainData.put(ysmcList.get(l), handleData(clfsList, fsnrList, v, true));
                                            } else {
                                                mainData.put(ysmcList.get(l), v);
                                            }
                                        }
                                    }
                                    stop = true;
                                }
                            } else if ("8".equals(content.get("gz" + m))) {// excel 无规则
                                if (containswu("无", content.get("jsks" + m) + "") || containswu("无", content.get("jsjs" + m) + "")
                                        || containswu("无", content.get("jskstwo" + m) + "") || containswu("无", content.get("jsjstwo" + m) + "")) {
                                    continue;
                                }
                                List<String> ysmcList = Arrays.asList(((String) content.get("ysmc" + m)).split(","));
                                if ("5".equals(clfs)) {// 默认
                                    for (int l = 0; l < ysmcList.size(); l++) {
                                        if (oConvertUtils.isEmpty(mainData.get(ysmcList.get(l)))) {
                                            mainData.put(ysmcList.get(l), fsnr);
                                        }
                                    }
                                }
                                stop = true;
                            } else if ("11".equals(content.get("gz" + m))) {//excel 行
                                if (containswu("无", content.get("jsks" + m) + "") || containswu("无", content.get("jsjs" + m) + "")
                                        || containswu("无", content.get("jskstwo" + m) + "") || containswu("无", content.get("jsjstwo" + m) + "")) {
                                    continue;
                                }
                                if (contains(dn, content.get("jsks" + m) + "")) {
                                    if (!prefield(cWords, clfsList, fsnrList, k, content.get("jsks" + m) + "", w)) {// 前置字段 特殊处理
                                        continue;
                                    }
                                    List<String> gznrList = new ArrayList<>();
                                    if (oConvertUtils.isNotEmpty(content.get("gznr" + m))) {
                                        gznrList = Arrays.asList(((String) content.get("gznr" + m)).split(","));
                                    }
                                    List<String> ysmcList = Arrays.asList(((String) content.get("ysmc" + m)).split(","));
                                    String cclfs = (String) content.get("clfs" + m);
                                    List cclfsList = Arrays.asList(cclfs.split(","));
                                    String cfsnr = content.get("fsnr" + m) == null ? "" : (String) content.get("fsnr" + m);
                                    List cfsnrList = Arrays.asList(cfsnr.split("\\|\\|"));
                                    if (gznrList.size() == 0) {
                                        if (cclfsList.contains("9")) {// 比较位置大小
                                            int beg = -1;
                                            int begs = w;
                                            int right = -1;
                                            fsnr = (String) cfsnrList.get(cclfsList.indexOf("9"));
                                            List infsnrList = Arrays.asList(fsnr.split("~~"));
                                            String extra = "";
                                            for (int l = 0; l < infsnrList.size(); l++) {
                                                String val = infsnrList.get(l)+"";
                                                boolean eds = false;
                                                for (int o = k; o < cWords.size(); o++) {
                                                    List<String> cdnList = (List) cWords.get(o);
                                                    if (val.contains(">")&&beg==-1){
                                                        for (int p = 0; p < cdnList.size(); p++) {
                                                            String mv = cdnList.get(p);
                                                            if (contains(mv,content.get("jsjs" + m)+"")){
                                                                eds = true;
                                                                break;
                                                            }
                                                            if (contains(mv,val.substring(1)) && beg==-1){
                                                                beg = o;
                                                                begs = p;
                                                                String valc = containStr(mv, val.substring(1));
                                                                if (oConvertUtils.isNotEmpty(valc)){
                                                                    extra = mv.substring(mv.indexOf(valc)+valc.length());
                                                                }
                                                            }
                                                        }
                                                    }else if (val.contains("<")&&right==-1){
                                                        for (int p = 0; p < cdnList.size(); p++) {
                                                            if (contains(cdnList.get(p),content.get("jsjs" + m)+"")){
                                                                eds = true;
                                                                break;
                                                            }
                                                            if (contains(cdnList.get(p),val.substring(1))){
                                                                right = p;
                                                            }
                                                        }
                                                    }
                                                    if(eds){
                                                        break;
                                                    }
                                                }
                                                if (beg!=-1&&right!=-1){
                                                    break;
                                                }
                                                if (k-1>0){
                                                    for (int o = k-1; o > 0; o--) {
                                                        List<String> cdnList = (List) cWords.get(o);
                                                        if (val.contains(">")&&beg==-1){
                                                            for (int p = 0; p < cdnList.size(); p++) {
                                                                if (contains(cdnList.get(p),val.substring(1)) && beg==-1){
                                                                    beg = o;
                                                                    begs = p;
                                                                    String valc = containStr(cdnList.get(p), val.substring(1));
                                                                    if (oConvertUtils.isNotEmpty(valc)){
                                                                        extra = cdnList.get(p).substring(cdnList.get(p).indexOf(valc)+valc.length());
                                                                    }
                                                                }
                                                            }
                                                        }else if (val.contains("<")&&right==-1){
                                                            for (int p = 0; p < cdnList.size(); p++) {
                                                                if (contains(cdnList.get(p),val.substring(1))){
                                                                    right = p;
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                                if (beg!=-1&&right!=-1){
                                                    break;
                                                }
                                            }
                                            if (beg==-1){
                                                beg = k;
                                            }
                                            String v = "";
                                            for (int o = beg; o < cWords.size(); o++) {
                                                List<String> cdnList = (List) cWords.get(o);
                                                for (int l = 0; l < cdnList.size(); l++) {
                                                    if (contains(cdnList.get(l),content.get("jsjs" + m)+"")){
                                                        if(o == beg){
                                                            if(l>=begs){
                                                                stop = true;
                                                                break;
                                                            }
                                                        }else{
                                                            stop = true;
                                                            break;
                                                        }

                                                    }
                                                    if (right==-1){
                                                        right = cdnList.size();
                                                    }
                                                    if (l >= begs && l< right){
                                                        String mv = cdnList.get(l);
                                                        if (o == k&&begs==l){
                                                            if (oConvertUtils.isEmpty(extra)){
                                                                String mb = "";
                                                                for (int p = 0; p < wordChar.size(); p++) {
                                                                    if (mv.contains(wordChar.get(p))) {
                                                                        mb = mv.substring(mv.indexOf(wordChar.get(p))+1);
                                                                    }
                                                                }
                                                                mv = mb;
                                                            }else{
                                                                mv = extra;
                                                            }
                                                        }
                                                        if(oConvertUtils.isNotEmpty(mv)){
                                                            v += "\n"+mv;
                                                        }
                                                    }
                                                }
                                                if(stop){
                                                    break;
                                                }
                                            }
                                            for (int l = 0; l < ysmcList.size(); l++) {
                                                if (oConvertUtils.isEmpty(mainData.get(ysmcList.get(l)))) {
                                                    if (!"".equals(v)) {
                                                        v = handleData(cclfsList, cfsnrList, v, true);
                                                    }
                                                    v = v.trim();
                                                    mainData.put(ysmcList.get(l), v);
                                                }
                                            }
                                        }else{
                                            String v = dn;
                                            for (int l = 0; l < ysmcList.size(); l++) {
                                                if (oConvertUtils.isEmpty(mainData.get(ysmcList.get(l)))) {
                                                    if (!"".equals(v)) {
//                                                            String cfsnr = content.get("fsnr" + m) == null ? "" : (String) content.get("fsnr" + m);
//                                                            List cfsnrList = Arrays.asList(cfsnr.split("\\|\\|"));
                                                        v = handleData(cclfsList, cfsnrList, v, true);
                                                    }
                                                    v = v.trim();
                                                    mainData.put(ysmcList.get(l), v);
                                                }
                                            }
                                        }
                                    } else {
                                        for (int p = 0; p < ysmcList.size(); p++) {
                                            String v = "";
                                            String gznr = gznrList.get(p);
                                            if (gznr.contains("0.") && (gznr.substring(0, 2).equals("0.") || gznr.substring(0, 3).equals("-0."))) {
                                                if (gznr.substring(0, 2).equals("-0.")) {
                                                    gznr = gznr.replace("-0.", "");
                                                    if (k + Integer.valueOf(gznr) < cWords.size()) {
                                                        List cdnList = (List) cWords.get(k - Integer.valueOf(gznr));
                                                        v = JSONObject.toJSONString(cdnList);
                                                    }
                                                } else {
                                                    gznr = gznr.replace("0.", "");
                                                    if (k + Integer.valueOf(gznr) < cWords.size()) {
                                                        List cdnList = (List) cWords.get(k + Integer.valueOf(gznr));
                                                        v = JSONObject.toJSONString(cdnList);
                                                    }
                                                }
                                            }
                                            v = v.trim();
                                            if (!"".equals(v)) {
//                                                    String cfsnr = content.get("fsnr" + m) == null ? "" : (String) content.get("fsnr" + m);
//                                                    List cfsnrList = Arrays.asList(cfsnr.split("\\|\\|"));
                                                v = handleData(cclfsList, cfsnrList, v, true);
                                                mainData.put(ysmcList.get(p), v);
                                            }
                                        }
                                    }
                                    stop = true;
                                }
                            }
                            if (stop) {
                                if (clfsList.contains("19") || "10".equals(content.get("gz" + m))) { // excel 循环 或者关键字
                                    stop = false;
                                }
                                break;
                            }
                        }
                        if (stop) {
                            break;
                        }
                    }
                    if (stop) {
                        break;
                    }
                }
            }
        }
        return goodsThree;
    }
    @Override
    public Map getFileContent(List<String> files, JSONObject d) throws IOException, InterruptedException, ExecutionException {
        if (agentClassification == null) {
            agentClassification = agentClassificationMapper;
        }
        String id = d.get("id") + "";
        String company = d.getString("company");
        String type = d.getString("type");
        List<FileTrainingTemplate> tem = new ArrayList<>();
        List<String> temId = new ArrayList<>();
        // 获取 Service
        ServiceImpl impl = (ServiceImpl) SpringContextUtils.getBean("fileTrainingTemplateServiceImpl");
        QueryWrapper<FileTrainingTemplate> queryWrapper = new QueryWrapper<FileTrainingTemplate>();
        if ("null".equals(id)) {
            // 查询模板
            List<String> t = Arrays.asList(type.split("\\|\\|"));
            List<String> typeList = Arrays.asList(t.get(0).split(","));
            String lastSql = "(((";
            for (int i = 0; i < typeList.size(); i++) {
                String tv = typeList.get(i);
                if (i == typeList.size() - 1) {
                    lastSql += " locate('," + tv + ",' , type)>0) and company='" + company + "')";
                } else {
                    lastSql += " locate('," + tv + ",' , type)>0 or";
                }
            }
            if (t.size() == 2) {
                lastSql += " or (";
                typeList = Arrays.asList(t.get(1).split(","));
                for (int i = 0; i < typeList.size(); i++) {
                    String tv = typeList.get(i);
                    if (i == typeList.size() - 1) {
                        lastSql += " company='" + tv + "')";
                    } else {
                        lastSql += " company='" + tv + "' or";
                    }
                }
            }
            queryWrapper.last("where 1=1 and " + lastSql + ") order by company desc");

        } else {
            queryWrapper.in("id", id.split(","));
        }
        tem = impl.list(queryWrapper);

        // 初始化数据结构
        List excels = new ArrayList<>();
        List pdfs = new ArrayList<>();
        List words = new ArrayList<>();
        List pdfDeeps = new ArrayList<>();
        List<String> wordNames = new ArrayList<>();
        int distance = d.get("distance") != null ? Integer.parseInt(d.get("distance") + "") : 6;
        int total = 10;
        Map deepseekResult = new HashMap();
        boolean dp = false;

        if ((tem == null || tem.size() == 0) && !"12".equals(type)) {
            return null;
        }

        int size = files.size();
        // 创建线程池
        ExecutorService executor = ThreadPoolManager.getExecutor();
        // 创建 CountDownLatch，设置计数器为线程数量
        CountDownLatch latch = new CountDownLatch(size);
        // 创建 Future 对象列表，用于保存每个线程的返回值
        Future<Map>[] futures = new Future[size];
        // 提交任务给线程池
        for (int i = 0; i < size; i++) {
            String name = files.get(i).trim();
            futures[i] = executor.submit(new Worker(latch, name, distance, total, type));
        }
        // 等待所有线程执行完毕
        latch.await();
        // 获取每个线程的返回值
        for (int i = 0; i < size; i++) {
            String name = files.get(i).trim();
            boolean deepseek = name.toLowerCase().contains("deepseek") || type.equals("12");
            Map result = futures[i].get();
            futures[i] = null; // 立即释放引用
            if (result == null) continue;
            if (result != null) {
                if (name.endsWith("doc") || name.endsWith("docx") || name.endsWith("wps") || name.endsWith("rtf")) {
                    words.add(result);
                    if (deepseek) pdfDeeps.add(result);
                } else if (name.endsWith("xlsx") || name.endsWith("xls")) {
                    if (name.contains("exceltopdf")) {
                        if (name.contains("selectPdf")) {
                            pdfs.add(result);
                        } else {
                            pdfs.addAll((Collection) result.get("words_result"));
                        }
                    } else {
                        excels.addAll((Collection) result.get("words_result"));
                    }
                    if (deepseek) {
                        pdfDeeps.addAll((Collection) result.get("words_result"));
                    }
                } else {
                    if (name.endsWith("pdf") || name.contains("needocr") || type.equals("12")) {
                        pdfs.add(result);
                        if (oConvertUtils.isNotEmpty(d.get("system_prompt"))) {
                            List<Map> pa = (List) result.get("words_result");
                            if (deepseek) {
                                List rc = new ArrayList();
                                for (Map item : pa) {
                                    Map loc = (Map) item.get("location");
                                    Map<String, Object> m = new HashMap<>();
                                    m.put("t", item.get("words"));
                                    m.put("x", loc.get("left"));
                                    m.put("y", loc.get("top"));
                                    rc.add(m);
                                }
                                pdfDeeps.add(rc);
                            }
                        }
                    } else if (name.endsWith("txt")) {
                        if (result.get("ceshi") != null) {
                            pdfs.addAll((Collection) result.get("ceshi"));
                        }
                    }
                }
            }
        }
        try {
//              String filePath = "C:\\Users\\Administrator\\Desktop\\ceshi.txt";
//              String contents = FileUtils.readFileToString(new File(filePath), "UTF-8");
//              pdfs.addAll(JSONArray.parseArray(contents));
//              filePath = "C:\\Users\\Administrator\\Desktop\\deepseek.txt";
//              contents = FileUtils.readFileToString(new File(filePath), "UTF-8");
//              deepseekResult = JSONObject.parseObject(contents);
        }finally {

        }

        // ---------------- 构造默认值 ----------------
        if (words.isEmpty()) {
            Map<String, Object> m = new HashMap<>();
            m.put("words_result", Collections.singletonList("words"));
            words.add(m);
        }
        if (excels.isEmpty()) {
            Map<String, Object> m = new HashMap<>();
            m.put("words_result", Collections.singletonList(Collections.singletonList("words")));
            excels.add(m);
        }
        if (pdfs.isEmpty()) {
            Map<String, Object> location = new HashMap<>();
            location.put("top", 0);
            location.put("left", 0);
            location.put("width", 0);
            location.put("x0", 0);
            location.put("x1", 0);
            location.put("height", 0);

            Map<String, Object> wordItem = new HashMap<>();
            wordItem.put("words", "===");
            wordItem.put("location", location);
            Map<String, Object> m = new HashMap<>();
            m.put("words_result", Collections.singletonList(wordItem));
            pdfs.add(m);
        }
//            String filePath = "C:\\Users\\Administrator\\Desktop\\ceshi.txt";
//            FileUtils.writeByteArrayToFile(new File(filePath), JSONObject.toJSONString(pdfs).getBytes(StandardCharsets.UTF_8));

        if (oConvertUtils.isNotEmpty(d.get("system_prompt"))) {
            if (type.equals("12")) {
                deepseekResult = deepseekPost(common.serverUrl + "deepSeekAnalysis", wordNames, d.get("system_prompt") + "", d.get("model") + "", pdfDeeps);
                if (tem == null || tem.size() == 0) {
                    Map res = new HashMap();
                    res.put("deepseek", deepseekResult);
                    return res;
                }
            } else if (pdfDeeps.size()!=0) {
                deepseekResult = deepseekPost(common.serverUrl + "deepSeekAnalysis", wordNames, d.get("system_prompt") + "", d.get("model") + "", pdfDeeps);
            }
        }

        List pdfContent = new ArrayList();
        List wordContent = new ArrayList();
        List excelContent = new ArrayList();


        JSONObject con = new JSONObject();
        int nn = 0;
        for (int a = 0; a < tem.size(); a++) {
            JSONObject content = JSONObject.parseObject(tem.get(a).getContent());
            temId.add(tem.get(a).getId());
            for (int i = 0; i < 1000; i++) {
                Object gz = content.get("gz" + i);
                if (gz == null) break;
                con.put("jsks" + (nn), content.get("jsks" + i));
                con.put("jsjs" + (nn), content.get("jsjs" + i));
                con.put("gz" + (nn), content.get("gz" + i));
                con.put("gznr" + (nn), content.get("gznr" + i));
                con.put("clfs" + (nn), content.get("clfs" + i));
                con.put("fsnr" + (nn), content.get("fsnr" + i));
                con.put("ysmc" + (nn), content.get("ysmc" + i));
                if ("1".equals(content.get("gz" + i)) || "14".equals(content.get("gz" + i)) || "15".equals(content.get("gz" + i))) {
                    wordContent.add(nn);
                } else if ("2".equals(content.get("gz" + i))) {
                    pdfContent.add(nn);
                } else if ("3".equals(content.get("gz" + i))) {
                    excelContent.add(nn);
                } else if ("4".equals(content.get("gz" + i))) {
                    pdfContent.add(nn);
                } else if ("5".equals(content.get("gz" + i))) {
                    excelContent.add(nn);
                } else if ("6".equals(content.get("gz" + i))) {
                    wordContent.add(nn);
                } else if ("7".equals(content.get("gz" + i))) {
                    pdfContent.add(nn);
                } else if ("8".equals(content.get("gz" + i))) {
                    excelContent.add(nn);
                } else if ("9".equals(content.get("gz" + i))) {
                    wordContent.add(nn);
                } else if ("10".equals(content.get("gz" + i))) {
                    excelContent.add(nn);
                } else if ("11".equals(content.get("gz" + i))) {
                    excelContent.add(nn);
                } else if ("12".equals(content.get("gz" + i))) {
                    pdfContent.add(nn);
                } else if ("13".equals(content.get("gz" + i))) {
                    pdfContent.add(nn);
                }
                nn++;
            }
        }
//        System.out.println(words);
//        System.out.println("=========================================================");
//
//        System.out.println(excels);
//        System.out.println("=========================================================");
//
//        System.out.println(pdfs);
//        System.out.println("=========================================================");
//        System.out.println(deepseekResult);
//        System.out.println("=========================================================");
        Map mainData = new HashMap();
        List goods = parseWordFile(con,wordContent,words,mainData);
        List goodsTwo = parsePdfFile(con,pdfContent,pdfs,mainData);
        List goodsThree = parseExcelFile(con,excelContent,excels,mainData);
        Map res = new HashMap();
        res.put("goods", goods);
        res.put("goodsTwo", goodsTwo);
        res.put("goodsThree", goodsThree);
        res.put("mainData", mainData);
        res.put("temId", String.join(",", temId));
        res.put("deepseek", deepseekResult);

//        System.out.println(res);
        return res;
    }

    @Override
    public Object simulateRPA(JSONObject data) throws InterruptedException {
        String type = data.get("type") + ""; //1为查询并返回结果, 2 为查到结果存到redis 3 为查询redis队列
        // body {'funcType':'1','keySearch':'小米'} funcType 1备案查询
        String func = "rpa";
        Object result = null;
        if ("1".equals(type)) {
            Map bodyMap = (Map) data.get("body");
            String uuid = UUID.randomUUID() + "";
            bodyMap.put("uuid", uuid);
            String body = JSONObject.toJSONString(bodyMap);
            redisUtil.lSet(func, body, 120);
            int num = 60;
            while (oConvertUtils.isEmpty(result) || num > 0) {
                result = redisUtil.hmget(uuid + "_result");
                if (((Map) result).isEmpty()) {
                    Thread.sleep(2000);
                    num--;
                } else {
                    redisUtil.del(uuid + "_result");
                    redisUtil.lRemove(func, 1, body);
                    break;
                }
            }
            if (num <= 0) {
                redisUtil.del(uuid + "_result");
                redisUtil.lRemove(func, 1, body);
            }
        } else if ("2".equals(type)) {
            redisUtil.lRemove(func, 1, data.get("old"));
            data.remove("old");
            redisUtil.hmset(data.get("uuid") + "_result", data, 120);
        } else if ("3".equals(type)) {
            result = redisUtil.lGet(func, 0, redisUtil.lGetListSize(func));
        }
        return result;
    }
    static String reContainStr(String old, String charStr) { // 自定义包含方法
        String[] nowChar = null;
        if (charStr.contains("~") && !charStr.contains("~~~")) {
            nowChar = charStr.split("~");
        } else {
            nowChar = charStr.split("\\|\\|");
        }
        for (int i = 0; i < nowChar.length; i++) {
            charStr = nowChar[i];
            if (oConvertUtils.isNotEmpty(charStr)) {
                if (charStr.contains("0.") && charStr.substring(0, 2).equals("0.")) {// 0.相等
                    charStr = charStr.substring(2);
                    if (old.equals(charStr.substring(2))) {
                        return charStr;
                    }
                } else if (charStr.contains("1.") && charStr.substring(0, 2).equals("1.")) {// 1.位置截取 数值包含
                    if (old.contains(charStr.substring(2))) {
                        return charStr;
                    }
                } else if (old.contains(charStr)) {
                    return charStr;
                }
            }
        }
        return null;
    }
    static boolean contains(String old, String charStr) { // 自定义包含方法
        String[] nowChar = null;
        if (charStr.contains("~") && !charStr.contains("~~~")) {
            nowChar = charStr.split("~");
        } else {
            nowChar = charStr.split("\\|\\|");
        }
        for (int i = 0; i < nowChar.length; i++) {
            charStr = nowChar[i];
            if (oConvertUtils.isNotEmpty(charStr)) {
                if (charStr.contains("0.") && charStr.substring(0, 2).equals("0.")) {// 0.相等
                    charStr = charStr.substring(2);
                    if (old.equals(charStr)) {
                        return true;
                    }
                } else if (charStr.contains("1.") && charStr.substring(0, 2).equals("1.")) {// 1.位置截取 数值包含
                    charStr = charStr.substring(2);
                    if (old.contains(charStr)) {
                        return true;
                    }
                } else if (old.contains(charStr)) {
                    return true;
                }
            }
        }



//        for (int i = 0; i < nowChar.length; i++) {
//            charStr = nowChar[i];
//            if(oConvertUtils.isNotEmpty(charStr)){
//                if (charStr.contains("1.") && charStr.substring(0, 2).equals("1.")) {// 1.位置截取 数值包含
//                    charStr = charStr.substring(2);
//                    if (old.contains(charStr)) {
//                        return true;
//                    }else if (FuzzyStringContains.hybridFuzzyMatch(old, charStr, 0.8)){
//                        return true;
//                    }
//                } else if (FuzzyStringContains.hybridFuzzyMatch(old, charStr, 0.8)){
//                    return true;
//                }
//            }
//        }
        return false;
    }

    static Integer containsIndex(String old, String charStr) { // 自定义包含方法
        String[] nowChar = null;
        if (charStr.contains("~") && !charStr.contains("~~~")) {
            nowChar = charStr.split("~");
        } else {
            nowChar = charStr.split("\\|\\|");
        }
        for (int i = 0; i < nowChar.length; i++) {
            charStr = nowChar[i];
            if (oConvertUtils.isNotEmpty(charStr)) {
                if (charStr.contains("0.") && charStr.substring(0, 2).equals("0.")) {// 0.相等
                    charStr = charStr.substring(2);
                    if (old.equals(charStr)) {
                        return 0;
                    }
                } else if (charStr.contains("1.") && charStr.substring(0, 2).equals("1.")) {// 1.位置截取 数值包含
                    charStr = charStr.substring(2);
                    if (old.contains(charStr)) {
                        return old.indexOf(charStr);
                    }
                } else if (old.contains(charStr)) {
                    return old.indexOf(charStr);
                }
            }
        }
        return null;
    }

    static String containStr(String old, String charStr) { // 自定义包含方法
        String[] nowChar = null;
        if (charStr.contains("~")) {
            nowChar = charStr.split("~");
        } else {
            nowChar = charStr.split("\\|\\|");
        }
        for (int i = 0; i < nowChar.length; i++) {
            charStr = nowChar[i];
            if (charStr.contains("1.") && charStr.substring(0, 2).equals("1.")) {// 1.位置截取 数值包含
                charStr = charStr.substring(2);
                if (old.contains(charStr)) {
                    return charStr;
                }
            }
        }
        return "";
    }

    static boolean containswu(String old, String charStr) { // 自定义包含方法
        List nowChar = Arrays.asList(charStr.split("\\|\\|"));
        if (nowChar.contains(old)) {
            return true;
        }
        return false;
    }

    static Map charMap = new HashMap() {{
        put("‘ ’", " ");
        put("' '", " ");
        put("\" \"", " ");
    }};


    public static boolean prefield(List cWords, List clfsList, List fsnrList, int k, String jsks, int valIndex) {
        int hasTrue = 0;
        List c = new ArrayList();
        int hasTotal = 0;
        String val = "";
        String page = "";
        if (cWords.get(k) instanceof Map || cWords.get(k) instanceof JSONObject) {// pdf
            val = (String) ((Map) cWords.get(valIndex)).get("words");
            if (oConvertUtils.isNotEmpty(((Map) cWords.get(valIndex)).get("page"))) {
                page = ((Map) cWords.get(valIndex)).get("page") + "";
            }
        } else if (cWords.get(k) instanceof List || cWords.get(k) instanceof JSONArray) {// excel
            val = (String) ((List) cWords.get(k)).get(valIndex);
        } else if (cWords.get(k) instanceof String) {// word
            val = (String) cWords.get(valIndex);
        }
        if (clfsList.contains("11") || clfsList.contains("13") || clfsList.contains("16") || clfsList.contains("8") || clfsList.contains("17")) {// 前置字段 特殊处理 非前置字段 特殊处理 后置字段 特殊处理 非后置字段  特殊处理
            for (int i1 = 0; i1 < clfsList.size(); i1++) {
                boolean has = false;
                int res = 0;
                String v = (String) clfsList.get(i1);
                int num = 0;
                c.clear();
                if (v.equals("11") || v.equals("13")) { // 前置字段 特殊处理 非前置字段 特殊处理
                    int index = clfsList.indexOf(v);
                    String infsnr = (String) fsnrList.get(index);
                    if (!"".equals(infsnr)){
                        hasTotal++;
                        for (int o = k; o >= 0; o--) {
                            if (cWords.get(o) instanceof Map || cWords.get(o) instanceof JSONObject) {// pdf
                                if (o == valIndex) {
                                    if (infsnr.contains("1.") && infsnr.substring(0,2).equals("1.")){
                                        infsnr = infsnr.substring(2);
                                    }else{
                                        continue;
                                    }
                                }
                                Map cdnMap = (Map) cWords.get(o);
//                            if(!page.equals(cdnMap.get("page")+"")){
//                                break;
//                            }
                                String cdn = (String) cdnMap.get("words");
                                if ("".equals(cdn)) {
                                    continue;
                                }
                                if (contains(cdn, jsks) && k != o) {// 出现检索开始标志一样的就停止了
                                    if (clfsList.contains("8")) {
                                        boolean bb = false;
                                        String b = (String) fsnrList.get(clfsList.indexOf("8"));
                                        String[] bs = b.split("~");
                                        for (int i = 0; i < bs.length; i++) {
                                            if (!"".equals(bs[i]) && cdn.contains(bs[i])) {
                                                bb = true;
                                                break;
                                            }
                                        }
                                        if (!bb) {
                                            break;
                                        }
                                    } else {
                                        break;
                                    }
                                }
                                List infsnrList = Arrays.asList(infsnr.split("~~"));
                                boolean flag = false;
                                for (int ii = 0; ii < infsnrList.size(); ii++) {
                                    String ifnr = infsnrList.get(ii) + "";
                                    List infsnrTwoList = Arrays.asList(ifnr.split("~"));
                                    for (int ia = 0; ia < infsnrTwoList.size(); ia++) {
                                        if (contains(cdn, infsnrTwoList.get(ia) + "") && !c.contains(infsnrTwoList.get(ia) + "")) {
                                            c.addAll(infsnrTwoList);
                                            res += 1;
                                            flag = true;
                                            break;
                                        }
                                    }
                                    if (flag) {
                                        break;
                                    }
                                }
                                has = res == infsnrList.size();
                                if (v.equals("13") && res != 0) {//
                                    has = true;
                                    break;
                                }
                                if (res == infsnrList.size()) {
                                    break;
                                }
                            } else if (cWords.get(o) instanceof List || cWords.get(o) instanceof JSONArray) {// excel
                                int s = ((List) cWords.get(o)).size();
                                boolean stop = false;
                                for (int i = s - 1; i >= 0; i--) {
                                    String cdn = ((List) cWords.get(o)).get(i) + "";
                                    if (i == valIndex) {
                                        num = 1;
                                    }
                                    if (num == 0) {
                                        continue;
                                    }
                                    if ("".equals(cdn)) {
                                        continue;
                                    }
                                    if (contains(cdn, jsks) && k != o) {// 出现检索开始标志一样的就停止了
                                        if (clfsList.contains("8")) {
                                            boolean bb = false;
                                            String b = (String) fsnrList.get(clfsList.indexOf("8"));
                                            String[] bs = b.split("~");
                                            for (int ii = 0; ii < bs.length; ii++) {
                                                if (!"".equals(bs[ii]) && cdn.contains(bs[ii])) {
                                                    bb = true;
                                                    break;
                                                }
                                            }
                                            if (!bb) {
                                                stop = true;
                                                break;
                                            }
                                        } else {
                                            stop = true;
                                            break;
                                        }
                                    }
                                    List infsnrList = Arrays.asList(infsnr.split("~~"));
                                    boolean flag = false;
                                    for (int ii = 0; ii < infsnrList.size(); ii++) {
                                        String ifnr = infsnrList.get(ii) + "";
                                        List infsnrTwoList = Arrays.asList(ifnr.split("~"));
                                        for (int ia = 0; ia < infsnrTwoList.size(); ia++) {
                                            if (contains(cdn, infsnrTwoList.get(ia) + "") && !c.contains(infsnrTwoList.get(ia) + "")) {
                                                c.addAll(infsnrTwoList);
                                                res += 1;
                                                flag = true;
                                                break;
                                            }
                                        }
                                        if (flag) {
                                            break;
                                        }
                                    }
                                    has = res == infsnrList.size();
                                    if (v.equals("13") && res != 0) {//
                                        has = true;
                                        stop = true;
                                        break;
                                    }
                                    if (res == infsnrList.size()) {
                                        stop = true;
                                        break;
                                    }

                                }
                                if (stop) {
                                    break;
                                }
                            } else if (cWords.get(o) instanceof String) {// word
                                if (o == valIndex) {
                                    continue;
                                }
                                String cdn = (String) cWords.get(o);
                                if ("".equals(cdn)) {
                                    continue;
                                }
                                if (contains(cdn, jsks) && k != o) {// 出现检索开始标志一样的就停止了
                                    if (clfsList.contains("8")) {
                                        boolean bb = false;
                                        String b = (String) fsnrList.get(clfsList.indexOf("8"));
                                        String[] bs = b.split("~");
                                        for (int ii = 0; ii < bs.length; ii++) {
                                            if (!"".equals(bs[ii]) && cdn.contains(bs[ii])) {
                                                bb = true;
                                                break;
                                            }
                                        }
                                        if (!bb) {
                                            break;
                                        }
                                    } else {
                                        break;
                                    }
                                }
                                List infsnrList = Arrays.asList(infsnr.split("~~"));
                                boolean flag = false;
                                for (int ii = 0; ii < infsnrList.size(); ii++) {
                                    String ifnr = infsnrList.get(ii) + "";
                                    List infsnrTwoList = Arrays.asList(ifnr.split("~"));
                                    for (int ia = 0; ia < infsnrTwoList.size(); ia++) {
                                        if (contains(cdn, infsnrTwoList.get(ia) + "") && !c.contains(infsnrTwoList.get(ia) + "")) {
                                            c.addAll(infsnrTwoList);
                                            res += 1;
                                            flag = true;
                                            break;
                                        }
                                    }
                                    if (flag) {
                                        break;
                                    }
                                }
                                has = res == infsnrList.size();
                                if (v.equals("13") && res != 0) {//
                                    has = true;
                                    break;
                                }
                                if (res == infsnrList.size()) {
                                    break;
                                }
                            }
                            if (has) {
                                break;
                            }
                        }
                        if (v.equals("13")) {// 非前置字段 特殊处理 反转结果
                            has = !has;
                        }
                    }
                } else if (v.equals("16") || v.equals("17") || v.equals("22")) {// 后置字段 非后置字段特殊处理
                    int index = clfsList.indexOf(v);
                    String infsnr = (String) fsnrList.get(index);
                    if (!"".equals(infsnr)){
                        hasTotal++;
                        for (int o = k; o < cWords.size(); o++) {
                            if (cWords.get(o) instanceof Map || cWords.get(o) instanceof JSONObject) {// pdf
                                if (o == valIndex) {
                                    if (infsnr.contains("1.") && infsnr.substring(0,2).equals("1.")){
                                        infsnr = infsnr.substring(2);
                                    }else{
                                        continue;
                                    }
                                }
                                Map cdnMap = (Map) cWords.get(o);
                                String cdn = (String) cdnMap.get("words");
                                if ("".equals(cdn)) {
                                    continue;
                                }
//                            if(!page.equals(cdnMap.get("page")+"")){
//                                break;
//                            }
                                if (contains(cdn, jsks) && k != o) {// 出现检索开始标志一样的就停止了
                                    if (clfsList.contains("8")) {
                                        boolean bb = false;
                                        String b = (String) fsnrList.get(clfsList.indexOf("8"));
                                        String[] bs = b.split("~");
                                        for (int ii = 0; ii < bs.length; ii++) {
                                            if (!"".equals(bs[ii]) && cdn.contains(bs[ii])) {
                                                bb = true;
                                                break;
                                            }
                                        }
                                        if (!bb) {
                                            break;
                                        }
                                    } else {
                                        break;
                                    }
                                }
                                List infsnrList = Arrays.asList(infsnr.split("~~"));
                                boolean flag = false;
                                for (int ii = 0; ii < infsnrList.size(); ii++) {
                                    String ifnr = infsnrList.get(ii) + "";
                                    List infsnrTwoList = Arrays.asList(ifnr.split("~"));
                                    for (int ia = 0; ia < infsnrTwoList.size(); ia++) {
                                        if (contains(cdn, infsnrTwoList.get(ia) + "") && !c.contains(infsnrTwoList.get(ia) + "")) {
                                            c.addAll(infsnrTwoList);
                                            res += 1;
                                            flag = true;
                                            break;
                                        }
                                    }
                                    if (flag) {
                                        break;
                                    }
                                }
                                has = res == infsnrList.size();
                                if (v.equals("17") && res != 0) {//
                                    has = true;
                                    break;
                                }
                                if (res == infsnrList.size()) {
                                    break;
                                }
                            } else if (cWords.get(o) instanceof List || cWords.get(o) instanceof JSONArray) {// excel

                                boolean stop = false;
                                int s = ((List) cWords.get(o)).size();
                                for (int i = 0; i < s; i++) {// 后置字段判断
                                    String cdn = ((List) cWords.get(o)).get(i) + "";
                                    if (i == valIndex) {
                                        num = 1;
                                    }
                                    if (num == 0) {
                                        continue;
                                    }
                                    if ("".equals(cdn)) {
                                        continue;
                                    }
                                    if (contains(cdn, jsks) && k != o) {// 出现检索开始标志一样的就停止了
                                        if (clfsList.contains("8")) {
                                            boolean bb = false;
                                            String b = (String) fsnrList.get(clfsList.indexOf("8"));
                                            String[] bs = b.split("~");
                                            for (int ii = 0; ii < bs.length; ii++) {
                                                if (!"".equals(bs[ii]) && cdn.contains(bs[ii])) {
                                                    bb = true;
                                                    break;
                                                }
                                            }
                                            if (!bb) {
                                                stop = true;
                                                break;
                                            }
                                        } else {
                                            stop = true;
                                            break;
                                        }
                                    }
                                    List infsnrList = Arrays.asList(infsnr.split("~~"));
                                    boolean flag = false;
                                    for (int ii = 0; ii < infsnrList.size(); ii++) {
                                        String ifnr = infsnrList.get(ii) + "";
                                        List infsnrTwoList = Arrays.asList(ifnr.split("~"));
                                        for (int ia = 0; ia < infsnrTwoList.size(); ia++) {
                                            if (contains(cdn, infsnrTwoList.get(ia) + "") && !c.contains(infsnrTwoList.get(ia) + "")) {
                                                c.addAll(infsnrTwoList);
                                                res += 1;
                                                flag = true;
                                                break;
                                            }
                                        }
                                        if (flag) {
                                            break;
                                        }
                                    }
                                    has = res == infsnrList.size();
                                    if (v.equals("17") && res != 0) {//
                                        has = true;
                                        stop = true;
                                        break;
                                    }
                                    if (res == infsnrList.size()) {
                                        stop = true;
                                        break;
                                    }
                                }
                                if (stop) {
                                    break;
                                }
                            } else if (cWords.get(o) instanceof String) {// word
                                if (o == valIndex) {
                                    continue;
                                }
                                String cdn = (String) cWords.get(o);
                                if ("".equals(cdn)) {
                                    continue;
                                }
                                if (contains(cdn, jsks) && k != o) {// 出现检索开始标志一样的就停止了
                                    if (clfsList.contains("8")) {
                                        boolean bb = false;
                                        String b = (String) fsnrList.get(clfsList.indexOf("8"));
                                        String[] bs = b.split("~");
                                        for (int ii = 0; ii < bs.length; ii++) {
                                            if (!"".equals(bs[ii]) && cdn.contains(bs[ii])) {
                                                bb = true;
                                                break;
                                            }
                                        }
                                        if (!bb) {
                                            break;
                                        }
                                    } else {
                                        break;
                                    }
                                }
                                List infsnrList = Arrays.asList(infsnr.split("~~"));
                                boolean flag = false;
                                for (int ii = 0; ii < infsnrList.size(); ii++) {
                                    String ifnr = infsnrList.get(ii) + "";
                                    List infsnrTwoList = Arrays.asList(ifnr.split("~"));
                                    for (int ia = 0; ia < infsnrTwoList.size(); ia++) {
                                        if (contains(cdn, infsnrTwoList.get(ia) + "") && !c.contains(infsnrTwoList.get(ia) + "")) {
                                            c.addAll(infsnrTwoList);
                                            res += 1;
                                            flag = true;
                                            break;
                                        }
                                    }
                                    if (flag) {
                                        break;
                                    }
                                }
                                has = res == infsnrList.size();
                                if (v.equals("17") && res != 0) {//
                                    has = true;
                                    break;
                                }
                                if (res == infsnrList.size()) {
                                    break;
                                }
                            }
                            if (has) {
                                break;
                            }

                        }
                        if (v.equals("17")) {// 非后置字段 特殊处理 反转结果
                            has = !has;
                        }
                    }
                } else if (v.equals("8")) {// 不包含 特殊处理
                    String kk = fsnrList.get(clfsList.indexOf("8")) + "";
                    if (!"".equals(kk)){
                        hasTotal++;
                        String[] kkList = kk.split("~");
                        for (int i = 0; i < kkList.length; i++) {
                            if (!"".equals(kkList[i])) {
                                has = !val.contains(kkList[i]);
                                if (!has) {
                                    break;
                                }
                            }
                        }
                    }
                }
                if (has) {
                    hasTrue++;
                }
            }

            return hasTrue == hasTotal;
        }
        return true;
    }


    public static List prefieldBetween( List clfsList, List fsnrList, int k) {
        JSONArray cc = JSONObject.parseArray(JSONObject.toJSONString(fsnrList));
        if (clfsList.contains("11") || clfsList.contains("13") || clfsList.contains("16") || clfsList.contains("8") || clfsList.contains("17")) {// 前置字段 特殊处理 非前置字段 特殊处理 后置字段 特殊处理 非后置字段  特殊处理
            for (int i1 = 0; i1 < clfsList.size(); i1++) {
                boolean has = false;
                String v = (String) clfsList.get(i1);
                if (v.equals("11") || v.equals("13") || v.equals("16") || v.equals("17")) { // 前置字段 特殊处理 非前置字段 特殊处理
                    int index = clfsList.indexOf(v);
                    String infsnr = (String) fsnrList.get(index);
                    List infsnrList = Arrays.asList(infsnr.split("~~~"));
                    if (k>infsnrList.size()-1){
                        cc.set(index,"");
                    }else{
                        cc.set(index,infsnrList.get(k));
                    }
                }
            }
        }
        return cc;
    }


    public static boolean prefieldIndex(List cWords, List clfsList, List fsnrList, int k, String jsks, int valIndex) {
        int hasTrue = 0;
        List c = new ArrayList();
        int hasTotal = 0;
        String val = "";
        String page = "";
        if (cWords.get(k) instanceof Map || cWords.get(k) instanceof JSONObject) {// pdf
            val = (String) ((Map) cWords.get(valIndex)).get("words");
            if (oConvertUtils.isNotEmpty(((Map) cWords.get(valIndex)).get("page"))) {
                page = ((Map) cWords.get(valIndex)).get("page") + "";
            }
        } else if (cWords.get(k) instanceof List || cWords.get(k) instanceof JSONArray) {// excel
            val = (String) ((List) cWords.get(k)).get(valIndex);
        } else if (cWords.get(k) instanceof String) {// word
            val = (String) cWords.get(valIndex);
        }
        if (clfsList.contains("23") || clfsList.contains("30") || clfsList.contains("8")) {//索引 前置字段 特殊处理 非前置字段 特殊处理 后置字段 特殊处理 非后置字段  特殊处理
            for (int i1 = 0; i1 < clfsList.size(); i1++) {
                boolean has = false;
                int res = 0;
                String v = (String) clfsList.get(i1);
                int num = 0;
                c.clear();
                if (v.equals("23") || v.equals("333")) { // 索引 前置字段 特殊处理 非前置字段 特殊处理
                    hasTotal++;
                    int index = clfsList.indexOf(v);
                    String infsnr = (String) fsnrList.get(index);
                    for (int o = k; o >= 0; o--) {
                        if (cWords.get(o) instanceof Map || cWords.get(o) instanceof JSONObject) {// pdf
                            if (o == valIndex) {
                                continue;
                            }
                            Map cdnMap = (Map) cWords.get(o);
                            String cdn = (String) cdnMap.get("words");
                            if ("".equals(cdn)) {
                                continue;
                            }
//                            if(!page.equals(cdnMap.get("page")+"")){
//                                break;
//                            }
                            if (contains(cdn, jsks) && k != o) {// 出现检索开始标志一样的就停止了
                                if (clfsList.contains("8")) {
                                    boolean bb = false;
                                    String b = (String) fsnrList.get(clfsList.indexOf("8"));
                                    String[] bs = b.split("~");
                                    for (int ii = 0; ii < bs.length; ii++) {
                                        if (!"".equals(bs[ii]) && cdn.contains(bs[ii])) {
                                            bb = true;
                                            break;
                                        }
                                    }
                                    if (!bb) {
                                        break;
                                    }
                                } else {
                                    break;
                                }
                            }
                            List infsnrList = Arrays.asList(infsnr.split("~~"));
                            boolean flag = false;
                            for (int ii = 0; ii < infsnrList.size(); ii++) {
                                String ifnr = infsnrList.get(ii) + "";
                                List infsnrTwoList = Arrays.asList(ifnr.split("~"));
                                for (int ia = 0; ia < infsnrTwoList.size(); ia++) {
                                    if (contains(cdn, infsnrTwoList.get(ia) + "") && !c.contains(infsnrTwoList.get(ia) + "")) {
                                        c.addAll(infsnrTwoList);
                                        res += 1;
                                        flag = true;
                                        break;
                                    }
                                }
                                if (flag) {
                                    break;
                                }
                            }
                            has = res == infsnrList.size();
                            if (res == infsnrList.size()) {
                                break;
                            }
                        } else if (cWords.get(o) instanceof List || cWords.get(o) instanceof JSONArray) {// excel
                            int s = ((List) cWords.get(o)).size();
                            boolean stop = false;
                            for (int i = s - 1; i >= 0; i--) {
                                String cdn = ((List) cWords.get(o)).get(i) + "";
                                if (i == valIndex) {
                                    num = 1;
                                }
                                if (num == 0) {
                                    continue;
                                }
                                if ("".equals(cdn)) {
                                    continue;
                                }
                                if (contains(cdn, jsks) && k != o) {// 出现检索开始标志一样的就停止了
                                    if (clfsList.contains("8")) {
                                        boolean bb = false;
                                        String b = (String) fsnrList.get(clfsList.indexOf("8"));
                                        String[] bs = b.split("~");
                                        for (int ii = 0; ii < bs.length; ii++) {
                                            if (!"".equals(bs[ii]) && cdn.contains(bs[ii])) {
                                                bb = true;
                                                break;
                                            }
                                        }
                                        if (!bb) {
                                            stop = true;
                                            break;
                                        }
                                    } else {
                                        stop = true;
                                        break;
                                    }
                                }
                                List infsnrList = Arrays.asList(infsnr.split("~~"));
                                boolean flag = false;
                                for (int ii = 0; ii < infsnrList.size(); ii++) {
                                    String ifnr = infsnrList.get(ii) + "";
                                    List infsnrTwoList = Arrays.asList(ifnr.split("~"));
                                    for (int ia = 0; ia < infsnrTwoList.size(); ia++) {
                                        if (contains(cdn, infsnrTwoList.get(ia) + "") && !c.contains(infsnrTwoList.get(ia) + "")) {
                                            c.addAll(infsnrTwoList);
                                            res += 1;
                                            flag = true;
                                            break;
                                        }
                                    }
                                    if (flag) {
                                        break;
                                    }
                                }
                                has = res == infsnrList.size();
                                if (res == infsnrList.size()) {
                                    stop = true;
                                    break;
                                }

                            }
                            if (stop) {
                                break;
                            }
                        } else if (cWords.get(o) instanceof String) {// word
                            if (o == valIndex) {
                                continue;
                            }
                            String cdn = (String) cWords.get(o);
                            if ("".equals(cdn)) {
                                continue;
                            }
                            if (contains(cdn, jsks) && k != o) {// 出现检索开始标志一样的就停止了
                                if (clfsList.contains("8")) {
                                    boolean bb = false;
                                    String b = (String) fsnrList.get(clfsList.indexOf("8"));
                                    String[] bs = b.split("~");
                                    for (int ii = 0; ii < bs.length; ii++) {
                                        if (!"".equals(bs[ii]) && cdn.contains(bs[ii])) {
                                            bb = true;
                                            break;
                                        }
                                    }
                                    if (!bb) {
                                        break;
                                    }
                                } else {
                                    break;
                                }
                            }
                            List infsnrList = Arrays.asList(infsnr.split("~~"));
                            boolean flag = false;
                            for (int ii = 0; ii < infsnrList.size(); ii++) {
                                String ifnr = infsnrList.get(ii) + "";
                                List infsnrTwoList = Arrays.asList(ifnr.split("~"));
                                for (int ia = 0; ia < infsnrTwoList.size(); ia++) {
                                    if (contains(cdn, infsnrTwoList.get(ia) + "") && !c.contains(infsnrTwoList.get(ia) + "")) {
                                        c.addAll(infsnrTwoList);
                                        res += 1;
                                        flag = true;
                                        break;
                                    }
                                }
                                if (flag) {
                                    break;
                                }
                            }
                            has = res == infsnrList.size();
                            if (res == infsnrList.size()) {
                                break;
                            }
                        }
                        if (has) {
                            break;
                        }
                    }
                    if (v.equals("333")) {//索引  非前置字段 特殊处理 反转结果
                        has = !has;
                    }
                } else if (v.equals("30") || v.equals("333") || v.equals("333")) {//索引 后置字段 非后置字段特殊处理
                    hasTotal++;
                    int index = clfsList.indexOf(v);
                    String infsnr = (String) fsnrList.get(index);
                    for (int o = k; o < cWords.size(); o++) {
                        if (cWords.get(o) instanceof Map || cWords.get(o) instanceof JSONObject) {// pdf
                            if (o == valIndex) {
                                continue;
                            }
                            Map cdnMap = (Map) cWords.get(o);
                            String cdn = (String) cdnMap.get("words");
                            if ("".equals(cdn)) {
                                continue;
                            }
//                            if(!page.equals(cdnMap.get("page")+"")){
//                                break;
//                            }
                            if (contains(cdn, jsks) && k != o) {// 出现检索开始标志一样的就停止了
                                if (clfsList.contains("8")) {
                                    boolean bb = false;
                                    String b = (String) fsnrList.get(clfsList.indexOf("8"));
                                    String[] bs = b.split("~");
                                    for (int ii = 0; ii < bs.length; ii++) {
                                        if (!"".equals(bs[ii]) && cdn.contains(bs[ii])) {
                                            bb = true;
                                            break;
                                        }
                                    }
                                    if (!bb) {
                                        break;
                                    }
                                } else {
                                    break;
                                }
                            }
                            List infsnrList = Arrays.asList(infsnr.split("~~"));
                            boolean flag = false;
                            for (int ii = 0; ii < infsnrList.size(); ii++) {
                                String ifnr = infsnrList.get(ii) + "";
                                List infsnrTwoList = Arrays.asList(ifnr.split("~"));
                                for (int ia = 0; ia < infsnrTwoList.size(); ia++) {
                                    if (contains(cdn, infsnrTwoList.get(ia) + "") && !c.contains(infsnrTwoList.get(ia) + "")) {
                                        c.addAll(infsnrTwoList);
                                        res += 1;
                                        flag = true;
                                        break;
                                    }
                                }
                                if (flag) {
                                    break;
                                }
                            }
                            has = res == infsnrList.size();
                            if (res == infsnrList.size()) {
                                break;
                            }
                        } else if (cWords.get(o) instanceof List || cWords.get(o) instanceof JSONArray) {// excel

                            boolean stop = false;
                            int s = ((List) cWords.get(o)).size();
                            for (int i = 0; i < s; i++) {// 后置字段判断
                                String cdn = ((List) cWords.get(o)).get(i) + "";
                                if (i == valIndex) {
                                    num = 1;
                                }
                                if (num == 0) {
                                    continue;
                                }
                                if ("".equals(cdn)) {
                                    continue;
                                }
                                if (contains(cdn, jsks) && k != o) {// 出现检索开始标志一样的就停止了
                                    if (clfsList.contains("8")) {
                                        boolean bb = false;
                                        String b = (String) fsnrList.get(clfsList.indexOf("8"));
                                        String[] bs = b.split("~");
                                        for (int ii = 0; ii < bs.length; ii++) {
                                            if (!"".equals(bs[ii]) && cdn.contains(bs[ii])) {
                                                bb = true;
                                                break;
                                            }
                                        }
                                        if (!bb) {
                                            stop = true;
                                            break;
                                        }
                                    } else {
                                        stop = true;
                                        break;
                                    }
                                }
                                List infsnrList = Arrays.asList(infsnr.split("~~"));
                                boolean flag = false;
                                for (int ii = 0; ii < infsnrList.size(); ii++) {
                                    String ifnr = infsnrList.get(ii) + "";
                                    List infsnrTwoList = Arrays.asList(ifnr.split("~"));
                                    for (int ia = 0; ia < infsnrTwoList.size(); ia++) {
                                        if (contains(cdn, infsnrTwoList.get(ia) + "") && !c.contains(infsnrTwoList.get(ia) + "")) {
                                            c.addAll(infsnrTwoList);
                                            res += 1;
                                            flag = true;
                                            break;
                                        }
                                    }
                                    if (flag) {
                                        break;
                                    }
                                }
                                has = res == infsnrList.size();
                                if (res == infsnrList.size()) {
                                    stop = true;
                                    break;
                                }
                            }
                            if (stop) {
                                break;
                            }
                        } else if (cWords.get(o) instanceof String) {// word
                            if (o == valIndex) {
                                continue;
                            }
                            String cdn = (String) cWords.get(o);
                            if ("".equals(cdn)) {
                                continue;
                            }
                            if (contains(cdn, jsks) && k != o) {// 出现检索开始标志一样的就停止了
                                if (clfsList.contains("8")) {
                                    boolean bb = false;
                                    String b = (String) fsnrList.get(clfsList.indexOf("8"));
                                    String[] bs = b.split("~");
                                    for (int ii = 0; ii < bs.length; ii++) {
                                        if (!"".equals(bs[ii]) && cdn.contains(bs[ii])) {
                                            bb = true;
                                            break;
                                        }
                                    }
                                    if (!bb) {
                                        break;
                                    }
                                } else {
                                    break;
                                }
                            }
                            List infsnrList = Arrays.asList(infsnr.split("~~"));
                            boolean flag = false;
                            for (int ii = 0; ii < infsnrList.size(); ii++) {
                                String ifnr = infsnrList.get(ii) + "";
                                List infsnrTwoList = Arrays.asList(ifnr.split("~"));
                                for (int ia = 0; ia < infsnrTwoList.size(); ia++) {
                                    if (contains(cdn, infsnrTwoList.get(ia) + "") && !c.contains(infsnrTwoList.get(ia) + "")) {
                                        c.addAll(infsnrTwoList);
                                        res += 1;
                                        flag = true;
                                        break;
                                    }
                                }
                                if (flag) {
                                    break;
                                }
                            }
                            has = res == infsnrList.size();
                            if (res == infsnrList.size()) {
                                break;
                            }
                        }
                        if (has) {
                            break;
                        }

                    }
                    if (v.equals("333")) {// 非后置字段 特殊处理 反转结果
                        has = !has;
                    }
                } else if (v.equals("8")) {// 不包含 特殊处理
                    hasTotal++;
                    String b = (String) fsnrList.get(clfsList.indexOf("8"));
                    String[] bs = b.split("~");
                    for (int ii = 0; ii < bs.length; ii++) {
                        if (!"".equals(bs[ii])) {
                            has = !val.contains(bs[ii]);
                            if (!has) {
                                break;
                            }
                        }
                    }

                }
                if (has) {
                    hasTrue++;
                }
            }

            return hasTrue == hasTotal;
        }
        return true;
    }

    public static boolean prefieldEnd(List cWords, List clfsList, List fsnrList, int k, String jsjs, int valIndex) {
        int hasTrue = 0;
        List c = new ArrayList();
        int hasTotal = 0;
        String val = "";
        String page = "";
        if (cWords.get(k) instanceof Map || cWords.get(k) instanceof JSONObject) {// pdf
            val = (String) ((Map) cWords.get(valIndex)).get("words");
            if (oConvertUtils.isNotEmpty(((Map) cWords.get(valIndex)).get("page"))) {
                page = ((Map) cWords.get(valIndex)).get("page") + "";
            }
        } else if (cWords.get(k) instanceof List || cWords.get(k) instanceof JSONArray) {// excel
            val = (String) ((List) cWords.get(k)).get(valIndex);
        } else if (cWords.get(k) instanceof String) {// word
            val = (String) cWords.get(valIndex);
        }
        if (clfsList.contains("22") || clfsList.contains("26")) {// 前置字段 特殊处理 非前置字段 特殊处理 后置字段 特殊处理 非后置字段 结束字段非后置字段 特殊处理
            for (int i1 = 0; i1 < clfsList.size(); i1++) {
                boolean has = false;
                int res = 0;
                String v = (String) clfsList.get(i1);
                int num = 0;
                c.clear();
                if (v.equals("111") || v.equals("26")) { // 前置字段 特殊处理 非前置字段 特殊处理
                    hasTotal++;
                    int index = clfsList.indexOf(v);
                    String infsnr = (String) fsnrList.get(index);
                    for (int o = k; o >= 0; o--) {
                        if (cWords.get(o) instanceof Map || cWords.get(o) instanceof JSONObject) {// pdf
                            if (o == valIndex) {
                                continue;
                            }
                            Map cdnMap = (Map) cWords.get(o);
                            String cdn = (String) cdnMap.get("words");
                            if ("".equals(cdn)) {
                                continue;
                            }
//                            if(!page.equals(cdnMap.get("page")+"")){
//                                break;
//                            }
                            if (contains(cdn, jsjs) && k != o) {// 出现检索开始标志一样的就停止了
                                if (clfsList.contains("888")) {
                                    boolean bb = false;
                                    String b = (String) fsnrList.get(clfsList.indexOf("8888"));
                                    String[] bs = b.split("~");
                                    for (int ii = 0; ii < bs.length; ii++) {
                                        if (!"".equals(bs[ii]) && cdn.contains(bs[ii])) {
                                            bb = true;
                                            break;
                                        }
                                    }
                                    if (!bb) {
                                        break;
                                    }
                                } else {
                                    break;
                                }
                            }
                            List infsnrList = Arrays.asList(infsnr.split("~~"));
                            boolean flag = false;
                            for (int ii = 0; ii < infsnrList.size(); ii++) {
                                String ifnr = infsnrList.get(ii) + "";
                                List infsnrTwoList = Arrays.asList(ifnr.split("~"));
                                for (int ia = 0; ia < infsnrTwoList.size(); ia++) {
                                    if (contains(cdn, infsnrTwoList.get(ia) + "") && !c.contains(infsnrTwoList.get(ia) + "")) {
                                        c.addAll(infsnrTwoList);
                                        res += 1;
                                        flag = true;
                                        break;
                                    }
                                }
                                if (flag) {
                                    break;
                                }
                            }
                            has = res == infsnrList.size();
                            if (res == infsnrList.size()) {
                                break;
                            }
                        } else if (cWords.get(o) instanceof List || cWords.get(o) instanceof JSONArray) {// excel
                            int s = ((List) cWords.get(o)).size();
                            boolean stop = false;
                            for (int i = s - 1; i >= 0; i--) {
                                String cdn = ((List) cWords.get(o)).get(i) + "";
                                if (i == valIndex) {
                                    num = 1;
                                }
                                if (num == 0) {
                                    continue;
                                }
                                if ("".equals(cdn)) {
                                    continue;
                                }
                                if (contains(cdn, jsjs) && k != o) {// 出现检索开始标志一样的就停止了
                                    if (clfsList.contains("888")) {
                                        if (!cdn.contains(fsnrList.get(clfsList.indexOf("888")) + "")) {
                                            stop = true;
                                            break;
                                        }
                                    } else {
                                        stop = true;
                                        break;
                                    }
                                }
                                List infsnrList = Arrays.asList(infsnr.split("~~"));
                                boolean flag = false;
                                for (int ii = 0; ii < infsnrList.size(); ii++) {
                                    String ifnr = infsnrList.get(ii) + "";
                                    List infsnrTwoList = Arrays.asList(ifnr.split("~"));
                                    for (int ia = 0; ia < infsnrTwoList.size(); ia++) {
                                        if (contains(cdn, infsnrTwoList.get(ia) + "") && !c.contains(infsnrTwoList.get(ia) + "")) {
                                            c.addAll(infsnrTwoList);
                                            res += 1;
                                            flag = true;
                                            break;
                                        }
                                    }
                                    if (flag) {
                                        break;
                                    }
                                }
                                has = res == infsnrList.size();
                                if (res == infsnrList.size()) {
                                    stop = true;
                                    break;
                                }

                            }
                            if (stop) {
                                break;
                            }
                        } else if (cWords.get(o) instanceof String) {// word
                            if (o == valIndex) {
                                continue;
                            }
                            String cdn = (String) cWords.get(o);
                            if ("".equals(cdn)) {
                                continue;
                            }
                            if (contains(cdn, jsjs) && k != o) {// 出现检索开始标志一样的就停止了
                                if (clfsList.contains("888")) {
                                    if (!cdn.contains(fsnrList.get(clfsList.indexOf("888")) + "")) {
                                        break;
                                    }
                                } else {
                                    break;
                                }
                            }
                            List infsnrList = Arrays.asList(infsnr.split("~~"));
                            boolean flag = false;
                            for (int ii = 0; ii < infsnrList.size(); ii++) {
                                String ifnr = infsnrList.get(ii) + "";
                                List infsnrTwoList = Arrays.asList(ifnr.split("~"));
                                for (int ia = 0; ia < infsnrTwoList.size(); ia++) {
                                    if (contains(cdn, infsnrTwoList.get(ia) + "") && !c.contains(infsnrTwoList.get(ia) + "")) {
                                        c.addAll(infsnrTwoList);
                                        res += 1;
                                        flag = true;
                                        break;
                                    }
                                }
                                if (flag) {
                                    break;
                                }
                            }
                            has = res == infsnrList.size();
                            if (res == infsnrList.size()) {
                                break;
                            }
                        }
                        if (has) {
                            break;
                        }
                    }
                    if (v.equals("26")) {// 非前置字段 特殊处理 反转结果
                        has = !has;
                    }
                } else if (v.equals("116") || v.equals("117") || v.equals("22")) {// 后置字段 非后置字段特殊处理
                    hasTotal++;
                    int index = clfsList.indexOf(v);
                    String infsnr = (String) fsnrList.get(index);
                    for (int o = k; o < cWords.size(); o++) {
                        if (cWords.get(o) instanceof Map || cWords.get(o) instanceof JSONObject) {// pdf
                            if (o == valIndex) {
                                continue;
                            }
                            Map cdnMap = (Map) cWords.get(o);
                            String cdn = (String) cdnMap.get("words");
                            if ("".equals(cdn)) {
                                continue;
                            }
//                            if(!page.equals(cdnMap.get("page")+"")){
//                                break;
//                            }
                            if (contains(cdn, jsjs) && k != o) {// 出现检索开始标志一样的就停止了
                                if (clfsList.contains("888")) {
                                    if (!cdn.contains(fsnrList.get(clfsList.indexOf("888")) + "")) {
                                        break;
                                    }
                                } else {
                                    break;
                                }
                            }
                            List infsnrList = Arrays.asList(infsnr.split("~~"));
                            boolean flag = false;
                            for (int ii = 0; ii < infsnrList.size(); ii++) {
                                String ifnr = infsnrList.get(ii) + "";
                                List infsnrTwoList = Arrays.asList(ifnr.split("~"));
                                for (int ia = 0; ia < infsnrTwoList.size(); ia++) {
                                    if (contains(cdn, infsnrTwoList.get(ia) + "") && !c.contains(infsnrTwoList.get(ia) + "")) {
                                        c.addAll(infsnrTwoList);
                                        res += 1;
                                        flag = true;
                                        break;
                                    }
                                }
                                if (flag) {
                                    break;
                                }
                            }
                            has = res == infsnrList.size();
                            if (res == infsnrList.size()) {
                                break;
                            }
                        } else if (cWords.get(o) instanceof List || cWords.get(o) instanceof JSONArray) {// excel

                            boolean stop = false;
                            int s = ((List) cWords.get(o)).size();
                            for (int i = 0; i < s; i++) {// 后置字段判断
                                String cdn = ((List) cWords.get(o)).get(i) + "";
                                if (i == valIndex) {
                                    num = 1;
                                }
                                if (num == 0) {
                                    continue;
                                }
                                if ("".equals(cdn)) {
                                    continue;
                                }
                                if (contains(cdn, jsjs) && k != o) {// 出现检索开始标志一样的就停止了
                                    if (clfsList.contains("888")) {
                                        if (!cdn.contains(fsnrList.get(clfsList.indexOf("888")) + "")) {
                                            stop = true;
                                            break;
                                        }
                                    } else {
                                        stop = true;
                                        break;
                                    }
                                }
                                List infsnrList = Arrays.asList(infsnr.split("~~"));
                                boolean flag = false;
                                for (int ii = 0; ii < infsnrList.size(); ii++) {
                                    String ifnr = infsnrList.get(ii) + "";
                                    List infsnrTwoList = Arrays.asList(ifnr.split("~"));
                                    for (int ia = 0; ia < infsnrTwoList.size(); ia++) {
                                        if (contains(cdn, infsnrTwoList.get(ia) + "") && !c.contains(infsnrTwoList.get(ia) + "")) {
                                            c.addAll(infsnrTwoList);
                                            res += 1;
                                            flag = true;
                                            break;
                                        }
                                    }
                                    if (flag) {
                                        break;
                                    }
                                }
                                has = res == infsnrList.size();
                                if (res == infsnrList.size()) {
                                    stop = true;
                                    break;
                                }
                            }
                            if (stop) {
                                break;
                            }
                        } else if (cWords.get(o) instanceof String) {// word
                            if (o == valIndex) {
                                continue;
                            }
                            String cdn = (String) cWords.get(o);
                            if ("".equals(cdn)) {
                                continue;
                            }
                            if (contains(cdn, jsjs) && k != o) {// 出现检索开始标志一样的就停止了
                                if (clfsList.contains("888")) {
                                    if (!cdn.contains(fsnrList.get(clfsList.indexOf("888")) + "")) {
                                        break;
                                    }
                                } else {
                                    break;
                                }
                            }
                            List infsnrList = Arrays.asList(infsnr.split("~~"));
                            boolean flag = false;
                            for (int ii = 0; ii < infsnrList.size(); ii++) {
                                String ifnr = infsnrList.get(ii) + "";
                                List infsnrTwoList = Arrays.asList(ifnr.split("~"));
                                for (int ia = 0; ia < infsnrTwoList.size(); ia++) {
                                    if (contains(cdn, infsnrTwoList.get(ia) + "") && !c.contains(infsnrTwoList.get(ia) + "")) {
                                        c.addAll(infsnrTwoList);
                                        res += 1;
                                        flag = true;
                                        break;
                                    }
                                }
                                if (flag) {
                                    break;
                                }
                            }
                            has = res == infsnrList.size();
                            if (res == infsnrList.size()) {
                                break;
                            }
                        }
                        if (has) {
                            break;
                        }

                    }
                    if (v.equals("22")) {// 非后置字段 特殊处理 反转结果
                        has = !has;
                    }
                } else if (v.equals("888")) {// 不包含 特殊处理
                    hasTotal++;
                    has = !val.contains(fsnrList.get(clfsList.indexOf("888")) + "");
                }
                if (has) {
                    hasTrue++;
                }
            }

            return hasTrue == hasTotal;
        }
        return true;
    }

    public static String getTransResult(String query, String from, String to) {
        Map<String, String> params = buildParams(query, from, to);
        String result = HttpGet.get(TRANS_API_HOST, params);
        Map res = JSONObject.parseObject(result);
        if (res.get("error_msg") != null) {
            return "";
        } else {
            return (String) ((Map) ((List) res.get("trans_result")).get(0)).get("dst");
        }
    }

    private static Map<String, String> buildParams(String query, String from, String to) {
        Map<String, String> params = new HashMap<String, String>();
        params.put("q", query);
        params.put("from", from);
        params.put("to", to);

        params.put("appid", appid);

        // 随机数
        String salt = String.valueOf(System.currentTimeMillis());
        params.put("salt", salt);

        // 签名
        String src = appid + query + salt + appkey; // 加密前的原文
        params.put("sign", MD5.md5(src));
        return params;
    }

    static Map specialSymbols = new HashMap() {{
        put("+", "\\+");
        put(".", "\\.");
        put("*", "\\*");
        put("|", "\\|");
        put("$", "\\$");
        put("\\", "\\\\");
        put(")", "\\)");
        put("(", "\\(");
        put("）", "\\）");
        put("（", "\\（");
    }};
    static Map enTOzn = new HashMap() {{

    }};
    static Map znTOen = new HashMap() {{

    }};

    public static boolean isValidRegex(String input) {
        if (input == null || input.isEmpty()) {
            return false;
        }

        // 正则表达式的主要元字符
        String regexMetaChars = ".*+?^$|[](){}\\";

        // 检查是否包含元字符
        for (char c : input.toCharArray()) {
            if (regexMetaChars.indexOf(c) != -1) {
                return true;
            }
        }

        // 检查是否包含常见的字符类或转义序列
        String[] regexPatterns = {
                "\\d", "\\w", "\\s", "\\D", "\\W", "\\S",
                "\\b", "\\B", "\\A", "\\Z", "\\z", "\\G"
        };

        for (String pattern : regexPatterns) {
            if (input.contains(pattern)) {
                return true;
            }
        }

        return false;
    }

    public static String handleData(List clfsList, List fsnrList, String v, boolean trim) {
        if (oConvertUtils.isNotEmpty(v)) {
            v = v.trim();
        }
        if ("".equals(v)) {
            return v;
        }
        try {
            v = v.replaceAll("\\xa0", " "); // 替换空格
            for (int l = 0; l < clfsList.size(); l++) {
                if ("24".equals(clfsList.get(l))) {// 值不包含
                    String gz = (String) fsnrList.get(l);
                    List gzList = Arrays.asList(gz.split("~"));
                    List<String> vs = Arrays.asList(v.split("\n"));
                    List ns = new ArrayList();
                    for (int j = 0; j < vs.size(); j++) {
                        boolean bh = false;
                        for (int i = 0; i < gzList.size(); i++) {
                            gz = (String) gzList.get(i);
                            if ("".equals(gz)) {
                                continue;
                            }

                            if (isValidRegex(gz)) {
                                String zv = common.zhengze(vs.get(j), gz);
                                if (oConvertUtils.isNotEmpty(zv)) {
                                    bh = true;
                                    break;
                                }
                            } else {
                                if (contains(vs.get(j),gz) && !"".equals(gz)) {
                                    bh = true;
                                    break;
                                }
                            }
                        }
                        if (!bh) {
                            ns.add(vs.get(j));
                        }
                    }
                    v = String.join("\n", ns);
                } else if ("25".equals(clfsList.get(l))) {// 值包含
                    String gz = (String) fsnrList.get(l);
                    List gzList = Arrays.asList(gz.split("~"));
                    List<String> vs = Arrays.asList(v.split("\n"));
                    List ns = new ArrayList();
                    for (int j = 0; j < vs.size(); j++) {
                        boolean bh = false;
                        for (int i = 0; i < gzList.size(); i++) {
                            gz = (String) gzList.get(i);
                            if ("".equals(gz)) {
                                continue;
                            }
                            if (isValidRegex(gz)) {
                                String zv = common.zhengze(vs.get(j), gz);
                                if (oConvertUtils.isNotEmpty(zv)) {
                                    bh = true;
                                    break;
                                }
                            } else {
                                if (contains(vs.get(j),gz) && !"".equals(gz)) {
                                    bh = true;
                                    break;
                                }
                            }

                        }
                        if (bh) {
                            ns.add(vs.get(j));
                        }
                    }
                    v = String.join("\n", ns);
                } else if ("2".equals(clfsList.get(l))) {// 截取
                    String gz = (String) fsnrList.get(l);
                    List cgzList = Arrays.asList(gz.split("~~"));
                    for (int i = 0; i < cgzList.size(); i++) {
                        gz = (String) cgzList.get(i) + ",0";
                        List gzList = Arrays.asList(gz.split(","));
                        v = v.substring(Integer.valueOf(gzList.get(0) + ""), v.length() + Integer.valueOf(gzList.get(1) + ""));
                    }

                } else if ("4".equals(clfsList.get(l))) {// 分隔
                    String gz = (String) fsnrList.get(l);
                    List cgzList = Arrays.asList(gz.split("~~"));
                    for (int i = 0; i < cgzList.size(); i++) {
                        gz = (String) cgzList.get(i);
                        List gzList = Arrays.asList(gz.split("~"));
                        String gzc = charMap.get(gzList.get(0)) + "";
                        String f = (!"null".equals(gzc)) ? gzc : (gzList.get(0) + "");
                        if (specialSymbols.get(f) != null) {
                            f = (String) specialSymbols.get(f);
                        }
                        try {
                            List gzcList = Arrays.asList(v.split(f));
                            String vi = gzList.get(1) + "";
                            if (vi.contains("-")) {
                                Integer CC = gzList.size() + Integer.valueOf(vi);
                                String df = (String) gzcList.get(CC);
                                v = (String) gzcList.get(gzcList.size() + Integer.valueOf(vi));
                            } else {
                                if (Integer.valueOf(vi) >= gzcList.size()) {// 超出范围默认取最后一位
                                    v = (String) gzcList.get(gzcList.size() - 1);
                                } else {
                                    v = (String) gzcList.get(Integer.valueOf(vi));
                                }
                            }
                        } catch (Exception e) {
                            System.out.println("=======================");
                            System.out.println(e.getMessage());
                        }

                    }
                } else if ("7".equals(clfsList.get(l))) {// 正则
                    String gz = (String) fsnrList.get(l);
                    List gzList = Arrays.asList(gz.split("~~"));
                    for (int i = 0; i < gzList.size(); i++) {
                        gz = (String) gzList.get(i);
                        v = common.zhengze(v, gz);
                    }
                } else if ("5".equals(clfsList.get(l))) {// 默认
                    v = String.join(",", fsnrList);
                } else if ("1".equals(clfsList.get(l))) {// 无处理
                    v = v;
                } else if ("10".equals(clfsList.get(l))) {// 翻中文
                    String res = getTransResult(v, "auto", "zh");
                    v = res.equals("") ? v : res;
                } else if ("18".equals(clfsList.get(l))) {// 翻英文
                    String res = getTransResult(v, "auto", "en");
                    v = res.equals("") ? v : res;
                } else if ("3".equals(clfsList.get(l))) {// 替换
                    String gz = (String) fsnrList.get(l);
                    List gzList = Arrays.asList(gz.split("~~"));
                    // 先查询是否存在字典
                    for (int i = 0; i < gzList.size(); i++) {
                        gz = (String) gzList.get(i);
                        String gzc = charMap.get(gz) + "";
                        gz = (!"null".equals(gzc)) ? gzc : (gzList.get(i) + "");
                        if (specialSymbols.get(gz) != null) {
                            gz = (String) specialSymbols.get(gz);
                        }
                        List<DictModel> dicts = agentClassification.queryDictItemsByCode(gz);
                        if (dicts != null && dicts.size() != 0) {
                            Map dictMap = new HashMap();
                            String vCopy = v;
                            for (int p = 0; p < dicts.size(); p++) {
                                String _text = dicts.get(p).getText();
                                String _value = dicts.get(p).getValue();
                                List<String> _textList = Arrays.asList(_text.split("/"));
                                // 直接按照字符串长度倒序排序
                                Collections.sort(_textList, Comparator.comparingInt(String::length).reversed());
                                for (String _t : _textList) {
                                    dictMap.put(_t, _value);
                                    if (v.contains(_t)) {
                                        if (specialSymbols.get(_t) != null) {
                                            _t = (String) specialSymbols.get(_t);
                                        }
                                        if (!vCopy.contains(_value)){
                                            vCopy = vCopy.replaceAll(_t, _value);
                                        }
                                    }
                                }
                            }
                            if (dictMap.get(v) != null) {
                                if (specialSymbols.get(v) != null) {
                                    v = (String) specialSymbols.get(v);
                                }
                                v = v.replaceAll(v, dictMap.get(v) + "");
                            } else {
                                v = vCopy;
                            }

                        }
                        if (specialSymbols.get(gz) != null) {
                            gz = (String) specialSymbols.get(gz);
                        }
                        v = v.replaceAll(gz, "").trim();
                    }
                }
                if (trim) {
                    v = v.trim();
                }
            }
        } catch (Exception e) {
            v = "";
            System.out.println("=======================");
            System.out.println(e.getMessage());
        }
        if (common.isNumeric(v)) {
            v = common.formatNumber(v);
        } else {
            v = v.replace("_x000D_\n", "\n").replace("_x000D_", "\n");
        }
        return v;
    }

    @Override
    @Transactional
    public int commonRpaSave(JSONObject object) throws IOException {
        String type = object.get("type") + "";
        String command_center_no = object.get("command_center_no") + "";
        String batch_no = object.get("batch_no") + "";
        String identity = object.get("identity") + "";
        String main_no = object.get("main_no") + "";
        Date current_datetime = new Date();
        String content = "";
        String res = "";
        String machine_code = object.get("machine_code") + "";
        String id = object.get("id") + "";
        boolean end = false;
        ServiceImpl implCommand = (ServiceImpl) SpringContextUtils.getBean("commandCenterServiceImpl");
        if ("1".equals(type)) { // 寻找代理
            String imex_type = object.get("imex_type") + "";
            List data = (List) object.get("list");
            List like = (List) object.get("like");
            List newList = (List) object.get("newList");
            for (int index_data = 0; index_data < data.size(); index_data++) {
                Map val_data = (Map) data.get(index_data);
                Map company = (Map) val_data.get("company");
                String companyId = null;
                List cc = (List) val_data.get("cc");
                List<Map> emails = (List<Map>) val_data.get("emails");
                QueryWrapper<AgentClassification> queryWrapper = new QueryWrapper<AgentClassification>();
                queryWrapper.last(String.format("where country='%s' and (locate(agent_company_name,'%s')=1 or locate('%s',agent_company_name)=1) and deleted='%s' and advantage='%s'", company.get("country") + "", replaceTLD(company.get("agent_company_name") + ""), replaceTLD(company.get("agent_company_name") + ""), "0", String.join(",", newList)));
                // 获取 Service
                ServiceImpl impl = (ServiceImpl) SpringContextUtils.getBean("agentClassificationServiceImpl");
                AgentClassification company_data = (AgentClassification) impl.getOne(queryWrapper);
                if (company_data == null) {
                    AgentClassification agent = new AgentClassification();
                    agent.setAgentCompanyName(company.get("agent_company_name") + "");
                    agent.setCreateTime(current_datetime);
                    agent.setUpdateTime(current_datetime);
                    agent.setDeleted("0");
                    agent.setCountry(company.get("country") + "");
                    agent.setAddress(company.get("address") + "");
                    agent.setRegisterTime(company.get("register_time") + "");
                    agent.setScale(company.get("scale") + "");
                    agent.setOfficialWebsite(company.get("official_website") + "");
                    agent.setCommandCenterNo(command_center_no);
                    agent.setBatchNo(batch_no);
                    agent.setAdvantage(String.join(",", newList));
                    impl.save(agent);
                    companyId = agent.getId();
                } else {
                    companyId = company_data.getId();
                    company_data.setAgentCompanyName(company.get("agent_company_name") + "");
                    company_data.setCountry(company.get("country") + "");
                    company_data.setAddress(company.get("address") + "");
                    company_data.setRegisterTime(company.get("register_time") + "");
                    company_data.setScale(company.get("scale") + "");
                    company_data.setOfficialWebsite(company.get("official_website") + "");
                    impl.updateById(company_data);
                }
                if (emails.size() != 0) {
                    QueryWrapper<AgentContact> queryWrapperConcat = new QueryWrapper<AgentContact>();
                    queryWrapperConcat.eq("type", "0");
                    queryWrapperConcat.eq("deleted", "0");
                    queryWrapperConcat.eq("agent_classification_id", companyId);
                    // 获取 Service
                    ServiceImpl implConcat = (ServiceImpl) SpringContextUtils.getBean("agentContactServiceImpl");
                    List<AgentContact> hasData = (List<AgentContact>) implConcat.list(queryWrapperConcat);
                    Map hasDataMap = new HashMap();
                    if (hasData != null) {
                        for (AgentContact d : hasData) {
                            hasDataMap.put(d.getEmail(), d.getId());
                        }
                    }
                    Map mainEmail = new HashMap();
                    for (Map m : emails) {
                        if ("1".equals(m.get("main"))) {
                            mainEmail = m;
                        }
                        if (oConvertUtils.isNotEmpty(hasDataMap.get(m.get("email")))) {
                            AgentContact c = new AgentContact();
                            c.setId(hasDataMap.get(m.get("email")) + "");
                            c.setName(m.get("name") + "");
                            c.setPhone(m.get("phone") + "");
                            c.setPosition(m.get("position") + "");
                            implConcat.updateById(c);
                            hasDataMap.remove(m.get("email") + "");
                        } else {
                            AgentContact c = new AgentContact();
                            c.setName(m.get("name") + "");
                            c.setPhone(m.get("phone") + "");
                            c.setMain(m.get("main") + "");
                            c.setAgentClassificationId(companyId);
                            c.setEmail(m.get("email") + "");
                            c.setCreateTime(current_datetime);
                            c.setUpdateTime(current_datetime);
                            c.setPosition(m.get("position") + "");
                            c.setDeleted("0");
                            c.setPosition(m.get("position") + "");
                            c.setCommandCenterNo(command_center_no);
                            c.setBatchNo(batch_no);
                            c.setAgentCompanyName(company.get("agent_company_name") + "");
                            implConcat.save(c);
                        }
                    }

                    List deleteIds = new ArrayList();
                    for (Object k : hasDataMap.values()) {
                        deleteIds.add(k + "");
                    }
                    // # 删除旧邮件
                    if (deleteIds.size() != 0) {
                        implConcat.removeByIds(deleteIds);
                    }
                    // # 新增待发送邮件
                    // 获取 Service
                    ServiceImpl implManage = (ServiceImpl) SpringContextUtils.getBean("agentEmailManageServiceImpl");
                    AgentEmailManage manage = new AgentEmailManage();
                    manage.setAgentCompanyName(company.get("agent_company_name") + "");
                    manage.setCreateTime(current_datetime);
                    manage.setUpdateTime(current_datetime);
                    manage.setDeleted("0");
                    manage.setAgentClassificationId(companyId);
                    manage.setAddressee(mainEmail.get("email") + "");
                    manage.setCc(String.join(",", cc));
                    manage.setStatus("0");
                    manage.setCommandCenterNo(command_center_no);
                    manage.setBatchNo(batch_no);
                    manage.setIdentity(identity);
                    manage.setDearName(mainEmail.get("name") + "");
                    implManage.save(manage);
                }
            }

            if (like.size() != 0) {
                String sql = "select agent_company_name,agent_classification_id,ifnull( group_concat( IF ( main = '1' AND type = '0', email, NULL ) SEPARATOR ',' ), '' ) email0,ifnull( group_concat( IF ( main = '0' AND type = '0', email, NULL ) SEPARATOR ',' ), '' ) cc0,ifnull( group_concat(IF( main = '1' AND type = '1', email, NULL )  SEPARATOR ',' ), '' )email1,ifnull( group_concat( IF ( main = '0' AND type = '1', email, NULL ) SEPARATOR ',' ), '' ) cc1,ifnull( group_concat(IF ( main = '1' AND type = '2', email, NULL )  SEPARATOR ',' ), '' )email2,ifnull( group_concat( IF ( main = '0' AND type = '2', email, NULL ) SEPARATOR ',' ), '' ) cc2,ifnull( group_concat( IF ( main = '1' AND type = '0', name, NULL ) SEPARATOR ',' ), '' ) name0,ifnull( group_concat( IF ( main = '1' AND type = '1', name, NULL ) SEPARATOR ',' ), '' ) name1,ifnull( group_concat( IF ( main = '1' AND type = '2', name, NULL ) SEPARATOR ',' ), '' ) name2 from agent_contact";
                sql += " where deleted='0' and agent_classification_id in ('" + String.join("','", like) + "') group by agent_classification_id,agent_company_name";
                // 获取 Service
                ServiceImpl impl = (ServiceImpl) SpringContextUtils.getBean("agentContactServiceImpl");
                List<Map> like_data = rpaMapper.commonList(sql);
                for (Map p : like_data) {
                    String email0 = (String) p.get("email0");
                    String cc0 = (String) p.get("cc0");
                    String name0 = (String) p.get("name0");
                    String email1 = (String) p.get("email1");
                    String cc1 = (String) p.get("cc1");
                    String name1 = (String) p.get("name1");
                    String email2 = (String) p.get("email2");
                    String cc2 = (String) p.get("cc2");
                    String name2 = (String) p.get("name2");
                    if ("1".equals(imex_type) && oConvertUtils.isNotEmpty(email1)) {// 进口
                        email0 = email1;
                        cc0 = cc1;
                        name0 = name1;
                    } else if ("2".equals(imex_type) && oConvertUtils.isNotEmpty(email2)) { // 出口
                        email0 = email2;
                        cc0 = cc2;
                        name0 = name2;
                    }
                    // 如果主要邮箱不是空的
                    if (oConvertUtils.isNotEmpty(email0)) {
                        email0 = email0.split(",")[0];
                        name0 = name0.split(",")[0];
                    }
                    // # 新增待发送邮件
                    // 获取 Service
                    ServiceImpl implManage = (ServiceImpl) SpringContextUtils.getBean("agentEmailManageServiceImpl");
                    AgentEmailManage manage = new AgentEmailManage();
                    manage.setAgentCompanyName(p.get("agent_company_name") + "");
                    manage.setCreateTime(current_datetime);
                    manage.setUpdateTime(current_datetime);
                    manage.setDeleted("0");
                    manage.setAgentClassificationId(p.get("agent_classification_id") + "");
                    manage.setAddressee(email0);
                    manage.setCc(cc0);
                    manage.setStatus("0");
                    manage.setCommandCenterNo(command_center_no);
                    manage.setBatchNo(batch_no);
                    manage.setIdentity(identity);
                    manage.setDearName(name0);
                    implManage.save(manage);
                }
            }

            content = "身份信息：" + identity + " 寻找代理！";
            res = "成功，总共获取了" + String.valueOf(data.size()) + "条新数据，默认使用" + String.valueOf(like.size()) + "条老数据";
            end = true;
        } else if ("3".equals(type) || "4".equals(type) || "5".equals(type) || "26".equals(type)) { // 海外寻找整箱，拼箱船期 空运 快递
            String actual_departure_time = object.get("actual_departure_time") + "";
            String actual_arrival_time = object.get("actual_arrival_time") + "";
            content = "身份信息：" + identity + " 船期跟踪！";
            if ("5".equals(type)) {
                content = "身份信息：" + identity + " 空运跟踪！";
            } else if ("26".equals(type)) {
                content = "身份信息：" + identity + " 快递跟踪！";
            }
            res = object.get("res") + "";
            // 新增执行记录
            ServiceImpl implShipping = (ServiceImpl) SpringContextUtils.getBean("shippingServiceImpl");
            QueryWrapper<Shipping> queryWrapper = new QueryWrapper<Shipping>();
            queryWrapper.eq("deleted", "0");
            queryWrapper.eq("no", identity);
            Shipping record = (Shipping) implShipping.getOne(queryWrapper);
            if (oConvertUtils.isNotEmpty(record)) {
                if (oConvertUtils.isNotEmpty(actual_departure_time)) {
                    record.setActualDepartureTime(actual_departure_time);
                }
                if (oConvertUtils.isNotEmpty(actual_arrival_time)) {
                    record.setActualArrivalTime(actual_arrival_time);
                }
                record.setCommandCenterNo(command_center_no);
                record.setBatchNo(batch_no);
                implShipping.updateById(record);
            } else {
                Shipping shipping = new Shipping();
                shipping.setCreateTime(current_datetime);
                shipping.setUpdateTime(current_datetime);
                shipping.setDeleted("0");
                shipping.setNo(identity);
                shipping.setType(type);
                shipping.setActualDepartureTime(actual_departure_time);
                shipping.setActualArrivalTime(actual_arrival_time);
                shipping.setCommandCenterNo(command_center_no);
                shipping.setBatchNo(batch_no);
                implShipping.save(shipping);
            }
            String report_status = object.get("report_status") + "";
            if (oConvertUtils.isNotEmpty(actual_arrival_time) || "3".equals(String.valueOf(report_status))) {
                end = true;
            }

            boolean flag = true;
            CommandCenter c = (CommandCenter) implCommand.getById(id);
            String contentMap = c.getContent();
            JSONObject con = JSON.parseObject(contentMap);
            // content存的时间
            String estimate_departure_time = con.getString("estimate_departure_time") + "";
            String estimate_arrival_time = con.getString("estimate_arrival_time") + "";
            Date date = new Date();

            SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd");
            if (identity.startsWith("I")) {
                try {
                    if ("1".equals(report_status)) {
                        Date parse = dateFormat.parse(estimate_departure_time);
                        // 尝试解析为完整时间格式
                        if (parse.after(date)) {
                            flag = false;
                        }
                    } else if ("2".equals(report_status)) {
                        Date parse = dateFormat.parse(estimate_arrival_time);
                        // 尝试解析为完整时间格式
                        if (parse.after(date)) {
                            flag = false;
                        }
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
            String url = ip + "ICommonApi.do?updateshippingdate";
            JSONObject json = new JSONObject();
            json.put("actual_departure_time", "");
            json.put("actual_arrival_time", "");
            if (actual_departure_time.length() > 9) {
                json.put("actual_departure_time", actual_departure_time.substring(0, 10));
            }
            if (actual_arrival_time.length() > 9) {
                json.put("actual_arrival_time", actual_arrival_time.substring(0, 10));
            }
            json.put("status", report_status);
            json.put("main_no", main_no);
            json.put("type", type);
            json.put("identity", identity);
            if (flag) {
                common.doPost(url, json.toJSONString(), null);
            }
        } else if ("23".equals(type)) { // 进口-报关
            content = object.get("content") + "";
            res = object.get("res") + "";
            end = (boolean) object.get("end");
            String result = object.get("result") + "";
            String imgStr = object.get("imgStr") + "";
            ServiceImpl recordImpl = (ServiceImpl) SpringContextUtils.getBean("importRecordServiceImpl");
            QueryWrapper<ImportRecord> queryWrapper = new QueryWrapper<ImportRecord>();
            queryWrapper.eq("deleted", "0");
            queryWrapper.eq("identity", identity);
            queryWrapper.eq("type", type);
            List<ImportRecord> records = recordImpl.list(queryWrapper);
            // 使用 Stream 查找匹配的记录
            JSONObject r1 = JSONObject.parseObject(result);
            Optional<ImportRecord> existingRecord = records.stream()
                    .filter(re -> {
                        JSONObject r = JSONObject.parseObject(re.getContent());
                        return (r.get("报关单号") + "").equals(r1.get("报关单号"));
                    })
                    .findFirst();

            ImportRecord record;

            if (existingRecord.isPresent()) {
                // 更新现有记录
                record = existingRecord.get();
                record.setCommandCenterNo(command_center_no);
                record.setBatchNo(batch_no);
                record.setContent(result);
                recordImpl.updateById(record);
            } else {
                // 创建新记录
                record = new ImportRecord();
                record.setDeleted("0");
                record.setIdentity(identity);
                record.setContent(result);
                record.setCommandCenterNo(command_center_no);
                record.setBatchNo(batch_no);
                record.setType(type);
                recordImpl.save(record);
            }
            String url = ip + "ICommonApi.do?getImportBusiness";
            JSONObject json = new JSONObject();
            json.put("content", result);
            json.put("identity", identity);
            json.put("type", type);
            json.put("process", object.get("process") + "");
            json.put("main_no", main_no);
            json.put("img", imgStr);
            String postResult = common.doPost(url, json.toJSONString(), null);
            imgStr = null;
        } else if ("22".equals(type) || "24".equals(type)) { // 进口寻找船期 空运
            String actual_arrival_time = object.get("actual_arrival_time") + "";
            String actual_departure_time = object.get("actual_departure_time") + "";
            content = "身份信息：" + identity + " 船期跟踪！";
            if ("24".equals(type)) {
                content = "身份信息：" + identity + " 空运跟踪！";
            }
            res = object.get("res") + "";
            // 新增执行记录
            ServiceImpl recordImpl = (ServiceImpl) SpringContextUtils.getBean("importRecordServiceImpl");
            QueryWrapper<ImportRecord> queryWrapper = new QueryWrapper<ImportRecord>();
            queryWrapper.eq("deleted", "0");
            queryWrapper.eq("type", type);

            queryWrapper.eq("identity", identity);
            ImportRecord record = (ImportRecord) recordImpl.getOne(queryWrapper);
            if (oConvertUtils.isNotEmpty(record)) {
                record.setContent(res);
                record.setCommandCenterNo(command_center_no);
                record.setBatchNo(batch_no);
                recordImpl.updateById(record);
            } else {
                ImportRecord importData = new ImportRecord();
                importData.setContent(res);
                importData.setCreateTime(current_datetime);
                importData.setUpdateTime(current_datetime);
                importData.setDeleted("0");
                importData.setIdentity(identity);
                importData.setType(type);
                importData.setCommandCenterNo(command_center_no);
                importData.setBatchNo(batch_no);
                recordImpl.save(importData);
            }
            Object report_status = object.get("report_status");
            ArrayList<String> containerNo = (ArrayList<String>) object.get("container_no");
            ArrayList<String> mianxiangri = (ArrayList<String>) object.get("mianxiangri");
            String[] array = new String[containerNo.size()];
            String[] array1 = new String[mianxiangri.size()];
            containerNo.toArray(array);
            mianxiangri.toArray(array1);
            if (oConvertUtils.isNotEmpty(actual_arrival_time) || "3".equals(String.valueOf(report_status))) {
                end = true;
            }
            String url = ip + "ICommonApi.do?getImportBusiness";
            JSONObject json = new JSONObject();
            json.put("actual_arrival_time", actual_arrival_time);
            if (actual_arrival_time.length() > 9) {
                json.put("actual_arrival_time", actual_arrival_time.substring(0, 10));
            }
            json.put("actual_departure_time", actual_departure_time);
            if (actual_departure_time.length() > 9) {
                json.put("actual_departure_time", actual_departure_time.substring(0, 10));
            }
            json.put("status", report_status);
            json.put("identity", identity);
            json.put("type", type);
            json.put("main_no", main_no);
            json.put("containerNo", array);
            json.put("mianxiangri", array1);
            common.doPost(url, json.toJSONString(), null);
        } else if ("6".equals(type) || "7".equals(type) || "8".equals(type) || "9".equals(type) || "10".equals(type) || "11".equals(type) || "12".equals(type) || "13".equals(type)) { // 单证
            content = object.get("content") + "";
            res = object.get("res") + "";
            end = (boolean) object.get("end");
            String result = object.get("result") + "";
            Map dataMap = new HashMap();
            if (object.get("dataMap") != null) {
                dataMap = (Map) object.get("dataMap");
            }
            String bianhao = object.get("bianhao") + "";
            String process = object.get("process") + "";
            String business_unit = object.get("business_unit") + "";
            ServiceImpl impl = (ServiceImpl) SpringContextUtils.getBean("documentRecordServiceImpl");
            QueryWrapper<DocumentRecord> queryWrapper = new QueryWrapper<DocumentRecord>();
            queryWrapper.eq("deleted", "0");
            queryWrapper.eq("identity", identity);
            queryWrapper.eq("business_unit", business_unit);
            queryWrapper.eq("type", type);
            DocumentRecord record = (DocumentRecord) impl.getOne(queryWrapper);
            if (record != null) {
                record.setCommandCenterNo(command_center_no);
                record.setBatchNo(batch_no);
                record.setContent(result);
                impl.updateById(record);
            } else {
                record = new DocumentRecord();
                record.setCreateTime(current_datetime);
                record.setUpdateTime(current_datetime);
                record.setDeleted("0");
                record.setMainNo(main_no);
                record.setIdentity(identity);
                record.setContent(result);
                record.setCommandCenterNo(command_center_no);
                record.setBatchNo(batch_no);
                record.setBusinessUnit(business_unit);
                record.setType(type);
                impl.save(record);
            }
            String url = ip + "ICommonApi.do?getCertificate";
            JSONObject json = new JSONObject();
            json.put("content", result);
            json.put("identity", identity);
            json.put("bianhao", bianhao);
            json.put("dataMap", dataMap);
            json.put("type", type);
            json.put("process", process);
            common.doPost(url, json.toJSONString(), null);
        } else if ("14".equals(type)) { // 推广代理
            List data = (List) object.get("list");
            String email_template_id = object.get("email_template_id") + "";
            for (int index_data = 0; index_data < data.size(); index_data++) {
                Map val_data = (Map) data.get(index_data);
                Map company = (Map) val_data.get("company");
                String companyId = null;
                List cc = (List) val_data.get("cc");
                List<Map> emails = (List<Map>) val_data.get("emails");
                QueryWrapper<PromotionAgent> queryWrapper = new QueryWrapper<PromotionAgent>();
                queryWrapper.last(String.format("where country='%s' and (locate(agent_company_name,'%s')=1 or locate('%s',agent_company_name)=1) and deleted='%s' ", company.get("country") + "", replaceTLD(company.get("agent_company_name") + ""), replaceTLD(company.get("agent_company_name") + ""), "0"));
                // 获取 Service
                ServiceImpl impl = (ServiceImpl) SpringContextUtils.getBean("promotionAgentServiceImpl");
                PromotionAgent company_data = (PromotionAgent) impl.getOne(queryWrapper);
                if (company_data == null) {
                    PromotionAgent agent = new PromotionAgent();
                    agent.setAgentCompanyName(company.get("agent_company_name") + "");
                    agent.setCreateTime(current_datetime);
                    agent.setUpdateTime(current_datetime);
                    agent.setDeleted("0");
                    agent.setEmailTemplateId(email_template_id);
                    agent.setCountry(company.get("country") + "");
                    agent.setAddress(company.get("address") + "");
                    agent.setRegisterTime(company.get("register_time") + "");
                    agent.setScale(company.get("scale") + "");
                    agent.setOfficialWebsite(company.get("official_website") + "");
                    agent.setCommandCenterNo(command_center_no);
                    agent.setBatchNo(batch_no);
                    impl.save(agent);
                    companyId = agent.getId();
                } else {
                    company_data.setEmailTemplateId(company_data.getEmailTemplateId() + "," + email_template_id);
                    company_data.setAgentCompanyName(company.get("agent_company_name") + "");
                    company_data.setCountry(company.get("country") + "");
                    company_data.setAddress(company.get("address") + "");
                    company_data.setRegisterTime(company.get("register_time") + "");
                    company_data.setScale(company.get("scale") + "");
                    company_data.setOfficialWebsite(company.get("official_website") + "");
                    impl.updateById(company_data);
                    companyId = company_data.getId();
                }

                if (emails.size() != 0) {
                    QueryWrapper<PromotionAgentConcat> queryWrapperConcat = new QueryWrapper<PromotionAgentConcat>();
                    queryWrapperConcat.eq("deleted", "0");
                    queryWrapperConcat.eq("promotion_agent_id", companyId);
                    // 获取 Service
                    ServiceImpl implConcat = (ServiceImpl) SpringContextUtils.getBean("promotionAgentConcatServiceImpl");
                    List<PromotionAgentConcat> hasData = (List<PromotionAgentConcat>) implConcat.list(queryWrapperConcat);
                    Map hasDataMap = new HashMap();
                    if (hasData != null) {
                        for (PromotionAgentConcat d : hasData) {
                            hasDataMap.put(d.getEmail(), d.getId());
                        }
                    }
                    Map mainEmail = new HashMap();
                    for (Map m : emails) {
                        if ("1".equals(m.get("main"))) {
                            mainEmail = m;
                        }
                        if (oConvertUtils.isNotEmpty(hasDataMap.get(m.get("email")))) {
                            PromotionAgentConcat c = new PromotionAgentConcat();
                            c.setId(hasDataMap.get(m.get("email")) + "");
                            c.setName(m.get("name") + "");
                            c.setPhone(m.get("phone") + "");
                            c.setPosition(m.get("position") + "");
                            implConcat.updateById(c);
                            hasDataMap.remove(m.get("email") + "");
                        } else {
                            PromotionAgentConcat c = new PromotionAgentConcat();
                            c.setName(m.get("name") + "");
                            c.setPhone(m.get("phone") + "");
                            c.setMain(m.get("main") + "");
                            c.setPromotionAgentId(companyId);
                            c.setEmail(m.get("email") + "");
                            c.setCreateTime(current_datetime);
                            c.setUpdateTime(current_datetime);
                            c.setPosition(m.get("position") + "");
                            c.setDeleted("0");
                            c.setPosition(m.get("position") + "");
                            c.setCommandCenterNo(command_center_no);
                            c.setBatchNo(batch_no);
                            c.setAgentCompanyName(company.get("agent_company_name") + "");
                            implConcat.save(c);
                        }
                    }

                    List deleteIds = new ArrayList();
                    for (Object k : hasDataMap.values()) {
                        deleteIds.add(k + "");
                    }
                    // # 删除旧邮件
                    if (deleteIds.size() != 0) {
                        implConcat.removeByIds(deleteIds);
                    }
                    // # 新增待发送邮件
                    // 获取 Service
                    ServiceImpl implManage = (ServiceImpl) SpringContextUtils.getBean("agentEmailManageServiceImpl");
                    AgentEmailManage manage = new AgentEmailManage();
                    manage.setAgentCompanyName(company.get("agent_company_name") + "");
                    manage.setCreateTime(current_datetime);
                    manage.setUpdateTime(current_datetime);
                    manage.setDeleted("0");
                    manage.setType("2");
                    manage.setAgentClassificationId(companyId);
                    manage.setAddressee(mainEmail.get("email") + "");
                    manage.setCc(String.join(",", cc));
                    manage.setStatus("0");
                    manage.setCommandCenterNo(command_center_no);
                    manage.setBatchNo(batch_no);
                    manage.setIdentity(identity);
                    manage.setDearName(mainEmail.get("name") + "");
                    implManage.save(manage);
                }
            }
            content = "在：" + identity + " 推广代理！";
            res = "成功，总共推广了" + String.valueOf(data.size()) + "位代理";
            end = true;
        } else if ("16".equals(type) || "17".equals(type) || "18".equals(type) || "19".equals(type)) { // 加贸
            content = object.get("content") + "";
            res = object.get("res") + "";
            end = (boolean) object.get("end");
            String result = object.get("result") + "";
            String process = object.get("process") + "";
            String bianhao = object.get("bianhao") + "";
            String business_unit = object.get("business_unit") + "";
            ServiceImpl impl = (ServiceImpl) SpringContextUtils.getBean("canadaTradeRecordServiceImpl");
            QueryWrapper<CanadaTradeRecord> queryWrapper = new QueryWrapper<CanadaTradeRecord>();
            queryWrapper.eq("deleted", "0");
            queryWrapper.eq("identity", identity);
            queryWrapper.eq("business_unit", business_unit);
            queryWrapper.eq("main_no", main_no);
            queryWrapper.eq("type", type);
            CanadaTradeRecord record = (CanadaTradeRecord) impl.getOne(queryWrapper);
            if (record != null) {
                record.setCommandCenterNo(command_center_no);
                record.setBatchNo(batch_no);
                record.setContent(result);
                impl.updateById(record);
            } else {
                record = new CanadaTradeRecord();
                record.setCreateTime(current_datetime);
                record.setUpdateTime(current_datetime);
                record.setDeleted("0");
                record.setMainNo(main_no);
                record.setIdentity(identity);
                record.setContent(result);
                record.setCommandCenterNo(command_center_no);
                record.setBatchNo(batch_no);
                record.setBusinessUnit(business_unit);
                record.setType(type);
                impl.save(record);
            }
            String url = ip + "ICommonApi.do?getCanadianTrade";
            JSONObject json = new JSONObject();
            json.put("content", result);
            json.put("identity", identity);
            json.put("type", type);
            json.put("process", process);
            json.put("bianhao", bianhao);
            json.put("main_no", main_no);
            CommandCenter c = (CommandCenter) implCommand.getById(id);
            String contentMap = c.getContent();
            JSONObject con = JSON.parseObject(contentMap);
            json.put("enterprise_code", con.getString("enterprise_code"));
            if (end) {//
                json.put("status", 1);
            } else {
                json.put("status", 0);
            }
            common.doPost(url, json.toJSONString(), null);
        } else if ("25".equals(type)) { // 监管-采购报关
            content = "身份信息：" + identity + " 监管-采购报关！";
            ;
            res = object.get("res") + "";
            JSONArray step_list = object.getJSONArray("step_list");
            ServiceImpl impl = (ServiceImpl) SpringContextUtils.getBean("superviseRecordServiceImpl");
            List list = new ArrayList();
            Object startTime = object.get("start_time");
            for (int i = 0; i < step_list.size(); i++) {
                Map step = (Map) step_list.get(i);
                SuperviseRecord superviseRecord = new SuperviseRecord();
                superviseRecord.setBatchNo(batch_no);
                superviseRecord.setCommandCenterNo(command_center_no);
                superviseRecord.setIdentity(step.get("identity") + "");
                if (step.get("status") != null && step.get("company") != null) {
                    superviseRecord.setStatus(step.get("status") + "");
                    superviseRecord.setCompany(step.get("company") + "");
                    superviseRecord.setCode(step.get("code") + "");
                    superviseRecord.setIdentity(step.get("identity") + "");
                } else {
                    superviseRecord.setId(step.get("id") + "");
                    if (step.get("bl_no") != null) {
                        superviseRecord.setBlNo(step.get("bl_no") + "");
                    }
                    if (object.get("process") != null) {
                        superviseRecord.setStatus(object.get("process") + "");
                    }
                    if (step.get("box_no") != null) {
                        superviseRecord.setBoxNo(step.get("box_no") + "");
                    }
                    if (step.get("clearance_time") != null) {
                        superviseRecord.setClearanceTime(step.get("clearance_time") + "");
                    }
                    if (step.get("customs_time") != null) {
                        superviseRecord.setCustomsTime(step.get("customs_time") + "");
                    }
                    if (step.get("closing_time") != null) {
                        superviseRecord.setClosingTime(step.get("closing_time") + "");
                    }
                    if (step.get("arrival_time") != null) {
                        superviseRecord.setArrivalTime(step.get("arrival_time") + "");
                    }
                    if (step.get("release_time") != null) {
                        superviseRecord.setReleaseTime(step.get("release_time") + "");
                    }
                    if (step.get("num") != null) {
                        superviseRecord.setNum(Integer.valueOf(step.get("num") + ""));
                    }
                    if (step.get("usd") != null) {
                        superviseRecord.setUsd(Double.valueOf(step.get("usd") + ""));
                    }
                }
                superviseRecord.setType(type);
                list.add(superviseRecord);
            }
            impl.saveOrUpdateBatch(list);
            if (!"".equals(startTime) && startTime != null) {
                CommandCenter c = (CommandCenter) implCommand.getById(id);
                String contentMap = c.getContent();
                JSONObject con = JSON.parseObject(contentMap);
                con.put("start_time", startTime);
                c.setContent(JSON.toJSONString(con));
                implCommand.updateById(c);
            }
        } else if ("27".equals(type) || "29".equals(type)) { // 箱运-综合业务 综合-综合业务
            content = "身份信息：" + identity + " 箱运综合业务！";
            if ("29".equals(type)) {
                content = "身份信息：" + identity + " 综合综合业务！";
            }
            String actual_departure_time = object.get("actual_departure_time") + "";
            String actual_arrival_time = object.get("actual_arrival_time") + "";
            res = object.get("res") + "";
            // 新增执行记录
            ServiceImpl box = (ServiceImpl) SpringContextUtils.getBean("boxTransportationRecordServiceImpl");
            QueryWrapper<BoxTransportationRecord> queryWrapper = new QueryWrapper<BoxTransportationRecord>();
            queryWrapper.eq("deleted", "0");
            queryWrapper.eq("type", type);
            queryWrapper.eq("identity", identity);
            BoxTransportationRecord record = (BoxTransportationRecord) box.getOne(queryWrapper);
            if (oConvertUtils.isEmpty(record)) {
                record = new BoxTransportationRecord();
                record.setCommandCenterNo(command_center_no);
                record.setBatchNo(batch_no);
                record.setIdentity(identity);
            }
            record.setActualArrivalTime(actual_departure_time);
            record.setActualDepartureTime(actual_departure_time);
            JSONObject json = new JSONObject();
            box.saveOrUpdate(record);
            if (oConvertUtils.isNotEmpty(actual_arrival_time)) {
                end = true;
            }
            Map dd = new HashMap();
            dd.put("dock_start_time", record.getDockStartTime());
            dd.put("dock_end_time", record.getDockEndTime());
            dd.put("box_information", record.getBoxInformation());
            dd.put("num", record.getNum());
            dd.put("weight", record.getWeight());
            dd.put("custom", record.getCustom());
            dd.put("mafang", record.getMafang());
            dd.put("peizai", record.getPeizai());
            dd.put("actual_departure_time", record.getActualDepartureTime());
            dd.put("actual_arrival_time", record.getActualArrivalTime());

            json.put("content", JSONObject.toJSONString(dd));
            json.put("main_no", main_no);
            json.put("type", type);
            json.put("identity", identity);
            common.doPost(boxTransportaionUrl, json.toJSONString(), null);
        }
        // 新增执行记录
        ServiceImpl implCommandRecord = (ServiceImpl) SpringContextUtils.getBean("commandCenterRecordServiceImpl");
        CommandCenterRecord record = new CommandCenterRecord();
        record.setCreateTime(current_datetime);
        record.setUpdateTime(current_datetime);
        record.setDeleted("0");
        record.setCommandCenterNo(command_center_no);
        record.setBatchNo(batch_no);
        record.setContent(content);
        record.setResult(res);
        record.setMachineCode(machine_code);
        implCommandRecord.save(record);
        // 更新状态结束
        CommandCenter command;
        if ("22".equals(type)) {
            command = (CommandCenter) implCommand.getById(id);
            command.setActionTime(current_datetime);
            String c = command.getContent();
            Map m = JSONObject.parseObject(c);
            if (oConvertUtils.isEmpty(m.get("estimate_arrival_time"))) {
                m.put("estimate_arrival_time", object.get("estimate_arrival_time") + "");
            }
            if (end) {
                command.setStatus("2");
            }
            command.setContent(JSONObject.toJSONString(m));
        } else {
            command = new CommandCenter();
            command.setActionTime(current_datetime);
            if (end) {
                command.setStatus("2");
            }
        }
        command.setId(id);
        implCommand.updateById(command);


        return 0;
    }


    @Override
    public Object getCustomInfo(String mainNo,String type) throws Exception {
        int max = 15;
        int min = 4;
        CustomsDeclaration data = new CustomsDeclaration();
        ServiceImpl impl = (ServiceImpl) SpringContextUtils.getBean("customsDeclarationServiceImpl");
        ServiceImpl implr = (ServiceImpl) SpringContextUtils.getBean("customsRecordServiceImpl");
        QueryWrapper<CustomsDeclaration> queryWrapper = QueryGenerator.initQueryWrapper(data, null);
        queryWrapper.eq("cus_ciq_no", mainNo);
        queryWrapper.or().eq("entry_id", mainNo);
        queryWrapper.first("select cd.id,entry_id identity,cr.content result,status from (");
        queryWrapper.last(") cd left join customs_record cr on cr.customs_declaration_id=cd.id");
        List<CustomsDeclaration> lists = impl.list(queryWrapper);
        if (oConvertUtils.isNotEmpty(mainNo)){
            if ("E".equals(mainNo.substring(0,1)) || "I".equals(mainNo.substring(0,1))) {
                data.setCusCiqNo(mainNo);
            }else{
                data.setEntryId(mainNo);
            }
        }
        if (oConvertUtils.isEmpty(type)){
            type = "1";
        }
        if (oConvertUtils.isNotEmpty(data.getCusCiqNo()) || oConvertUtils.isNotEmpty(data.getEntryId())) {
            if (lists.size() == 0 && oConvertUtils.isNotEmpty(type)) {
                String finalType = type;
                JSONObject canshu = new JSONObject() {{
                    put("main_no", oConvertUtils.isNotEmpty(data.getCusCiqNo()) ? data.getCusCiqNo() : data.getEntryId());
                    put("cookie_type", finalType);
                    put("type", finalType);
                }};
                if (checkSpeed(canshu)) {// 验证速率
                    return "400001";
                } else {
                    cardSpeedMap.put(canshu.get("type") + "", new Date());
                }
                canshu.remove("type");
                CustomsDeclaration tb = new CustomsDeclaration();
                Map c = common.customQuery(canshu);
                if (oConvertUtils.isEmpty(c)) {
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
                    put("cookie_type", finalType);
                    put("encryptString", encryptString);
                    put("url", url);
                }};
                common.waitRandom(3, 6);
                String ds = common.customDetailQuery(canshu);
                // 解析数据
                ServiceImpl simpl = (ServiceImpl) SpringContextUtils.getBean("sysCookieServiceImpl");
                QueryWrapper<SysCookie> squeryWrapper = new QueryWrapper<SysCookie>();
                squeryWrapper.eq("type", "18");
                sysCookie = (SysCookie) simpl.getOne(squeryWrapper);
                String key = sysCookie.getCookie();
                String res = CommonCipher.decryptWithFixedKey(ds,key);;
                Map cd = JSONObject.parseObject(res);
                cd = ((Map)((Map)((Map)cd.get("result")).get("data")).get("preDecHeadVo"));
                tb.setUpdateTime(new Date());
                tb.setCompany(data.getCompany());
                tb.setCusCiqNo(c.get("cusCiqNo") + "");
                tb.setEntryId(c.get("entryId") + "");
                if (oConvertUtils.isNotEmpty(c.get("consignorCname"))) {
                    tb.setCname(c.get("consignorCname") + "");
                } else if (oConvertUtils.isNotEmpty(c.get("consigneeCname"))) {
                    tb.setCname(c.get("consigneeCname") + "");
                }
                if (oConvertUtils.isNotEmpty(c.get("cnsnTradeScc"))) {
                    tb.setCcode(c.get("cnsnTradeScc") + "");
                } else if (oConvertUtils.isNotEmpty(c.get("rcvgdTradeScc"))) {
                    tb.setCcode(c.get("rcvgdTradeScc") + "");
                }
                if (c.get("billNo") != null) {
                    tb.setBillNo(c.get("billNo") + "");
                }
                if (c.get("iEDate") != null) {
                    tb.setIeDate(c.get("iEDate") + "");
                }
                if (c.get("supvModeCddeName") != null) {
                    tb.setCddeName(c.get("supvModeCddeName") + "");
                }
                if (c.get("contrNo") != null) {
                    tb.setContrNo(c.get("contrNo") + "");
                }
                if (c.get("goodsNum") != null) {
                    tb.setGoodsNum(c.get("goodsNum") + "");
                }
                if (c.get("trafName") != null) {
                    tb.setTrafName(c.get("trafName") + "");
                }
                if (c.get("cusVoyageNo") != null) {
                    tb.setCusVoNo(c.get("cusVoyageNo") + "");
                }
                if (c.get("cusDecStatusName") != null) {
                    tb.setStatusName(c.get("cusDecStatusName") + "");
                }
                if (c.get("chktstFlagName") != null) {
                    tb.setChFlagName(c.get("chktstFlagName") + "");
                }
                if (c.get("agentName") != null) {
                    tb.setAgentName(c.get("agentName") + "");
                }
                if (c.get("cusIEFlagName") != null) {
                    tb.setCusIeFlagName(c.get("cusIEFlagName") + "");
                }
                if (c.get("customMasterName") != null) {
                    tb.setCustomMasterName(c.get("customMasterName") + "");
                }
                if (c.get("despPortCodeName") != null) {
                    tb.setPortName(c.get("despPortCodeName") + "");
                }
                if (c.get("contaCount") != null) {
                    tb.setContaCount(c.get("contaCount") + "");
                }
                if (c.get("dDate") != null) {
                    tb.setDdate(DateUtils.parseDatetime(c.get("dDate") + " 00:00:00"));
                }
                if ("10".equals(c.get("cusDecStatus"))) {//结关
                    tb.setStatus("1");
                }


                // 查询报关回执
                common.waitRandom(3, 6);
                canshu = new JSONObject() {{
                    put("main_no", c.get("cusCiqNo"));
                    put("type", finalType);
                }};
                Object r = common.baoguanhuizhi(canshu);
                cd.put("process", JSONObject.toJSONString(r));
                if (!"8".equals(c.get("cusDecStatus"))&&!"6".equals(c.get("cusDecStatus"))&&!"1".equals(c.get("cusDecStatus"))&&oConvertUtils.isNotEmpty(c.get("entryId"))){
                    tb.setActionTime(new Date());
                    impl.saveOrUpdate(tb);
                    CustomsRecord re = new CustomsRecord();
                    re.setCustomsDeclarationId(tb.getId());
                    re.setContent(JSONObject.toJSONString(cd));
                    implr.saveOrUpdate(re);
                }
                tb.setResult(JSONObject.toJSONString(cd));
                lists.add(tb);
            }
        }
        if (lists.size()!=0){
            return lists.get(0);
        }
        return null;
    }

    @Override
    public String getOcrContent(List<String> files, JSONObject d) throws IOException, InterruptedException, ExecutionException {
        if (agentClassification == null) {
            agentClassification = agentClassificationMapper;
        }
        List pdfDeeps = new ArrayList();
        int distance = 6;
        if (d.get("distance") != null) {
            distance = Integer.valueOf(d.get("distance") + "");
        }
        int total = 10;
        int size = files.size();
        // 创建线程池
        ExecutorService executor = ThreadPoolManager.getExecutor();
        // 创建 CountDownLatch，设置计数器为线程数量
        CountDownLatch latch = new CountDownLatch(size);

        // 创建 Future 对象列表，用于保存每个线程的返回值
        Future<Map>[] futures = new Future[size];
        // 提交任务给线程池
        for (int i = 0; i < size; i++) {
            String name = files.get(i).trim();
            futures[i] = executor.submit(new Worker(latch, name, distance, total, ""));
        }
        // 等待所有线程执行完毕
        latch.await();
        // 获取每个线程的返回值
        for (int i = 0; i < size; i++) {
            String name = files.get(i).trim();
            Map result = futures[i].get();
            if (result != null) {
                if (name.endsWith("pdf") || name.contains("needocr")) {
                    Map r = result;
                    List<Map> pa = (List) r.get("words_result");
                    List rc = new ArrayList();
                    for (int j = 0; j < pa.size(); j++) {
                        Map<String, Object> item = new HashMap<>();
                        item.put("t", pa.get(j).get("words"));
                        item.put("x", ((Map) pa.get(j).get("location")).get("left"));
                        item.put("y", ((Map) pa.get(j).get("location")).get("top"));
                        rc.add(item);
                    }
                    pdfDeeps.add(rc);
                }
            }
        }
        System.out.println("=========================================================");
        if (pdfDeeps.isEmpty()) {
            Map<String, Object> location = new HashMap<>();
            location.put("top", 0);
            location.put("left", 0);
            location.put("width", 0);
            location.put("x0", 0);
            location.put("x1", 0);
            location.put("height", 0);

            Map<String, Object> wordItem = new HashMap<>();
            wordItem.put("words", "===");
            wordItem.put("location", location);

            Map<String, Object> m = new HashMap<>();
            m.put("words_result", Collections.singletonList(wordItem));
            pdfDeeps.add(m);
        }
        return pdfDeeps.toString();
    }

    public void getTbDataSyncDetailOne(CustomsDeclaration data){
        CustomsDeclaration tbData = new CustomsDeclaration();
        if (oConvertUtils.isNotEmpty(data.getStart_time())) {
            data.setStartTime(data.getStart_time());
        }
        if (oConvertUtils.isNotEmpty(data.getEnd_time())) {
            data.setEndTime(data.getEnd_time());
        }
        cardSpeedMap.put(data.getCompany(), new Date());
        int n = 0;
        try {
            int pageSize = 500;
            List<Map<String, String>> listData = new ArrayList<>();
            String start_time = data.getStartTime();
            String end_time = data.getEndTime();
            System.out.println(start_time);
            System.out.println(end_time);
            ServiceImpl impl = (ServiceImpl) SpringContextUtils.getBean("customsDeclarationServiceImpl");
            ServiceImpl implr = (ServiceImpl) SpringContextUtils.getBean("customsRecordServiceImpl");
            int max = 15;
            int min = 4;
            // 查询伟奕的所有的报关
            // 查询列表数据
            // 固定查询一个月的
            List<List<String>> weeklyDateRanges = common.getTimeRange(start_time,end_time);

            // 第1条：出口 + 是
            Map<String, String> item1 = new HashMap<>();
            item1.put("cusIEFlag", "出口");
            item1.put("tableFlag", "是");
            item1.put("company", data.getCompany());
            item1.put("cookie_type", data.getCompany());
            listData.add(item1);

            // 第2条：出口 + 否
            Map<String, String> item2 = new HashMap<>();
            item2.put("cusIEFlag", "出口");
            item2.put("tableFlag", "否");
            item2.put("company", data.getCompany());
            item2.put("cookie_type", data.getCompany());
            listData.add(item2);

            // 第3条：进口 + 是
            Map<String, String> item3 = new HashMap<>();
            item3.put("cusIEFlag", "进口");
            item3.put("tableFlag", "是");
            item3.put("company", data.getCompany());
            item3.put("cookie_type", data.getCompany());
            listData.add(item3);

            // 第4条：进口 + 否
            Map<String, String> item4 = new HashMap<>();
            item4.put("cusIEFlag", "进口");
            item4.put("tableFlag", "否");
            item4.put("company", data.getCompany());
            item4.put("cookie_type", data.getCompany());
            listData.add(item4);
            for (List cc : weeklyDateRanges) {
                start_time = cc.get(0) + "";
                end_time = cc.get(1) + "";
                for (int p = 0; p < listData.size(); p++) {
                    Map d = (Map) listData.get(p);
                    String company = d.get("company")+"";
                    String finalStart_time = start_time;
                    int finalPageSize = pageSize;
                    String finalEnd_time = end_time;
                    Map canshu = new HashMap() {{
                        put("cusIEFlag", d.get("cusIEFlag"));
                        put("tableFlag", d.get("tableFlag"));
                        put("start_time", finalStart_time);
                        put("end_time", finalEnd_time);
                        put("pageSize", finalPageSize);
                        put("cookie_type", d.get("cookie_type"));
                        put("etps_category", data.getEtpsCategory());
                    }};
                    if(n!=0){
                        common.waitRandom(10,15);
                    }else{
                        n +=1;
                    }
                    Object rs = common.customQueryList(canshu);
                    List<Map> rows = (List<Map>) rs;
                    for (int i = 0; i < rows.size(); i++) {
                        Map c = rows.get(i);
                        if("1".equals(c.get("cusDecStatus"))|| oConvertUtils.isEmpty(c.get("entryId"))) { // 保存 或者海关编号为空
                            continue;
                        }
                        else { // 已申报 if ("42".equals(c.get("ciqDecStatus")))
                            QueryWrapper<CustomsDeclaration> queryWrapper = new QueryWrapper<CustomsDeclaration>();
                            queryWrapper.eq("entry_id", c.get("entryId"));
                            CustomsDeclaration tb = (CustomsDeclaration) impl.getOne(queryWrapper);
                            Map cd = null;
                            String con = null;
                            CustomsRecord re = null;

                            if (tb!=null){
                                if((tb.getStatusName() + "").equals(c.get("cusDecStatusName"))){
                                    continue;
                                }
                                QueryWrapper<CustomsRecord> queryRec = new QueryWrapper<CustomsRecord>();
                                queryRec.eq("customs_declaration_id", tb.getId());
                                re = (CustomsRecord) implr.getOne(queryRec);
                                if(re!=null){
                                    con = re.getContent();
                                }else{
                                    re = new CustomsRecord();
                                }
                            }
                            boolean must = false;
                            if (tb==null||con==null||("0".equals(tb.getStatus())&&"10".equals(c.get("cusDecStatus")))||("2".equals(tb.getStatus())&&con!=null&&"退单".equals(tb.getStatusName()))) { // 属于结关才会查询详情 或者tb为空
                                must = true;
                                String encryptString = c.get("encryptString") + "";
                                if(tb==null){
                                    tb = new CustomsDeclaration();
                                }
                                tb.setCompany(company);
                                tb.setCusCiqNo(c.get("cusCiqNo")+"");
                                tb.setEntryId(c.get("entryId")+"");
                                if(oConvertUtils.isNotEmpty(c.get("consignorCname"))){
                                    tb.setCname(c.get("consignorCname")+"");
                                }else if(oConvertUtils.isNotEmpty(c.get("consigneeCname"))){
                                    tb.setCname(c.get("consigneeCname")+"");
                                }
                                if(oConvertUtils.isNotEmpty(c.get("cnsnTradeScc"))){
                                    tb.setCcode(c.get("cnsnTradeScc")+"");
                                }else if(oConvertUtils.isNotEmpty(c.get("rcvgdTradeScc"))){
                                    tb.setCcode(c.get("rcvgdTradeScc")+"");
                                }
                                if(c.get("billNo")!=null){
                                    tb.setBillNo(c.get("billNo")+"");
                                }
                                if(c.get("iEDate")!=null){
                                    tb.setIeDate(c.get("iEDate")+"");
                                }
                                if(c.get("supvModeCddeName")!=null){
                                    tb.setCddeName(c.get("supvModeCddeName")+"");
                                }
                                if(c.get("contrNo")!=null){
                                    tb.setContrNo(c.get("contrNo")+"");
                                }
                                if(c.get("goodsNum")!=null){
                                    tb.setGoodsNum(c.get("goodsNum")+"");
                                }
                                if(c.get("trafName")!=null){
                                    tb.setTrafName(c.get("trafName")+"");
                                }
                                if(c.get("cusVoyageNo")!=null){
                                    tb.setCusVoNo(c.get("cusVoyageNo")+"");
                                }
                                if(c.get("cusDecStatusName")!=null){
                                    tb.setStatusName(c.get("cusDecStatusName")+"");
                                }
                                if(c.get("chktstFlagName")!=null){
                                    tb.setChFlagName(c.get("chktstFlagName")+"");
                                }
                                if(c.get("agentName")!=null){
                                    tb.setAgentName(c.get("agentName")+"");
                                }
                                if(c.get("cusIEFlagName")!=null){
                                    tb.setCusIeFlagName(c.get("cusIEFlagName")+"");
                                }
                                if(c.get("customMasterName")!=null){
                                    tb.setCustomMasterName(c.get("customMasterName")+"");
                                }
                                if(c.get("despPortCodeName")!=null){
                                    tb.setPortName(c.get("despPortCodeName")+"");
                                }
                                if(c.get("contaCount")!=null){
                                    tb.setContaCount(c.get("contaCount")+"");
                                }
                                if(c.get("dDate")!=null){
                                    tb.setDdate(DateUtils.parseDatetime(c.get("dDate")+" 00:00:00"));
                                }
                                try{
                                    tb.setActionTime(new Date());
                                    impl.saveOrUpdate(tb);
                                    tbData = tb;
                                } catch (Exception e) {
                                    e.printStackTrace();
                                }
                                //再查询报关详情
                                //先查询详情接口名字
                                ServiceImpl cimpl = (ServiceImpl) SpringContextUtils.getBean("sysCookieServiceImpl");
                                QueryWrapper<SysCookie> query = new QueryWrapper<SysCookie>();
                                query.eq("type", "19");
                                SysCookie sysCookie = (SysCookie) cimpl.getOne(query);
                                String url = sysCookie.getCookie();
                                canshu = new HashMap() {{
                                    put("main_no", c.get("cusCiqNo"));
                                    put("cookie_type", d.get("cookie_type"));
                                    put("encryptString", encryptString);
                                    put("url", url);
                                }};
                                common.waitRandom(min,max);
                                if(re==null){
                                    re = new CustomsRecord();
                                }
                                String dd = common.customDetailQuery(canshu);
                                re.setCustomsDeclarationId(tb.getId());
                                // 解析数据
                                ServiceImpl simpl = (ServiceImpl) SpringContextUtils.getBean("sysCookieServiceImpl");
                                QueryWrapper<SysCookie> squeryWrapper = new QueryWrapper<SysCookie>();
                                squeryWrapper.eq("type", "18");
                                sysCookie = (SysCookie) simpl.getOne(squeryWrapper);
                                String key = sysCookie.getCookie();
                                String res = CommonCipher.decryptWithFixedKey(dd,key);;
                                cd = JSONObject.parseObject(res);
                                if(oConvertUtils.isEmpty(cd.get("result"))){
                                    boolean flag = false;
                                    for (int j = 0; j < 1; j++) {
                                        common.waitRandom(min,max);
                                        dd = common.customDetailQuery(canshu);
                                        // 解析数据
                                        res = CommonCipher.decryptWithFixedKey(dd,key);;
                                        cd = JSONObject.parseObject(res);
                                        if(oConvertUtils.isNotEmpty(cd.get("result"))){
                                            break;
                                        }
                                        if(j==0){
                                            flag = true;
                                            Map er = new HashMap(){{
                                                put("title","DanYiCustomLiDaJob");
                                            }};
                                            er.put("content",tb.getId()+"========="+JSONObject.toJSONString(cd));
                                            common.sndEmail(er);
                                            continue;
                                        }
                                    }
                                    if(flag){
                                        continue;
                                    }
                                }
                                cd = ((Map)((Map)((Map)cd.get("result")).get("data")).get("preDecHeadVo"));
                                con = JSONObject.toJSONString(cd);
                                re.setContent(con);
                                try{
                                    implr.saveOrUpdate(re);
                                }finally {

                                }
                            }
                            if (tb!=null&&(!((tb.getStatusName()+"")).equals(c.get("cusDecStatusName"))||must)){// 更新状态，并重新查询process
                                if(c.get("cusDecStatusName")!=null){
                                    tb.setStatusName(c.get("cusDecStatusName")+"");
                                }
                                if(cd==null){
                                    cd = JSONObject.parseObject(con);
                                }
                                cd.put("cusDecStatus",c.get("cusDecStatus"));
                                cd.put("cusDecStatusName",c.get("cusDecStatusName"));
                                // 查询报关回执
                                common.waitRandom(min,max);
                                canshu = new HashMap() {{
                                    put("main_no", c.get("cusCiqNo"));
                                    put("type", d.get("cookie_type"));
                                }};
                                Object r = common.baoguanhuizhi(JSONObject.parseObject(JSONObject.toJSONString(canshu)));
                                if(r!=null){
                                    cd.put("process",JSONObject.toJSONString(r));
                                    // 这个时候发送给平台触发
                                    common.sendInspection((List) r,tb,impl);
                                }
                                re.setContent(JSONObject.toJSONString(cd));
                            }
                            try{
                                if (!"10".equals(c.get("cusDecStatus"))){
                                    tb.setStatus("0");
                                }else{
                                    tb.setStatus("1");
                                }
                                if("8".equals(c.get("cusDecStatus"))||"6".equals(c.get("cusDecStatus"))){ // 删单 退单
                                    tb.setStatus("1");
                                    tb.setUpdateBy("0");
                                }
                                if("10".equals(c.get("cusDecStatus"))){
                                    tb.setActionTime(new Date());
                                }else{
                                    if(oConvertUtils.isEmpty(tb.getActionTime())){
                                        tb.setActionTime(new Date());
                                    }else{
                                        tb.setActionTime(new Date(tb.getActionTime().getTime() + 1000));
                                    }
                                }
                                impl.saveOrUpdate(tb);
                                implr.saveOrUpdate(re);
                            }finally {
                            }
                        }
                    }
                }
            }
        }catch (Exception e) {
            System.out.println("=======================");
            System.out.println(e.getMessage());
            e.printStackTrace();// 获取具体异常发生的行号
            StackTraceElement[] stackTrace = e.getStackTrace();
            System.out.println("异常发生在类: " + stackTrace[0].getClassName());
            System.out.println("异常发生在方法: " + stackTrace[0].getMethodName());
            System.out.println("异常发生在行号: " + stackTrace[0].getLineNumber());
            String title = "getTbDataSync提示"+tbData.getId();
            Map d = new HashMap(){{
                put("title",title);
                String str = "";
                for (StackTraceElement v : stackTrace){
                    str +="；异常发生在类: " + v.getClassName()+"；异常类名: " + v.getFileName()+"；异常发生在方法: " + v.getMethodName()+"；异常发生在行号: " + v.getLineNumber()+"<br><br>";
                }
                put("content",e.getMessage()+str);
            }};
            common.sndEmail(d);
        }finally{
            cardSpeedMap.remove(data.getCompany());
        }
    }

    public void getTbDataSyncDetailTwo(CustomsDeclaration data){
        CustomsDeclaration tbData = new CustomsDeclaration();
        if (oConvertUtils.isNotEmpty(data.getStart_time())) {
            data.setStartTime(data.getStart_time());
        }
        if (oConvertUtils.isNotEmpty(data.getEnd_time())) {
            data.setEndTime(data.getEnd_time());
        }
        cardSpeedMap.put(data.getCompany(), new Date());
        int n = 0;
        try {
            int pageSize = 500;
            List<Map<String, String>> listData = new ArrayList<>();
            String start_time = data.getStartTime();
            String end_time = data.getEndTime();
            System.out.println(start_time);
            System.out.println(end_time);
            ServiceImpl impl = (ServiceImpl) SpringContextUtils.getBean("hezhuServiceImpl");
            ServiceImpl implr = (ServiceImpl) SpringContextUtils.getBean("hezhuDetailServiceImpl");
            int max = 15;
            int min = 4;
            // 查询伟奕的所有的报关
            // 查询列表数据
            // 固定查询一个月的
            List<List<String>> weeklyDateRanges = common.getTimeRange(start_time,end_time,3);

            // 第1条：出口
            Map<String, String> item1 = new HashMap<>();
            item1.put("impExpMarkCd", "E");
            listData.add(item1);

            // 第2条：进口
            Map<String, String> item2 = new HashMap<>();
            item2.put("impExpMarkCd", "I");
            listData.add(item2);
            for (List cc : weeklyDateRanges) {
                start_time = cc.get(0) + "";
                end_time = cc.get(1) + "";
                for (int p = 0; p < listData.size(); p++) {
                    Map d = (Map) listData.get(p);
                    String company = d.get("company")+"";
                    String finalStart_time = start_time.replace("-","");
                    int finalPageSize = pageSize;
                    String finalEnd_time = end_time.replace("-","");
                    Map canshu = new HashMap() {{
                        put("impExpMarkCd", d.get("impExpMarkCd"));
                        put("start_time", finalStart_time);
                        put("end_time", finalEnd_time);
                        put("pageSize", finalPageSize);
                        put("cookie_type", data.getCompany());
                        put("putrecName", data.getPutrecName());
                        put("qryEntType", data.getQryEntType());
                        put("selTradeCode", data.getSelTradeCode());
                    }};
                    if(n!=0){
                        common.waitRandom(10,15);
                    }else{
                        n +=1;
                    }
                    Object rs = common.hezhuQueryList(canshu);
                    if (rs==null){
                        continue;
                    }
                    List<Map> rows = (List<Map>) rs;
                    for (int i = 0; i < rows.size(); i++) {
                        Map c = rows.get(i);
                        QueryWrapper<Hezhu> queryWrapper = new QueryWrapper<Hezhu>();
                        queryWrapper.eq("seq_no", c.get("seqNo"));
                        Hezhu tb = (Hezhu) impl.getOne(queryWrapper);
                        Map cd = null;
                        HezhuDetail re = null;
                        if (tb!=null){
                            if((tb.getListStat() + "").equals(c.get("listStat"))){
                                continue;
                            }
                            QueryWrapper<HezhuDetail> queryRec = new QueryWrapper<HezhuDetail>();
                            queryRec.eq("hezhu_id", tb.getId());
                            re = (HezhuDetail) implr.getOne(queryRec);
                        }

                        if (tb==null||re==null||"B".equals(c.get("listStat"))) { // 属于海关终审通过才会查询详情 或者tb为空
                            if(tb==null){
                                tb = new Hezhu();
                            }
                            if(re==null){
                                re = new HezhuDetail();
                            }
                            // 一一 set 进去
                            tb.setSeqNo((String) c.get("seqNo"));
                            tb.setBondInvtNo((String) c.get("bondInvtNo"));
                            tb.setBondInvtTypeName((String) c.get("bondInvtTypeName"));
                            tb.setPutrecNo((String) c.get("putrecNo"));
                            tb.setDclTypecdName((String) c.get("dclTypecdName"));
                            tb.setListStatName((String) c.get("listStatName"));
                            tb.setVrfdedMarkcdName((String) c.get("vrfdedMarkcdName"));
                            tb.setBizopEtpsNm((String) c.get("bizopEtpsNM"));
                            tb.setImpExpMarkCd((String) c.get("impExpMarkCd"));
                            tb.setRcvgdEtpsNm((String) c.get("rcvgdEtpsNM"));
                            tb.setImpexpPortCdName((String) c.get("impexpPortCDName"));
                            tb.setSupvModeCdName((String) c.get("supvModeCDName"));
                            tb.setDclcusFlagName((String) c.get("dclcusFlagName"));
                            tb.setInvtDclTime((String) c.get("invtDclTime"));
                            tb.setBondInvtType((String) c.get("bondInvtType"));
                            tb.setDclTypecd((String) c.get("dclTypecd"));
                            tb.setListStat((String) c.get("listStat"));
                            tb.setVrfdedMarkcd((String) c.get("vrfdedMarkcd"));
                            tb.setImpexpPortCd((String) c.get("impexpPortCD"));
                            tb.setSupvModeCd((String) c.get("supvModeCD"));
                            tb.setDclcusFlag((String) c.get("dclcusFlag"));
                            try{
                                impl.saveOrUpdate(tb);
                            } catch (Exception e) {
                                e.printStackTrace();
                            }
                            //再查询核注详情
                            canshu = new HashMap() {{
                                put("cookie_type", data.getCompany());
                                put("seqNo", c.get("seqNo"));
                                put("putrecNo", c.get("putrecNo"));
                                put("selTradeCode", data.getSelTradeCode());
                            }};
                            common.waitRandom(min,max);
                            re.setHezhuId(tb.getId());
                            Map detail = (Map) common.hezhuDetail(canshu);
                            tb.setDclEtpsNm(((Map) ((Map) detail.get("detail")).get("invtHeadType")).get("dclEtpsNm")+"");
                            re.setDetail(JSONObject.toJSONString(detail.get("detail")));
                            if(oConvertUtils.isNotEmpty(detail.get("attachment"))){
                                re.setAttachment(JSONObject.toJSONString(detail.get("attachment")));
                            }
                            try{
                                impl.saveOrUpdate(tb);
                                implr.saveOrUpdate(re);
                            }finally {

                            }
                        }
                    }
                }
            }
        }catch (Exception e) {
            System.out.println("=======================");
            System.out.println(e.getMessage());
            e.printStackTrace();// 获取具体异常发生的行号
            StackTraceElement[] stackTrace = e.getStackTrace();
            System.out.println("异常发生在类: " + stackTrace[0].getClassName());
            System.out.println("异常发生在方法: " + stackTrace[0].getMethodName());
            System.out.println("异常发生在行号: " + stackTrace[0].getLineNumber());
            String title = "getTbDataSync提示"+tbData.getId();
            Map d = new HashMap(){{
                put("title",title);
                String str = "";
                for (StackTraceElement v : stackTrace){
                    str +="；异常发生在类: " + v.getClassName()+"；异常类名: " + v.getFileName()+"；异常发生在方法: " + v.getMethodName()+"；异常发生在行号: " + v.getLineNumber()+"<br><br>";
                }
                put("content",e.getMessage()+str);
            }};
            common.sndEmail(d);
        }finally{
            cardSpeedMap.remove(data.getCompany());
        }
    }
    @Override
    public Object getTbDataSync(CustomsDeclaration data) throws Exception {
        String type = data.getType(); // type 1 报关 type 2 hezhu
        int total = 0;
        if (oConvertUtils.isNotEmpty(data.getStart_time())) {
            data.setStartTime(data.getStart_time());
        }
        if (oConvertUtils.isNotEmpty(data.getEnd_time())) {
            data.setEndTime(data.getEnd_time());
        }
        if(oConvertUtils.isEmpty(data.getStartTime()) || oConvertUtils.isEmpty(data.getStartTime())){
            return "开始时间或结束时间不能为空"; // 正在执行，等待执行结束
        }
        if (oConvertUtils.isNotEmpty(cardSpeedMap.get(data.getCompany()+""))) {// 验证速率
            return "正在执行数据同步"; // 正在执行，等待执行结束
        } else {
            cardSpeedMap.put(data.getCompany(), new Date());
        }

        try {
            if ("1".equals(type)){
                int n = 0;
                int pageSize = 10;
                List<Map<String, String>> listData = new ArrayList<>();
                String start_time = data.getStartTime();
                String end_time = data.getEndTime();
                System.out.println(start_time);
                System.out.println(end_time);
                // 查询伟奕的所有的报关
                // 查询列表数据
                // 固定查询一个月的
                List<List<String>> weeklyDateRanges = common.getTimeRange(start_time,end_time);

                // 第1条：出口 + 是
                Map<String, String> item1 = new HashMap<>();
                item1.put("cusIEFlag", "出口");
                item1.put("tableFlag", "是");
                item1.put("company", data.getCompany());
                item1.put("cookie_type", data.getCompany());
                listData.add(item1);

                // 第2条：出口 + 否
                Map<String, String> item2 = new HashMap<>();
                item2.put("cusIEFlag", "出口");
                item2.put("tableFlag", "否");
                item2.put("company", data.getCompany());
                item2.put("cookie_type", data.getCompany());
                listData.add(item2);

                // 第3条：进口 + 是
                Map<String, String> item3 = new HashMap<>();
                item3.put("cusIEFlag", "进口");
                item3.put("tableFlag", "是");
                item3.put("company", data.getCompany());
                item3.put("cookie_type", data.getCompany());
                listData.add(item3);

                // 第4条：进口 + 否
                Map<String, String> item4 = new HashMap<>();
                item4.put("cusIEFlag", "进口");
                item4.put("tableFlag", "否");
                item4.put("company", data.getCompany());
                item4.put("cookie_type", data.getCompany());
                listData.add(item4);

                // 第2条：出口 + 保存
                Map<String, String> item5 = new HashMap<>();
                item5.put("cusIEFlag", "出口");
                item5.put("tableFlag", "1");
                item5.put("company", data.getCompany());
                item5.put("cookie_type", data.getCompany());
                listData.add(item5);

                // 第3条：进口 + 保存
                Map<String, String> item6 = new HashMap<>();
                item6.put("cusIEFlag", "进口");
                item6.put("tableFlag", "1");
                item6.put("company", data.getCompany());
                item6.put("cookie_type", data.getCompany());
                listData.add(item6);
                for (List cc : weeklyDateRanges) {
                    start_time = cc.get(0) + "";
                    end_time = cc.get(1) + "";
                    for (int p = 0; p < listData.size(); p++) {
                        Map d = listData.get(p);
                        String finalStart_time = start_time;
                        int finalPageSize = pageSize;
                        String finalEnd_time = end_time;
                        Map canshu = new HashMap() {{
                            put("cusIEFlag", d.get("cusIEFlag"));
                            put("tableFlag", d.get("tableFlag"));
                            put("start_time", finalStart_time);
                            put("end_time", finalEnd_time);
                            put("pageSize", finalPageSize);
                            put("cookie_type", d.get("cookie_type"));
                            put("only_total", true);
                            put("etps_category", data.getEtpsCategory());
                        }};
                        if(n!=0){
                            common.waitRandom(5,10);
                        }else{
                            n +=1;
                        }
                        Object rs = common.customQueryList(canshu);
                        if (rs instanceof String) {
                            return rs;
                        }
                        if ("1".equals(d.get("tableFlag"))){
                            total -= (int) rs;
                        }else{
                            total += (int) rs;
                        }
                    }
                }
            }else if ("2".equals(type)){
                int n = 0;
                int pageSize = 100;
                List<Map<String, String>> listData = new ArrayList<>();
                String start_time = data.getStartTime();
                String end_time = data.getEndTime();
                System.out.println(start_time);
                System.out.println(end_time);
                // 查询伟奕的所有的报关
                // 查询列表数据
                // 固定查询一个月的
                List<List<String>> weeklyDateRanges = common.getTimeRange(start_time,end_time,3);

                // 第1条：出口
                Map<String, String> item1 = new HashMap<>();
                item1.put("impExpMarkCd", "E");
                listData.add(item1);

                // 第2条：进口
                Map<String, String> item2 = new HashMap<>();
                item2.put("impExpMarkCd", "I");
                listData.add(item2);
                for (List cc : weeklyDateRanges) {
                    start_time = cc.get(0) + "";
                    end_time = cc.get(1) + "";
                    for (int p = 0; p < listData.size(); p++) {
                        Map d = listData.get(p);
                        String finalStart_time = start_time.replace("-","");
                        int finalPageSize = pageSize;
                        String finalEnd_time = end_time.replace("-","");
                        Map canshu = new HashMap() {{
                            put("impExpMarkCd", d.get("impExpMarkCd"));
                            put("start_time", finalStart_time);
                            put("end_time", finalEnd_time);
                            put("pageSize", finalPageSize);
                            put("cookie_type", data.getCompany());
                            put("putrecName", data.getPutrecName());
                            put("only_total", true);
                            put("qryEntType", data.getQryEntType());
                            put("selTradeCode", data.getSelTradeCode());
                        }};
                        if(n!=0){
                            common.waitRandom(5,10);
                        }else{
                            n +=1;
                        }
                        Object rs = common.hezhuQueryList(canshu);
                        if (rs instanceof String) {
                            return rs;
                        }else if (rs != null){
                            total += (int) rs;
                        }
                    }
                }
            }
        }catch (Exception e) {
            System.out.println("=======================");
            System.out.println(e.getMessage());
            e.printStackTrace();// 获取具体异常发生的行号
            StackTraceElement[] stackTrace = e.getStackTrace();
            System.out.println("异常发生在类: " + stackTrace[0].getClassName());
            System.out.println("异常发生在方法: " + stackTrace[0].getMethodName());
            System.out.println("异常发生在行号: " + stackTrace[0].getLineNumber());
            String title = "getTbDataSync提示";
            Map d = new HashMap(){{
                put("title",title);
                String str = "";
                for (StackTraceElement v : stackTrace){
                    str +="；异常发生在类: " + v.getClassName()+"；异常类名: " + v.getFileName()+"；异常发生在方法: " + v.getMethodName()+"；异常发生在行号: " + v.getLineNumber()+"<br><br>";
                }
                put("content",e.getMessage()+str);
            }};
            common.sndEmail(d);
        }finally{
            cardSpeedMap.remove(data.getCompany());
        }
        if (total != 0){
            if ("1".equals(type)){
                // 查询数据库有多少条
                ServiceImpl impl = (ServiceImpl) SpringContextUtils.getBean("customsDeclarationServiceImpl");
                QueryWrapper<CustomsDeclaration> queryWrapper = QueryGenerator.initQueryWrapper(new CustomsDeclaration(), null);
                if (oConvertUtils.isNotEmpty(data.getStartTime())) {
                    queryWrapper.ge("ddate", data.getStartTime());
                }
                if (oConvertUtils.isNotEmpty(data.getEndTime())) {
                    queryWrapper.le("ddate", data.getEndTime());
                }
                queryWrapper.eq("cname",data.getCompany());
                queryWrapper.select("id");
                List<CustomsDeclaration> lists = impl.list(queryWrapper);
                if(lists.size()!=total){
                    CompletableFuture.runAsync(() -> {
                        System.out.println("异步执行");
                        getTbDataSyncDetailOne(data);
                    });
                }
            }else if ("2".equals(type)){
                CompletableFuture.runAsync(() -> {
                    System.out.println("异步执行");
                    getTbDataSyncDetailTwo(data);
                });
            }
        }
        return total;
    }

    @Override
    public Object getTaxData(TaxDataRequest request) throws Exception {
        if (request == null || StringUtils.isBlank(request.getCompany())) {
            throw new IllegalArgumentException("company不能为空");
        }
        TaxDateRange dateRange = TaxDataSupport.buildDateRange(
                request.getStartDate(),
                request.getEndDate(),
                LocalDate.now()
        );

        String existingJobId = taxSyncCompanyJobMap.get(request.getCompany());
        if (StringUtils.isNotBlank(existingJobId)) {
            log.info("tax sync job busy, company={}, existingJobId={}", request.getCompany(), existingJobId);
            JSONObject busy = buildTaxJobQueuedResponse(existingJobId, request);
            busy.put("status", TAX_JOB_STATUS_RUNNING);
            busy.put("message", "正在执行税单同步");
            return busy;
        }

        TaxSyncJob taxJob = new TaxSyncJob();
        taxJob.setCompany(request.getCompany());
        taxJob.setStartDate(dateRange.getStartDate());
        taxJob.setEndDate(dateRange.getEndDate());
        taxJob.setSaveFile(request.getSaveFile() == null || request.getSaveFile());
        taxJob.setStatus(TAX_JOB_STATUS_QUEUED);
        taxJob.setCurrentStage("queued");
        taxJob.setMainTaskTotal(0);
        taxJob.setMainTaskCompleted(0);
        taxJob.setRowTotal(0);
        taxJob.setRowCompleted(0);
        taxJob.setFileSaved(false);
        taxJob.setCreateTime(new Date());
        taxJob.setUpdateTime(new Date());
        taxSyncJobMapper.insert(taxJob);
        String jobId = taxJob.getId();

        if (StringUtils.isBlank(jobId)) {
            throw new IllegalStateException("创建税单异步任务失败");
        }
        log.info("tax sync job created, jobId={}, company={}, dateRange={}~{}, saveFile={}",
                jobId, request.getCompany(), dateRange.getStartDate(), dateRange.getEndDate(), taxJob.getSaveFile());

        List<TaxQueryTask> queryTasks = TaxDataSupport.buildQueryTasks(request, dateRange);
        for (TaxQueryTask queryTask : queryTasks) {
            TaxSyncTaskRecord taskRecord = new TaxSyncTaskRecord();
            taskRecord.setJobId(jobId);
            taskRecord.setExtendField3(queryTask.getExtendField3());
            taskRecord.setTaxCategoryName(queryTask.getTaxCategoryName());
            taskRecord.setStatusType(queryTask.getStatusType());
            taskRecord.setStatusName(queryTask.getStatusName());
            taskRecord.setSourceUrl(queryTask.getSourceUrl());
            taskRecord.setDateFieldStart(queryTask.getDateStartField());
            taskRecord.setDateFieldEnd(queryTask.getDateEndField());
            taskRecord.setTaskStatus(TAX_TASK_STATUS_QUEUED);
            taskRecord.setRowTotal(0);
            taskRecord.setRowCompleted(0);
            taskRecord.setCreateTime(new Date());
            taskRecord.setUpdateTime(new Date());
            taxSyncTaskRecordMapper.insert(taskRecord);
        }

        taxJob.setMainTaskTotal(queryTasks.size());
        taxJob.setUpdateTime(new Date());
        taxSyncJobMapper.updateById(taxJob);
        taxSyncCompanyJobMap.put(request.getCompany(), jobId);
        taxSyncSpeedMap.put("tax:" + request.getCompany(), new Date());
        log.info("tax sync job submitted, jobId={}, company={}, taskCount={}", jobId, request.getCompany(), queryTasks.size());
        ThreadPoolManager.getExecutor().submit(() -> runTaxSyncJob(jobId));
        return buildTaxJobQueuedResponse(jobId, request);
    }

    @Override
    public Object getTaxDataStatus(String jobId) throws Exception {
        if (StringUtils.isBlank(jobId)) {
            throw new IllegalArgumentException("jobId不能为空");
        }
        TaxSyncJob job = taxSyncJobMapper.selectById(jobId);
        if (job == null) {
            throw new IllegalArgumentException("job not found: " + jobId);
        }
        List<TaxSyncTaskRecord> tasks = listTaskRecords(jobId);
        log.info("tax sync status queried, jobId={}, status={}, stage={}, main={}/{}, detail={}/{}",
                job.getId(), job.getStatus(), job.getCurrentStage(),
                safeInt(job.getMainTaskCompleted()), safeInt(job.getMainTaskTotal()),
                safeInt(job.getRowCompleted()), safeInt(job.getRowTotal()));
        return buildTaxJobStatusResponse(job, tasks);
    }

    @Override
    public Object getTaxDataResult(String jobId, String sourceUrl, String extendField3, Integer pageNo, Integer pageSize) throws Exception {
        if (StringUtils.isBlank(jobId)) {
            throw new IllegalArgumentException("jobId不能为空");
        }
        if (StringUtils.isBlank(sourceUrl) || StringUtils.isBlank(extendField3)) {
            throw new IllegalArgumentException("sourceUrl和extendField3不能为空");
        }
        TaxSyncJob job = taxSyncJobMapper.selectById(jobId);
        if (job == null) {
            throw new IllegalArgumentException("job not found: " + jobId);
        }
        TaxSyncTaskRecord task = findTaskRecord(jobId, sourceUrl, extendField3);
        if (task == null) {
            throw new IllegalArgumentException("task not found");
        }

        int resolvedPageNo = pageNo == null || pageNo < 1 ? 1 : pageNo;
        int resolvedPageSize = pageSize == null || pageSize < 1 ? TAX_RESULT_DEFAULT_PAGE_SIZE : pageSize;
        resolvedPageSize = Math.min(resolvedPageSize, TAX_RESULT_MAX_PAGE_SIZE);

        Page<TaxSyncRow> page = new Page<TaxSyncRow>(resolvedPageNo, resolvedPageSize);
        QueryWrapper<TaxSyncRow> rowWrapper = new QueryWrapper<TaxSyncRow>();
        rowWrapper.eq("job_id", jobId);
        rowWrapper.eq("source_url", sourceUrl);
        rowWrapper.eq("extend_field3", extendField3);
        rowWrapper.orderByAsc("row_no");
        Page<TaxSyncRow> rowPage = taxSyncRowMapper.selectPage(page, rowWrapper);

        task.setRowTotal((int) rowPage.getTotal());
        log.info("tax sync result queried, jobId={}, sourceUrl={}, extendField3={}, pageNo={}, pageSize={}, total={}, returned={}",
                jobId, sourceUrl, extendField3, resolvedPageNo, resolvedPageSize, rowPage.getTotal(), rowPage.getRecords().size());
        return buildTaxJobResultPage(job, task, rowPage.getRecords(), resolvedPageNo, resolvedPageSize);
    }

    protected JSONObject buildTaxJobQueuedResponse(String jobId, TaxDataRequest request) {
        JSONObject dateRange = new JSONObject();
        dateRange.put("startDate", request.getStartDate());
        dateRange.put("endDate", request.getEndDate());
        JSONObject response = new JSONObject();
        response.put("jobId", jobId);
        response.put("status", TAX_JOB_STATUS_QUEUED);
        response.put("company", request.getCompany());
        response.put("dateRange", dateRange);
        response.put("message", "job created");
        return response;
    }

    protected JSONObject buildTaxJobStatusResponse(TaxSyncJob job, List<TaxSyncTaskRecord> tasks) {
        JSONObject response = new JSONObject();
        response.put("jobId", job.getId());
        response.put("status", job.getStatus());
        response.put("company", job.getCompany());
        response.put("currentStage", job.getCurrentStage());
        response.put("mainTaskTotal", safeInt(job.getMainTaskTotal()));
        response.put("mainTaskCompleted", safeInt(job.getMainTaskCompleted()));
        response.put("rowTotal", safeInt(job.getRowTotal()));
        response.put("rowCompleted", safeInt(job.getRowCompleted()));
        response.put("errorMessage", job.getErrorMessage());
        response.put("fileSaved", Boolean.TRUE.equals(job.getFileSaved()));
        response.put("filePath", job.getFilePath());

        JSONArray taskArray = new JSONArray();
        for (TaxSyncTaskRecord task : tasks) {
            JSONObject taskJson = new JSONObject();
            taskJson.put("sourceUrl", task.getSourceUrl());
            taskJson.put("extendField3", task.getExtendField3());
            taskJson.put("statusType", task.getStatusType());
            taskJson.put("statusName", task.getStatusName());
            taskJson.put("taskStatus", task.getTaskStatus());
            taskJson.put("rowTotal", safeInt(task.getRowTotal()));
            taskJson.put("rowCompleted", safeInt(task.getRowCompleted()));
            taskJson.put("errorMessage", task.getErrorMessage());
            taskArray.add(taskJson);
        }
        response.put("tasks", taskArray);
        return response;
    }

    protected JSONObject buildTaxJobResultPage(TaxSyncJob job, TaxSyncTaskRecord task, List<TaxSyncRow> rows, int pageNo, int pageSize) {
        JSONArray rowArray = new JSONArray();
        for (TaxSyncRow row : rows) {
            if (StringUtils.isBlank(row.getRowJson())) {
                rowArray.add(new JSONObject());
                continue;
            }
            try {
                rowArray.add(JSONObject.parseObject(row.getRowJson()));
            } catch (Exception e) {
                JSONObject bad = new JSONObject();
                bad.put("rowParseError", e.getMessage());
                bad.put("raw", row.getRowJson());
                rowArray.add(bad);
            }
        }

        JSONObject pageJson = new JSONObject();
        pageJson.put("pageNo", pageNo);
        pageJson.put("pageSize", pageSize);
        pageJson.put("total", safeInt(task.getRowTotal()));

        JSONObject data = new JSONObject();
        data.put("rows", rowArray);
        data.put("total", safeInt(task.getRowTotal()));

        JSONObject response = new JSONObject();
        response.put("jobId", job.getId());
        response.put("status", job.getStatus());
        response.put("company", job.getCompany());
        response.put("sourceUrl", task.getSourceUrl());
        response.put("extendField3", task.getExtendField3());
        response.put("statusType", task.getStatusType());
        response.put("statusName", task.getStatusName());
        response.put("taxCategoryName", task.getTaxCategoryName());
        response.put("page", pageJson);
        response.put("data", data);
        return response;
    }

    private void runTaxSyncJob(String jobId) {
        TaxSyncJob job = taxSyncJobMapper.selectById(jobId);
        if (job == null) {
            return;
        }

        List<String> errors = new ArrayList<String>();
        int mainCompleted = 0;
        int totalRows = 0;
        int completedRows = 0;
        try {
            List<TaxSyncTaskRecord> taskRecords = listTaskRecords(jobId);
            job.setStatus(TAX_JOB_STATUS_RUNNING);
            job.setCurrentStage("main");
            job.setMainTaskTotal(taskRecords.size());
            job.setMainTaskCompleted(0);
            job.setRowTotal(0);
            job.setRowCompleted(0);
            job.setUpdateTime(new Date());
            taxSyncJobMapper.updateById(job);
            log.info("tax sync job running, jobId={}, company={}, taskCount={}", jobId, job.getCompany(), taskRecords.size());

            String cookieType = getCard(job.getCompany());
            if (StringUtils.isBlank(cookieType)) {
                throw new IllegalStateException("cookie type not found for company: " + job.getCompany());
            }

            for (TaxSyncTaskRecord taskRecord : taskRecords) {
                log.info("tax sync main stage task started, jobId={}, sourceUrl={}, extendField3={}, statusType={}",
                        jobId, taskRecord.getSourceUrl(), taskRecord.getExtendField3(), taskRecord.getStatusType());
                taskRecord.setTaskStatus(TAX_TASK_STATUS_RUNNING);
                taskRecord.setUpdateTime(new Date());
                taxSyncTaskRecordMapper.updateById(taskRecord);
                try {
                    TaxQueryTask task = toTaxQueryTask(taskRecord);
                    JSONObject fromCondition = TaxDataSupport.buildTaxFromCondition(task, job.getStartDate(), job.getEndDate());
                    JSONObject payload = queryPagedTaxPayload(cookieType, task, fromCondition);
                    JSONObject unSafeBusinessData = payload == null ? null : payload.getJSONObject("unSafeBusinessData");
                    JSONArray rows = unSafeBusinessData == null ? new JSONArray() : unSafeBusinessData.getJSONArray("rows");
                    if (rows == null) {
                        rows = new JSONArray();
                    }
                    saveTaskRows(jobId, taskRecord, rows);

                    int rowCount = rows.size();
                    taskRecord.setRowTotal(rowCount);
                    taskRecord.setRowCompleted(0);
                    taskRecord.setTaskStatus(TAX_TASK_STATUS_MAIN_DONE);
                    taskRecord.setUpdateTime(new Date());
                    taxSyncTaskRecordMapper.updateById(taskRecord);

                    mainCompleted++;
                    totalRows += rowCount;
                    job.setMainTaskCompleted(mainCompleted);
                    job.setRowTotal(totalRows);
                    job.setUpdateTime(new Date());
                    taxSyncJobMapper.updateById(job);
                    log.info("tax sync main stage task finished, jobId={}, sourceUrl={}, extendField3={}, fetchedRows={}, mainProgress={}/{}",
                            jobId, taskRecord.getSourceUrl(), taskRecord.getExtendField3(), rowCount, mainCompleted, taskRecords.size());
                } catch (Exception e) {
                    taskRecord.setTaskStatus(TAX_TASK_STATUS_FAILED);
                    taskRecord.setErrorMessage(buildTaxItemError(toTaxQueryTask(taskRecord), e));
                    taskRecord.setUpdateTime(new Date());
                    taxSyncTaskRecordMapper.updateById(taskRecord);
                    errors.add(taskRecord.getErrorMessage());
                    log.error("tax sync main stage task failed, jobId={}, sourceUrl={}, extendField3={}",
                            jobId, taskRecord.getSourceUrl(), taskRecord.getExtendField3(), e);
                }
            }

            job.setCurrentStage("detail");
            job.setUpdateTime(new Date());
            taxSyncJobMapper.updateById(job);
            log.info("tax sync detail stage started, jobId={}, totalRows={}", jobId, totalRows);

            Map<String, JSONArray> detailCache = new HashMap<String, JSONArray>();
            Map<String, JSONArray> categoryCache = new HashMap<String, JSONArray>();
            Map<String, JSONArray> subCache = new HashMap<String, JSONArray>();
            List<TaxSyncTaskRecord> detailTasks = listTaskRecords(jobId);
            for (TaxSyncTaskRecord taskRecord : detailTasks) {
                if (TAX_TASK_STATUS_FAILED.equals(taskRecord.getTaskStatus())) {
                    continue;
                }
                try {
                    List<TaxSyncRow> taskRows = listTaskRows(jobId, taskRecord.getSourceUrl(), taskRecord.getExtendField3());
                    int taskCompleted = 0;
                    int taskErrorCount = 0;
                    boolean rowPartial = false;
                    log.info("tax sync detail task started, jobId={}, sourceUrl={}, extendField3={}, rows={}",
                            jobId, taskRecord.getSourceUrl(), taskRecord.getExtendField3(), taskRows.size());
                    for (TaxSyncRow taskRow : taskRows) {
                        JSONObject rowJson = StringUtils.isBlank(taskRow.getRowJson())
                                ? new JSONObject()
                                : JSONObject.parseObject(taskRow.getRowJson());
                        enrichTaxRowWithDetails(cookieType, taskRecord, rowJson, detailCache, categoryCache, subCache);
                        taskRow.setRowJson(rowJson.toJSONString());
                        if (rowJson.containsKey("taxDetailError") || rowJson.containsKey("taxCategoryError")) {
                            rowPartial = true;
                            taskErrorCount++;
                            taskRow.setRowStatus(TAX_TASK_STATUS_PARTIAL);
                            taskRow.setErrorMessage(extractRowError(rowJson));
                            errors.add(taskRecord.getSourceUrl() + " row " + taskRow.getRowNo() + " failed: " + taskRow.getErrorMessage());
                        } else {
                            taskRow.setRowStatus(TAX_TASK_STATUS_SUCCESS);
                            taskRow.setErrorMessage(null);
                        }
                        taskRow.setUpdateTime(new Date());
                        taxSyncRowMapper.updateById(taskRow);

                        taskCompleted++;
                        completedRows++;
                        taskRecord.setRowCompleted(taskCompleted);
                        taskRecord.setUpdateTime(new Date());
                        taxSyncTaskRecordMapper.updateById(taskRecord);
                        job.setRowCompleted(completedRows);
                        job.setUpdateTime(new Date());
                        taxSyncJobMapper.updateById(job);

                        if (taskCompleted % TAX_DETAIL_PROGRESS_LOG_INTERVAL == 0 || taskCompleted == taskRows.size()) {
                            log.info("tax sync detail task progress, jobId={}, sourceUrl={}, extendField3={}, taskProgress={}/{}, jobDetailProgress={}/{}",
                                    jobId, taskRecord.getSourceUrl(), taskRecord.getExtendField3(),
                                    taskCompleted, taskRows.size(), completedRows, totalRows);
                        }
                    }
                    taskRecord.setTaskStatus(rowPartial ? TAX_TASK_STATUS_PARTIAL : TAX_TASK_STATUS_SUCCESS);
                    taskRecord.setUpdateTime(new Date());
                    taxSyncTaskRecordMapper.updateById(taskRecord);
                    log.info("tax sync detail task finished, jobId={}, sourceUrl={}, extendField3={}, status={}, errors={}",
                            jobId, taskRecord.getSourceUrl(), taskRecord.getExtendField3(), taskRecord.getTaskStatus(), taskErrorCount);
                } catch (Exception e) {
                    taskRecord.setTaskStatus(TAX_TASK_STATUS_PARTIAL);
                    taskRecord.setErrorMessage(e.getMessage());
                    taskRecord.setUpdateTime(new Date());
                    taxSyncTaskRecordMapper.updateById(taskRecord);
                    errors.add(taskRecord.getSourceUrl() + " detail failed: " + e.getMessage());
                    log.error("tax sync detail task failed, jobId={}, sourceUrl={}, extendField3={}",
                            jobId, taskRecord.getSourceUrl(), taskRecord.getExtendField3(), e);
                }
            }

            String finalStatus;
            if (mainCompleted == 0) {
                finalStatus = TAX_JOB_STATUS_FAILED;
            } else if (errors.isEmpty()) {
                finalStatus = TAX_JOB_STATUS_SUCCESS;
            } else {
                finalStatus = TAX_JOB_STATUS_PARTIAL;
            }
            job.setStatus(finalStatus);
            job.setCurrentStage("done");
            job.setErrorMessage(StringUtils.join(errors, " | "));

            if (Boolean.TRUE.equals(job.getSaveFile())) {
                try {
                    JSONObject snapshotResponse = buildJobSnapshotPayload(job, listTaskRecords(jobId));
                    String filePath = saveTaxSnapshot(job.getCompany(), snapshotResponse);
                    job.setFileSaved(true);
                    job.setFilePath(filePath);
                } catch (Exception saveEx) {
                    errors.add("snapshot save failed: " + saveEx.getMessage());
                    job.setErrorMessage(StringUtils.join(errors, " | "));
                    job.setFileSaved(false);
                }
            }
            job.setUpdateTime(new Date());
            taxSyncJobMapper.updateById(job);
            log.info("tax sync job finished, jobId={}, company={}, status={}, main={}/{}, detail={}/{}, errors={}, fileSaved={}, filePath={}",
                    jobId, job.getCompany(), job.getStatus(),
                    safeInt(job.getMainTaskCompleted()), safeInt(job.getMainTaskTotal()),
                    safeInt(job.getRowCompleted()), safeInt(job.getRowTotal()),
                    errors.size(), Boolean.TRUE.equals(job.getFileSaved()), job.getFilePath());
        } catch (Exception e) {
            job.setStatus(TAX_JOB_STATUS_FAILED);
            job.setCurrentStage("done");
            job.setErrorMessage(e.getMessage());
            job.setUpdateTime(new Date());
            taxSyncJobMapper.updateById(job);
            log.error("tax sync job failed, jobId={}, company={}", jobId, job.getCompany(), e);
        } finally {
            taxSyncCompanyJobMap.remove(job.getCompany());
            taxSyncSpeedMap.remove("tax:" + job.getCompany());
            log.info("tax sync job cleanup done, jobId={}, company={}", jobId, job.getCompany());
        }
    }

    private void saveTaskRows(String jobId, TaxSyncTaskRecord taskRecord, JSONArray rows) {
        QueryWrapper<TaxSyncRow> deleteWrapper = new QueryWrapper<TaxSyncRow>();
        deleteWrapper.eq("job_id", jobId);
        deleteWrapper.eq("source_url", taskRecord.getSourceUrl());
        deleteWrapper.eq("extend_field3", taskRecord.getExtendField3());
        taxSyncRowMapper.delete(deleteWrapper);

        for (int i = 0; i < rows.size(); i++) {
            Object rowObj = rows.get(i);
            JSONObject rowJson = rowObj instanceof JSONObject ? (JSONObject) rowObj : JSONObject.parseObject(JSON.toJSONString(rowObj));
            TaxSyncRow row = new TaxSyncRow();
            row.setJobId(jobId);
            row.setTaskId(taskRecord.getId());
            row.setSourceUrl(taskRecord.getSourceUrl());
            row.setExtendField3(taskRecord.getExtendField3());
            row.setStatusType(taskRecord.getStatusType());
            row.setRowNo(i + 1);
            row.setTaxHeadSeqNo(rowJson.getString("taxHeadSeqNo"));
            row.setSwTaxId(rowJson.getString("swTaxId"));
            row.setRowJson(rowJson.toJSONString());
            row.setRowStatus(TAX_TASK_STATUS_MAIN_DONE);
            row.setCreateTime(new Date());
            row.setUpdateTime(new Date());
            taxSyncRowMapper.insert(row);
        }
    }

    private JSONObject buildJobSnapshotPayload(TaxSyncJob job, List<TaxSyncTaskRecord> taskRecords) {
        List<TaxQueryItemResult> items = new ArrayList<TaxQueryItemResult>();
        List<String> errors = new ArrayList<String>();
        for (TaxSyncTaskRecord taskRecord : taskRecords) {
            TaxQueryItemResult item = new TaxQueryItemResult();
            item.setExtendField3(taskRecord.getExtendField3());
            item.setTaxCategoryName(taskRecord.getTaxCategoryName());
            item.setStatusType(taskRecord.getStatusType());
            item.setStatusName(taskRecord.getStatusName());
            item.setSourceUrl(taskRecord.getSourceUrl());
            item.setDateFieldStart(taskRecord.getDateFieldStart());
            item.setDateFieldEnd(taskRecord.getDateFieldEnd());
            if (StringUtils.isNotBlank(taskRecord.getErrorMessage())) {
                item.setError(taskRecord.getErrorMessage());
                errors.add(taskRecord.getErrorMessage());
            }
            JSONObject data = new JSONObject();
            JSONArray rowJsonArray = new JSONArray();
            List<TaxSyncRow> rows = listTaskRows(job.getId(), taskRecord.getSourceUrl(), taskRecord.getExtendField3());
            for (TaxSyncRow row : rows) {
                if (StringUtils.isBlank(row.getRowJson())) {
                    rowJsonArray.add(new JSONObject());
                } else {
                    rowJsonArray.add(JSONObject.parseObject(row.getRowJson()));
                }
            }
            data.put("total", safeInt(taskRecord.getRowTotal()));
            data.put("rows", rowJsonArray);
            JSONObject payload = new JSONObject();
            payload.put("errCode", "100");
            payload.put("unSafeBusinessData", data);
            item.setData(payload);
            items.add(item);
        }
        JSONObject snapshot = TaxDataSupport.buildResponseEnvelope(job.getCompany(), job.getStartDate(), job.getEndDate(), items, false, null);
        snapshot.put("errors", errors);
        snapshot.put("success", TAX_JOB_STATUS_SUCCESS.equals(job.getStatus()) || TAX_JOB_STATUS_PARTIAL.equals(job.getStatus()));
        snapshot.put("message", errors.isEmpty() ? "success" : "partial success");
        return snapshot;
    }

    private TaxSyncTaskRecord findTaskRecord(String jobId, String sourceUrl, String extendField3) {
        QueryWrapper<TaxSyncTaskRecord> wrapper = new QueryWrapper<TaxSyncTaskRecord>();
        wrapper.eq("job_id", jobId);
        wrapper.eq("source_url", sourceUrl);
        wrapper.eq("extend_field3", extendField3);
        wrapper.last("limit 1");
        return taxSyncTaskRecordMapper.selectOne(wrapper);
    }

    private List<TaxSyncTaskRecord> listTaskRecords(String jobId) {
        QueryWrapper<TaxSyncTaskRecord> wrapper = new QueryWrapper<TaxSyncTaskRecord>();
        wrapper.eq("job_id", jobId);
        wrapper.orderByAsc("create_time");
        return taxSyncTaskRecordMapper.selectList(wrapper);
    }

    private List<TaxSyncRow> listTaskRows(String jobId, String sourceUrl, String extendField3) {
        QueryWrapper<TaxSyncRow> wrapper = new QueryWrapper<TaxSyncRow>();
        wrapper.eq("job_id", jobId);
        wrapper.eq("source_url", sourceUrl);
        wrapper.eq("extend_field3", extendField3);
        wrapper.orderByAsc("row_no");
        return taxSyncRowMapper.selectList(wrapper);
    }

    private TaxQueryTask toTaxQueryTask(TaxSyncTaskRecord taskRecord) {
        TaxQueryTask task = new TaxQueryTask();
        task.setExtendField3(taskRecord.getExtendField3());
        task.setTaxCategoryName(taskRecord.getTaxCategoryName());
        task.setStatusType(taskRecord.getStatusType());
        task.setStatusName(taskRecord.getStatusName());
        task.setSourceUrl(taskRecord.getSourceUrl());
        task.setDateStartField(taskRecord.getDateFieldStart());
        task.setDateEndField(taskRecord.getDateFieldEnd());
        return task;
    }

    private void enrichTaxRowWithDetails(String cookieType, TaxSyncTaskRecord taskRecord, JSONObject row,
                                         Map<String, JSONArray> detailCache, Map<String, JSONArray> categoryCache,
                                         Map<String, JSONArray> subCache) {
        attachTaxDetailRows(cookieType, row, detailCache);
        if (StringUtils.equals("paid", taskRecord.getStatusType())) {
            attachTaxCategoryRows(cookieType, row, categoryCache, subCache);
        }
    }

    private int safeInt(Integer value) {
        return value == null ? 0 : value;
    }

    private String extractRowError(JSONObject row) {
        if (row == null) {
            return null;
        }
        if (StringUtils.isNotBlank(row.getString("taxCategoryError"))) {
            return row.getString("taxCategoryError");
        }
        if (StringUtils.isNotBlank(row.getString("taxDetailError"))) {
            return row.getString("taxDetailError");
        }
        return null;
    }

    protected JSONObject queryPagedTaxPayload(String cookieType, TaxQueryTask task, JSONObject fromCondition) throws Exception {
        JSONObject firstPage = fetchTaxPage(cookieType, task, fromCondition, TAX_PAGE_SIZE, 0);
        if (firstPage == null) {
            return new JSONObject();
        }

        JSONObject unSafeBusinessData = firstPage.getJSONObject("unSafeBusinessData");
        if (unSafeBusinessData == null) {
            return firstPage;
        }

        JSONArray aggregatedRows = new JSONArray();
        JSONArray firstRows = unSafeBusinessData.getJSONArray("rows");
        if (firstRows != null) {
            aggregatedRows.addAll(firstRows);
        }

        int total = unSafeBusinessData.getIntValue("total");
        if (total <= aggregatedRows.size()) {
            return firstPage;
        }
        if (total > 0 && aggregatedRows.isEmpty()) {
            throw new IllegalStateException("tax page returned empty rows at offset=0");
        }

        for (int offset = TAX_PAGE_SIZE; offset < total; offset += TAX_PAGE_SIZE) {
            JSONObject pagePayload = fetchTaxPage(cookieType, task, fromCondition, TAX_PAGE_SIZE, offset);
            JSONObject pageData = pagePayload == null ? null : pagePayload.getJSONObject("unSafeBusinessData");
            JSONArray pageRows = pageData == null ? null : pageData.getJSONArray("rows");
            if (pageRows == null || pageRows.isEmpty()) {
                throw new IllegalStateException("tax page returned empty rows at offset=" + offset);
            }
            aggregatedRows.addAll(pageRows);
        }

        unSafeBusinessData.put("rows", aggregatedRows);
        unSafeBusinessData.put("total", total);
        return firstPage;
    }

    protected void enrichTaxPayloadWithDetails(String cookieType, TaxQueryTask task, JSONObject payload) throws Exception {
        JSONObject unSafeBusinessData = payload == null ? null : payload.getJSONObject("unSafeBusinessData");
        JSONArray rows = unSafeBusinessData == null ? null : unSafeBusinessData.getJSONArray("rows");
        if (rows == null || rows.isEmpty()) {
            return;
        }

        Map<String, JSONArray> detailCache = new HashMap<String, JSONArray>();
        Map<String, JSONArray> categoryCache = new HashMap<String, JSONArray>();
        Map<String, JSONArray> subCache = new HashMap<String, JSONArray>();
        boolean paidTask = "paid".equals(task.getStatusType());

        for (Object rowObj : rows) {
            if (!(rowObj instanceof JSONObject)) {
                continue;
            }
            JSONObject row = (JSONObject) rowObj;
            attachTaxDetailRows(cookieType, row, detailCache);
            if (paidTask) {
                attachTaxCategoryRows(cookieType, row, categoryCache, subCache);
            }
        }
    }

    private void attachTaxDetailRows(String cookieType, JSONObject row, Map<String, JSONArray> detailCache) {
        String taxHeadSeqNo = row.getString("taxHeadSeqNo");
        if (StringUtils.isBlank(taxHeadSeqNo)) {
            return;
        }
        try {
            JSONArray rows = detailCache.get(taxHeadSeqNo);
            if (rows == null) {
                rows = fetchTaxDetailRows(cookieType, taxHeadSeqNo);
                detailCache.put(taxHeadSeqNo, rows);
            }
            row.put("taxDetailRows", cloneJsonArray(rows));
        } catch (Exception e) {
            row.put("taxDetailError", e.getMessage());
        }
    }

    private void attachTaxCategoryRows(String cookieType, JSONObject row, Map<String, JSONArray> categoryCache,
                                       Map<String, JSONArray> subCache) {
        String swTaxId = row.getString("swTaxId");
        if (StringUtils.isBlank(swTaxId)) {
            return;
        }
        try {
            JSONArray categoryRows = categoryCache.get(swTaxId);
            if (categoryRows == null) {
                categoryRows = fetchTaxCategoryRows(cookieType, swTaxId);
                categoryCache.put(swTaxId, categoryRows);
            }

            JSONArray categoryRowsWithSub = new JSONArray();
            for (Object categoryObj : categoryRows) {
                if (!(categoryObj instanceof JSONObject)) {
                    continue;
                }
                JSONObject category = cloneJsonObject((JSONObject) categoryObj);
                String txcatgId = category.getString("txcatgId");
                if (StringUtils.isNotBlank(txcatgId)) {
                    try {
                        String subCacheKey = swTaxId + ":" + txcatgId;
                        JSONArray subRows = subCache.get(subCacheKey);
                        if (subRows == null) {
                            subRows = fetchTaxSubRows(cookieType, swTaxId, txcatgId);
                            subCache.put(subCacheKey, subRows);
                        }
                        category.put("taxSubRows", cloneJsonArray(subRows));
                    } catch (Exception e) {
                        category.put("taxSubError", e.getMessage());
                    }
                }
                categoryRowsWithSub.add(category);
            }
            row.put("taxCategoryRows", categoryRowsWithSub);
        } catch (Exception e) {
            row.put("taxCategoryError", e.getMessage());
        }
    }

    protected JSONObject fetchTaxPage(String cookieType, TaxQueryTask task, JSONObject fromCondition, int limit, int offset) throws Exception {
        Map queryData = new HashMap();
        queryData.put("cookie_type", cookieType);
        queryData.put("requestUrl", TaxDataSupport.buildTaxRequestUrl(task, fromCondition, System.currentTimeMillis(), limit, offset));

        TaxPayloadDebugInfo payloadDebugInfo = fetchTaxPayloadDebugInfo(cookieType, queryData);
        String decrypted = payloadDebugInfo.getDecrypted();
        try {
            return parseTaxPayload(decrypted);
        } catch (Exception e) {
            String debugFile = null;
            String encryptedDebugFile = null;
            JSONObject decryptConsistency = null;
            try {
                debugFile = saveFailedTaxPagePayload(task, offset, decrypted, FAILED_TAX_PAGE_DIRECTORY);
                encryptedDebugFile = saveFailedTaxPageEncryptedPayload(task, offset, payloadDebugInfo.getEncrypted(), FAILED_TAX_PAGE_DIRECTORY);
            } catch (Exception dumpException) {
                log.error("tax page debug dump failed, sourceUrl={}, statusType={}, extendField3={}, offset={}, limit={}",
                        task.getSourceUrl(), task.getStatusType(), task.getExtendField3(), offset, limit, dumpException);
            }
            try {
                decryptConsistency = inspectTaxDecryptConsistency(payloadDebugInfo.getEncrypted(), TAX_DECRYPT_DEBUG_ATTEMPTS);
            } catch (Exception inspectException) {
                log.error("tax page decrypt consistency inspect failed, sourceUrl={}, statusType={}, extendField3={}, offset={}, limit={}",
                        task.getSourceUrl(), task.getStatusType(), task.getExtendField3(), offset, limit, inspectException);
            }
            log.error("tax page parse failed, sourceUrl={}, statusType={}, extendField3={}, offset={}, limit={}, encryptedLength={}, encryptedDebugFile={}, decryptStable={}, decryptDigests={}, decryptLengths={}, decryptedLength={}, debugFile={}, preview={}",
                    task.getSourceUrl(), task.getStatusType(), task.getExtendField3(), offset, limit,
                    payloadDebugInfo.getEncrypted() == null ? 0 : payloadDebugInfo.getEncrypted().length(),
                    encryptedDebugFile,
                    decryptConsistency == null ? null : decryptConsistency.get("allEqual"),
                    decryptConsistency == null ? null : decryptConsistency.getJSONArray("digests"),
                    decryptConsistency == null ? null : decryptConsistency.getJSONArray("lengths"),
                    decrypted == null ? 0 : decrypted.length(), debugFile, buildTaxPayloadPreview(decrypted), e);
            throw e;
        }
    }

    protected JSONArray fetchTaxDetailRows(String cookieType, String taxHeadSeqNo) throws Exception {
        return queryPagedTaxRows(cookieType, new TaxPageUrlBuilder() {
            @Override
            public String build(int limit, int offset, long timestamp) {
                return TaxDataSupport.buildTaxDetailRequestUrl(taxHeadSeqNo, timestamp, limit, offset);
            }
        });
    }

    protected JSONArray fetchTaxCategoryRows(String cookieType, String swTaxId) throws Exception {
        return queryPagedTaxRows(cookieType, new TaxPageUrlBuilder() {
            @Override
            public String build(int limit, int offset, long timestamp) {
                return TaxDataSupport.buildTaxCategoryRequestUrl(swTaxId, timestamp, limit, offset);
            }
        });
    }

    protected JSONArray fetchTaxSubRows(String cookieType, String swTaxId, String txcatgId) throws Exception {
        return queryPagedTaxRows(cookieType, new TaxPageUrlBuilder() {
            @Override
            public String build(int limit, int offset, long timestamp) {
                return TaxDataSupport.buildTaxSubRequestUrl(swTaxId, txcatgId, timestamp, limit, offset);
            }
        });
    }

    private JSONArray queryPagedTaxRows(String cookieType, TaxPageUrlBuilder pageUrlBuilder) throws Exception {
        JSONArray aggregatedRows = new JSONArray();
        int total = -1;
        for (int offset = 0; total < 0 || offset < total; offset += TAX_PAGE_SIZE) {
            throttleTaxDetailRequest();
            String requestUrl = pageUrlBuilder.build(TAX_PAGE_SIZE, offset, System.currentTimeMillis());
            JSONObject payload = fetchTaxPayloadByUrl(cookieType, requestUrl);
            JSONObject unSafeBusinessData = payload == null ? null : payload.getJSONObject("unSafeBusinessData");
            if (unSafeBusinessData == null) {
                return aggregatedRows;
            }

            JSONArray pageRows = unSafeBusinessData.getJSONArray("rows");
            if (pageRows == null || pageRows.isEmpty()) {
                if (offset == 0) {
                    return aggregatedRows;
                }
                throw new IllegalStateException("tax detail page returned empty rows at offset=" + offset);
            }
            aggregatedRows.addAll(pageRows);

            if (total < 0) {
                total = unSafeBusinessData.getIntValue("total");
                if (total <= aggregatedRows.size()) {
                    break;
                }
            }
        }
        return aggregatedRows;
    }

    private void throttleTaxDetailRequest() {
        synchronized (TAX_DETAIL_THROTTLE_LOCK) {
            long now = System.currentTimeMillis();
            long waitMs = TAX_DETAIL_MIN_INTERVAL_MS - (now - taxDetailLastRequestAtMs);
            if (waitMs > 0) {
                try {
                    Thread.sleep(waitMs);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException("detail request throttle interrupted", e);
                }
            }
            taxDetailLastRequestAtMs = System.currentTimeMillis();
        }
    }

    private JSONObject fetchTaxPayloadByUrl(String cookieType, String requestUrl) throws Exception {
        Map queryData = new HashMap();
        queryData.put("cookie_type", cookieType);
        queryData.put("requestUrl", requestUrl);
        TaxPayloadDebugInfo payloadDebugInfo = fetchTaxPayloadDebugInfo(cookieType, queryData);
        String decrypted = payloadDebugInfo.getDecrypted();
        try {
            return parseTaxPayload(decrypted);
        } catch (Exception e) {
            String debugFile = null;
            String encryptedDebugFile = null;
            try {
                debugFile = saveFailedTaxPayloadByRequestUrl("tax-detail-page", requestUrl, decrypted, FAILED_TAX_PAGE_DIRECTORY);
                encryptedDebugFile = saveFailedTaxPayloadByRequestUrl("tax-detail-page-encrypted", requestUrl,
                        payloadDebugInfo.getEncrypted(), FAILED_TAX_PAGE_DIRECTORY);
            } catch (Exception dumpException) {
                log.error("tax detail page debug dump failed, requestUrl={}", requestUrl, dumpException);
            }
            log.error("tax detail page parse failed, requestUrl={}, encryptedLength={}, encryptedDebugFile={}, decryptedLength={}, debugFile={}, preview={}",
                    requestUrl,
                    payloadDebugInfo.getEncrypted() == null ? 0 : payloadDebugInfo.getEncrypted().length(),
                    encryptedDebugFile,
                    decrypted == null ? 0 : decrypted.length(),
                    debugFile,
                    buildTaxPayloadPreview(decrypted),
                    e);
            throw e;
        }
    }

    private TaxPayloadDebugInfo fetchTaxPayloadDebugInfo(String cookieType, Map queryData) throws Exception {
        String encrypted = fetchEncryptedTaxPayload(queryData);
        return new TaxPayloadDebugInfo(encrypted, decryptTaxPayload(encrypted));
    }

    protected String fetchEncryptedTaxPayload(Map queryData) throws Exception {
        return common.taxQuery(queryData);
    }

    protected String decryptTaxPayload(String encrypted) throws Exception {
        if (StringUtils.isBlank(encrypted)) {
            return encrypted;
        }
        if ("400002".equals(encrypted)) {
            throw new IllegalStateException("single window login expired");
        }
        return FeeCipher.loadMenuTypeStr(unwrapTaxPayload(encrypted));
    }

    private String unwrapTaxPayload(String payload) {
        try {
            Object parsed = JSON.parse(payload);
            if (parsed instanceof String) {
                return (String) parsed;
            }
        } catch (Exception ignored) {
        }
        return payload;
    }

    private JSONObject parseTaxPayload(String decrypted) {
        if (StringUtils.isBlank(decrypted)) {
            return new JSONObject();
        }
        String unwrapped = unwrapTaxPayload(decrypted);
        String repaired = repairMalformedTaxJson(unwrapped);
        String sanitized = stripInjectedTaxUuidNoise(repaired, TAX_UUID_KEEP_FIELDS);
        try {
            return parseTaxPayloadInternal(sanitized);
        } catch (JSONException ex) {
            String fallback = stripInjectedTaxUuidNoise(unwrapped, TAX_UUID_KEEP_FIELDS);
            if (!StringUtils.equals(sanitized, fallback)) {
                return parseTaxPayloadInternal(fallback);
            }
            throw ex;
        }
    }

    private JSONObject parseTaxPayloadInternal(String payload) {
        Object parsed = JSON.parse(payload);
        if (parsed instanceof JSONObject) {
            return (JSONObject) parsed;
        }
        if (parsed instanceof String) {
            return JSONObject.parseObject((String) parsed);
        }
        return JSONObject.parseObject(JSON.toJSONString(parsed));
    }

    private String repairMalformedTaxJson(String payload) {
        if (StringUtils.isBlank(payload)) {
            return payload;
        }
        String repaired = payload;
        // For *Date object fields, prefer their paired *DateStr field and downgrade object value to null.
        repaired = repaired.replaceAll("(\"[A-Za-z0-9_]*Date\"\\s*:)\\s*\\{[^{}]*\\}", "$1null");
        repaired = repaired.replaceAll("([\\{,]\\s*\"[^\"]+\")\\s*(?=(\"|\\{|\\[|true|false|null|-?\\d|\\.\\d))", "$1:");
        repaired = repaired.replaceAll("([\\{,]\\s*[A-Za-z_][A-Za-z0-9_]*)\\s*(?=(\"|\\{|\\[|true|false|null|-?\\d|\\.\\d))", "$1:");
        repaired = repaired.replaceAll("(:\\s*)\\.(\\d+)", "$10.$2");
        repaired = repaired.replaceAll("(\"exchangeRate\"\\s*:\\s*)(\\d+\\.\\d{3})\\d*[A-Za-z-][^,}\\]]*(?=\\s*[,}])", "$1$2");
        repaired = repaired.replaceAll("(\"exchangeRate\"\\s*:\\s*\")(\\d+\\.\\d{3})\\d*[A-Za-z-][^\"]*(\")", "$1$2$3");
        repaired = repaired.replaceAll("([\\{,])\\\\[A-Za-z0-9-]{8,}\\\\?\"(?=[A-Za-z_])", "$1\\\\\"");
        return repaired.replaceAll("(\"time\"\\s*:\\s*)([^,}\\]]*[A-Za-z-][^,}\\]]*)(?=\\s*[,}])", "$1null");
    }

    private String stripInjectedTaxUuidNoise(String payload, Set<String> uuidKeepFields) {
        if (StringUtils.isBlank(payload)) {
            return payload;
        }
        if (uuidKeepFields == null || uuidKeepFields.isEmpty()) {
            return TAX_UUID_PATTERN.matcher(payload).replaceAll("");
        }

        Map<String, String> tokenToUuid = new LinkedHashMap<String, String>();
        String protectedPayload = payload;
        for (String field : uuidKeepFields) {
            if (StringUtils.isBlank(field)) {
                continue;
            }
            protectedPayload = protectWhitelistedTaxUuidField(protectedPayload, field, false, tokenToUuid);
            protectedPayload = protectWhitelistedTaxUuidField(protectedPayload, field, true, tokenToUuid);
        }

        String cleaned = TAX_UUID_PATTERN.matcher(protectedPayload).replaceAll("");
        for (Map.Entry<String, String> entry : tokenToUuid.entrySet()) {
            cleaned = cleaned.replace(entry.getKey(), entry.getValue());
        }
        return cleaned;
    }

    private String protectWhitelistedTaxUuidField(String text, String field, boolean escapedJson,
                                                  Map<String, String> tokenToUuid) {
        String prefix = escapedJson
                ? "\\\\\"" + Pattern.quote(field) + "\\\\\"\\s*:\\s*\\\\\""
                : "\"" + Pattern.quote(field) + "\"\\s*:\\s*\"";
        String suffix = escapedJson ? "\\\\\"" : "\"";
        Pattern pattern = Pattern.compile("(" + prefix + ")(" + TAX_UUID_PATTERN.pattern() + ")(" + suffix + ")");
        Matcher matcher = pattern.matcher(text);
        StringBuffer buffer = new StringBuffer();
        while (matcher.find()) {
            String token = TAX_UUID_TOKEN_PREFIX + tokenToUuid.size() + TAX_UUID_TOKEN_SUFFIX;
            tokenToUuid.put(token, matcher.group(2));
            String replacement = matcher.group(1) + token + matcher.group(3);
            matcher.appendReplacement(buffer, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(buffer);
        return buffer.toString();
    }

    protected JSONObject inspectTaxDecryptConsistency(String encrypted, int attempts) throws Exception {
        int repeatCount = Math.max(attempts, 1);
        JSONArray digests = new JSONArray();
        JSONArray lengths = new JSONArray();
        String baseline = null;
        boolean allEqual = true;
        for (int i = 0; i < repeatCount; i++) {
            String decrypted = decryptTaxPayload(encrypted);
            if (i == 0) {
                baseline = decrypted;
            } else if (!StringUtils.equals(baseline, decrypted)) {
                allEqual = false;
            }
            digests.add(buildTaxPayloadDigest(decrypted));
            lengths.add(decrypted == null ? 0 : decrypted.length());
        }
        JSONObject result = new JSONObject();
        result.put("attempts", repeatCount);
        result.put("allEqual", allEqual);
        result.put("digests", digests);
        result.put("lengths", lengths);
        return result;
    }

    private String buildTaxPayloadDigest(String payload) {
        if (payload == null) {
            return null;
        }
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashed = digest.digest(payload.getBytes(StandardCharsets.UTF_8));
            StringBuilder builder = new StringBuilder(hashed.length * 2);
            for (byte item : hashed) {
                builder.append(String.format("%02x", item));
            }
            return builder.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 digest unavailable", e);
        }
    }

    private JSONArray cloneJsonArray(JSONArray rows) {
        if (rows == null) {
            return new JSONArray();
        }
        return JSON.parseArray(rows.toJSONString());
    }

    private JSONObject cloneJsonObject(JSONObject object) {
        if (object == null) {
            return new JSONObject();
        }
        return JSON.parseObject(object.toJSONString());
    }

    private interface TaxPageUrlBuilder {
        String build(int limit, int offset, long timestamp);
    }

    protected String saveFailedTaxPagePayload(TaxQueryTask task, int offset, String payload, Path directory) throws IOException {
        return saveFailedTaxPagePayload(task, offset, payload, directory, "tax-page");
    }

    protected String saveFailedTaxPageEncryptedPayload(TaxQueryTask task, int offset, String payload, Path directory) throws IOException {
        return saveFailedTaxPagePayload(task, offset, payload, directory, "tax-page-encrypted");
    }

    private String saveFailedTaxPayloadByRequestUrl(String prefix, String requestUrl, String payload, Path directory) throws IOException {
        Files.createDirectories(directory);
        String fileName = String.format("%s-%s-%s.json",
                prefix,
                Integer.toHexString(StringUtils.defaultString(requestUrl).hashCode()),
                LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS")));
        Path filePath = directory.resolve(fileName);
        Files.write(filePath, (payload == null ? "" : payload).getBytes(StandardCharsets.UTF_8));
        return filePath.toString().replace("\\", "/");
    }

    private String saveFailedTaxPagePayload(TaxQueryTask task, int offset, String payload, Path directory, String filePrefix) throws IOException {
        Files.createDirectories(directory);
        String fileName = String.format("%s-%s-%s-extendField3-%s-offset-%d-%s.json",
                filePrefix,
                safeFileName(task.getSourceUrl()),
                safeFileName(task.getStatusType()),
                safeFileName(task.getExtendField3()),
                offset,
                LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS")));
        Path filePath = directory.resolve(fileName);
        Files.write(filePath, (payload == null ? "" : payload).getBytes(StandardCharsets.UTF_8));
        return filePath.toString().replace("\\", "/");
    }

    private String buildTaxPayloadPreview(String payload) {
        if (payload == null) {
            return null;
        }
        int maxLength = 600;
        return payload.length() <= maxLength ? payload : payload.substring(0, maxLength);
    }

    private String safeFileName(String value) {
        if (StringUtils.isBlank(value)) {
            return "unknown";
        }
        return value.replaceAll("[^a-zA-Z0-9._-]", "_");
    }

    private String saveTaxSnapshot(String company, JSONObject response) throws IOException {
        Path directory = Paths.get("F:/workspace/rpa_control/docs/tax-sync");
        Files.createDirectories(directory);
        String fileName = TaxDataSupport.buildSnapshotFileName(company, LocalDateTime.now());
        Path filePath = directory.resolve(fileName);
        Files.write(filePath, JSON.toJSONString(response, true).getBytes(StandardCharsets.UTF_8));
        return filePath.toString().replace("\\", "/");
    }

    private String buildTaxItemError(TaxQueryTask task, Exception e) {
        return task.getStatusType() + " " + task.getExtendField3() + " failed: " + e.getMessage();
    }

    private static class TaxPayloadDebugInfo {
        private final String encrypted;
        private final String decrypted;

        private TaxPayloadDebugInfo(String encrypted, String decrypted) {
            this.encrypted = encrypted;
            this.decrypted = decrypted;
        }

        private String getEncrypted() {
            return encrypted;
        }

        private String getDecrypted() {
            return decrypted;
        }
    }
}
