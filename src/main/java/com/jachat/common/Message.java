package com.jachat.common;


import com.jachat.common.constants.MessageType;

public record Message(MessageType type, String sender, String payload) { }
