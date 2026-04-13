package org.jeecg.modules.demo.rpa.service;

import com.alibaba.fastjson.JSONObject;
import org.jeecg.common.api.vo.Result;
import org.jeecg.common.system.vo.DictModel;
import org.jeecg.modules.demo.commandcenter.entity.CommandCenter;
import com.baomidou.mybatisplus.extension.service.IService;
import org.jeecg.modules.demo.hezhu.hezhu.entity.Hezhu;
import org.jeecg.modules.demo.rpa.entity.Rpa;
import org.jeecg.modules.demo.rpa.model.tax.TaxDataRequest;
import org.jeecg.modules.demo.tb.customsdeclaration.entity.CustomsDeclaration;
import org.jeecg.modules.demo.tb.tbdatarecord.entity.TbDataRecord;

import javax.script.ScriptException;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;

/**
 * @Description: common
 * @Author: jeecg-boot
 * @Date:   2022-10-25
 * @Version: V1.0
 */
public interface IRpaService extends IService<Rpa> {

    /**
     * commonSaveOrUpdate
     * @param sql
     * @return
     */
    public int commonSaveOrUpdate(String sql);

    /**
     * commonList
     * @param sql
     * @return
     */
    public Object commonList(String sql) ;

    /**
     * commonList
     * @param sql
     * @return
     */
    public Object commonOne(String sql);

    /**
     * commonRpaSave
     * @param data
     * @return
     */
    public int commonRpaSave(JSONObject data) throws IOException;

    /**
     * data
     * @param data
     * @return
     */
    public Object getThirdParties(JSONObject data) throws Exception;


    /**
     * data
     * @param c
     * @return
     */
    public Object getTbDataByClient(JSONObject c) throws Exception;

    /**
     * data
     * @param data
     * @return
     */
    public Object getThirdFile(JSONObject data) throws IOException;


    public List<DictModel> queryDictItemsByCode(String code);
    /**
     * data
     * @param
     * @return
     */
    public List getTbData(String cardType,String type,String company);

    /**
     * data
     * @param
     * @return
     */
    public List getTbDataNew(CustomsDeclaration c);

    /**
     * data
     * @param
     * @return
     */
    public Object getTbDataByIdentity(String identity,String type) throws Exception;

    /**
     * data
     * @param
     * @return
     */
    public Object getCustomInfo(String mainNo,String type) throws Exception;


    /**
     * data
     * @param data
     * @return
     */
    public Map getFileContent(List<String> data,JSONObject d) throws IOException, InterruptedException, ExecutionException;

    /**
     * data
     * @param data
     * @return
     */
    public String getOcrContent(List<String> data,JSONObject d) throws IOException, InterruptedException, ExecutionException;


    /**
     * data
     * @param data
     * @return
     */
    public Object simulateRPA(JSONObject data) throws InterruptedException;

    /**
     * data
     * @param c
     * @return
     */
    public Object getTbDataSync(CustomsDeclaration c) throws Exception;

    public Object getTaxData(TaxDataRequest request) throws Exception;

    public Object getTaxDataStatus(String jobId) throws Exception;

    public Object getTaxDataResult(String jobId, String sourceUrl, String extendField3, Integer pageNo, Integer pageSize) throws Exception;
}
