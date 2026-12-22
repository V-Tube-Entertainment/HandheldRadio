package com.envarcade.handheldradio.platform;

import com.envarcade.handheldradio.CommonSimpleRadio;
import com.envarcade.handheldradio.platform.services.CompatPlatform;
import com.envarcade.handheldradio.platform.services.NetworkingHelper;
import com.envarcade.handheldradio.platform.services.PlatformHelper;
import com.envarcade.handheldradio.platform.services.RegistryHelper;

public class Services {
    public static final PlatformHelper PLATFORM = CommonSimpleRadio.loadService(PlatformHelper.class);
    public static final NetworkingHelper NETWORKING = CommonSimpleRadio.loadService(NetworkingHelper.class);
    public static final RegistryHelper REGISTRY = CommonSimpleRadio.loadService(RegistryHelper.class);
    public static final CompatPlatform COMPAT = CommonSimpleRadio.loadService(CompatPlatform.class);
}