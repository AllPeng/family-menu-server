package com.familymenu.common.exception;

import lombok.Getter;

/**
 * 统一错误码。
 * <p>
 * 200 表示成功；4xx/5xx 用于通用 HTTP 语义错误；1000 以上预留给业务错误码。
 */
@Getter
public enum ErrorCode {

    /**
     * 成功
     */
    SUCCESS(200, "success"),

    /**
     * 请求参数错误
     */
    BAD_REQUEST(400, "请求参数错误"),

    /**
     * 未认证或登录已过期
     */
    UNAUTHORIZED(401, "未认证或登录已过期"),

    /**
     * 无访问权限
     */
    FORBIDDEN(403, "无访问权限"),

    /**
     * 请求资源不存在
     */
    NOT_FOUND(404, "请求资源不存在"),

    /**
     * 请求方法不支持
     */
    METHOD_NOT_ALLOWED(405, "请求方法不支持"),

    /**
     * 参数校验失败
     */
    PARAM_VALIDATION_ERROR(422, "参数校验失败"),

    /**
     * 系统内部错误
     */
    SYSTEM_ERROR(500, "系统内部错误"),

    /**
     * 业务处理失败（业务错误码起点，具体业务错误码从 1000 起递增）
     */
    BUSINESS_ERROR(1000, "业务处理失败"),

    /**
     * 用户名已存在
     */
    USER_ALREADY_EXISTS(1001, "用户名已存在"),

    /**
     * 用户名或密码错误
     */
    INVALID_CREDENTIALS(1002, "用户名或密码错误"),

    /**
     * 账号已被禁用
     */
    USER_DISABLED(1003, "账号已被禁用"),

    /**
     * 用户不存在
     */
    USER_NOT_FOUND(1004, "用户不存在"),

    /**
     * 登录凭证无效或已过期
     */
    TOKEN_INVALID(1005, "登录凭证无效或已过期"),

    /**
     * 仅管理员可访问后台管理
     */
    ADMIN_ONLY(1006, "仅管理员可访问后台管理"),

    /**
     * 微信登录失败
     */
    WECHAT_LOGIN_FAILED(1007, "微信登录失败"),

    /**
     * 微信小程序登录未配置
     */
    WECHAT_NOT_CONFIGURED(1008, "微信小程序登录未配置"),

    /**
     * 不能删除当前登录账号
     */
    CANNOT_DELETE_SELF(1009, "不能删除当前登录账号"),

    /**
     * 家庭不存在
     */
    FAMILY_NOT_FOUND(2001, "家庭不存在"),

    /**
     * 用户已是该家庭的活跃成员
     */
    FAMILY_MEMBER_ALREADY_EXISTS(2002, "该用户已是家庭成员"),

    /**
     * 家庭邀请码无效
     */
    FAMILY_INVITE_CODE_INVALID(2003, "邀请码无效"),

    /**
     * 同一用户已存在同名家庭
     */
    FAMILY_NAME_DUPLICATE(2004, "家庭名称重复"),

    /**
     * 每个用户只能创建一个家庭
     */
    FAMILY_CREATE_LIMIT(2005, "每个用户只能创建一个家庭，你可以加入家人的家庭"),

    /**
     * 菜品名称已存在
     */
    DISH_ALREADY_EXISTS(2101, "菜品名称已存在"),

    /**
     * 菜品不存在
     */
    DISH_NOT_FOUND(2102, "菜品不存在"),

    /**
     * 菜谱不存在
     */
    RECIPE_NOT_FOUND(2201, "菜谱不存在"),

    /**
     * 菜谱未发布
     */
    RECIPE_NOT_PUBLISHED(2202, "菜谱未发布"),

    /**
     * 用餐时段无效
     */
    MENU_MEAL_TYPE_INVALID(2301, "用餐时段无效"),

    /**
     * 菜单菜品不存在
     */
    MENU_ITEM_NOT_FOUND(2302, "菜单菜品不存在"),

    /**
     * 该菜谱已在本餐菜单中
     */
    MENU_ITEM_ALREADY_EXISTS(2303, "该菜谱已在本餐菜单中"),

    /**
     * 家庭任务不存在
     */
    TASK_NOT_FOUND(2401, "任务不存在"),

    /**
     * 家庭任务类型无效
     */
    TASK_TYPE_INVALID(2402, "任务类型无效"),

    /**
     * 不能领取自己发布的任务
     */
    TASK_CANNOT_CLAIM_SELF(2403, "不能领取自己发布的任务"),

    /**
     * 家庭任务已被领取
     */
    TASK_ALREADY_CLAIMED(2404, "任务已被领取"),

    /**
     * 当前家庭任务状态不支持该操作
     */
    TASK_STATUS_NOT_ALLOWED(2405, "当前任务状态不支持该操作"),

    /**
     * 采购清单不存在
     */
    SHOPPING_LIST_NOT_FOUND(2501, "采购清单不存在"),

    /**
     * 当天还没有菜单
     */
    SHOPPING_MENU_EMPTY(2502, "当天还没有菜单"),

    /**
     * 当天菜单暂无可采购的食材
     */
    SHOPPING_INGREDIENT_EMPTY(2503, "当天菜单暂无可采购的食材"),

    /**
     * 采购明细不存在
     */
    SHOPPING_ITEM_NOT_FOUND(2504, "采购明细不存在"),

    /**
     * 上传文件为空
     */
    FILE_EMPTY(2601, "上传文件不能为空"),

    /**
     * 上传文件类型不支持
     */
    FILE_TYPE_NOT_ALLOWED(2602, "仅支持 jpg/png/webp/gif 图片"),

    /**
     * 上传文件过大
     */
    FILE_TOO_LARGE(2603, "图片大小不能超过 2MB"),

    /**
     * 上传文件保存失败
     */
    FILE_UPLOAD_FAILED(2604, "文件保存失败，请稍后重试");

    private final int code;

    private final String message;

    ErrorCode(int code, String message) {
        this.code = code;
        this.message = message;
    }
}
