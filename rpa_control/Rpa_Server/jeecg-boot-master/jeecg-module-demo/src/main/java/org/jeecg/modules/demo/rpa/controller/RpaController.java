package org.jeecg.modules.demo.rpa.controller;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.ExecutionException;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.Part;

import com.alibaba.druid.util.StringUtils;
import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.apache.commons.io.FilenameUtils;
import org.apache.tomcat.util.http.fileupload.FileUploadBase;
import org.jeecg.common.api.vo.Result;
import org.jeecg.common.system.vo.DictModel;
import org.jeecg.common.util.PasswordUtil;
import org.jeecg.common.util.SpringContextUtils;

import lombok.extern.slf4j.Slf4j;

import org.jeecg.modules.demo.cardrecord.entity.UserBinding;
import org.jeecg.modules.demo.cardrecord.service.IUserBindingService;
import org.jeecg.modules.demo.cardrecord.constant.ValidateConstant;
import org.jeecg.modules.demo.hezhu.hezhu.entity.Hezhu;
import org.jeecg.modules.demo.overseas.agentclassification.mapper.AgentClassificationMapper;
import org.jeecg.modules.demo.rpa.entity.Rpa;
import org.jeecg.modules.demo.rpa.model.tax.TaxDataRequest;
import org.jeecg.modules.demo.rpa.service.IRpaService;
import org.jeecg.modules.demo.tb.customsdeclaration.entity.CustomsDeclaration;
import org.jeecg.modules.demo.tb.tbdatarecord.entity.TbDataRecord;
import org.jeecg.modules.system.entity.SysUser;
import org.jeecg.modules.utils.common;
import org.jeecg.common.system.base.controller.JeecgController;
import org.jodconverter.DocumentConverter;
import org.jodconverter.office.OfficeException;
import org.python.antlr.ast.Str;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.jeecg.common.aspect.annotation.AutoLog;


/**
 * @Description: 指令中心
 * @Author: jeecg-boot
 * @Date:   2022-10-25
 * @Version: V1.0
 */
@Api(tags="指令中心")
@RestController
@RequestMapping("/rpa")
@Slf4j
public class RpaController extends JeecgController<Rpa, IRpaService> {
	@Autowired
	private IRpaService rpaService;

	@Autowired
	private  DocumentConverter documentConverter;
	@Autowired
	private AgentClassificationMapper agentClassificationMapper;
	@Autowired
	private IUserBindingService userBindingService;

	 @Value(value = "${jeecg.path.upload}")
	 private String uploadpath;

	public  void documentConverterFile(String filePath,String toFilePath) {
		try{
			documentConverter.convert(new File(filePath)).to(new File(toFilePath)).execute();
		}catch (OfficeException e){
			System.out.println(e);
		}
	}
	/**
	 *   common
	 *
	 * @param data
	 * @return
	 */
	@AutoLog(value = "执行sql")
	@ApiOperation(value="执行sql", notes="执行sql")
	@PostMapping(value = "/commonSaveOrUpdate")
	public Result commonSaveOrUpdate(@RequestBody JSONObject data) {
		rpaService.commonSaveOrUpdate(urlTranscoding(data.get("sql")+""));
		return Result.OK("添加成功！");
	}

	 /**
	  *   common
	  *
	  * @param sql
	  * @return
	  */
	 @AutoLog(value = "执行sql")
	 @ApiOperation(value="执行sql", notes="执行sql")
	 @GetMapping(value = "/commonList")
	 public Result commonList(@RequestParam(name="sql",required=true) String sql) {
		 Object d = rpaService.commonList(urlTranscoding(sql));
		 Result result = new Result<>();
		 result.setResult(d);
		 result.setSuccess(true);
		 return result;
	 }
	/**
	 *   common
	 *
	 * @param
	 * @return
	 */
	@AutoLog(value = "getTbData")
	@ApiOperation(value="getTbData", notes="getTbData")
	@GetMapping(value = "/getTbData")
	public Result getTbData(String cardType,String type,String company) {
		Object d = rpaService.getTbData(cardType,type,company);
		Result result = new Result<>();
		result.setResult(d);
		result.setSuccess(true);
		return result;
	}

	/**
	 *   common
	 *
	 * @param
	 * @return
	 */
	@AutoLog(value = "getTbDataNew")
	@ApiOperation(value="getTbDataNew", notes="getTbDataNew")
	@GetMapping(value = "/getTbDataNew")
	public Result getTbData(CustomsDeclaration c) {
		Object d = rpaService.getTbDataNew(c);
		Result result = new Result<>();
		result.setResult(d);
		result.setSuccess(true);
		return result;
	}

	/**
	 *   common
	 *
	 * @param
	 * @return
	 */
	@AutoLog(value = "getTbDataByIdentity")
	@ApiOperation(value="getTbDataByIdentity", notes="getTbDataByIdentity")
	@GetMapping(value = "/getTbDataByIdentity")
	public Result getTbDataByIdentity(String identity,String type) throws Exception {
		Object d = rpaService.getTbDataByIdentity(identity,type);
		Result result = new Result<>();
		result.setResult(d);
		result.setSuccess(true);
		return result;
	}


	/**
	 *   common
	 *
	 * @param
	 * @return
	 */
	@AutoLog(value = "getTbDataByClient")
	@ApiOperation(value="getTbDataByClient", notes="getTbDataByClient")
	@PostMapping(value = "/getTbDataByClient")
	public Result getTbDataByClient(@RequestBody JSONObject c) throws Exception {
		Object d = rpaService.getTbDataByClient(c);
		Result result = new Result<>();
		result.setResult(d);
		result.setSuccess(true);
		return result;
	}
	/**
	 *   common
	 *
	 * @param
	 * @return
	 */
	@AutoLog(value = "getTbDataSync")
	@ApiOperation(value="getTbDataSync", notes="getTbDataSync")
	@PostMapping(value = "/getTbDataSync")
	public Result getTbDataSync(@RequestBody CustomsDeclaration c) throws Exception {
		Object d = rpaService.getTbDataSync(c);
		Result result = new Result<>();
		result.setResult(d);
		result.setSuccess(true);
		return result;
	}

	@AutoLog(value = "getTaxData")
	@ApiOperation(value="getTaxData", notes="getTaxData")
	@PostMapping(value = "/getTaxData")
	public Result getTaxData(@RequestBody TaxDataRequest request) throws Exception {
		Object d = rpaService.getTaxData(request);
		Result result = new Result<>();
		result.setResult(d);
		result.setSuccess(true);
		return result;
	}

	@AutoLog(value = "getTaxDataStatus")
	@ApiOperation(value="getTaxDataStatus", notes="getTaxDataStatus")
	@GetMapping(value = "/getTaxData/status")
	public Result getTaxDataStatus(@RequestParam(name = "jobId") String jobId) throws Exception {
		Object d = rpaService.getTaxDataStatus(jobId);
		Result result = new Result<>();
		result.setResult(d);
		result.setSuccess(true);
		return result;
	}

	@AutoLog(value = "getTaxDataResult")
	@ApiOperation(value="getTaxDataResult", notes="getTaxDataResult")
	@GetMapping(value = "/getTaxData/result")
	public Result getTaxDataResult(@RequestParam(name = "jobId") String jobId,
								   @RequestParam(name = "sourceUrl") String sourceUrl,
								   @RequestParam(name = "extendField3") String extendField3,
								   @RequestParam(name = "pageNo", required = false) Integer pageNo,
								   @RequestParam(name = "pageSize", required = false) Integer pageSize) throws Exception {
		Object d = rpaService.getTaxDataResult(jobId, sourceUrl, extendField3, pageNo, pageSize);
		Result result = new Result<>();
		result.setResult(d);
		result.setSuccess(true);
		return result;
	}
	/**
	 *   common
	 *
	 * @param
	 * @return
	 */
	@AutoLog(value = "getCustomInfo")
	@ApiOperation(value="getCustomInfo", notes="getCustomInfo")
	@GetMapping(value = "/getCustomInfo")
	public Result getCustomInfo(String mainNo,String type) throws Exception {
		Object d = rpaService.getCustomInfo(mainNo,type);
		Result result = new Result<>();
		result.setResult(d);
		result.setSuccess(true);
		return result;
	}
	 /**
	  *   common
	  *
	  * @param sql
	  * @return
	  */
	 @AutoLog(value = "执行sql")
	 @ApiOperation(value="执行sql", notes="执行sql")
	 @GetMapping(value = "/commonOne")
	 public Result commonOne(@RequestParam(name="sql",required=true) String sql) {
		 Object d = rpaService.commonOne(urlTranscoding(sql));
		 Result result = new Result<>();
		 result.setResult(d);
		 result.setSuccess(true);
		 return result;
	 }

	/**
	 *   common
	 *
	 * @param code
	 * @return
	 */
	@AutoLog(value = "查询字典")
	@ApiOperation(value="查询字典", notes="查询字典")
	@GetMapping(value = "/queryDictItemsByCode")
	public Result queryDictItemsByCode(@RequestParam(name="code",required=true) String code) {
		List<DictModel> d = rpaService.queryDictItemsByCode(code);
		Result result = new Result<>();
		result.setResult(d);
		result.setSuccess(true);
		return result;
	}



	 /**
	  *   commonRpaSave
	  *
	  * @param data
	  * @return
	  */
	 @AutoLog(value = "commonRpaSave")
	 @ApiOperation(value="commonRpaSave", notes="执行sql")
	 @PostMapping(value = "/commonRpaSave")
	 public Result commonRpaSave(@RequestBody JSONObject data,HttpServletRequest request) throws IOException {
		 rpaService.commonRpaSave(data);
		 return Result.OK("添加成功！");
	 }


	 public static String urlTranscoding(String sql){
	 	return sql.replace("%2B","+").replace("%26","&").replace("%23","#").replace("%25","%").replace("%3F","?").replace("%2F","/");
	 }

	 /**
	  *getThirdParties
	  *
	  * @param
	  * @return
	  */
	 @AutoLog(value = "getThirdParties")
	 @ApiOperation(value="getThirdParties", notes="getThirdParties")
	 @RequestMapping(value = "/getThirdParties")
	 public Result getThirdParties(@RequestBody JSONObject data,HttpServletResponse response,HttpServletRequest request) throws Exception {
		 Object d = rpaService.getThirdParties(data);
		 Result result = new Result<>();
		 result.setResult(d);
		 result.setSuccess(true);
		 return result;
	 }
	/**
	 *getThirdFile
	 *
	 * @param
	 * @return
	 */
	@AutoLog(value = "getThirdFile")
	@ApiOperation(value="getThirdFile", notes="getThirdFile")
	@RequestMapping(value = "/getThirdFile")
	public Result getThirdFile(@RequestBody JSONObject data,HttpServletResponse response,HttpServletRequest request) throws IOException {
		// 1-1 报关单pdf 1-2 目的地查验pdf 1-3 口岸查验pdf 1-4 放行单pdf 1-5 手册pdf 1-6 手册excel 1-7 外发加工pdf  1-8 商检危险品pdf 1-9 商检非危险品pdf
		Object  inStream = rpaService.getThirdFile(data);
		Result result = new Result<>();

		result.setSuccess(true);
		if(inStream!=null){
			System.out.println(new Date());
			if (inStream instanceof String) {
				result.setResult(inStream);
			}else {
				byte[] bytes = (byte[]) inStream; // 读取完整二进制
				try (OutputStream out = response.getOutputStream()) {
					out.write(bytes);
					out.flush();
				}
				return null;
			}
		}
		return result;
	}
	// 获取上传文件的文件名aa
	private String getFileName(Part part) {
		String contentDisposition = part.getHeader("content-disposition");
		String fileName = part.getSubmittedFileName();
		List<String> l = Arrays.asList(fileName.split("\\\\"));
		fileName = FilenameUtils.getName(fileName);
		return fileName;
//		String[] tokens = contentDisposition.split(";");
//		for (String token : tokens) {
//			if (token.trim().startsWith("filename")) {
//				String fileName = "";
//				if(token.contains("filename*=utf-8''")){
//					fileName = token.replace("filename*=utf-8''","");
//				}else{
//					fileName = token.substring(token.indexOf("=") + 2, token.length() - 1);
//				}
//				List<String> l = Arrays.asList(fileName.split("\\\\"));
//				return l.get(l.size()-1);
//			}
//		}
	}

	/**
	 *convertFile
	 *
	 * @param
	 * @return
	 */
	@AutoLog(value = "convertFile")
	@ApiOperation(value="convertFile", notes="convertFile")
	@RequestMapping(value = "/convertFile")
	public Result convertFile(@RequestBody JSONObject data) {
		String file = data.getString("file");
		String toFile = data.getString("toFile");
		documentConverterFile(file,toFile);
		Result result = new Result<>();
		result.setSuccess(true);
		result.setResult(toFile);
		return result;
	}

	/**
	 *convertFile
	 *
	 * @param
	 * @return
	 */
	@AutoLog(value = "simulateRPA")
	@ApiOperation(value="simulateRPA", notes="simulateRPA")
	@RequestMapping(value = "/simulateRPA")
	public Result simulateRPA(@RequestBody JSONObject data) throws InterruptedException {
		//type 1为查询并返回结果, 1 为查到结果存到redis 3 为查询redis队列
		Object d= rpaService.simulateRPA(data);
		Result result = new Result<>();
		result.setSuccess(true);
		result.setResult(d);
		return result;
	}
	/**
	 *convertFile
	 *
	 * @param
	 * @return
	 */
	@AutoLog(value = "convertFileStream")
	@ApiOperation(value="convertFileStream", notes="convertFileStream")
	@RequestMapping(value = "/convertPdfFileStream")
	public Result convertFileStream(HttpServletResponse response,HttpServletRequest request) throws ServletException, IOException {
		// 获取所有上传的文件部分
		Collection<Part> parts = request.getParts();
		String file = "";
		// 迭代处理每个文件部分
		for (Part part : parts) {
			if (part.getName().contains("file")) {
				// 获取上传文件的文件名
				String fileName = getFileName(part);
				fileName = fileName.trim();
				if(fileName.length()>200){
					fileName = fileName.substring(fileName.length()-150);
				}
				fileName = common.getFileNewName(fileName);
				// 获取上传文件的输入流
				InputStream inputStream = part.getInputStream();
				// 创建输出流将文件保存到服务器
				System.out.println("c:/" + fileName);
				OutputStream outputStream = new FileOutputStream("c:\\" + fileName); // 替换为要保存文件的路径
				// 将上传的文件写入到输出流中
				byte[] buffer = new byte[4096];
				int bytesRead;
				while ((bytesRead = inputStream.read(buffer)) != -1) {
					outputStream.write(buffer, 0, bytesRead);
				}

				// 关闭输入输出流
				inputStream.close();
				outputStream.close();
				file = "c:/" + fileName;
			}
		}
		String toFile ="C:\\"+UUID.randomUUID()+".pdf";
		documentConverterFile(file,toFile);
		// 设置输出的格式
		response.setContentType( "application/pdf");
		// 读取文件并写入响应流
		try (FileInputStream fileInputStream = new FileInputStream(toFile);
			 OutputStream outputStream = response.getOutputStream()) {
			byte[] buffer = new byte[1024];
			int bytesRead;
			while ((bytesRead = fileInputStream.read(buffer)) != -1) {
				outputStream.write(buffer, 0, bytesRead);
			}
			outputStream.flush();
		} catch (IOException e) {
			System.out.println(e.getMessage());
		}finally {
			common.deleteFile(toFile);
			common.deleteFile(file);
		}
		return null;
	}
	/**
	 *loadPythonFile
	 *s
	 * @param
	 * @return
	 */
	@AutoLog(value = "loadPythonFile")
	@ApiOperation(value="loadPythonFile", notes="loadPythonFile")
	@RequestMapping(value = "/loadPythonFile")
	public Result loadPythonFile(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException, ExecutionException, InterruptedException {
		Result result = new Result<>();
		//验证版本
		String versionFlag = request.getParameter("version_flag");
		if(StringUtils.isEmpty(versionFlag)){
			return  result.error500(ValidateConstant.VERSION_ERROR);
		}
		Map d = null;
		List<String> files = new ArrayList();
		Exception error = null;
//		try {
		JSONObject params = new JSONObject();
		// 获取所有上传的文件部分
		Collection<Part> parts = request.getParts();

//		List<DictModel> dicts = agentClassificationMapper.queryDictItemsByCode("file_extra_name");
		// 迭代处理每个文件部分
		for (Part part : parts) {
			if (!part.getName().contains("file")) {
				String paramName = part.getName();
				String paramValue = request.getParameter(paramName);
				params.put(paramName, paramValue);
			}else{
				// 获取上传文件的文件名
				String fileName = getFileName(part);
				fileName = fileName.trim();
				String fType = common.getFileType(fileName);
				String extra = "";

				if (fileName.contains("needocr")){
					extra += "needocr";
				}
				if (fileName.contains("selectPdf")){
					extra += "selectPdf";
				}
				if (fileName.contains("wuliuexceltopdf")){
					extra += "wuliuexceltopdf";
				}
				if (fileName.contains("exceltopdf")){
					extra += "exceltopdf";
				}
				if (fileName.contains("deepseek")){
					extra += "deepseek";
				}
				if (fileName.contains("ceshi")&&".txt".equals(fType)){
					extra += "ceshi";
				}
				fileName = extra+UUID.randomUUID()+fType;
//				if(fileName.length()>200){
//					fileName = fileName.substring(fileName.length()-150);
//				}
//				fileName = common.getFileNewName(fileName);
				// 获取上传文件的输入流
				InputStream inputStream = part.getInputStream();
				// 创建输出流将文件保存到服务器
				System.out.println("c:/" + fileName);
				OutputStream outputStream = new FileOutputStream("c:\\" + fileName); // 替换为要保存文件的路径

				// 将上传的文件写入到输出流中
				byte[] buffer = new byte[4096];
				int bytesRead;
				while ((bytesRead = inputStream.read(buffer)) != -1) {
					outputStream.write(buffer, 0, bytesRead);
				}

				// 关闭输入输出流
				inputStream.close();
				outputStream.close();
				files.add("c:/" + fileName);
			}
		}
		System.out.println(new Date());
		d = rpaService.getFileContent(files,params);
		System.out.println(new Date());
//		} catch (Exception exception) {
//			error = exception;
//			System.out.println(exception.getMessage());
//		}
		for (int i = 0; i < files.size(); i++) {
			common.deleteFile(files.get(i));
		}
		result.setSuccess(true);
		if (error!=null){
			result.setSuccess(false);
			result.setResult(error.getMessage());
		}else if (d==null){
			result.setSuccess(false);
			result.setResult("请先设置模板");
		}else{
			result.setResult(d);
		}
		return result;
	}

	/**
	 *loadPythonFile
	 *s
	 * @param
	 * @return
	 */
	@AutoLog(value = "getOcrResult")
	@ApiOperation(value="getOcrResult", notes="getOcrResult")
	@RequestMapping(value = "/getOcrResult")
	public Result getOcrResult(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException, ExecutionException, InterruptedException {
		Result result = new Result<>();
		//验证版本
		String versionFlag = request.getParameter("version_flag");
		if(StringUtils.isEmpty(versionFlag)){
			return  result.error500(ValidateConstant.VERSION_ERROR);
		}
		String d = "";
		List<String> files = new ArrayList();
		Exception error = null;
//		try {
		JSONObject params = new JSONObject();
		// 获取所有上传的文件部分
		Collection<Part> parts = request.getParts();

		// 迭代处理每个文件部分
		for (Part part : parts) {
			if (!part.getName().contains("file")) {
				String paramName = part.getName();
				String paramValue = request.getParameter(paramName);
				params.put(paramName, paramValue);
			}else{
				// 获取上传文件的文件名
				String fileName = getFileName(part);
				fileName = fileName.trim();
				if(fileName.length()>200){
					fileName = fileName.substring(fileName.length()-150);
				}
				fileName = common.getFileNewName(fileName);
				// 获取上传文件的输入流
				InputStream inputStream = part.getInputStream();
				// 创建输出流将文件保存到服务器c
				System.out.println("c:/" + fileName);
				OutputStream outputStream = new FileOutputStream("c:\\" + fileName); // 替换为要保存文件的路径

				// 将上传的文件写入到输出流中
				byte[] buffer = new byte[4096];
				int bytesRead;
				while ((bytesRead = inputStream.read(buffer)) != -1) {
					outputStream.write(buffer, 0, bytesRead);
				}

				// 关闭输入输出流
				inputStream.close();
				outputStream.close();
				files.add("c:/" + fileName);
			}
		}
		System.out.println(new Date());
		d = rpaService.getOcrContent(files,params);
		System.out.println(new Date());
		for (int i = 0; i < files.size(); i++) {
			common.deleteFile(files.get(i));
		}
		result.setSuccess(true);
		if (error!=null){
			result.setSuccess(false);
			result.setResult(error.getMessage());
		}else if (d==null){
			result.setSuccess(false);
			result.setResult("请先设置模板");
		}else{
			result.setResult(d);
		}
		return result;
	}
	/**
	 *ocr
	 *
	 * @param
	 * @return
	 */
	@AutoLog(value = "ocr")
	@ApiOperation(value="ocr", notes="ocr")
	@RequestMapping(value = "/ocr")
	public Result ocr(@RequestBody JSONObject data) throws IOException {
		Integer type = (Integer)data.get("type");
		Object d = "";
		if(type==3){
			d = common.base64OcrDistance(data,type);
		}else if(type==2){
			d = common.base64Ocr(data.get("base64")+"",type);
		}
		Result result = new Result<>();
		result.setResult(d);
		result.setSuccess(true);
		return result;
	}

}
