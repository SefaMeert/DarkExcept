package com.sefameert.darkexcept.privilege;

interface IShizukuSettingsService {
    void destroy() = 16777114;

    int getUid() = 1;

    @nullable String getSetting(String namespace, String key) = 2;

    boolean putSetting(String namespace, String key, String value) = 3;
}
