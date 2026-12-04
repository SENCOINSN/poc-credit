package com.sid.gl.workflow.inter;

import io.temporal.activity.ActivityInterface;
import io.temporal.activity.ActivityMethod;

@ActivityInterface
public interface NotificationActivities {

    @ActivityMethod
    void notifyProfile(String to, String subject, String body, String applicationId);
}
