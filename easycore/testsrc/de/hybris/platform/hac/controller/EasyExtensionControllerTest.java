///*
// * Copyright (c) 2022 SAP SE or an SAP affiliate company. All rights reserved.
// */
//package de.hybris.platform.hac.controller;
//
//import static org.assertj.core.api.Assertions.assertThat;
//import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
//import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
//import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
//import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
//
//import de.hybris.bootstrap.annotations.IntegrationTest;
//import de.hybris.platform.servicelayer.ServicelayerBaseTest;
//
//import javax.annotation.Resource;
//
//import org.junit.Test;
//import org.junit.runner.RunWith;
//import org.springframework.test.context.ContextConfiguration;
//import org.springframework.test.context.TestContext;
//import org.springframework.test.context.junit4.SpringJUnit4ClassRunner;
//import org.springframework.test.context.web.WebAppConfiguration;
//import org.springframework.test.web.servlet.MockMvc;
//
//
//@IntegrationTest
//@RunWith(SpringJUnit4ClassRunner.class)
//@ContextConfiguration(classes =
//{ TestContext.class })
//@WebAppConfiguration
//public class EasyExtensionControllerTest extends ServicelayerBaseTest
//{
//	@Resource
//	private EasyExtensionController controller;
//	@Resource
//	private MockMvc mockMvc;
//
//	/**
//	 * check if context is up.
//	 */
//	public void contextLoads()
//	{
//		assertThat(controller).isNotNull();
//	}
//
//	/**
//	 * Test method for
//	 * {@link de.hybris.platform.hac.controller.EasyExtensionController#listExtensions(org.springframework.ui.Model)}.
//	 *
//	 * @throws Exception
//	 */
//	@Test
//	public final void testListExtensions() throws Exception
//	{
//		this.mockMvc.perform(get("/easyhac/extensions")).andDo(print()).andExpect(status().isOk());
//	}
//
//	/**
//	 * Test method for
//	 * {@link de.hybris.platform.hac.controller.EasyExtensionController#redeployExtensions(org.springframework.ui.Model)}.
//	 *
//	 * @throws Exception
//	 */
//	@Test
//	public final void testRedeployExtensions() throws Exception
//	{
//		this.mockMvc.perform(post("/easyhac/redeployExtns")).andDo(print()).andExpect(status().isOk());
//	}
//
//	/**
//	 * Test method for
//	 * {@link de.hybris.platform.hac.controller.EasyExtensionController#redeployBeans(org.springframework.ui.Model)}.
//	 *
//	 * @throws Exception
//	 */
//	@Test
//	public final void testRedeployBeans() throws Exception
//	{
//		this.mockMvc.perform(post("/easyhac/redeployBeans")).andDo(print()).andExpect(status().isOk());
//	}
//
//	/**
//	 * Test method for
//	 * {@link de.hybris.platform.hac.controller.EasyExtensionController#execute(java.lang.String, java.lang.String, org.springframework.ui.Model)}.
//	 *
//	 * @throws Exception
//	 */
//	@Test
//	public final void testExecute() throws Exception
//	{
//		this.mockMvc.perform(post("/easyhac/configUpdate")).andDo(print()).andExpect(status().isOk());
//	}
//
//	/**
//	 * Test method for {@link de.hybris.platform.hac.controller.EasyExtensionController#getEasyExtensions()}.
//	 *
//	 * @throws Exception
//	 */
//	@Test
//	public final void testGetEasyExtensions() throws Exception
//	{
//		this.mockMvc.perform(get("/easyhac/results")).andDo(print()).andExpect(status().isOk());
//	}
//
//}
