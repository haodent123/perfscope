package com.perfscope.server.alert.notifier;

import com.perfscope.server.alert.model.ChannelConfig;
import com.perfscope.server.entity.AlertEvent;

public interface Notifier {

    String getType();

    boolean send(AlertEvent alert, ChannelConfig config);
}
