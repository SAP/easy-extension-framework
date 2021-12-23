/*
 * Copyright (c) 2021 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easycore.service.impl;

import de.hybris.platform.core.Registry;
import de.hybris.platform.regioncache.CacheValueLoadException;
import de.hybris.platform.regioncache.CacheValueLoader;
import de.hybris.platform.regioncache.key.CacheKey;
import de.hybris.platform.scripting.engine.AutoDisablingScriptStrategy;
import de.hybris.platform.scripting.engine.ScriptExecutable;
import de.hybris.platform.scripting.engine.ScriptingLanguagesService;
import de.hybris.platform.scripting.engine.content.AutoDisablingScriptContent;
import de.hybris.platform.scripting.engine.content.ScriptContent;
import de.hybris.platform.scripting.engine.exception.ScriptCompilationException;
import de.hybris.platform.scripting.engine.exception.ScriptURIException;
import de.hybris.platform.scripting.engine.impl.DefaultScriptingLanguagesService;
import de.hybris.platform.scripting.engine.impl.InterpretedScriptExecutable;
import de.hybris.platform.scripting.engine.impl.PrecompiledExecutable;
import de.hybris.platform.scripting.engine.internal.ScriptEngineType;
import de.hybris.platform.scripting.engine.internal.ScriptEnginesRegistry;
import de.hybris.platform.scripting.engine.internal.cache.ScriptExecutablesCacheService;
import de.hybris.platform.scripting.engine.repository.CacheableScriptsRepository;
import de.hybris.platform.scripting.engine.repository.ScriptRepositoriesRegistry;
import de.hybris.platform.scripting.engine.repository.ScriptsRepository;
import de.hybris.platform.util.Utilities;
import de.hybris.platform.util.logging.Logs;

import java.io.File;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.PostConstruct;
import javax.script.Bindings;
import javax.script.Compilable;
import javax.script.CompiledScript;
import javax.script.ScriptContext;
import javax.script.ScriptEngine;
import javax.script.ScriptEngineFactory;
import javax.script.ScriptEngineManager;
import javax.script.ScriptException;

import org.apache.commons.lang.StringUtils;
import org.apache.log4j.Logger;
import org.springframework.context.ApplicationContext;

import com.coveo.nashorn_modules.FilesystemFolder;
import com.coveo.nashorn_modules.Require;
import com.google.common.base.Preconditions;

import jdk.nashorn.api.scripting.NashornScriptEngine;


/**
 *
 */
public class EasyCoreScriptingLanguagesService implements ScriptingLanguagesService
{
	private static final Logger LOG = Logger.getLogger(DefaultScriptingLanguagesService.class);
	private static final String JAVASCRIPT_MODULES_SUB_DIR = "javascript_modules";

	private ScriptEngineManager engineManager;
	private ScriptExecutablesCacheService cacheService;
	private ScriptEnginesRegistry scriptEnginesRegistry;
	private ScriptRepositoriesRegistry scriptRepositoriesRegistry;

	private final Map<String, EngineLoadingStrategy> engine2loadingStrategyMap = new ConcurrentHashMap<String, EasyCoreScriptingLanguagesService.EngineLoadingStrategy>();

	@PostConstruct
	public void init()
	{
		engineManager = new ScriptEngineManager();
	}

	@Override
	public ScriptExecutable getExecutableByContent(final ScriptContent scriptContent)
	{
		return buildExecutableFromContent(scriptContent);
	}

	private ScriptEngine getEngine(final String engineName)
	{
		final String engineKey = generateEngineKey(engineName);
		final EngineLoadingStrategy strat = engine2loadingStrategyMap.get(engineKey);

		ScriptEngine engine = strat == null ? createLoadStrategyAndLoad(engineName, engineKey) : strat.load();

		if (engine instanceof NashornScriptEngine)
		{
			engine = enableJavaScriptModules(engine);
		}

		return engine;
	}

	private ScriptEngine enableJavaScriptModules(final ScriptEngine engine)
	{
		final FilesystemFolder rootFolder = FilesystemFolder.create(new File(getTempDir()), "UTF-8");
		System.out.println("Enable JavaScript Modules for " + rootFolder.getPath());
		LOG.debug("Enable JavaScript Modules for " + rootFolder.getPath());

		final NashornScriptEngine nashornScriptEngine = (NashornScriptEngine) engine;

		try
		{
			final com.coveo.nashorn_modules.Module module = Require.enable(nashornScriptEngine, rootFolder);
		}
		catch (final ScriptException e)
		{
			e.printStackTrace();
		}

		return engine;

	}

	private String getTempDir()
	{
		final String platformTempDir = Utilities.getPlatformConfig().getSystemConfig().getTempDir().getPath();

		final File tmpDir = new File(platformTempDir, JAVASCRIPT_MODULES_SUB_DIR);
		if (!tmpDir.isDirectory() && !tmpDir.mkdirs())
		{
			LOG.warn("Failed to create tmp directory '" + tmpDir.getAbsolutePath() + "'.");
		}

		return tmpDir.getAbsolutePath();
	}

	private String generateEngineKey(final String engineName)
	{
		return engineName + "_" + Registry.getApplicationContext().getClassLoader().hashCode();
	}

	/*
	 * For performance reasons we determine how to load a engine only *once* and then cache the loading strategy. Keep in
	 * mind that script engines may be requested *very* frequently!
	 */
	private ScriptEngine createLoadStrategyAndLoad(final String engineName, final String engineKey)
	{
		// engine type is constant and immuatbe so we can inline it
		final ScriptEngineType engineType = scriptEnginesRegistry.getScriptEngineType(engineName);

		// 1. try to load by name
		EngineLoadingStrategy newStrategy = () -> engineManager.getEngineByName(engineType.getName());
		ScriptEngine engine = newStrategy.load();

		// 2. try to load by file extension
		if (engine == null)
		{
			newStrategy = () -> engineManager.getEngineByExtension(engineType.getFileExtension());
			engine = newStrategy.load();
		}

		// 3. try to load by mime type
		if (engine == null)
		{
			newStrategy = () -> engineManager.getEngineByMimeType(engineType.getMime());
			engine = newStrategy.load();
		}

		if (engine != null)
		{
			if (engineType.canBeCached())
			{
				newStrategy = new CachedEngineLoadingStrategy(engine);
			}
			engine2loadingStrategyMap.put(engineKey, newStrategy);
			return engine;
		}
		// no luck -> error
		else
		{
			throw new IllegalStateException(
					"No such engine identified by: " + engineType + " (lookup order by 'name', 'file extension', 'mime')");
		}
	}

	private interface EngineLoadingStrategy
	{
		ScriptEngine load();
	}

	@Override
	public ScriptExecutable getExecutableByURI(final String scriptURI)
	{
		if (LOG.isDebugEnabled())
		{
			LOG.debug("Getting executable by scriptURI [scriptURI: " + scriptURI + "]");
		}

		final String[] uriParts = splitScriptURI(scriptURI);
		final String protocol = uriParts[0];
		final String path = uriParts[1];

		final ScriptsRepository repository = scriptRepositoriesRegistry.getRepositoryByProtocol(protocol);

		if (repository == null)
		{
			throw new IllegalStateException("Repository must not be null");
		}

		final CacheableScriptsRepository cachingRepository = asCachingRepository(repository);
		if (cachingRepository != null)
		{
			final CacheKey cacheKey = cachingRepository.createCacheKey(protocol, path);
			final URIScriptExecutableLoader loader = new URIScriptExecutableLoader(cachingRepository, scriptURI);
			final ScriptExecutablesCacheService.ScriptDTO scriptDTO = cacheService.putOrGetFromCache(cacheKey, loader);

			final ScriptEngine engine = scriptDTO.getEngine();
			final Bindings bidings = engine.getBindings(ScriptContext.ENGINE_SCOPE);
			LOG.error("<Script DTO> bidings: " + bidings.get("require"));

			final Map<String, Object> context = new HashMap<String, Object>();
			//final Map<String, Object> context = scriptDTO.getGlobalContext(); //Pb with UnsupportedOperationException
			LOG.error("<Script DTO> context before: " + context);
			context.put("require", bidings.get("require"));
			context.put("module", bidings.get("module"));
			context.put("exports", bidings.get("exports"));
			LOG.error("<Script DTO>  context after: " + context);

			return create(scriptDTO.getScript(), context, scriptDTO.getEngine().getFactory(), scriptDTO.getStrategy());
		}
		else
		{
			return buildExecutableFromContent(repository.lookupScript(protocol, path));
		}
	}

	private ScriptExecutable buildExecutableFromContent(final ScriptContent scriptContent)
	{
		final ScriptEngine engine = getEngine(scriptContent.getEngineName());
		final Object scriptBody = precompileOrGetRaw(engine, scriptContent);

		final Bindings bidings = engine.getBindings(ScriptContext.ENGINE_SCOPE);
		LOG.error("<Script content> bidings: " + bidings.get("require"));

		LOG.error("<Script content> context before: " + scriptContent.getCustomContext());
		//context = scriptContent.getCustomContext(); Pb with UnsupportedOperationException
		final Map<String, Object> context = new HashMap<String, Object>();
		context.put("require", bidings.get("require"));
		context.put("module", bidings.get("module"));
		context.put("exports", bidings.get("exports"));
		LOG.error("<Script content> context after: " + context);

		ScriptExecutable scriptExecutable = null;

		try
		{
			scriptExecutable = create(scriptBody, context, engine.getFactory(), getAutoDisablingScriptStrategy(scriptContent));
		}
		catch (final Throwable e)
		{
			e.printStackTrace();
			LOG.error(e.getMessage());
		}

		return scriptExecutable;
	}

	private ScriptExecutable create(final Object scriptBody, final Map<String, Object> globalContext,
			final ScriptEngineFactory factory, final AutoDisablingScriptStrategy strategy)
	{
		if (scriptBody instanceof CompiledScript)
		{
			return new PrecompiledExecutable((CompiledScript) scriptBody, globalContext, getApplicationContext(), strategy);
		}
		else
		{
			return new InterpretedScriptExecutable((String) scriptBody, factory, getApplicationContext(), globalContext, strategy);
		}
	}

	ApplicationContext getApplicationContext()
	{
		return Registry.getApplicationContext();
	}

	private Object precompileOrGetRaw(final ScriptEngine engine, final ScriptContent scriptContent)
	{
		if (isCompilable(engine))
		{
			if (LOG.isDebugEnabled())
			{
				LOG.debug("Precompiling scriptContent: " + scriptContent);
			}

			try
			{
				return ((Compilable) engine).compile(scriptContent.getContent());
			}
			catch (final ScriptException e)
			{
				throw new ScriptCompilationException(e.getMessage(), e);
			}
			catch (final Throwable e)
			{
				Logs.debug(LOG, () -> "Compilation of script has failed. Will try Interpreted version. [engine: " + engine
						+ ", message: " + e.getMessage() + "]");
			}
		}

		return scriptContent.getContent();
	}

	private boolean isCompilable(final ScriptEngine engine)
	{
		return engine instanceof Compilable;
	}

	private CacheableScriptsRepository asCachingRepository(final ScriptsRepository repository)
	{
		try
		{
			return (CacheableScriptsRepository) repository;
		}
		catch (final ClassCastException e)
		{
			return null;
		}
	}

	private String[] splitScriptURI(final String scriptURI)
	{
		try
		{
			final String[] uriParts = scriptURI.split("://");
			validateUriParts(uriParts);
			uriParts[0] = uriParts[0].trim();
			uriParts[1] = uriParts[1].trim();

			return uriParts;
		}
		catch (final Exception e)
		{
			throw new ScriptURIException(e.getMessage(), e);
		}
	}

	private void validateUriParts(final String[] uriParts)
	{
		Preconditions.checkNotNull(uriParts, "Split result for URI cannot be null");
		Preconditions.checkState(uriParts.length == 2,
				"Split result for URI must have 2 parts - protocol and path (ie. classpath://foo/bar)");
		Preconditions.checkState(StringUtils.isNotBlank(uriParts[0]), "Protocol part must not be empty");
		Preconditions.checkState(StringUtils.isNotBlank(uriParts[1]), "Path part must not be empty");
	}

	public void setCacheService(final ScriptExecutablesCacheService cacheService)
	{
		this.cacheService = cacheService;
	}

	public void setScriptEnginesRegistry(final ScriptEnginesRegistry scriptEnginesRegistry)
	{
		this.scriptEnginesRegistry = scriptEnginesRegistry;
	}

	public void setScriptRepositoriesRegistry(final ScriptRepositoriesRegistry scriptRepositoriesRegistry)
	{
		this.scriptRepositoriesRegistry = scriptRepositoriesRegistry;
	}

	private AutoDisablingScriptStrategy getAutoDisablingScriptStrategy(final ScriptContent scriptContent)
	{
		if (scriptContent instanceof AutoDisablingScriptContent)
		{
			return ((AutoDisablingScriptContent) scriptContent).getAutoDisablingScriptStrategy();
		}

		return null;
	}

	public class URIScriptExecutableLoader implements CacheValueLoader<ScriptExecutablesCacheService.ScriptDTO>
	{
		private final CacheableScriptsRepository repository;
		private final String scriptURI;

		private URIScriptExecutableLoader(final CacheableScriptsRepository repository, final String scriptURI)
		{
			this.repository = repository;
			this.scriptURI = scriptURI;
		}

		@Override
		public ScriptExecutablesCacheService.ScriptDTO load(final CacheKey key) throws CacheValueLoadException
		{
			final ScriptContent scriptContent = repository.lookupScript(key);
			final ScriptEngine engine = getEngine(scriptContent.getEngineName());

			return new ScriptExecutablesCacheService.ScriptDTO(scriptURI, precompileOrGetRaw(engine, scriptContent),
					scriptContent.getCustomContext(), engine, getAutoDisablingScriptStrategy(scriptContent));
		}

	}

	private static final class CachedEngineLoadingStrategy implements EngineLoadingStrategy
	{
		private final ScriptEngine engine;

		CachedEngineLoadingStrategy(final ScriptEngine engine)
		{
			this.engine = engine;
		}

		@Override
		public ScriptEngine load()
		{
			return engine;
		}

	}
}