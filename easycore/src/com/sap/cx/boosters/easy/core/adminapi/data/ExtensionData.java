/*
 * Copyright (c) 2027 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.adminapi.data;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.security.EasySettings;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Map;
import java.util.Set;

/**
 * An easy extension, without the values of its secret settings.
 */
@Schema(name = "EasyExtension", description = "An easy extension. Settings that are secret are only named in hiddenSettings")
public record ExtensionData(
        @Schema(description = "The id, used in the addresses") String id,
        String groupId,
        String repository,
        String name,
        String description,
        String vendor,
        Set<String> authors,
        Set<String> tags,
        String documentation,
        String thumbnail,
        boolean installed,
        @Schema(description = "If it is not installed, or if another version or commit is available") boolean installationNeeded,
        @Schema(description = "If it is installed, but no longer in the repository") boolean orphaned,
        @Schema(description = "If it belongs to a system repository") boolean system,
        @Schema(description = "If it can't be uninstalled, because it belongs to a system repository") boolean systemLocked,
        boolean requiredForStartup,
        boolean installOnInit,
        String installedVersion,
        String availableVersion,
        @Schema(description = "The commit, or the release of a system repository") String installedRevision,
        @Schema(description = "The commit, or the release of a system repository") String availableRevision,
        @Schema(description = "The version of the framework that the available version is made for") String easyVersion,
        @Schema(description = "The extensions that must be there: easy extensions in easy, extensions of SAP Commerce in commerce") Map<String, Set<String>> requires,
        @Schema(description = "The state of its last event: RUNNING, SUCCESS, WARNING or FAILED") String lastEventStatus,
        @Schema(description = "The progress of its last event in percent") int progressPercentage,
        @Schema(description = "The JSON schema of the settings. Empty if it has none") Map<String, Object> configurationSchema,
        @Schema(description = "The settings of the last installation, without those that are secret") Map<String, Object> configuration,
        @Schema(description = "The names of the settings that have a value, but are not shown") Set<String> hiddenSettings) {

    private static final String INSTALLED = "installed";
    private static final String AVAILABLE = "available";

    /**
     * @param extension the extension
     * @return what the API shows of it
     */
    @SuppressWarnings("unchecked")
    public static ExtensionData of(final EasyExtension extension) {
        final EasySettings settings = new EasySettings(extension.getConfigurationSchema(), extension.getConfiguration());
        return new ExtensionData(extension.getId(), extension.getGroupId(), extension.getRepoCode(), extension.getName(), extension.getDescription(), extension.getVendor(),
                extension.getAuthors(), extension.getTags(), extension.getDocumentation(), extension.getThumbnail(),
                extension.isInstalled(), extension.isInstallationNeeded(), extension.isOrphaned(), extension.isSystem(), extension.isSystemLocked(),
                extension.isRequiredForStartup(), extension.isInstallOnInit(),
                get(extension.getVersion(), INSTALLED), get(extension.getVersion(), AVAILABLE),
                get(extension.getRevision(), INSTALLED), get(extension.getRevision(), AVAILABLE), get(extension.getEasyVersion(), AVAILABLE),
                extension.getRequires(), extension.getLastEventStatus(), extension.getProgressPercentage(),
                settings.getVisibleSchema(), settings.getVisible(), settings.getHiddenNames());
    }

    private static String get(final Object versions, final String type) {
        return versions instanceof Map<?, ?> map && null != map.get(type) ? map.get(type).toString() : null;
    }
}
