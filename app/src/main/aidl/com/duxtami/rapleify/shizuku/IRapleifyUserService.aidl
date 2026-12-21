package com.duxtami.rapleify.shizuku;

interface IRapleifyUserService {
    /** Called by Shizuku to cleanly terminate the privileged UserService process. */
    void destroy() = 16777114;

    /** Returns the UID the UserService is running under (expected: 2000 for ADB shell). */
    int getServiceUid() = 1;

    /**
     * Executes `am instrument` against RapleifyBrokerInstrumentation to apply or restore
     * non-persistent CarrierConfig overrides using UiAutomation.adoptShellPermissionIdentity().
     *
     * @param action "apply", "restore", or "inspect"
     * @param subId Subscription ID to target
     * @param modeKey "original", "hide_plus", or "strict_nr"
     * @param hideLtePlus Whether to set hide_lte_plus_data_icon_bool = true
     * @param hideDataRatWhenOff Whether to set always_show_data_rat_icon_bool = false
     * @return Raw stdout/stderr from `am instrument` prefixed with exit code line.
     */
    String runBrokerInstrumentation(
        String action,
        int subId,
        String modeKey,
        boolean hideLtePlus,
        boolean hideDataRatWhenOff,
        boolean clearFirst
    ) = 2;

    /**
     * Direct ICarrierConfigLoader.overrideConfig(subId, bundle, false) path used on builds prior
     * to the Oct 2025 security patch restriction or as an explicit fallback diagnostic.
     */
    String applyDirectCarrierConfig(
        int subId,
        boolean isRestore,
        String modeKey,
        boolean hideLtePlus,
        boolean hideDataRatWhenOff,
        boolean clearFirst
    ) = 3;

    /** Reads a safe, allow-listed system property via `getprop`. */
    String getSystemProperty(String key) = 4;

    /**
     * Collects read-only diagnostic snapshots (active overlays targeting SystemUI,
     * Android build / Nothing OS properties, and carrier_config service status).
     */
    String collectReadOnlyDiagnostics(int subId) = 5;
}
