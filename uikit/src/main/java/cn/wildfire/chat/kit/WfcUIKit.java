/*
 * Copyright (c) 2020 WildFireChat. All rights reserved.
 */

package cn.wildfire.chat.kit;

import android.app.Activity;
import android.app.Application;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Paint;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.Log;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.LifecycleObserver;
import androidx.lifecycle.OnLifecycleEvent;
import androidx.lifecycle.ProcessLifecycleOwner;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;
import androidx.lifecycle.ViewModelStore;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.request.RequestOptions;
import com.lqr.emoji.LQREmotionKit;

import java.lang.ref.WeakReference;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.Iterator;
import java.util.List;

import cn.wildfire.chat.kit.common.AppScopeViewModel;
import cn.wildfire.chat.kit.net.OKHttpHelper;
import cn.wildfire.chat.kit.organization.OrganizationServiceProvider;
import cn.wildfire.chat.kit.third.utils.UIUtils;
import cn.wildfire.chat.kit.voip.AsyncPlayer;
import cn.wildfire.chat.kit.voip.MultiCallActivity;
import cn.wildfire.chat.kit.voip.SingleCallActivity;
import cn.wildfire.chat.kit.voip.VoipCallService;
import cn.wildfire.chat.kit.voip.conference.ConferenceManager;
import cn.wildfire.chat.kit.voip.conference.message.ConferenceChangeModeContent;
import cn.wildfire.chat.kit.voip.conference.message.ConferenceCommandContent;
import cn.wildfirechat.avenginekit.AVAudioManager;
import cn.wildfirechat.avenginekit.AVEngineKit;
import cn.wildfirechat.avenginekit.VideoProfile;
import cn.wildfirechat.client.NotInitializedExecption;
import cn.wildfirechat.message.Message;
import cn.wildfirechat.message.core.PersistFlag;
import cn.wildfirechat.message.notification.PCLoginRequestMessageContent;
import cn.wildfirechat.model.Conversation;
import cn.wildfirechat.ptt.PTTClient;
import cn.wildfirechat.remote.ChatManager;
import cn.wildfirechat.remote.OnDeleteMessageListener;
import cn.wildfirechat.remote.OnFriendUpdateListener;
import cn.wildfirechat.remote.OnRecallMessageListener;
import cn.wildfirechat.remote.OnReceiveMessageListener;
import me.aurelion.x.ui.view.watermark.WaterMarkInfo;
import me.aurelion.x.ui.view.watermark.WaterMarkManager;


public class WfcUIKit implements AVEngineKit.AVEngineCallback, OnReceiveMessageListener, OnRecallMessageListener, OnDeleteMessageListener, OnFriendUpdateListener, Application.ActivityLifecycleCallbacks {

    private boolean isBackground = true;
    private Application application;
    private static ViewModelProvider viewModelProvider;
    private ViewModelStore viewModelStore;
    private AppServiceProvider appServiceProvider;
    private OrganizationServiceProvider organizationServiceProvider;
    private static WfcUIKit wfcUIKit;
    private boolean isSupportMoment = false;
    private WeakReference<Activity> currentActivityWrf;
    private boolean enableNativeNotification = false;

    private AVEngineKit.AVEngineCallback avEngineCallback = null;

    private WfcUIKit() {
    }

    public static WfcUIKit getWfcUIKit() {
        if (wfcUIKit == null) {
            wfcUIKit = new WfcUIKit();
        }
        return wfcUIKit;
    }

    public void init(Application application) {
        this.application = application;
        UIUtils.application = application;
        initWFClient(application);
        initAVEngineKit(application);
        initMomentClient(application);
        initPttClient(application);
        setupWFCDirs(application);
        //初始化表情控件
        LQREmotionKit.init(application, (context, path, imageView, dontAnimate) -> {
            RequestOptions options = new RequestOptions().diskCacheStrategy(DiskCacheStrategy.RESOURCE);
            if (dontAnimate) {
                options = options.centerCrop().dontAnimate();
            }
            Glide.with(context).load(path).apply(options).into(imageView);
        });

        ProcessLifecycleOwner.get().getLifecycle().addObserver(new LifecycleObserver() {
            @OnLifecycleEvent(Lifecycle.Event.ON_START)
            public void onForeground() {
                if (enableNativeNotification) {
                    WfcNotificationManager.getInstance().clearAllNotification(application);
                }
                isBackground = false;

                // 处理没有后台弹出界面权限
                AVEngineKit.CallSession session = AVEngineKit.Instance().getCurrentSession();
                if (session != null && session.getState() != AVEngineKit.CallState.Idle) {
                    onReceiveCall(session);
                }
            }

            @OnLifecycleEvent(Lifecycle.Event.ON_STOP)
            public void onBackground() {
                isBackground = true;
            }
        });

        viewModelStore = new ViewModelStore();
        ViewModelProvider.Factory factory = ViewModelProvider.AndroidViewModelFactory.getInstance(application);
        viewModelProvider = new ViewModelProvider(viewModelStore, factory);
        OKHttpHelper.init(application.getApplicationContext());
        ConferenceManager.init(application);

        application.registerActivityLifecycleCallbacks(this);

        if (Config.ENABLE_WATER_MARK) {
            WaterMarkManager.setInfo(
                WaterMarkInfo.create()
                    .setDegrees(-45)
                    .setTextSize(UIUtils.dip2Px(application, 18))
                    .setTextColor(Color.parseColor("#24999999"))
                    .setTextBold(false)
                    .setDx(UIUtils.dip2Px(application, 60))
                    .setDy(UIUtils.dip2Px(application, 120))
                    .setAlign(Paint.Align.CENTER)
                    .generate());
            ChatManager.Instance().getMainHandler().post(this::updateWaterMark);
        }

        Log.d("WfcUIKit", "init end");
    }

    public void setEnableNativeNotification(boolean enable) {
        this.enableNativeNotification = enable;
    }

    public void setAvEngineCallback(AVEngineKit.AVEngineCallback avEngineCallback) {
        this.avEngineCallback = avEngineCallback;
    }

    public boolean isSupportMoment() {
        return isSupportMoment;
    }

    public Application getApplication() {
        return application;
    }

    private void initWFClient(Application application) {
        ChatManager.init(application, Config.IM_SERVER_HOST);
//        ChatManager.Instance().setProxyInfo(new Socks5ProxyInfo("", "192.168.1.80", 1080));
        ChatManagerHolder.gChatManager = ChatManager.Instance();
        ChatManagerHolder.gChatManager.startLog();
        ChatManagerHolder.gChatManager.setSendLogCommand(Config.SEND_LOG_COMMAND);
        ChatManagerHolder.gChatManager.addOnReceiveMessageListener(this);
        ChatManagerHolder.gChatManager.addRecallMessageListener(this);
        ChatManagerHolder.gChatManager.addFriendUpdateListener(this);

        //当PC/Web在线时手机端是否静音，默认静音。如果修改为不默认静音，需要打开下面函数。
        //另外需要IM服务配置server.mobile_default_silent_when_pc_online为false。必须保持与服务器同步。
        //ChatManagerHolder.gChatManager.setDefaultSilentWhenPcOnline(false);
    }

    private void initAVEngineKit(Application application) {
        ringPlayer = new AsyncPlayer("voip-ring-player");

        try {
            // 仅高级版支持，是否禁用双流模式
            //AVEngineKit.DISABLE_DUAL_STREAM_MODE = true;
            // 多人版，最多支持4人；高级版，最多支持9人
            //AVEngineKit.MAX_VIDEO_PARTICIPANT_COUNT = 9;
            // 多人版，最多支持9人；高级版，最多支持16人
            //AVEngineKit.MAX_AUDIO_PARTICIPANT_COUNT= 16;
            AVEngineKit.init(application, this);
            AVEngineKit.Instance().setVideoProfile(VideoProfile.VP360P, false);
            // 屏幕共享，使用替换模式
            AVEngineKit.SCREEN_SHARING_REPLACE_MODE = true;
            AVEngineKit.ENABLE_PROXIMITY_SENSOR_ADJUST_AUDIO_OUTPUT_DEVICE = false;

            ChatManager.Instance().registerMessageContent(ConferenceChangeModeContent.class);
            ChatManager.Instance().registerMessageContent(ConferenceCommandContent.class);
            ChatManagerHolder.gAVEngine = AVEngineKit.Instance();
            //本部署采用「音视频单端口化」：janus 在内网，客户端必须经 TURN(3478) 中继，不再直连 janus 的 UDP 端口
            AVEngineKit.FORCE_RELAY = true;
            if (Config.ICE_SERVERS != null) {
                for (String[] server : Config.ICE_SERVERS) {
                    ChatManagerHolder.gAVEngine.addIceServer(server[0], server[1], server[2]);
                }
            }

        } catch (NotInitializedExecption notInitializedExecption) {
            notInitializedExecption.printStackTrace();
        }
    }

    private void initMomentClient(Application application) {
        String momentClientClassName = "cn.wildfirechat.moment.MomentClient";
        try {
            Class clazz = Class.forName(momentClientClassName);
            Constructor constructor = clazz.getConstructor();
            Object o = constructor.newInstance();
            Method method = clazz.getMethod("init", Context.class);
            method.invoke(o, application);
            isSupportMoment = true;
        } catch (ClassNotFoundException e) {
            e.printStackTrace();
        } catch (NoSuchMethodException e) {
            e.printStackTrace();
        } catch (IllegalAccessException e) {
            e.printStackTrace();
        } catch (InstantiationException e) {
            e.printStackTrace();
        } catch (InvocationTargetException e) {
            e.printStackTrace();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void initPttClient(Application application) {
        // 对讲机
        SharedPreferences sp = application.getSharedPreferences(Config.SP_CONFIG_FILE_NAME, Context.MODE_PRIVATE);
        boolean pttEnabled = sp.getBoolean("pttEnabled", true);
        if (pttEnabled) {
            // 全局对讲生效；如果只希望某些会话里面，对讲生效，请调用 {@link PTTClient#setEnablePtt(Conversation, boolean)} 设置
            // PTTClient.ENABLE_GLOBAL_PTT = true;
            PTTClient.getInstance().init(application);
        }
    }

    private void setupWFCDirs(Application application) {
        Config.VIDEO_SAVE_DIR = application.getDir("video", Context.MODE_PRIVATE).getAbsolutePath();
        Config.AUDIO_SAVE_DIR = application.getDir("audio", Context.MODE_PRIVATE).getAbsolutePath();
        Config.PHOTO_SAVE_DIR = application.getDir("photo", Context.MODE_PRIVATE).getAbsolutePath();
        Config.FILE_SAVE_DIR = application.getDir("file", Context.MODE_PRIVATE).getAbsolutePath();
    }

    /**
     * 当{@link androidx.lifecycle.ViewModel} 需要跨{@link android.app.Activity} 共享数据时使用
     */
    public static <T extends ViewModel> T getAppScopeViewModel(@NonNull Class<T> modelClass) {
        if (!AppScopeViewModel.class.isAssignableFrom(modelClass)) {
            throw new IllegalArgumentException("the model class should be subclass of AppScopeViewModel");
        }
        return viewModelProvider.get(modelClass);
    }

    @Override
    public void onReceiveCall(AVEngineKit.CallSession session) {
        ChatManager.Instance().getMainHandler().postDelayed(() -> {
            AVEngineKit.CallSession callSession = AVEngineKit.Instance().getCurrentSession();
            if (callSession == null || callSession.getState() == AVEngineKit.CallState.Idle) {
                return;
            }
//            callSession.setVideoCapturer(new UVCCameraCapturer());

            List<String> participants = callSession.getParticipantIds();
            if (participants == null || participants.isEmpty()) {
                return;
            }

            Conversation conversation = callSession.getConversation();
            if (conversation == null) {
                return;
            }
            if (conversation.type == Conversation.ConversationType.Single) {
                //Intent intent = new Intent(WfcIntent.ACTION_VOIP_SINGLE);
                Intent intent = new Intent(application, SingleCallActivity.class);
                startActivity(application, intent);
            } else {
                //Intent intent = new Intent(WfcIntent.ACTION_VOIP_MULTI);
                Intent intent = new Intent(application, MultiCallActivity.class);
                startActivity(application, intent);
            }
            VoipCallService.start(application, false);
            if (avEngineCallback != null) {
                avEngineCallback.onReceiveCall(AVEngineKit.Instance().getCurrentSession());
            }
        }, 200);
    }

    private AsyncPlayer ringPlayer;

    @Override
    public void shouldStartRing(boolean isIncoming) {
        if (avEngineCallback != null) {
            avEngineCallback.shouldStartRing(isIncoming);
            return;
        }
        if (isIncoming && ChatManager.Instance().isVoipSilent()) {
            Log.d("wfcUIKit", "用户设置禁止voip通知，忽略来电提醒");
            return;
        }
        ChatManager.Instance().getMainHandler().postDelayed(() -> {
            AVEngineKit.CallSession callSession = AVEngineKit.Instance().getCurrentSession();
            if (callSession == null || (callSession.getState() != AVEngineKit.CallState.Incoming && callSession.getState() != AVEngineKit.CallState.Outgoing)) {
                return;
            }

            if (isIncoming) {
                Uri uri = Uri.parse("android.resource://" + application.getPackageName() + "/" + R.raw.incoming_call_ring);
                ringPlayer.play(application, uri, true, AudioManager.STREAM_RING);
            } else {
                // 单人语音通话默认走听筒，听筒本身声音小，用提高了增益的回铃音；视频、多人通话走扬声器，用原回铃音
                AVAudioManager avAudioManager = AVEngineKit.Instance().getAVAudioManager();
                boolean earpiece = avAudioManager != null && avAudioManager.getSelectedAudioDevice() == AVAudioManager.AudioDevice.EARPIECE;
                int ringRes = earpiece ? R.raw.outgoing_call_ring_earpiece : R.raw.outgoing_call_ring;
                Uri uri = Uri.parse("android.resource://" + application.getPackageName() + "/" + ringRes);
                // 回铃音走通话通道（听筒/扬声器跟随通话），来电铃声走 STREAM_RING 外放，见 AsyncPlayer
                ringPlayer.play(application, uri, true, AudioManager.STREAM_VOICE_CALL);
            }
        }, 200);
    }

    @Override
    public void shouldStopRing() {
        if (avEngineCallback != null) {
            avEngineCallback.shouldStopRing();
            return;
        }
        Log.d("wfcUIKit", "showStopRing");
        ringPlayer.stop();
    }

    @Override
    public void didCallEnded(AVEngineKit.CallEndReason reason, int duration) {
        if (avEngineCallback != null) {
            avEngineCallback.didCallEnded(reason, duration);
            return;
        }
    }

    // pls refer to https://stackoverflow.com/questions/11124119/android-starting-new-activity-from-application-class
    public static void singleCall(Context context, String targetId, boolean isAudioOnly) {
        Conversation conversation = new Conversation(Conversation.ConversationType.Single, targetId);
        singleCall(context, conversation, targetId, isAudioOnly);

    }

    public static void singleCall(Context context, Conversation conversation, String targetId, boolean isAudioOnly) {
        AVEngineKit.CallSession session = AVEngineKit.Instance().startCall(conversation, Collections.singletonList(targetId), isAudioOnly, null);
        if (session != null) {
//        session.setVideoCapturer(new UVCCameraCapturer());
            AudioManager audioManager = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
            audioManager.setMode(isAudioOnly ? AudioManager.MODE_IN_COMMUNICATION : AudioManager.MODE_NORMAL);
            audioManager.setSpeakerphoneOn(!isAudioOnly);

            Intent voip = new Intent(context, SingleCallActivity.class);
            startActivity(context, voip);

            VoipCallService.start(context, false);
        }
    }

    public static void multiCall(Context context, String groupId, List<String> participants, boolean isAudioOnly) {
        if (!AVEngineKit.isSupportMultiCall()) {
            Log.e("WfcKit", "avenginekit not support multi call");
            return;
        }

        Conversation conversation = new Conversation(Conversation.ConversationType.Group, groupId);
        AVEngineKit.CallSession session = AVEngineKit.Instance().startCall(conversation, participants, isAudioOnly, null);
        if (session != null) {
            AudioManager audioManager = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
            audioManager.setMode(AudioManager.MODE_NORMAL);
            audioManager.setSpeakerphoneOn(true);

            Intent intent = new Intent(context, MultiCallActivity.class);
            startActivity(context, intent);

            // 和 singleCall 保持一致，通话界面起不来时（如无后台弹窗权限）也能保证前台服务在跑
            VoipCallService.start(context, false);
        }
    }

    public static void startActivity(Context context, Intent intent) {
        if (context instanceof Activity) {
            context.startActivity(intent);
            ((Activity) context).overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        } else {
            WeakReference<Activity> wrf = getWfcUIKit().currentActivityWrf;
            if (wrf != null) {
                Activity activity = wrf.get();
                if (activity != null && !activity.isFinishing()) {
                    activity.startActivity(intent);
                    activity.overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
                    return;
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                if (!Settings.canDrawOverlays(context)) {
                    Toast.makeText(context, "无法弹出页面，请允许后台弹出界面权限和显示悬浮窗权限", Toast.LENGTH_LONG).show();
                    return;
                }
            }
            Intent main = new Intent(context.getPackageName() + ".main");
//            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            PendingIntent pendingIntent = null;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                pendingIntent = PendingIntent.getActivities(context, 100, new Intent[]{main, intent}, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
            } else {
                pendingIntent = PendingIntent.getActivities(context, 100, new Intent[]{main, intent}, PendingIntent.FLAG_UPDATE_CURRENT);
            }
            try {
                pendingIntent.send();
            } catch (PendingIntent.CanceledException e) {
                // TODO Auto-generated catch block
                e.printStackTrace();
            }
        }
    }

    @Override
    public void onReceiveMessage(List<Message> messages, boolean hasMore) {
        long now = System.currentTimeMillis();
        long delta = ChatManager.Instance().getServerDeltaTime();
        if (messages != null) {
            ConferenceManager.getManager().onReceiveMessage(messages, hasMore);
            for (Message msg : messages) {
                if (msg.content instanceof PCLoginRequestMessageContent && (now - (msg.serverTime - delta)) < 60 * 1000) {
                    PCLoginRequestMessageContent content = ((PCLoginRequestMessageContent) msg.content);
                    appServiceProvider.showPCLoginActivity(ChatManager.Instance().getUserId(), content.getSessionId(), content.getPlatform());
                    break;
                }
            }
        }

        if (isBackground && messages != null) {
            List<Message> msgs = new ArrayList<>(messages);
            Iterator<Message> iterator = msgs.iterator();
            while (iterator.hasNext()) {
                Message message = iterator.next();
                if (message.content.getPersistFlag() == PersistFlag.No_Persist
                    || now - (message.serverTime - delta) > 10 * 1000) {
                    iterator.remove();
                }
            }

            if (enableNativeNotification) {
                WfcNotificationManager.getInstance().handleReceiveMessage(application, msgs);
            }
        } else {
            // do nothing
        }
    }

    @Override
    public void onRecallMessage(Message message) {
        if (isBackground && enableNativeNotification) {
            WfcNotificationManager.getInstance().handleRecallMessage(application, message);
        }
    }

    @Override
    public void onDeleteMessage(Message message) {
        if (isBackground && enableNativeNotification) {
            WfcNotificationManager.getInstance().handleDeleteMessage(application, message);
        }
    }

    @Override
    public void onFriendListUpdate(List<String> updateFriendList) {
        // do nothing

    }

    @Override
    public void onFriendRequestUpdate(List<String> newRequests) {
        if (isBackground && enableNativeNotification) {
            if (newRequests == null || newRequests.isEmpty()) {
                return;
            }
            WfcNotificationManager.getInstance().handleFriendRequest(application, newRequests);
        }
    }

    public AppServiceProvider getAppServiceProvider() {
        return this.appServiceProvider;
    }


    public void setAppServiceProvider(AppServiceProvider appServiceProvider) {
        this.appServiceProvider = appServiceProvider;
    }

    public OrganizationServiceProvider getOrganizationServiceProvider() {
        return organizationServiceProvider;
    }

    public void setOrganizationServiceProvider(OrganizationServiceProvider organizationServiceProvider) {
        this.organizationServiceProvider = organizationServiceProvider;
    }

    @Override
    public void onActivityCreated(@NonNull Activity activity, @Nullable Bundle savedInstanceState) {

    }

    @Override
    public void onActivityStarted(@NonNull Activity activity) {

    }

    @Override
    public void onActivityResumed(@NonNull Activity activity) {
        this.currentActivityWrf = new WeakReference<>(activity);
    }

    @Override
    public void onActivityPaused(@NonNull Activity activity) {

    }

    @Override
    public void onActivityStopped(@NonNull Activity activity) {
        if (this.currentActivityWrf != null && this.currentActivityWrf.get() == activity) {
            this.currentActivityWrf = null;
        }
    }

    @Override
    public void onActivitySaveInstanceState(@NonNull Activity activity, @NonNull Bundle outState) {

    }

    @Override
    public void onActivityDestroyed(@NonNull Activity activity) {

    }

    private void updateWaterMark() {
        SimpleDateFormat sdf = new SimpleDateFormat("MM-dd HH:mm");
        String userId = ChatManager.Instance().getUserId();
        if (!TextUtils.isEmpty(userId)) {
            String waterMarkStr = userId + " " + sdf.format(new Date());
            WaterMarkManager.setText(waterMarkStr);
        }

        ChatManager.Instance().getMainHandler().postDelayed(this::updateWaterMark, 60 * 1000);
    }
}
