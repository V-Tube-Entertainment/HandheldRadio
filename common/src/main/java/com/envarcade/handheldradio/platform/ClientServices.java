package com.envarcade.handheldradio.platform;

import com.envarcade.handheldradio.CommonSimpleRadio;
import com.envarcade.handheldradio.platform.services.ClientCompatPlatform;
import com.envarcade.handheldradio.platform.services.ClientNetworkingHelper;
import com.envarcade.handheldradio.platform.services.ClientRegistryHelper;
import com.envarcade.handheldradio.platform.services.ClientRenderingHelper;

public class ClientServices {
    public static final ClientNetworkingHelper NETWORKING = CommonSimpleRadio.loadService(ClientNetworkingHelper.class);
    public static final ClientRegistryHelper REGISTRY = CommonSimpleRadio.loadService(ClientRegistryHelper.class);
    public static final ClientRenderingHelper RENDERING = CommonSimpleRadio.loadService(ClientRenderingHelper.class);
    public static final ClientCompatPlatform COMPAT = CommonSimpleRadio.loadService(ClientCompatPlatform.class);

}