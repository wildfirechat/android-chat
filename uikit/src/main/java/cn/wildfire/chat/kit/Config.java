/*
 * Copyright (c) 2020 WildFireChat. All rights reserved.
 */

package cn.wildfire.chat.kit;

import android.text.TextUtils;

import cn.wildfirechat.client.ConnectionStatus;
import cn.wildfirechat.remote.ChatManager;

/**
 * Created by heavyrain lee on 2017/11/24.
 */

public class Config {

    /**
     * 仓库里面的默认协议栈，直接修改这个地方是无效的！！！
     * <p>
     * <strong> 因反诈合规要求，本协议栈默认仅支持连接野火官方服务。如需获取不受限版本，请联系官方微信（abc）免费申请。</strong>
     * <p>
     * <strong> 给您带来不便敬请谅解。严禁将本技术用于非法诈骗。</strong>
     *
     * <p>
     * <p>
     * IM服务HOST
     * <p>
     * 仅仅是host，没有http开头，也不用配置端口，可以是IP，可以是域名，
     * <strong> 底层会使用默认的80端口</strong>，
     * 不可配置为127.0.0.1 或者 192.168.0.1
     * <p>
     * 2489:8a80:32c8:1ee8:782d:f0c8:2e1b:4d18; // ipv6地址，不能带[]和端口
     * <br>
     * <br>
     */
    public static String IM_SERVER_HOST /*请仔细阅读上面的注释，没有 http 前缀，配置错误时，APP 会提示配置错误，然后直接退出。仓库里面默认的协议栈，直接修改这个地方是无效的！！！*/ = "im-bete-poc.lgdg.cc";

    // 注意APP_SERVER_ADDRESS已从kit中移除，移动到了AppService.java中
    //public static String APP_SERVER_ADDRESS = "http://wildfirechat.net:8888";

    /**
     * 主网媒体地址前缀，双网环境下用于头像/媒体类消息的 URL 转换。
     * <p>
     * 只在双网环境下配置，不需要双网时保持为 null。
     */
    public static String MAIN_MEDIA_URL_PREFIX = null;

    /**
     * 备网媒体地址前缀，双网环境下用于头像/媒体类消息的 URL 转换。
     * <p>
     * 只在双网环境下配置，不需要双网时保持为 null。
     */
    public static String BACKUP_MEDIA_URL_PREFIX = null;

    /**
     * 音视频通话所用的turn server配置，详情参考 https://docs.wildfirechat.net/webrtc/
     * <br>
     * <br>
     * 单人版和多人版音视频必须部署turn服务。高级版不需要部署stun/turn服务。
     * <p>
     * <p>
     * Turn服务配置，用户音视频通话功能，详情参考 https://docs.wildfirechat.net/webrtc/
     * <br>
     * <strong>我们提供的服务能力有限，总体带宽仅3Mbps，只能用于用户测试和体验，为了保证测试可用，我们会不定期的更改密码。</strong>
     * <br>
     * <strong>上线时请一定要切换成你们自己的服务。可以购买腾讯云或者阿里云的轻量服务器，价格很便宜，可以避免影响到您的用户体验。</strong>
     * <br>
     */
    public static String[][] ICE_SERVERS/*请仔细阅读上面的注释*/ = new String[][]{
        // 本环境（AIPLUS POC）为单端口化方案：janus 在内网，客户端经 TURN 中继接入
        /*{"turn server uri", "userName", "password"}*/
        {"turn:im-bete-poc.lgdg.cc:3478", "turnuser", "WfPoc#2026Turn"},
        {"turn:im-bete-poc.lgdg.cc:3479", "turnuser", "WfPoc#2026Turn"},   // 第二台 TURN（LB 入口 3479 → .134）
    };

    // 文件传输助手用户ID，服务器有个默认文件助手的机器人，如果修改它的ID，需要客户端和服务器数据库同步修改
    // 如果不需要文件传输助手功能，可以设置为null
    public static String FILE_TRANSFER_ID = "wfc_file_transfer";

    // 允许主动加入多人音视频通话
    public static boolean ENABLE_MULTI_CALL_AUTO_JOIN = false;

    /**
     * 允许撤回多长时间内的消息，不能长于服务端相关配置，单位是秒
     */
    public static int RECALL_TIME_LIMIT = 60;

    /**
     * 允许重新编辑多长时间内的撤回消息，单位是秒
     */
    public static int RECALL_REEDIT_TIME_LIMIT = 60;

    /**
     * 文件在线预览地址
     * <p>
     * 优先使用本地安装的软件打开文件进行预览，如果本地没有能够支持打开该类型的文件时，使用在线预览
     */
    // 本环境未部署在线预览服务，置 null 以免把文件地址发到野火官方服务器
    public static String ONLINE_FILE_PREVIEW_URL = null;

    /**
     * 工作台页面地址
     * <p>
     * 如果不想显示工作台，置为 null 即可
     */
    // 本环境为私有部署，工作台指向自建的开放平台。
    // 注意：MainActivity.showWorkSpace() 会校验 IM 域名与工作台域名是否同属野火官方环境，
    // 私有部署时两者都必须是非 wildfirechat 地址，否则工作台会被隐藏。
    public static String WORKSPACE_URL = "https://im-bete-poc.lgdg.cc/open/work.html";

    /**
     * 工作台页面备选地址，双网环境下使用。
     */
    public static String WORKSPACE_BACKUP_URL = null;

    /**
     * 语音识别服务地址，配置之后，长按语音消息，会显示转文字按钮。
     * <p>
     * 语音转文字服务地址。关于语音转文字信息请参考：https://gitee.com/wfchat/asr-api 。
     * <p>
     * 野火提供的测试服务会记录语音文件和转换后的文字，上线会有可能泄密风险。因此请确保务必上线时购买部署自己的语音转文字服务，或者设置为null
     * <p>
     * 请求时会在 HTTP header authCode 中带上从 IM 服务获取的认证码，由 asr-api 校验
     */
    // 本环境未部署语音转文字服务，置 null 以免把语音文件发到野火官方服务器
    public static String ASR_SERVER_URL = "https://im-bete-poc.lgdg.cc/asr/api/recognize";

    /**
     * 语音识别服务备选地址，双网环境下使用。
     */
    public static String ASR_SERVER_BACKUP_URL = null;

    /**
     * 实时语音输入服务地址，配置之后，输入框右侧会显示麦克风按钮。
     * <p>
     * 请配置为 asr-api 的实时语音识别地址，例如 wss://example.com/asr/api/stream。连接时会在 HTTP header authCode 中带上从 IM 服务获取的认证码，
     * <p>
     * 内网测试时也可以直连 wf-voice 的 WebSocket 地址（默认端口 12436），例如 ws://192.168.1.100:12436。wf-voice 本身没有鉴权，也不支持 wss，请勿直接暴露到公网
     */
    // 同上（流式识别）
    public static String ASR_STREAM_SERVER_URL = "wss://im-bete-poc.lgdg.cc/asr/api/stream";

    /**
     * 实时语音输入服务备选地址，双网环境下使用。
     */
    public static String ASR_STREAM_SERVER_BACKUP_URL = null;

    /**
     * 实时语音输入是否边说边出字。开启时说话过程中实时显示正在说的这句话，说完后修正为这句的最终结果；关闭时每说完一句才显示这句话。
     * <p>
     * 开启后 wf-voice 会在说话过程中反复识别正在说的这句话，服务端 CPU 占用更高。旧版本 wf-voice 不支持，开启后效果和关闭一样
     */
    public static boolean ENABLE_ASR_PARTIAL_RESULT = true;

    /**
     * 组织通讯录服务地址，如果需要组织通讯录功能，请部署组织通讯录服务，然后这里填上组织通讯录服务地址；如果不需要组织通讯录功能，请置为 null
     * 请注意，不能写应用服务地址
     */
    public static String ORG_SERVER_ADDRESS/*请仔细阅读上面的注释*/ = "https://im-bete-poc.lgdg.cc/org";

    /**
     * 组织通讯录服务备选地址，双网环境下使用。
     */
    public static String ORG_SERVER_BACKUP_ADDRESS = null;

    /**
     * 接龙服务地址，如果需要接龙功能，请部署接龙服务，然后这里填上接龙服务地址；如果不需要接龙功能，请置为 null
     * 示例：http://192.168.1.81:8081
     */
    public static String COLLECTION_SERVER_ADDRESS = "https://im-bete-poc.lgdg.cc/collection";

    /**
     * 接龙服务备选地址，双网环境下使用。
     */
    public static String COLLECTION_SERVER_BACKUP_ADDRESS = null;

    /**
     * 投票服务地址，如果需要投票功能，请部署投票服务，然后这里填上投票服务地址；如果不需要投票功能，请置为 null
     * 示例：http://192.168.1.81:8082
     */
    public static String POLL_SERVER_ADDRESS = "https://im-bete-poc.lgdg.cc/poll";

    /**
     * 投票服务备选地址，双网环境下使用。
     */
    public static String POLL_SERVER_BACKUP_ADDRESS = null;

    /**
     * 归档服务地址，如果需要从历史归档服务器加载消息功能，请部署归档服务，然后这里填上归档服务地址；如果不需要归档功能，请置为 null
     * 示例：http://192.168.1.81:8083
     */
    public static String ARCHIVE_SERVER_ADDRESS = null;

    /**
     * 归档服务备选地址，双网环境下使用。
     */
    public static String ARCHIVE_SERVER_BACKUP_ADDRESS = null;

    /**
     * 发送日志命令，当发送此文本消息时，会把协议栈日志发送到当前会话中，为空时关闭此功能。
     */
    public static String SEND_LOG_COMMAND = "*#marslog#";

    /**
     * 语音消息最长时长，单位是秒
     */
    public static int DEFAULT_MAX_AUDIO_RECORD_TIME_SECOND = 60;

    /**
     * 应用层用于存储配置信息(userId，token等)的SP文件的名字
     */
    public static final String SP_CONFIG_FILE_NAME = "config";

    /**
     * 会话列表最多展示的会话数
     * <p>
     * 大量会话时，会导致，快速进出会话界面，会话消息加载缓慢，故再次控制会话数，只展示最新的{@link MAX_CONVERSATION_LIST_SIZE}条
     * <p>
     * 直接修改此字段不会生效，请修改{@link cn.wildfirechat.client.ClientService#MAX_CONVERSATION_LIST_SIZE }字段
     */
    public static final int MAX_CONVERSATION_LIST_SIZE = 1000;

    public static String VIDEO_SAVE_DIR;
    public static String AUDIO_SAVE_DIR;
    public static String PHOTO_SAVE_DIR;
    public static String FILE_SAVE_DIR;

    // 是否启用自动增大语音消息音量，发送语音消息时，默认录制的音频音量比较小
    public static boolean ENABLE_AUDIO_MESSAGE_AMPLIFICATION = true;

    // 语音消息音量增大倍数
    public static int AUDIO_MESSAGE_AMPLIFICATION_FACTOR = 3;

    // 是否开启水印功能
    public static boolean ENABLE_WATER_MARK = false;

    // AI机器人ID
    public static String AI_ROBOT = "FireRobot";
    // 未部署 PSTN 回拨网关，置 null 隐藏回拨入口（与 iOS 保持一致）
    public static String PSTN_ASSISTANT_ID = null;

    // 禁止发送的文件类型
    public static String[] DISABLED_SEND_FILE_TYPES = new String[]{"exe", "bat", "apk"};
    // 禁止接收/下载的文件类型
    public static String[] DISABLED_RECEIVE_FILE_TYPES = new String[]{"exe", "bat", "apk"};
    // 打开消息链接的策略，0=不限制, 1=提醒, 2=禁止
    public static int OPEN_LINK_POLICY = 1;

    // AI会议纪要机器人ID
    public static String AI_MINUTES_ROBOT_ID = "robotminutes";
    // 会议纪要页面地址
    // 未部署会议纪要服务（原为野火官方公网地址）
    public static String MINUTES_URL = null;

    /**
     * 会议纪要页面备选地址，双网环境下使用。
     */
    public static String MINUTES_BACKUP_URL = null;

    // 用户协议地址
    public final static String USER_AGREEMENT_URL = "https://example.com/user_agreement.html";

    //  隐私协议地址
    public final static String PRIVACY_AGREEMENT_URL = "https://example.com/user_privacy.html";

    // 是否显示调试信息
    public final static boolean SHOW_DEBUG_INFO = true;

    // 是否开启滑动验证。如果关闭，需要在应用服务端也关闭滑动验证。
    public static boolean ENABLE_SLIDE_VERIFY = true;

    /**
     * 验证码登录成功后，是否弹出「修改密码」界面（app-server 返回 resetCode 时，用于把初始密码改成新密码）。
     * <p>
     * 默认关闭：验证码登录后直接进入主界面，不再弹出修改密码。
     */
    public static boolean ENABLE_RESET_PASSWORD_AFTER_CODE_LOGIN = false;

    /**
     * 创建群组或添加群成员时，是否允许选择整个组织（部门）。
     * false 时，组织通讯录中只能勾选单个成员，不能勾选整个组织。
     */
    public static boolean ENABLE_SELECT_ORGANIZATION = false;

    /**
     * 普通电话（系统电话）接通或拨出时，是否自动打断正在进行的音视频通话。
     * <p>
     * 需要 {@code READ_PHONE_STATE} 权限才能及时、准确地感知电话状态；未授予权限时会降级为轮询音频模式，
     * 可靠性略低。集成方需要自行申请该权限，参考 demo 中 MainActivity#requestOptionalPhoneStatePermission。
     */
    public static boolean ENABLE_PSTN_CALL_INTERRUPT = true;

    /**
     * 会议被普通电话打断时的行为。
     * <p>
     * true：只静音本地麦克风，普通电话结束后自动恢复；false：和单聊/多人通话一样直接结束会议。
     * <p>
     * 单聊和多人通话不受此配置影响，一律直接挂断。
     */
    public static boolean PSTN_INTERRUPT_MUTE_CONFERENCE_ONLY = true;

    /**
     * 根据当前网络状态在主/备地址之间选择。
     * <p>
     * 断线重连、同步消息（Receiving）等 IM 非 Connected 状态时，沿用最近一次连接的网络；还没有连接过时，网络未知，和协议栈保持一致，按主网络处理。
     *
     * @param main   主网地址
     * @param backup 备网地址
     * @return 实际应使用的地址
     */
    public static String selectServer(String main, String backup) {
        if (TextUtils.isEmpty(backup)) {
            return main;
        }
        if (TextUtils.isEmpty(main)) {
            return backup;
        }
        if(ChatManager.Instance().getBackupAddressStrategy() == 1) {
            return main;
        }
        if(ChatManager.Instance().getBackupAddressStrategy() == 2) {
            return backup;
        }

        if (ChatManager.Instance().getConnectionStatus() == ConnectionStatus.ConnectionStatusConnected) {
            return ChatManager.Instance().isConnectedToMainNetwork() ? main : backup;
        }

        return main;
    }

    public static String getOrgServerAddress() {
        return selectServer(ORG_SERVER_ADDRESS, ORG_SERVER_BACKUP_ADDRESS);
    }

    public static String getCollectionServerAddress() {
        return selectServer(COLLECTION_SERVER_ADDRESS, COLLECTION_SERVER_BACKUP_ADDRESS);
    }

    public static String getPollServerAddress() {
        return selectServer(POLL_SERVER_ADDRESS, POLL_SERVER_BACKUP_ADDRESS);
    }

    public static String getArchiveServerAddress() {
        return selectServer(ARCHIVE_SERVER_ADDRESS, ARCHIVE_SERVER_BACKUP_ADDRESS);
    }

    public static String getWorkspaceUrl() {
        return selectServer(WORKSPACE_URL, WORKSPACE_BACKUP_URL);
    }

    public static String getAsrServerUrl() {
        return selectServer(ASR_SERVER_URL, ASR_SERVER_BACKUP_URL);
    }

    public static String getAsrStreamServerUrl() {
        return selectServer(ASR_STREAM_SERVER_URL, ASR_STREAM_SERVER_BACKUP_URL);
    }

    public static String getMinutesUrl() {
        return selectServer(MINUTES_URL, MINUTES_BACKUP_URL);
    }

    public static String getOnlineFilePreviewUrl() {
        return ONLINE_FILE_PREVIEW_URL;
    }
}
