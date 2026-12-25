package com.example.kuiklylogin.network

import com.tencent.kuikly.core.nvi.serialization.json.JSONArray
import com.tencent.kuikly.core.nvi.serialization.json.JSONObject
import com.example.kuiklylogin.model.*

/** 统一 JSON 安全读取：仅使用 Kuikly JSONObject/JSONArray 基础方法，兼容数字/字符串/空值 */
internal fun jstr(obj: JSONObject?, key: String): String = obj?.optString(key, "") ?: ""
internal fun jlong(obj: JSONObject?, key: String): Long = jstr(obj, key).toLongOrNull() ?: 0L
internal fun jint(obj: JSONObject?, key: String): Int = jstr(obj, key).toIntOrNull() ?: 0
internal fun jfloat(obj: JSONObject?, key: String): Float = jstr(obj, key).toFloatOrNull() ?: 0f
internal fun jbool(obj: JSONObject?, key: String): Boolean {
    val v = jstr(obj, key)
    return v.equals("true", ignoreCase = true) || v == "1" || v.equals("Y", ignoreCase = true)
}
internal fun jobj(obj: JSONObject?, key: String): JSONObject? = obj?.optJSONObject(key)
internal fun jarr(obj: JSONObject?, key: String): JSONArray? = obj?.optJSONArray(key)

/** 兼容 `{code, data:{...}}` 与直接返回业务对象的响应体 */
internal fun payload(root: JSONObject): JSONObject = jobj(root, "data") ?: root

/** 兼容 list / LIST / rows / ROWS / data 等常见分页列表字段名 */
internal fun firstArray(obj: JSONObject?, vararg keys: String): JSONArray? {
    if (obj == null) return null
    for (key in keys) {
        val array = obj.optJSONArray(key)
        if (array != null) return array
    }
    return null
}

internal fun jsonObjects(array: JSONArray?): List<JSONObject> {
    if (array == null) return emptyList()
    val result = mutableListOf<JSONObject>()
    for (i in 0 until array.length()) {
        val item = array.optJSONObject(i)
        if (item != null) result.add(item)
    }
    return result
}

/** 兼容 FSTATION_NAMES 为 JSONArray 或逗号分隔字符串 */
internal fun stringListFrom(value: String, array: JSONArray?): List<String> {
    if (array != null) {
        val out = mutableListOf<String>()
        for (i in 0 until array.length()) {
            val s = array.optString(i, "") ?: ""
            if (s.isNotBlank()) out.add(s)
        }
        if (out.isNotEmpty()) return out
    }
    return value.split(",", "，", "、").map { it.trim() }.filter { it.isNotEmpty() }
}

/** 兼容 data 直接为数组，或 data 对象内包含 list / rows 字段 */
internal fun dataArray(root: JSONObject): List<JSONObject> {
    val direct = firstArray(root, "data", "DATA", "list", "LIST", "rows", "ROWS")
    if (direct != null) return jsonObjects(direct)
    val data = jobj(root, "data")
    if (data == null) return emptyList()
    return jsonObjects(firstArray(data, "list", "LIST", "rows", "ROWS", "data", "DATA"))
}

/** 把 ISO 时间 "2025-09-22T00:00:00" 转为卡片展示 "2025-09-22  00:00-00:00" */
fun formatPlanTime(begin: String, end: String): String {
    val b = begin.replace('T', ' ')
    val e = end.replace('T', ' ')
    if (b.isBlank()) return ""
    val datePart = b.substringBefore(' ').take(10)
    val beginTime = b.substringAfter(' ', "").take(5)
    val endTime = e.substringAfter(' ', "").take(5)
    return if (beginTime.isNotBlank() && endTime.isNotBlank()) {
        "$datePart  $beginTime-$endTime"
    } else {
        datePart
    }
}

// 一、日计划解析

internal fun parseDayPlanList(root: JSONObject): PagedResult<DayPlanRow> {
    val data = payload(root)
    val total = jint(data, "total").takeIf { it > 0 } ?: jint(root, "total")
    val rows = jsonObjects(firstArray(data, "list", "LIST", "rows", "ROWS", "data", "DATA")).map { o ->
        DayPlanRow(
            id = jlong(o, "ID"),
            processInstanceId = jstr(o, "FPROCESS_INSTANCE_ID"),
            workshopName = jstr(o, "FWORKSHOP_NAME"),
            workareaName = jstr(o, "FWORKAREA_NAME"),
            workareaId = jstr(o, "FWORKAREA_ID"),
            stationNames = stringListFrom(jstr(o, "FSTATION_NAMES"), jarr(o, "FSTATION_NAMES")),
            workKind = jstr(o, "FWORK_KIND"),
            dispatchLevel = jstr(o, "FDISPATCH_LEVEL"),
            timeBegin = jstr(o, "FTIME_BEGIN"),
            timeEnd = jstr(o, "FTIME_END"),
            dayNo = jstr(o, "FDAY_NO"),
            status = jstr(o, "FSTATUS"),
            sourceType = jstr(o, "FSOURCE_TYPE"),
            sourceId = jlong(o, "FSOURCE_ID"),
            dispatchId = jstr(o, "FDISPATCH_ID"),
            dispatchNo = jstr(o, "FDISPATCH_NO"),
            disGroupIds = parseLongList(jarr(o, "FDIS_GROUP_IDS"))
        )
    }
    return PagedResult(total, rows)
}

/** 解析 [2001, 2002] 形式的数字数组；JSONArray.optLong 不存在时回退到字符串解析 */
fun parseLongList(array: JSONArray?): List<Long> {
    if (array == null) return emptyList()
    val out = mutableListOf<Long>()
    for (i in 0 until array.length()) {
        val s = array.optString(i, "") ?: ""
        s.toLongOrNull()?.let { out.add(it) }
    }
    return out
}

internal fun parseDayPlanMainInfo(root: JSONObject): DayPlanMainInfo {
    val o = payload(root)
    return DayPlanMainInfo(
        id = jlong(o, "ID"),
        workshopName = jstr(o, "FWORKSHOP_NAME"),
        workareaName = jstr(o, "FWORKAREA_NAME"),
        stationNames = stringListFrom(jstr(o, "FSTATION_NAMES"), jarr(o, "FSTATION_NAMES")),
        date = jstr(o, "FDATE"),
        dayNo = jstr(o, "FDAY_NO"),
        timeBegin = jstr(o, "FTIME_BEGIN"),
        timeEnd = jstr(o, "FTIME_END"),
        workKind = jstr(o, "FWORK_KIND"),
        dispatchLevel = jstr(o, "FDISPATCH_LEVEL"),
        chargePerson = jstr(o, "FCHARGEPERSON"),
        isLs = jstr(o, "FIS_LS"),
        stationName = jstr(o, "FSTATION_NAME"),
        lineName = jstr(o, "FLINE_NAME"),
        xb = jstr(o, "FXB"),
        projectNo = jstr(o, "FPROJECT_NO"),
        remark = jstr(o, "REMARK"),
        attachments = jsonObjects(jarr(o, "FATTACHMENT_LIST")).map {
            DayPlanAttachment(jstr(it, "FNAME"), jstr(it, "FURL"))
        },
        details = jsonObjects(jarr(o, "FDETAIL_LIST")).map {
            DayPlanDetailRow(
                workType = jstr(it, "FWORKTYPE"),
                level = jstr(it, "FLEVEL"),
                stationName = jstr(it, "FSTATION_NAME"),
                location = jstr(it, "FLOCATION"),
                task = jstr(it, "FTASK"),
                content = jstr(it, "FCONTENT"),
                particulars = jstr(it, "FPARTICULARS"),
                controlType = jstr(it, "FCONTROL_TYPE"),
                objName = jstr(it, "FOBJ_NAME"),
                qty = jint(it, "FQTY"),
                unit = jstr(it, "FUNIT"),
                sourceType = jstr(it, "FSOURCE_TYPE")
            )
        }
    )
}

// 二、派工单解析

internal fun parseWorkOrderList(root: JSONObject): PagedResult<WorkOrderRow> {
    val data = payload(root)
    val rows = jsonObjects(firstArray(data, "list", "LIST", "rows", "ROWS", "data", "DATA")).map { o ->
        WorkOrderRow(
            id = jlong(o, "ID"),
            dispatchNo = jstr(o, "FDISPATCH_NO"),
            dayId = jlong(o, "FDAY_ID"),
            workshopId = jstr(o, "FWORKSHOP_ID"),
            workshopName = jstr(o, "FWORKSHOP_NAME"),
            workareaId = jstr(o, "FWORKAREA_ID"),
            workareaName = jstr(o, "FWORKAREA_NAME"),
            stationNames = jstr(o, "FSTATION_NAMES"),
            status = jstr(o, "FSTATUS"),
            xhStatus = jstr(o, "FXH_STATUS"),
            flag = jstr(o, "FFLAG"),
            workKind = jstr(o, "FWORK_KIND"),
            dispatchLevel = jstr(o, "FDISPATCH_LEVEL"),
            sourceType = jstr(o, "FSOURCE_TYPE"),
            sourceId = jlong(o, "FSOURCE_ID"),
            timeBegin = jstr(o, "FTIME_BEGIN"),
            timeEnd = jstr(o, "FTIME_END"),
            taskSource = jstr(o, "FTASK_SOURCE"),
            disGroupIds = parseLongList(jarr(o, "FDIS_GROUP_IDS"))
        )
    }
    return PagedResult(jint(data, "total"), rows)
}

internal fun parseWorkOrderMainInfo(root: JSONObject): WorkOrderMainInfo {
    val o = jobj(root, "data") ?: return WorkOrderMainInfo()
    return WorkOrderMainInfo(
        id = jlong(o, "ID"),
        dispatchNo = jstr(o, "FDISPATCH_NO"),
        dayId = jlong(o, "FDAY_ID"),
        workKind = jstr(o, "FWORK_KIND"),
        dispatchLevel = jstr(o, "FDISPATCH_LEVEL"),
        xb = jstr(o, "FXB"),
        workareaId = jstr(o, "FWORKAREA_ID"),
        workareaName = jstr(o, "FWORKAREA_NAME"),
        stationNames = jstr(o, "FSTATION_NAMES"),
        date = jstr(o, "FDATE"),
        stationName = jstr(o, "FSTATION_NAME"),
        taskSource = jstr(o, "FTASK_SOURCE"),
        timeBegin = jstr(o, "FTIME_BEGIN"),
        timeEnd = jstr(o, "FTIME_END"),
        status = jstr(o, "FSTATUS"),
        xhStatus = jstr(o, "FXH_STATUS"),
        flag = jstr(o, "FFLAG"),
        chargePerson = jstr(o, "FCHARGEPERSON"),
        remark = jstr(o, "REMARK")
    )
}

internal fun parseGroupWorkOrderInfo(root: JSONObject): GroupWorkOrderInfo {
    val o = jobj(root, "data") ?: return GroupWorkOrderInfo()
    return GroupWorkOrderInfo(
        id = jlong(o, "ID"),
        disMainId = jlong(o, "FDIS_MAIN_ID"),
        dayId = jlong(o, "FDAY_ID"),
        manageType = jstr(o, "FMANAGE_TYPE"),
        onChannelNo = jstr(o, "FONCHANNEL_NO"),
        onChannelNo1 = jstr(o, "FONCHANNEL_NO1"),
        csDeptId = jstr(o, "FCSDEPT_ID"),
        csDeptName = jstr(o, "FCSDEPT_NAME"),
        workareaId = jstr(o, "FWORKAREA_ID"),
        workareaName = jstr(o, "FWORKAREA_NAME"),
        chargePerson = jstr(o, "FCHARGEPERSON"),
        watcher = jstr(o, "FWATCHER"),
        workNames = jstr(o, "FWORK_NAMES"),
        linkNames = jstr(o, "FLINK_NAMES"),
        protectNames = jstr(o, "FPROTECT_NAMES"),
        toolList = jsonObjects(jarr(o, "FTOOL_LIST")).map {
            ToolItem(jstr(it, "FTYPE"), jstr(it, "FNAME"), jstr(it, "FSDQTYS"))
        },
        danger5Name = jstr(o, "FDANGER5_NAME"),
        danger1Name = jstr(o, "FDANGER1_NAME"),
        danger2Name = jstr(o, "FDANGER2_NAME"),
        danger3Name = jstr(o, "FDANGER3_NAME"),
        details = jsonObjects(jarr(o, "FDETAIL_LIST")).map {
            GroupDetailRow(
                id = jlong(it, "ID"),
                stationName = jstr(it, "FSTATION_NAME"),
                workType = jstr(it, "FWORKTYPE"),
                task = jstr(it, "FTASK"),
                content = jstr(it, "FCONTENT"),
                particulars = jstr(it, "FPARTICULARS"),
                objId = jstr(it, "FOBJ_ID"),
                objName = jstr(it, "FOBJ_NAME"),
                qty = jint(it, "FQTY"),
                workIds = jstr(it, "FWORK_IDS"),
                workNames = jstr(it, "FWORK_NAMES"),
                checkPeopleIds = jstr(it, "FCHECK_PEOPLE_IDS"),
                checkPeopleNames = jstr(it, "FCHECK_PEOPLE_NAMES"),
                groupId = jstr(it, "FGROUP_ID"),
                isWork = jstr(it, "FISWORK"),
                xhStatus = jstr(it, "FXH_STATUS"),
                flag = jstr(it, "FFLAG"),
                electemplateIds = jstr(it, "FELECTEMPLATE_IDS"),
                electemplateNames = jstr(it, "FELECTEMPLATE_NAMES"),
                dayDetailId = jlong(it, "FDAY_DETAIL_ID")
            )
        }
    )
}

// 三、作业管控解析

internal fun parseManageConfig(root: JSONObject): List<ManageConfigStep> =
    dataArray(root).map { o ->
        // optJSONArray 兼容 FTEXT_INFO 为 JSONArray 或 "[{...}]" 字符串
        val columns = jsonObjects(jarr(o, "FTEXT_INFO")).map {
            TextInfoColumn(jstr(it, "NAME"), jstr(it, "COLUMN_NAME"), jint(it, "MAX_LENGTH"))
        }
        ManageConfigStep(
            id = jstr(o, "ID"),
            manageType = jstr(o, "FMANAGE_TYPE"),
            name = jstr(o, "FNAME"),
            sort = jint(o, "FSORT"),
            type = jstr(o, "FTYPE"),
            column = jstr(o, "FCOLUMN"),
            textInfo = columns
        )
    }

internal fun parseMediaFiles(array: JSONArray?): List<MediaFile> =
    jsonObjects(array).map {
        MediaFile(
            fileId = jstr(it, "fileId"),
            uploader = jstr(it, "uploader"),
            uploadTime = jstr(it, "uoloadTime").ifBlank { jstr(it, "uploadTime") },
            fileName = jstr(it, "fileName"),
            fileUrl = jstr(it, "fileUrl")
        )
    }

internal fun parseStepControlData(o: JSONObject?): StepControlData {
    if (o == null) return StepControlData()
    val textObj = jobj(o, "text")
    val textMap = mutableMapOf<String, String>()
    if (textObj != null) {
        val keys = textObj.keys()
        while (keys.hasNext()) {
            val key = keys.next() as String
            textMap[key] = jstr(textObj, key)
        }
    }
    return StepControlData(
        picFiles = parseMediaFiles(jarr(o, "picFiles")),
        audioFiles = parseMediaFiles(jarr(o, "audioFiles")),
        videoFiles = parseMediaFiles(jarr(o, "videoFiles")),
        text = textMap,
        updateTime = jstr(o, "updateTime"),
        updater = jstr(o, "updater"),
        checkstatus = jstr(o, "checkstatus"),
        checker = jstr(o, "checker"),
        checkeTime = jstr(o, "checkeTime")
    )
}

internal fun parseSiteWorkControlData(root: JSONObject): SiteWorkControlData {
    val o = jobj(root, "data") ?: return SiteWorkControlData()
    val fcexp = jobj(o, "FCEXP")
    val steps = mutableMapOf<String, StepControlData>()
    if (fcexp != null) {
        val keys = fcexp.keys()
        while (keys.hasNext()) {
            val key = keys.next() as String
            steps[key] = parseStepControlData(jobj(fcexp, key))
        }
    }
    return SiteWorkControlData(jlong(o, "ID"), steps)
}

internal fun parseUploadedControlFile(root: JSONObject): UploadedControlFile {
    val o = jobj(root, "data") ?: return UploadedControlFile()
    return UploadedControlFile(
        id = jlong(o, "ID"),
        name = jstr(o, "NAME"),
        size = jlong(o, "SIZE"),
        createTime = jstr(o, "CREATE_TIME"),
        url = jstr(o, "URL"),
        fprivateType = jstr(o, "FPRIVATE_TYPE")
    )
}

// 四、天窗计划解析

internal fun parseSkyPlanInfo(root: JSONObject, construction: Boolean): SkyPlanInfo {
    val o = jobj(root, "data") ?: return SkyPlanInfo(isConstruction = construction)
    return SkyPlanInfo(
        csDeptName = jstr(o, "FCSDEPT_NAME"),
        date = jstr(o, "FDATE"),
        monthNo = jstr(o, "FMONTHNO"),
        planNo = jstr(o, "FPLANNO"),
        time = jstr(o, "FTIME"),
        level = jstr(o, "FLEVEL"),
        status = jstr(o, "FSTATUS"),
        lineType = jstr(o, "FLINE_TYPE"),
        place = jstr(o, "FPLACE"),
        xb = jstr(o, "FXB"),
        stationName = jstr(o, "FSTATION_NAME"),
        applyDept = jstr(o, "FAPPLYDEPT"),
        section = jstr(o, "FSECTION"),
        gtpt = jstr(o, "FGTPT"),
        project = jstr(o, "FPROJECT"),
        skyType = jstr(o, "FSKYTYPE"),
        sgKm = jstr(o, "FSG_KM"),
        sgContent = jstr(o, "FSG_CONTENT"),
        driveResCard = jstr(o, "FDRIVE_RES_CARD"),
        chargePerson = jstr(o, "FCHARGEPERSON"),
        ztph = jstr(o, "FZTPH"),
        sgType = jstr(o, "FSG_TYPE"),
        sgOrg = jstr(o, "FSG_ORG"),
        person = jstr(o, "FPERSON"),
        concertDept = jstr(o, "FCONCERTDEPT"),
        speedMode = jbool(o, "FSPEED_MODE"),
        sgtName = jstr(o, "FSGT_NAME"),
        cwdName = jstr(o, "FCWD_NAME"),
        maintenanceType = jstr(o, "FMAINTENANCE_TYPE"),
        remark = jstr(o, "REMARK"),
        flag = jstr(o, "FFLAG"),
        command = jstr(o, "FCOMMAND"),
        realtimeBegin = jstr(o, "FREALTIME_BEGIN"),
        realtimeEnd = jstr(o, "FREALTIME_END"),
        realtimeMinutes = jstr(o, "FREALTIME_MINUTES"),
        realCompletion = jstr(o, "FREAL_COMPLETION"),
        realDescribe = jstr(o, "FREAL_DESCRIBE"),
        realReason = jstr(o, "FREAL_REASON"),
        isConstruction = construction
    )
}

// 五、电气特性测试解析

internal fun parseTestTableCategories(root: JSONObject): List<TestTableCategory> {
    val data = jobj(root, "data") ?: return emptyList()
    return jsonObjects(jarr(data, "FCATEGORY_LIST")).map { c ->
        TestTableCategory(
            categoryId = jstr(c, "FCATEGORY_ID"),
            categoryName = jstr(c, "FCATEGORY_NAME"),
            tables = jsonObjects(jarr(c, "FTABLE_LIST")).map { t ->
                TestTable(
                    tableId = jlong(t, "FTABLE_ID"),
                    tableName = jstr(t, "FTABLE_NAME"),
                    latestVersion = jint(t, "FLATEST_VERSION"),
                    tableHash = jstr(t, "FTABLE_HASH"),
                    tableDesc = jstr(t, "FTABLE_DESC"),
                    columns = jsonObjects(jarr(t, "FCONTENT_LIST")).map { col ->
                        TestTableColumn(
                            colNo = jint(col, "FCOL_NO"),
                            itemId = jstr(col, "FITEM_ID"),
                            name = jstr(col, "FNAME"),
                            unit = jstr(col, "FUNIT"),
                            gear = jstr(col, "FGEAR"),
                            std = jstr(col, "FSTD"),
                            colType = jstr(col, "FCOL_TYPE"),
                            fieldKey = jstr(col, "FIELD_KEY")
                        )
                    }
                )
            }
        )
    }
}

// 六、审批解析

internal fun parseAuditLog(root: JSONObject): AuditLogResult {
    val data = payload(root)
    return AuditLogResult(
        logList = jsonObjects(firstArray(data, "LOG_LIST", "logList", "list", "LIST")).map {
            AuditLogEntry(
                userId = jstr(it, "FUSER_ID"),
                userName = jstr(it, "FUSER_NAME"),
                time = jstr(it, "FTIME"),
                deptName = jstr(it, "FDEPT_NAME"),
                deptId = jstr(it, "FDEPT_ID"),
                action = jstr(it, "FACTION"),
                actionInfo = jstr(it, "FACTION_INFO"),
                remark = jstr(it, "REMARK")
            )
        },
        auditList = jsonObjects(jarr(data, "AUDIT_LIST")).map {
            AuditFlowStep(
                ffStatus = jstr(it, "FFSTATUS"),
                seq = jint(it, "FSEQ"),
                btName = jstr(it, "FBTNAME"),
                id = jstr(it, "ID"),
                ftStatus = jstr(it, "FTSTATUS")
            )
        }
    )
}

/** deptUsers 响应直接是对象（无 code / data 包装） */
internal fun parseDeptUsers(root: JSONObject): DeptUsersResult = DeptUsersResult(
    currentHqFlag = jstr(root, "CURRENT_HQ_FLAG"),
    chooseType = jstr(root, "CHOOSE_TYPE"),
    currentHqPersons = jint(root, "CURRENT_HQ_PERSONS"),
    nextHqPersons = jint(root, "NEXT_HQ_PERSONS"),
    nextHqFlag = jstr(root, "NEXT_HQ_FLAG"),
    nextStatus = jstr(root, "NEXT_STATUS"),
    userList = jsonObjects(jarr(root, "USER_LIST")).map {
        AuditUser(
            id = jstr(it, "ID"),
            nickname = jstr(it, "NICKNAME"),
            deptId = jstr(it, "DEPT_ID"),
            deptName = jstr(it, "DEPT_NAME"),
            postIds = jstr(it, "POST_IDS"),
            postNames = jstr(it, "POST_NAMES")
        )
    },
    deptList = jsonObjects(jarr(root, "DEPT_LIST")).map {
        AuditDept(
            id = jstr(it, "ID"),
            name = jstr(it, "NAME"),
            parentId = jstr(it, "PARENT_ID"),
            existUser = jbool(it, "EXIST_USER")
        )
    }
)

// 七、自定义配置解析

internal fun parseCustomConfig(root: JSONObject): List<CustomConfigItem> =
    dataArray(root).map { o ->
        CustomConfigItem(
            id = jstr(o, "id"),
            fmodel = jstr(o, "fmodel"),
            fkind = jstr(o, "fkind"),
            fname = jstr(o, "fname"),
            ffield = jstr(o, "ffield"),
            ftype = jstr(o, "ftype"),
            frequired = jstr(o, "frequired"),
            fstatus = jstr(o, "fstatus"),
            fhidden = jstr(o, "fhidden"),
            fdefaultValue = jstr(o, "fdefaultValue"),
            fsort = jfloat(o, "fsort"),
            fwidth = jstr(o, "fwidth"),
            fdeleteFlag = jbool(o, "fdeleteFlag")
        )
    }

/**
 * 与原工程 PlanDayBasicResult.fromJson 对齐：
 * /dayplan/getMainInfo 返回原始字段对象，按配置 ffield 动态取值。
 * 仅收集标量（字符串/数字/布尔），数组与对象不参与展示。
 */
fun parseMainInfoFields(root: JSONObject): Map<String, String> {
    val o = payload(root)
    val out = mutableMapOf<String, String>()
    val keys = o.keys()
    while (keys.hasNext()) {
        val key = keys.next() as String
        val value = o.opt(key) ?: continue
        val text = value.toString()
        // 排除 JSON 对象与数组
        if (text.startsWith("{") || text.startsWith("[")) continue
        if (text == "null") continue
        out[key] = text
    }
    return out
}
