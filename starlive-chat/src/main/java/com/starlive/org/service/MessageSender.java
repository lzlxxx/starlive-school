package com.starlive.org.service;

import com.starlive.org.model.ChatMessage;
import io.netty.channel.Channel;

import java.util.Collection;
import java.util.List;

public interface MessageSender {
    void sendToUser(String userId, ChatMessage message);
    void sendToRoom(String roomId, ChatMessage message, Collection<String> roomUsers);
    void bindUserChannel(String userId, Channel channel);
    void unbindUserChannel(String userId);
    void sendToActivity(String activityId, ChatMessage message, Collection<String> activityUsers);
    List<Channel> getUserChannels(String userId);
} 