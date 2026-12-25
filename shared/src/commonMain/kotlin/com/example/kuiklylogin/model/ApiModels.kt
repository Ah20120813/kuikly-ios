package com.example.kuiklylogin.model

/** 接口响应模型：字段与接口文档一一对应，解析见 network/ApiParsers.kt */

data class PagedResult<T>(val total: Int = 0, val list: List<T> = emptyList())

// 一、日计划

data class DayPlanRow(
    val id: Long = 0L,
    val processInstanceId: String = "",
    val workshopName: String = "",
    val workareaName: String = "",
    val workareaId: String = "",
    val stationNames: List<String> = emptyList(),
    val workKind: String = "",
    val dispatchLevel: String = "",
    val timeBegin: String = "",
    val timeEnd: String = "",
    val dayNo: String = "",
    val status: String = "",
    val sourceType: String = "",
    val sourceId: Long = 0L,
    val dispatchId: String = "",
    val dispatchNo: String = "",
    val disGroupIds: List<Long> = emptyList()
)

data class DayPlanAttachment(
    val name: String = "",
    val url: String = ""
)

data class DayPlanDetailRow(
    val workType: String = "",
    val level: String = "",
    val stationName: String = "",
    val location: String = "",
    val task: String = "",
    val content: String = "",
    val particulars: String = "",
    val controlType: String = "",
    val objName: String = "",
    val qty: Int = 0,
    val unit: String = "",
    val sourceType: String = ""
)

data class DayPlanMainInfo(
    val id: Long = 0L,
    val workshopName: String = "",
    val workareaName: String = "",
    val stationNames: List<String> = emptyList(),
    val date: String = "",
    val dayNo: String = "",
    val timeBegin: String = "",
    val timeEnd: String = "",
    val workKind: String = "",
    val dispatchLevel: String = "",
    val chargePerson: String = "",
    val isLs: String = "",
    val stationName: String = "",
    val lineName: String = "",
    val xb: String = "",
    val projectNo: String = "",
    val remark: String = "",
    val attachments: List<DayPlanAttachment> = emptyList(),
    val details: List<DayPlanDetailRow> = emptyList()
)

// 二、派工单

data class WorkOrderRow(
    val id: Long = 0L,
    val dispatchNo: String = "",
    val dayId: Long = 0L,
    val workshopId: String = "",
    val workshopName: String = "",
    val workareaId: String = "",
    val workareaName: String = "",
    val stationNames: String = "",
    val status: String = "",
    val xhStatus: String = "",
    val flag: String = "",
    val workKind: String = "",
    val dispatchLevel: String = "",
    val sourceType: String = "",
    val sourceId: Long = 0L,
    val timeBegin: String = "",
    val timeEnd: String = "",
    val taskSource: String = "",
    val disGroupIds: List<Long> = emptyList()
)

data class WorkOrderMainInfo(
    val id: Long = 0L,
    val dispatchNo: String = "",
    val dayId: Long = 0L,
    val workKind: String = "",
    val dispatchLevel: String = "",
    val xb: String = "",
    val workareaId: String = "",
    val workareaName: String = "",
    val stationNames: String = "",
    val date: String = "",
    val stationName: String = "",
    val taskSource: String = "",
    val timeBegin: String = "",
    val timeEnd: String = "",
    val status: String = "",
    val xhStatus: String = "",
    val flag: String = "",
    val chargePerson: String = "",
    val remark: String = ""
)

data class ToolItem(
    val type: String = "",
    val name: String = "",
    val qty: String = ""
)

data class GroupDetailRow(
    val id: Long = 0L,
    val stationName: String = "",
    val workType: String = "",
    val task: String = "",
    val content: String = "",
    val particulars: String = "",
    val objId: String = "",
    val objName: String = "",
    val qty: Int = 0,
    val workIds: String = "",
    val workNames: String = "",
    val checkPeopleIds: String = "",
    val checkPeopleNames: String = "",
    val groupId: String = "",
    val isWork: String = "",
    val xhStatus: String = "",
    val flag: String = "",
    val electemplateIds: String = "",
    val electemplateNames: String = "",
    val dayDetailId: Long = 0L
)

/** 分组单明细按 FGROUP_ID 合并后的展示行 */
data class MergedGroupDetail(
    val groupId: String = "",
    val stationName: String = "",
    val task: String = "",
    val content: String = "",
    val particulars: String = "",
    val objNames: List<String> = emptyList(),
    val totalQty: Int = 0,
    val workNames: String = "",
    val checkPeopleNames: String = "",
    val isWork: String = "",
    val xhStatus: String = "",
    val electemplateNames: String = "",
    val dayDetailIds: List<Long> = emptyList()
)

data class GroupWorkOrderInfo(
    val id: Long = 0L,
    val disMainId: Long = 0L,
    val dayId: Long = 0L,
    val manageType: String = "",
    val onChannelNo: String = "",
    val onChannelNo1: String = "",
    val csDeptId: String = "",
    val csDeptName: String = "",
    val workareaId: String = "",
    val workareaName: String = "",
    val chargePerson: String = "",
    val watcher: String = "",
    val workNames: String = "",
    val linkNames: String = "",
    val protectNames: String = "",
    val toolList: List<ToolItem> = emptyList(),
    val danger5Name: String = "",
    val danger1Name: String = "",
    val danger2Name: String = "",
    val danger3Name: String = "",
    val details: List<GroupDetailRow> = emptyList()
) {
    /** 按 FGROUP_ID 合并明细：数量求和、设备编号合并、保留明细 ID 供销号使用 */
    val mergedDetails: List<MergedGroupDetail>
        get() {
            val map = LinkedHashMap<String, MutableList<GroupDetailRow>>()
            for (row in details) {
                val key = row.groupId.ifBlank { row.id.toString() }
                map.getOrPut(key) { mutableListOf() }.add(row)
            }
            return map.map { (key, rows) ->
                val first = rows.first()
                MergedGroupDetail(
                    groupId = key,
                    stationName = first.stationName,
                    task = first.task,
                    content = first.content,
                    particulars = first.particulars,
                    objNames = rows.map { it.objName }.filter { it.isNotBlank() }.distinct(),
                    totalQty = rows.sumOf { it.qty },
                    workNames = rows.map { it.workNames }.filter { it.isNotBlank() }.distinct().joinToString(","),
                    checkPeopleNames = rows.map { it.checkPeopleNames }.filter { it.isNotBlank() }
                        .distinct().joinToString(","),
                    isWork = first.isWork,
                    xhStatus = first.xhStatus,
                    electemplateNames = rows.map { it.electemplateNames }.filter { it.isNotBlank() }
                        .distinct().joinToString(","),
                    dayDetailIds = rows.map { it.dayDetailId }
                )
            }
        }
}

data class XhSubmitItem(
    val dispatchDetailId: Long,
    val objName: String,
    val completionStatus: String,
    val completionTotal: String = "",
    val completionDate: String = "",
    val realReason: String = "",
    val completePeopleId: String = "",
    val completePeopleName: String = "",
    val xhPersonId: String = "",
    val xhPersonName: String = ""
)

// 三、作业管控

data class TextInfoColumn(
    val name: String = "",
    val columnName: String = "",
    val maxLength: Int = 1000
)

data class ManageConfigStep(
    val id: String = "",
    val manageType: String = "",
    val name: String = "",
    val sort: Int = 0,
    val type: String = "",
    val column: String = "",
    val textInfo: List<TextInfoColumn> = emptyList()
)

data class MediaFile(
    val fileId: String = "",
    val uploader: String = "",
    val uploadTime: String = "",
    val fileName: String = "",
    val fileUrl: String = ""
)

data class StepControlData(
    val picFiles: List<MediaFile> = emptyList(),
    val audioFiles: List<MediaFile> = emptyList(),
    val videoFiles: List<MediaFile> = emptyList(),
    val text: Map<String, String> = emptyMap(),
    val updateTime: String = "",
    val updater: String = "",
    val checkstatus: String = "",
    val checker: String = "",
    val checkeTime: String = ""
)

data class SiteWorkControlData(
    val id: Long = 0L,
    val steps: Map<String, StepControlData> = emptyMap()
)

data class UploadedControlFile(
    val id: Long = 0L,
    val name: String = "",
    val size: Long = 0L,
    val createTime: String = "",
    val url: String = "",
    val fprivateType: String = ""
)

// 四、天窗计划（维修 / 施工共用字段集）

data class SkyPlanInfo(
    val csDeptName: String = "",
    val date: String = "",
    val monthNo: String = "",
    val planNo: String = "",
    val time: String = "",
    val level: String = "",
    val status: String = "",
    val lineType: String = "",
    val place: String = "",
    val xb: String = "",
    val stationName: String = "",
    val applyDept: String = "",
    val section: String = "",
    val gtpt: String = "",
    val project: String = "",
    val skyType: String = "",
    val sgKm: String = "",
    val sgContent: String = "",
    val driveResCard: String = "",
    val chargePerson: String = "",
    val ztph: String = "",
    val sgType: String = "",
    val sgOrg: String = "",
    val person: String = "",
    val concertDept: String = "",
    val speedMode: Boolean = false,
    val sgtName: String = "",
    val cwdName: String = "",
    val maintenanceType: String = "",
    val remark: String = "",
    val flag: String = "",
    val command: String = "",
    val realtimeBegin: String = "",
    val realtimeEnd: String = "",
    val realtimeMinutes: String = "",
    val realCompletion: String = "",
    val realDescribe: String = "",
    val realReason: String = "",
    val isConstruction: Boolean = false
) {
    /** 按「基本信息 / 天窗兑现信息」分组输出详情页字段 */
    fun toDetailFields(): List<Pair<String, String>> {
        val base = mutableListOf(
            "所属段" to csDeptName,
            "计划号" to planNo,
            "计划日期" to date,
            "时间" to time,
            "等级" to level,
            "状态" to status,
            "线路" to lineType,
            "行别" to xb,
            "登记站" to stationName,
            "施工里程" to sgKm,
            "施工内容" to sgContent,
            "主体配合" to if (isConstruction) sgType else ztph,
            "配合单位" to concertDept,
            "施工台" to sgtName,
            "备注" to remark
        )
        if (isConstruction) {
            base.addAll(
                1,
                listOf(
                    "月计划号" to monthNo,
                    "作业地点" to place,
                    "施工项目" to project,
                    "施工单位" to sgOrg,
                    "负责人" to person
                )
            )
        } else {
            base.addAll(
                1,
                listOf(
                    "申请单位" to applyDept,
                    "地点" to section,
                    "高速普速" to gtpt,
                    "作业项目" to project,
                    "天窗类型" to skyType,
                    "行车限制卡" to driveResCard,
                    "作业单位及负责人" to chargePerson,
                    "车务段" to cwdName,
                    "维修类型" to maintenanceType
                )
            )
        }
        base.addAll(
            listOf(
                "兑现情况" to flag,
                "行调命令号" to command,
                "给点开始" to realtimeBegin,
                "给点结束" to realtimeEnd,
                "给点时长" to realtimeMinutes,
                "完成情况" to realCompletion,
                "未兑现原因" to realDescribe,
                "未兑现说明" to realReason
            )
        )
        return base.filter { it.second.isNotBlank() }
    }
}

// 五、电气特性测试

data class TestTableColumn(
    val colNo: Int = 0,
    val itemId: String = "",
    val name: String = "",
    val unit: String = "",
    val gear: String = "",
    val std: String = "",
    val colType: String = "",
    val fieldKey: String = ""
)

data class TestTable(
    val tableId: Long = 0L,
    val tableName: String = "",
    val latestVersion: Int = 0,
    val tableHash: String = "",
    val tableDesc: String = "",
    val columns: List<TestTableColumn> = emptyList()
)

data class TestTableCategory(
    val categoryId: String = "",
    val categoryName: String = "",
    val tables: List<TestTable> = emptyList()
)

data class ElecTestValue(
    val itemId: String = "",
    val value: String = "",
    val status: Int? = null
)

data class ElecDeviceRecord(
    val deviceId: Long = 0L,
    val tableId: Long = 0L,
    val taskId: String = "",
    val taskName: String = "",
    val stationName: String = "",
    val deviceName: String = "",
    val position: String = "",
    val tester: String = "",
    val testTime: String = "",
    val weather: String = "",
    val dispatchId: String = "",
    val disMainId: String = "",
    val dayId: String = "",
    val dayDetailId: String = "",
    val content: List<ElecTestValue> = emptyList()
)

// 六、审批

data class AuditLogEntry(
    val userId: String = "",
    val userName: String = "",
    val time: String = "",
    val deptName: String = "",
    val deptId: String = "",
    val action: String = "",
    val actionInfo: String = "",
    val remark: String = ""
)

data class AuditFlowStep(
    val ffStatus: String = "",
    val seq: Int = 0,
    val btName: String = "",
    val id: String = "",
    val ftStatus: String = ""
)

data class AuditLogResult(
    val logList: List<AuditLogEntry> = emptyList(),
    val auditList: List<AuditFlowStep> = emptyList()
)

data class AuditUser(
    val id: String = "",
    val nickname: String = "",
    val deptId: String = "",
    val deptName: String = "",
    val postIds: String = "",
    val postNames: String = ""
)

data class AuditDept(
    val id: String = "",
    val name: String = "",
    val parentId: String = "",
    val existUser: Boolean = false
)

data class DeptUsersResult(
    val currentHqFlag: String = "",
    val chooseType: String = "",
    val currentHqPersons: Int = 0,
    val nextHqPersons: Int = 0,
    val nextHqFlag: String = "",
    val nextStatus: String = "",
    val userList: List<AuditUser> = emptyList(),
    val deptList: List<AuditDept> = emptyList()
) {
    /** 有返回值表示存在下一步审批；两者皆空表示最后一步，可直接调用业务审核接口 */
    val hasNextStep: Boolean
        get() = userList.isNotEmpty() || deptList.isNotEmpty()
}

data class ExamineObj(val objId: String = "", val objName: String = "")

// 七、自定义配置

data class CustomConfigItem(
    val id: String = "",
    val fmodel: String = "",
    val fkind: String = "",
    val fname: String = "",
    val ffield: String = "",
    val ftype: String = "",
    val frequired: String = "",
    val fstatus: String = "",
    val fhidden: String = "",
    val fdefaultValue: String = "",
    val fsort: Float = 0f,
    val fwidth: String = "",
    val fdeleteFlag: Boolean = false
)
