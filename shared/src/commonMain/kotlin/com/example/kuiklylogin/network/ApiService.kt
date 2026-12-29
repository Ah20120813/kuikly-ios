package com.example.kuiklylogin.network

import com.tencent.kuikly.core.nvi.serialization.json.JSONArray
import com.tencent.kuikly.core.nvi.serialization.json.JSONObject
import com.example.kuiklylogin.model.*
import com.example.kuiklylogin.storage.PlanCacheDb

/** 从列表跳转到详情 / 审核 / 选人页时携带的业务上下文 */
data class ExamineContext(
    val id: Long = 0L,
    val status: String = "",
    val processInstanceId: String = "",
    val infoDeptId: String = "",
    val infoDeptName: String = "",
    val dispatchId: String = "",
    val dayNo: String = "",
    val sourceType: String = "",
    val sourceId: Long = 0L,
    val disGroupIds: List<Long> = emptyList(),
    val btPerm: String = "",
    val btName: String = "",
    val objList: List<ExamineObj> = emptyList()
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("ID", id)
        put("FSTATUS", status)
        put("FPROCESS_INSTANCE_ID", processInstanceId)
        put("FINFO_DEPT_ID", infoDeptId)
        put("FINFO_DEPT_NAME", infoDeptName)
        put("FDISPATCH_ID", dispatchId)
        put("FDAY_NO", dayNo)
        put("FSOURCE_TYPE", sourceType)
        put("FSOURCE_ID", sourceId)
        val arr = JSONArray()
        for (gid in disGroupIds) arr.put(gid)
        put("FDIS_GROUP_IDS", arr)
        put("FBT_PERM", btPerm)
        put("FBT_NAME", btName)
        val objs = JSONArray()
        for (o in objList) {
            objs.put(JSONObject().put("OBJ_ID", o.objId).put("OBJ_NAME", o.objName))
        }
        put("OBJ_LIST", objs)
    }

    companion object {
        fun fromJson(json: JSONObject?): ExamineContext {
            if (json == null) return ExamineContext()
            val objList = jsonObjects(json.optJSONArray("OBJ_LIST")).map {
                ExamineObj(jstr(it, "OBJ_ID"), jstr(it, "OBJ_NAME"))
            }
            return ExamineContext(
                id = jlong(json, "ID"),
                status = jstr(json, "FSTATUS"),
                processInstanceId = jstr(json, "FPROCESS_INSTANCE_ID"),
                infoDeptId = jstr(json, "FINFO_DEPT_ID"),
                infoDeptName = jstr(json, "FINFO_DEPT_NAME"),
                dispatchId = jstr(json, "FDISPATCH_ID"),
                dayNo = jstr(json, "FDAY_NO"),
                sourceType = jstr(json, "FSOURCE_TYPE"),
                sourceId = jlong(json, "FSOURCE_ID"),
                disGroupIds = parseLongList(json.optJSONArray("FDIS_GROUP_IDS")),
                btPerm = jstr(json, "FBT_PERM"),
                btName = jstr(json, "FBT_NAME"),
                objList = objList
            )
        }
    }
}

/** 天窗兑现请求体（维修 / 施工共用） */
data class SkyCashRequest(
    val id: Long = 0L,
    val isZtph: Int = 1,
    val flag: String = "Y",
    val realtimeBegin: String = "",
    val realtimeEnd: String = "",
    val realCompletion: String = "",
    val realDescribe: String = "",
    val realReason: String = ""
) {
    fun toJson(): String = JSONObject().apply {
        put("ID", id)
        put("FIS_ZTPH", isZtph)
        put("FFLAG", flag)
        put("FREALTIME_BEGIN", realtimeBegin)
        put("FREALTIME_END", realtimeEnd)
        put("FREAL_COMPLETION", realCompletion)
        put("FREAL_DESCRIBE", realDescribe)
        put("FREAL_REASON", realReason)
    }.toString()
}

/**
 * 业务接口服务：按接口文档封装全部 7 类共 22 个 POST 接口。
 * 统一通过 ApiClient.postApi 发送并校验业务 code，解析模型后回调 (ApiResult, T?)。
 * 失败时 T 为 null，message 中带服务端 msg 与 code。
 */
class ApiService(val client: ApiClient) {

    private val session: ApiSession
        get() = ApiSession.load(client.pager)

    private fun post(path: String, body: JSONObject, callback: (ApiResult) -> Unit) =
        client.postApi(path, body, callback)

    private fun <T> notify(
        result: ApiResult,
        data: T?,
        callback: (ApiResult, T?) -> Unit
    ) = callback(result, data)

    /**
     * 带本地数据库缓存的读接口：
     * 1) 先同步读取缓存并立即回调（fromCache=true），保证列表页 / 详情页首帧有数据；
     * 2) 再发网络请求，成功后写入缓存并回调最新数据；
     * 3) 网络失败但已有缓存时静默保留缓存，避免错误提示覆盖已展示的数据。
     */
    private fun <T> cachedPost(
        path: String,
        body: JSONObject,
        table: String,
        subKey: String,
        parse: (JSONObject) -> T?,
        callback: (ApiResult, T?) -> Unit
    ) {
        val pager = client.pager
        val cached = PlanCacheDb.load(pager, table, subKey)
        if (cached != null) {
            val cachedData = parse(cached.data)
            if (cachedData != null) {
                callback(ApiResult.Success(cached.data, fromCache = true), cachedData)
            }
        }
        post(path, body) { result ->
            if (result is ApiResult.Success) {
                PlanCacheDb.save(pager, table, subKey, result.data)
                callback(result, parse(result.data))
            } else if (cached == null) {
                callback(result, null)
            }
        }
    }

    /** 审批 / deptUsers 共用的必传操作人字段 */
    private fun examineBase(
        id: Long,
        opinionType: String,
        opinion: String,
        ctx: ExamineContext
    ): JSONObject {
        val s = session
        return JSONObject().apply {
            put("ID", id)
            put("FBT_PERM", ctx.btPerm.ifBlank { s.btPerm })
            put(
                "FBT_NAME",
                ctx.btName.ifBlank { if (opinionType == "Y") "审核" else "退回" }
            )
            put("FOPINION_TYPE", opinionType)
            put("FOPINION", opinion)
            put("FDEPT_ID", s.deptId)
            put("FDEPT_NAME", s.deptName)
            put("FUSER_ID", s.userId)
            put("FUSER_NAME", s.userName)
            put("FYW_TYPE", s.ywType)
            put("FSP_TYPE", s.spType)
            put("FSTATUS", ctx.status.ifBlank { s.status })
            put("FINFO_DEPT_ID", ctx.infoDeptId.ifBlank { s.infoDeptId })
            put("FINFO_DEPT_NAME", ctx.infoDeptName.ifBlank { s.infoDeptName })
            put("FPROCESS_INSTANCE_ID", ctx.processInstanceId.ifBlank { s.processInstanceId })
            val objs = JSONArray()
            for (o in ctx.objList) {
                objs.put(
                    JSONObject()
                        .put("OBJ_ID", o.objId)
                        .put("OBJ_NAME", o.objName)
                )
            }
            put("OBJ_LIST", objs)
        }
    }

    // ==================== 一、日计划 ====================

    /** 1. 获取日计划列表 POST /dayplan/list（本地数据库缓存 + 网络刷新） */
    fun dayPlanList(
        fdate: String = session.effectiveQueryDate,
        pageNo: Int = 1,
        pageSize: Int = 10,
        callback: (ApiResult, PagedResult<DayPlanRow>?) -> Unit
    ) {
        cachedPost(
            path = ApiPaths.DAYPLAN_LIST,
            body = JSONObject()
                .put("FDATE", fdate)
                .put("PAGE_NO", pageNo)
                .put("PAGE_SIZE", pageSize),
            table = PlanCacheDb.TABLE_LIST,
            subKey = "${fdate}_${pageNo}_${pageSize}",
            parse = { parseDayPlanList(it) },
            callback = callback
        )
    }

    /** 2. 获取日计划详情的基本信息 POST /dayplan/getMainInfo（本地缓存） */
    fun dayPlanGetMainInfo(
        id: Long,
        callback: (ApiResult, DayPlanMainInfo?) -> Unit
    ) {
        cachedPost(
            path = ApiPaths.DAYPLAN_GET_MAIN_INFO,
            body = JSONObject().put("ID", id),
            table = PlanCacheDb.TABLE_DETAIL,
            subKey = "$id",
            parse = { parseDayPlanMainInfo(it) },
            callback = callback
        )
    }

    /**
     * 2b. 获取日计划详情原始字段（POST /dayplan/getMainInfo，与基本信息共用缓存）。
     * 与原工程一致：基本信息由 /custom/config 下发的 ffield 动态映射，而不是固定字段。
     */
    fun dayPlanGetMainInfoFields(
        id: Long,
        callback: (ApiResult, Map<String, String>?) -> Unit
    ) {
        cachedPost(
            path = ApiPaths.DAYPLAN_GET_MAIN_INFO,
            body = JSONObject().put("ID", id),
            table = PlanCacheDb.TABLE_DETAIL,
            subKey = "$id",
            parse = { parseMainInfoFields(it) },
            callback = callback
        )
    }

    /** 3. 日计划审批 POST /dayplan/examine */
    fun dayPlanExamine(
        id: Long,
        opinionType: String,
        opinion: String = "",
        ctx: ExamineContext = ExamineContext(),
        callback: (ApiResult, Boolean?) -> Unit
    ) {
        post(ApiPaths.DAYPLAN_EXAMINE, examineBase(id, opinionType, opinion, ctx)) { result ->
            notify(result, if (result is ApiResult.Success) true else null, callback)
        }
    }

    // ==================== 二、派工单 ====================

    /** 4. 获取派工单列表 POST /workOrder/list */
    fun workOrderList(
        fdate: String = session.effectiveQueryDate,
        pageNo: Int = 1,
        pageSize: Int = 10,
        callback: (ApiResult, PagedResult<WorkOrderRow>?) -> Unit
    ) {
        post(
            ApiPaths.WORK_ORDER_LIST,
            JSONObject()
                .put("FDATE", fdate)
                .put("PAGE_NO", pageNo)
                .put("PAGE_SIZE", pageSize)
        ) { result ->
            val parsed = if (result is ApiResult.Success) parseWorkOrderList(result.data) else null
            notify(result, parsed, callback)
        }
    }

    /** 5. 获取派工单主体单基本信息 POST /workOrder/getMainInfo */
    fun workOrderGetMainInfo(
        id: Long,
        callback: (ApiResult, WorkOrderMainInfo?) -> Unit
    ) {
        post(ApiPaths.WORK_ORDER_GET_MAIN_INFO, JSONObject().put("ID", id)) { result ->
            val parsed = if (result is ApiResult.Success) parseWorkOrderMainInfo(result.data) else null
            notify(result, parsed, callback)
        }
    }

    /** 6. 获取派工单分组单 POST /workOrder/getGroupWorkOrderInfo（本地缓存） */
    fun workOrderGetGroupInfo(
        groupId: Long,
        callback: (ApiResult, GroupWorkOrderInfo?) -> Unit
    ) {
        cachedPost(
            path = ApiPaths.WORK_ORDER_GET_GROUP_INFO,
            body = JSONObject().put("ID", groupId),
            table = PlanCacheDb.TABLE_GROUP,
            subKey = "$groupId",
            parse = { parseGroupWorkOrderInfo(it) },
            callback = callback
        )
    }

    /** 7. 派工单销号 POST /workOrder/xh */
    fun workOrderXh(
        deptId: String,
        deptName: String,
        dispatchId: Long,
        items: List<XhSubmitItem>,
        callback: (ApiResult, Boolean?) -> Unit
    ) {
        val s = session
        val list = JSONArray()
        for (item in items) {
            val o = JSONObject()
                .put("FDISPATCH_DETAIL_ID", item.dispatchDetailId)
                .put("FOBJ_NAME", item.objName)
                .put("FCOMPLETION_STATUS", item.completionStatus)
                .put("FCOMPLETION_DATE", item.completionDate)
                .put("FREAL_REASON", item.realReason)
                .put("FCOMPLETE_PEOPLE_ID", item.completePeopleId)
                .put("FCOMPLETE_PEOPLE_NAME", item.completePeopleName)
                .put("FXH_PERSON_ID", item.xhPersonId.ifBlank { s.userId })
                .put("FXH_PERSON_NAME", item.xhPersonName.ifBlank { s.userName })
            // 完成或完成部分时必传数量
            if (item.completionStatus == "Y" && item.completionTotal.isNotBlank()) {
                o.put("FCOMPLETION_TOTAL", item.completionTotal.toDoubleOrNull() ?: 0.0)
            }
            list.put(o)
        }
        post(
            ApiPaths.WORK_ORDER_XH,
            JSONObject()
                .put("FDEPT_ID", deptId)
                .put("FDEPT_NAME", deptName)
                .put("FDISPATCH_ID", dispatchId)
                .put("LIST", list),
            callback = { result ->
                notify(result, if (result is ApiResult.Success) true else null, callback)
            }
        )
    }

    // ==================== 三、作业管控 ====================

    /** 8. 获取作业管控流程配置 POST /workOrder/getManageConfig */
    fun getManageConfig(
        manageType: String = "",
        callback: (ApiResult, List<ManageConfigStep>?) -> Unit
    ) {
        post(ApiPaths.GET_MANAGE_CONFIG, JSONObject().put("FMANAGE_TYPE", manageType)) { result ->
            val parsed = if (result is ApiResult.Success) parseManageConfig(result.data) else null
            notify(result, parsed, callback)
        }
    }

    /** 9. 作业管控流程数据 POST /workOrder/getSiteWorkControlData */
    fun getSiteWorkControlData(
        groupOrderId: Long,
        callback: (ApiResult, SiteWorkControlData?) -> Unit
    ) {
        post(ApiPaths.GET_SITE_WORK_CONTROL_DATA, JSONObject().put("ID", groupOrderId)) { result ->
            val parsed = if (result is ApiResult.Success) parseSiteWorkControlData(result.data) else null
            notify(result, parsed, callback)
        }
    }

    /** 10 / 11. 更新作业管控流程数据（save 保存文本 / confirm 确认状态） */
    fun saveSiteWorkControlData(
        groupOrderId: Long,
        stepColumn: String,
        operationType: String,
        stepData: JSONObject,
        callback: (ApiResult, Boolean?) -> Unit
    ) {
        val body = JSONObject()
            .put("ID", groupOrderId)
            .put("OPERATION_TYPE", operationType)
            .put(stepColumn, stepData)
        post(ApiPaths.SAVE_SITE_WORK_CONTROL_DATA, body) { result ->
            notify(result, if (result is ApiResult.Success) true else null, callback)
        }
    }

    /**
     * 12. 上传作业管控流程数据（文件）POST /workOrder/uoloadSiteWorkControlFile
     * 注意：该接口为 multipart/form-data，FILE 为二进制文件实体。
     * Kuikly NetworkModule 的 httpRequest 仅支持 JSON 文本参数，无法承载二进制流，
     * 需扩展原生上传 Module（Android OkHttp / iOS URLSession / 鸿蒙 @kit.NetworkKit）
     * 并在宿主注册后接入；此处保留完整参数构造与校验，避免业务层调用散落。
     */
    fun uploadSiteWorkControlFile(
        groupOrderId: Long,
        mediaType: String,
        stepColumn: String,
        stepData: JSONObject,
        filePaths: List<String>,
        callback: (ApiResult, UploadedControlFile?) -> Unit
    ) {
        if (mediaType !in listOf("audio", "video", "pic")) {
            callback(ApiResult.Failure("FMEDIA_TYPE 仅支持 audio / video / pic"), null)
            return
        }
        if (filePaths.isEmpty()) {
            callback(ApiResult.Failure("请选择要上传的文件"), null)
            return
        }
        val body = JSONObject()
            .put("ID", groupOrderId)
            .put("FMEDIA_TYPE", mediaType)
            .put(stepColumn, stepData)
            .put("FILE_PATHS", JSONArray().apply { filePaths.forEach { put(it) } })
        // TODO: 由原生 FileUploadModule 以 multipart/form-data 发送 body 中的字段与文件流，
        //      响应体形如 {code:0, data:{ID,NAME,SIZE,CREATE_TIME,URL,FPRIVATE_TYPE}}。
        callback(
            ApiResult.Failure("文件上传需接入原生 multipart 上传模块（已预留参数构造）"),
            null
        )
    }

    /** 13. 删除作业管控流程数据（文件）POST /workOrder/deleteSiteWorkControlFile */
    fun deleteSiteWorkControlFile(
        groupOrderId: Long,
        fileId: Long,
        stepColumn: String,
        callback: (ApiResult, Boolean?) -> Unit
    ) {
        post(
            ApiPaths.DELETE_SITE_WORK_CONTROL_FILE,
            JSONObject()
                .put("ID", groupOrderId)
                .put("FILE_ID", fileId)
                .put(stepColumn, stepColumn),
            callback = { result ->
                notify(result, if (result is ApiResult.Success) true else null, callback)
            }
        )
    }

    // ==================== 四、天窗计划 ====================

    /** 14. 获取维修天窗计划信息 POST /wxplan/getInfo（本地缓存） */
    fun wxPlanGetInfo(id: Long, callback: (ApiResult, SkyPlanInfo?) -> Unit) {
        cachedPost(
            path = ApiPaths.WXPLAN_GET_INFO,
            body = JSONObject().put("ID", id),
            table = PlanCacheDb.TABLE_SKY,
            subKey = "wx_$id",
            parse = { parseSkyPlanInfo(it, false) },
            callback = callback
        )
    }

    /** 15. 获取施工天窗计划信息 POST /sgplan/getInfo（本地缓存） */
    fun sgPlanGetInfo(id: Long, callback: (ApiResult, SkyPlanInfo?) -> Unit) {
        cachedPost(
            path = ApiPaths.SGPLAN_GET_INFO,
            body = JSONObject().put("ID", id),
            table = PlanCacheDb.TABLE_SKY,
            subKey = "sg_$id",
            parse = { parseSkyPlanInfo(it, true) },
            callback = callback
        )
    }

    private fun cashBody(request: SkyCashRequest): JSONObject = JSONObject().apply {
        put("ID", request.id)
        put("FIS_ZTPH", request.isZtph)
        put("FFLAG", request.flag)
        put("FREALTIME_BEGIN", request.realtimeBegin)
        put("FREALTIME_END", request.realtimeEnd)
        put("FREAL_COMPLETION", request.realCompletion)
        put("FREAL_DESCRIBE", request.realDescribe)
        put("FREAL_REASON", request.realReason)
    }

    /** 16. 维修天窗兑现 POST /wxplan/cash */
    fun wxPlanCash(request: SkyCashRequest, callback: (ApiResult, Boolean?) -> Unit) {
        post(ApiPaths.WXPLAN_CASH, cashBody(request)) { result ->
            notify(result, if (result is ApiResult.Success) true else null, callback)
        }
    }

    /** 17. 施工天窗兑现 POST /sgplan/cash */
    fun sgPlanCash(request: SkyCashRequest, callback: (ApiResult, Boolean?) -> Unit) {
        post(ApiPaths.SGPLAN_CASH, cashBody(request)) { result ->
            notify(result, if (result is ApiResult.Success) true else null, callback)
        }
    }

    // ==================== 五、电气特性测试 ====================

    /** 18. 测试表格下载 POST /elec/getTestTable */
    fun elecGetTestTable(
        meterId: String,
        categoryList: List<String> = emptyList(),
        callback: (ApiResult, List<TestTableCategory>?) -> Unit
    ) {
        val categories = JSONArray()
        categoryList.forEach { categories.put(it) }
        post(
            ApiPaths.ELEC_GET_TEST_TABLE,
            JSONObject()
                .put("FMETER_ID", meterId)
                .put("FCATEGORY_LIST", categories)
        ) { result ->
            val parsed = if (result is ApiResult.Success) parseTestTableCategories(result.data) else null
            notify(result, parsed, callback)
        }
    }

    /** 19. 测试任务结果上传 POST /elec/uploadData */
    fun elecUploadData(
        meterId: String,
        deviceList: List<ElecDeviceRecord>,
        callback: (ApiResult, Int?) -> Unit
    ) {
        val devices = JSONArray()
        for (d in deviceList) {
            val content = JSONArray()
            for (c in d.content) {
                val item = JSONObject()
                    .put("FITEM_ID", c.itemId)
                    .put("FVALUE", c.value)
                if (c.status != null) item.put("FSTATUS", c.status)
                content.put(item)
            }
            devices.put(
                JSONObject()
                    .put("FDEVICE_ID", d.deviceId)
                    .put("FTABLE_ID", d.tableId)
                    .put("FTASK_ID", d.taskId)
                    .put("FTASK_NAME", d.taskName)
                    .put("FSTATION_NAME", d.stationName)
                    .put("FDEVICE_NAME", d.deviceName)
                    .put("FPOSITION", d.position)
                    .put("FTESTER", d.tester)
                    .put("FTEST_TIME", d.testTime)
                    .put("FWEATHER", d.weather)
                    .put("FDISPATCH_ID", d.dispatchId)
                    .put("FDIS_MAIN_ID", d.disMainId)
                    .put("FDAY_ID", d.dayId)
                    .put("FDAY_DETAIL_ID", d.dayDetailId)
                    .put("FCONTENT", content)
            )
        }
        post(
            ApiPaths.ELEC_UPLOAD_DATA,
            JSONObject()
                .put("FMETER_ID", meterId)
                .put("FDEVICE_LIST", devices)
        ) { result ->
            val dataObj = if (result is ApiResult.Success) jobj(result.data, "data") else null
            val count = dataObj?.let { jint(it, "SAVED_COUNT") }
            notify(result, count, callback)
        }
    }

    // ==================== 六、审批 ====================

    /** 20. 审批日志 POST /audit/log */
    fun auditLog(
        ywId: Long,
        infoDeptId: String = "",
        processInstanceId: String = "",
        status: String = "",
        callback: (ApiResult, AuditLogResult?) -> Unit
    ) {
        val s = session
        post(
            ApiPaths.AUDIT_LOG,
            JSONObject()
                .put("FYW_ID", ywId)
                .put("FINFO_DEPT_ID", infoDeptId.ifBlank { s.infoDeptId })
                .put("FPROCESS_INSTANCE_ID", processInstanceId.ifBlank { s.processInstanceId })
                .put("FYW_TYPE", s.ywType)
                .put("FSP_TYPE", s.spType)
                .put("FSTATUS", status.ifBlank { s.status })
        ) { result ->
            val parsed = if (result is ApiResult.Success) parseAuditLog(result.data) else null
            notify(result, parsed, callback)
        }
    }

    /**
     * 21. 获取审批部门/人员信息 POST /audit/deptUsers
     * 响应直接是对象（没有 code/data 包装），故使用 postJson 而非 postApi。
     */
    fun auditDeptUsers(
        id: Long,
        opinionType: String = "Y",
        opinion: String = "",
        ctx: ExamineContext = ExamineContext(),
        callback: (ApiResult, DeptUsersResult?) -> Unit
    ) {
        val body = examineBase(id, opinionType, opinion, ctx)
            .put("FVIEW_ADMIN", false)
        client.postJson(ApiPaths.AUDIT_DEPT_USERS, body) { result ->
            val parsed = if (result is ApiResult.Success) parseDeptUsers(result.data) else null
            notify(result, parsed, callback)
        }
    }

    // ==================== 七、自定义配置 ====================

    /** 22. 自定义配置 POST /custom/config（本地缓存） */
    fun customConfig(
        fmodel: String = "dayPlanApp",
        fkind: String = "Y",
        callback: (ApiResult, List<CustomConfigItem>?) -> Unit
    ) {
        cachedPost(
            path = ApiPaths.CUSTOM_CONFIG,
            body = JSONObject()
                .put("fmodel", fmodel)
                .put("fkind", fkind),
            table = PlanCacheDb.TABLE_CONFIG,
            subKey = "${fmodel}_${fkind}",
            parse = { parseCustomConfig(it) },
            callback = callback
        )
    }
}
