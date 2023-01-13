package com.sap.cx.boosters.easy.core.interceptors;

import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import de.hybris.platform.servicelayer.interceptor.InterceptorContext;
import de.hybris.platform.servicelayer.interceptor.InterceptorException;
import de.hybris.platform.servicelayer.interceptor.RemoveInterceptor;
import org.apache.commons.collections.CollectionUtils;
import org.springframework.util.FileSystemUtils;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

public class EasyRepositoryRemoveInterceptor implements RemoveInterceptor<EasyRepositoryModel> {
    @Override
    public void onRemove(EasyRepositoryModel repository, InterceptorContext interceptorContext) throws InterceptorException {
        Set<EasyExtensionModel> extensions = repository.getExtensions();
        if (CollectionUtils.isNotEmpty(extensions)) {
            if(extensions.stream().anyMatch(EasyExtensionModel::getInstalled)){
                throw new InterceptorException("easy.repository.remove.installed.extensions.error", this);
            }
        }
        processPreRemoveTasks(repository);
    }

    private void processPreRemoveTasks(EasyRepositoryModel repository) throws InterceptorException {
        try {
            FileSystemUtils.deleteRecursively(Path.of(repository.getLocation()));
        } catch (IOException e) {
            throw new InterceptorException("easy.repository.remove.location.error", this);
        }
    }
}
