package com.heima.notice.socket;

import com.heima.commons.constant.HtichConstants;
import com.heima.commons.entity.SessionContext;
import com.heima.commons.helper.RedisSessionHelper;
import com.heima.commons.utils.SpringUtil;
import com.heima.notice.handler.NoticeHandler;
import com.heima.modules.vo.NoticeVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import javax.websocket.*;
import javax.websocket.server.ServerEndpoint;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
@ServerEndpoint(value = "/ws/socket")
public class WebSocketServer {

    private static final Logger logger = LoggerFactory.getLogger(WebSocketServer.class);

    // 在线用户连接池：key = accountId, value = WebSocket Session
    public static final Map<String, Session> sessionPools = new ConcurrentHashMap<>();

    /**
     * 连接建立成功调用
     */
    @OnOpen
    public void onOpen(Session session) {
        String accountId = getAccountId(session);
        if (accountId == null) {
            logger.warn("WebSocket连接失败：无法获取accountId");
            try {
                session.close();
            } catch (Exception e) {
                logger.error("关闭无效连接失败", e);
            }
            return;
        }

        sessionPools.put(accountId, session);
        logger.info("用户 {} 建立WebSocket连接成功，当前在线人数: {}", accountId, sessionPools.size());
    }

    /**
     * 收到客户端消息后调用
     * 前端发送格式示例：{"receiverId":"用户ID","tripId":"行程ID","message":"你好，司机师傅"}
     */
    @OnMessage
    public void onMessage(Session session, String message) {
        String senderId = getAccountId(session);
        if (senderId == null) {
            logger.warn("收到消息但无法获取发送者身份");
            return;
        }

        try {
            NoticeVO noticeVO = com.alibaba.fastjson.JSON.parseObject(message, NoticeVO.class);
            noticeVO.setSenderId(senderId);

            NoticeHandler noticeHandler = SpringUtil.getBean(NoticeHandler.class);
            boolean sendOK = noticeHandler.saveNotice(noticeVO);

            if (sendOK) {
                logger.info("用户 {} 发送消息给 {} 成功", senderId, noticeVO.getReceiverId());
            } else {
                logger.warn("消息保存失败: {}", message);
            }
        } catch (Exception e) {
            logger.error("处理WebSocket消息异常: {}", message, e);
        }
    }

    /**
     * 连接关闭调用
     */
    @OnClose
    public void onClose(Session session) {
        String accountId = getAccountId(session);
        if (accountId != null) {
            sessionPools.remove(accountId);
            logger.info("用户 {} 断开WebSocket连接，当前在线人数: {}", accountId, sessionPools.size());
        }
    }

    /**
     * 发生错误时调用
     */
    @OnError
    public void onError(Session session, Throwable throwable) {
        String accountId = getAccountId(session);
        logger.error("WebSocket发生错误，用户: {}", accountId, throwable);
        if (accountId != null) {
            sessionPools.remove(accountId);
        }
    }

    /**
     * 从WebSocket Session中获取当前用户accountId
     */
    private String getAccountId(Session session) {
        try {
            Map<String, List<String>> paramMap = session.getRequestParameterMap();
            List<String> tokenList = paramMap.get(HtichConstants.SESSION_TOKEN_KEY);
            if (tokenList == null || tokenList.isEmpty()) {
                return null;
            }

            String token = tokenList.get(0);
            RedisSessionHelper redisSessionHelper = SpringUtil.getBean(RedisSessionHelper.class);
            if (redisSessionHelper == null) {
                return null;
            }

            SessionContext context = redisSessionHelper.getSession(token);
            if (context != null && redisSessionHelper.isValid(context)) {
                return context.getAccountID();
            }
        } catch (Exception e) {
            logger.error("从Session获取accountId失败", e);
        }
        return null;
    }
}