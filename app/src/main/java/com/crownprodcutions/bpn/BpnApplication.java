package com.crownprodcutions.bpn;

import android.app.Application;
import com.crownprodcutions.bpn.managers.AdConfigurationManager;
import com.crownprodcutions.bpn.managers.AppConfigurationManager;
import com.crownprodcutions.bpn.managers.FirebaseManager;
import com.crownprodcutions.bpn.managers.NotificationManager;

public class BpnApplication extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        FirebaseManager.getInstance().initialize(this);
        NotificationManager.getInstance().createNotificationChannels(this);
        AppConfigurationManager.getInstance().refreshAsync(this);
        AdConfigurationManager.getInstance().refreshAsync(this);
    }
}
