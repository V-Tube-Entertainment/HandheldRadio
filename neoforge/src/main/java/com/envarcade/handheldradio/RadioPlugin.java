package com.envarcade.handheldradio;

import com.envarcade.handheldradio.radio.CommonRadioPlugin;
import de.maxhenkel.voicechat.api.ForgeVoicechatPlugin;
import de.maxhenkel.voicechat.api.VoicechatPlugin;
import de.maxhenkel.voicechat.api.events.EventRegistration;

@ForgeVoicechatPlugin
public class RadioPlugin implements VoicechatPlugin {
    private CommonRadioPlugin common;

    public RadioPlugin() {
        common = new CommonRadioPlugin();
    }

    @Override
    public String getPluginId() {
        return common.getPluginId();
    }

    @Override
    public void registerEvents(EventRegistration registration) {
        common.registerEvents(registration);
    }
}
