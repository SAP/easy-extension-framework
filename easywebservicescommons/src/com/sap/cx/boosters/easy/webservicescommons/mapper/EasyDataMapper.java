package com.sap.cx.boosters.easy.webservicescommons.mapper;

import de.hybris.platform.webservicescommons.mapping.impl.DefaultDataMapper;
import ma.glasnost.orika.impl.DefaultMapperFactory;

public class EasyDataMapper extends DefaultDataMapper {

    @Override
    protected void configureFactoryBuilder(DefaultMapperFactory.Builder factoryBuilder) {
        super.configureFactoryBuilder(factoryBuilder);
        factoryBuilder.classMapBuilderFactory(new EasyClassMapBuilder.Factory());
    }

}
