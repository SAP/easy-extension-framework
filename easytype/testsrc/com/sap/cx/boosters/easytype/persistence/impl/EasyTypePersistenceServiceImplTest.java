package com.sap.cx.boosters.easytype.persistence.impl;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertThrows;

import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.platform.servicelayer.ServicelayerTransactionalTest;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.util.Config;

import javax.annotation.Resource;

import java.io.StringReader;

import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;

import com.sap.cx.boosters.easytype.constants.EasytypeConstants;
import com.sap.cx.boosters.easytype.model.EasyTypeInstallationModel;
import com.sap.cx.boosters.easytype.persistence.utils.EasyPersistenceUtil;


@IntegrationTest
public class EasyTypePersistenceServiceImplTest extends ServicelayerTransactionalTest
{

	@Resource
	private EasyTypePersistenceServiceImpl easyTypePersistenceService;

	@Resource
	private ModelService modelService;

	@Resource
	private EasyPersistenceUtil easyPersistenceUtil;

	@Resource
	private ConfigurationService configurationService;

	private short originalDeploymentTypeCodeMin;

	private short originalDeploymentTypeCodeMax;

	private static String getDeploymentTableName()
	{
		return Config.getString("db.tableprefix", "") + "ydeployments";
	}

	@Before
	public void setUp()
	{
		// This is required as some integration tests create easy types with the pre-configured min and max type code
		originalDeploymentTypeCodeMin = configurationService.getConfiguration()
				.getShort(EasytypeConstants.DEPLOYMENT_TYPECODE_MIN, (short) 14000);
		originalDeploymentTypeCodeMax = configurationService.getConfiguration().getShort(EasytypeConstants.DEPLOYMENT_TYPECODE_MAX, (short) 15000);
		configurationService.getConfiguration().setProperty(EasytypeConstants.DEPLOYMENT_TYPECODE_MIN, "30000");
		configurationService.getConfiguration().setProperty(EasytypeConstants.DEPLOYMENT_TYPECODE_MAX, "31000");
	}

	public void tearDown()
	{
		configurationService.getConfiguration()
				.setProperty(EasytypeConstants.DEPLOYMENT_TYPECODE_MIN, Short.valueOf(originalDeploymentTypeCodeMin));
		configurationService.getConfiguration()
				.setProperty(EasytypeConstants.DEPLOYMENT_TYPECODE_MAX, Short.valueOf(originalDeploymentTypeCodeMax));
	}

	@Test
	public void testGetDeploymentTypeCodeForExistingTypeCode()
	{
		final short expectedDeploymentTypeCode = 25000;
		final String typeName = EasytypeConstants.EXTENSIONNAME + "_CustomEasyType";
		final String insertStmt = "INSERT INTO " + getDeploymentTableName()
				+ "(TYPECODE, TABLENAME, PROPSTABLENAME, NAME, PACKAGENAME, SUPERNAME, EXTENSIONNAME, MODIFIERS, TYPESYSTEMNAME) "
				+ "VALUES (" + expectedDeploymentTypeCode + ", 'customeasytype', 'props', '" + typeName + "', '"
				+ EasytypeConstants.DEFAULT_PERSISTENCE_PACKAGE
				+ "', 'de.hybris.platform.persistence.GenericItem', 'easytype', 2, 'DEFAULT');";
		easyPersistenceUtil.getDBScriptExecutor().executeDml(new StringReader(insertStmt));

		final short deploymentTypeCode = easyTypePersistenceService.getDeploymentTypeCode("CustomEasyType");
		assertNotNull(deploymentTypeCode);
		assertEquals(expectedDeploymentTypeCode, deploymentTypeCode);
	}

	@Test
	public void testGetDeploymentTypeCodeForNonExistingTypeCodeWithoutEasyTypeInstallation()
	{
		final short deploymentTypeCode = easyTypePersistenceService.getDeploymentTypeCode("CustomEasyType");

		assertNotNull(deploymentTypeCode);
		assertEquals(easyTypePersistenceService.getDeploymentTypeCodeMin(), deploymentTypeCode);
	}

	@Test
	public void testGetDeploymentTypeCodeForNonExistingTypeCodeWithEasyTypeInstallationInRange()
	{
		final EasyTypeInstallationModel easyTypeInstallationModel = modelService.create(EasyTypeInstallationModel._TYPECODE);
		final short lastDeployedTypeCode = easyTypePersistenceService.getDeploymentTypeCodeMin();
		easyTypeInstallationModel.setLastDeployedTypeCode(lastDeployedTypeCode);
		modelService.save(easyTypeInstallationModel);

		final short deploymentTypeCode = easyTypePersistenceService.getDeploymentTypeCode("CustomEasyType");

		assertNotNull(deploymentTypeCode);
		assertEquals(lastDeployedTypeCode + 1, deploymentTypeCode);
	}

	@Test
	public void testGetDeploymentTypeCodeForNonExistingTypeCodeWithEasyTypeInstallationBelowRange()
	{
		final EasyTypeInstallationModel easyTypeInstallationModel = modelService.create(EasyTypeInstallationModel._TYPECODE);
		final short lastDeployedTypeCode = (short) (easyTypePersistenceService.getDeploymentTypeCodeMin() - 2);
		easyTypeInstallationModel.setLastDeployedTypeCode(lastDeployedTypeCode);
		modelService.save(easyTypeInstallationModel);

		assertThrows(IllegalStateException.class, () -> easyTypePersistenceService.getDeploymentTypeCode("CustomEasyType"));
	}

	@Test
	public void testGetDeploymentTypeCodeForNonExistingTypeCodeWithEasyTypeInstallationAboveRange()
	{
		final EasyTypeInstallationModel easyTypeInstallationModel = modelService.create(EasyTypeInstallationModel._TYPECODE);
		final short lastDeployedTypeCode = (short) (easyTypePersistenceService.getDeploymentTypeCodeMax());
		easyTypeInstallationModel.setLastDeployedTypeCode(lastDeployedTypeCode);
		modelService.save(easyTypeInstallationModel);

		assertThrows(IllegalStateException.class, () -> easyTypePersistenceService.getDeploymentTypeCode("CustomEasyType"));
	}

	@Test
	public void testGetDeploymentTypeCodeForNonExistingTypeCodeWithEasyTypeInstallationConflictExistingTypeCode()
	{
		final EasyTypeInstallationModel easyTypeInstallationModel = modelService.create(EasyTypeInstallationModel._TYPECODE);
		final short lastDeployedTypeCode = 3;
		easyTypeInstallationModel.setLastDeployedTypeCode(lastDeployedTypeCode);
		modelService.save(easyTypeInstallationModel);

		assertThrows(IllegalStateException.class, () -> easyTypePersistenceService.getDeploymentTypeCode("CustomEasyType"));
	}
}
