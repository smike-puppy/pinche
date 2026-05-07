package com.heima.notice.configuration;

import com.alibaba.fastjson.JSON;
import com.heima.modules.po.NoticePO;
import com.heima.notice.service.NoticeService;
import com.heima.notice.socket.WebSocketServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import javax.websocket.Session;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

@Component
public class ScheduledTask {

    private static final Logger logger = LoggerFactory.getLogger(ScheduledTask.class);

    @Autowired
    private NoticeService noticeService;

    private static final ScheduledExecutorService executorService = Executors.newScheduledThreadPool(1);

    @PostConstruct
    public void init() {
        executorService.scheduleAtFixedRate(() -> {
            try {
                // 获取所有在线用户
                Set<String> onlineUsers = WebSocketServer.sessionPools.keySet();
                if (onlineUsers.isEmpty()) return;

                List<NoticePO> unreadList = noticeService.getNoticeByAccountIds(new ArrayList<>(onlineUsers));

                for (NoticePO notice : unreadList) {
                    Session session = WebSocketServer.sessionPools.get(notice.getReceiverId());
                    if (session != null && session.isOpen()) {
                        String json = JSON.toJSONString(notice);
                        session.getBasicRemote().sendText(json);
                    }
                }
            } catch (Exception e) {
                logger.error("定时推送未读消息异常", e);
            }
        }, 0, 1, TimeUnit.SECONDS);   // 每1秒执行一次
    }
}