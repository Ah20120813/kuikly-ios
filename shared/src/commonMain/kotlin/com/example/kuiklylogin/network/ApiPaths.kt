package com.example.kuiklylogin.network

/**
 * 后端接口路径集中管理（全部 POST，Content-Type: application/json，
 * 除「上传作业管控流程数据（文件）」为 multipart/form-data）。
 * 路径前缀由服务端接口文档统一给出。
 */
object ApiPaths {
    private const val ROOT = "/app-api/dataservice/sczd"

    // 一、日计划
    const val DAYPLAN_LIST = "$ROOT/dayplan/list"
    const val DAYPLAN_GET_MAIN_INFO = "$ROOT/dayplan/getMainInfo"
    const val DAYPLAN_EXAMINE = "$ROOT/dayplan/examine"

    // 二、派工单
    const val WORK_ORDER_LIST = "$ROOT/workOrder/list"
    const val WORK_ORDER_GET_MAIN_INFO = "$ROOT/workOrder/getMainInfo"
    const val WORK_ORDER_GET_GROUP_INFO = "$ROOT/workOrder/getGroupWorkOrderInfo"
    const val WORK_ORDER_XH = "$ROOT/workOrder/xh"

    // 三、作业管控
    const val GET_MANAGE_CONFIG = "$ROOT/workOrder/getManageConfig"
    const val GET_SITE_WORK_CONTROL_DATA = "$ROOT/workOrder/getSiteWorkControlData"
    const val SAVE_SITE_WORK_CONTROL_DATA = "$ROOT/workOrder/saveSiteWorkControlData"
    const val UPLOAD_SITE_WORK_CONTROL_FILE = "$ROOT/workOrder/uoloadSiteWorkControlFile"
    const val DELETE_SITE_WORK_CONTROL_FILE = "$ROOT/workOrder/deleteSiteWorkControlFile"

    // 四、天窗计划
    const val WXPLAN_GET_INFO = "$ROOT/wxplan/getInfo"
    const val SGPLAN_GET_INFO = "$ROOT/sgplan/getInfo"
    const val WXPLAN_CASH = "$ROOT/wxplan/cash"
    const val SGPLAN_CASH = "$ROOT/sgplan/cash"

    // 五、电气特性测试
    const val ELEC_GET_TEST_TABLE = "$ROOT/elec/getTestTable"
    const val ELEC_UPLOAD_DATA = "$ROOT/elec/uploadData"

    // 六、审批
    const val AUDIT_LOG = "$ROOT/audit/log"
    const val AUDIT_DEPT_USERS = "$ROOT/audit/deptUsers"

    // 七、自定义配置
    const val CUSTOM_CONFIG = "$ROOT/custom/config"
}
