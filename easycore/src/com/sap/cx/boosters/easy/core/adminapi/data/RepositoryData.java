/*
 * Copyright (c) 2027 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.adminapi.data;

import com.sap.cx.boosters.easy.core.data.EasyRepository;
import com.sap.cx.boosters.easy.core.security.EasySecrets;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * A repository, without its login and its secret: the login can be a token too.
 */
@Schema(name = "EasyRepository", description = "A repository of easy extensions. Its login and its secret are never shown")
public record RepositoryData(
        @Schema(description = "The code, used in the addresses") String code,
        @Schema(description = "The name") String name,
        @Schema(description = "The address of the Git repository, without logins and parameters. Empty for a local repository") String url,
        @Schema(description = "The branch of the Git repository") String branch,
        @Schema(description = "The release of a system repository") String release,
        @Schema(description = "If this is a system repository") boolean system,
        @Schema(description = "If the actions for all extensions are allowed") boolean bulkOperationsEnabled,
        @Schema(description = "The running event for all extensions, if there is one") String runningEventId,
        @Schema(description = "The number of extensions that are known since the last update") int extensionCount) {

    /**
     * @param repository the repository
     * @return what the API shows of it
     */
    public static RepositoryData of(final EasyRepository repository) {
        return new RepositoryData(repository.getCode(), repository.getName(), EasySecrets.hideInUrls(repository.getUrl()), repository.getBranch(), repository.getRelease(),
                repository.isSystem(), repository.isBulkOperationsEnabled(), repository.getRunningEventId(),
                null == repository.getExtensions() ? 0 : repository.getExtensions().size());
    }
}
