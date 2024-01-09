package com.sap.cx.boosters.easyrest.occ.mapper;

import de.hybris.platform.core.Registry;
import ma.glasnost.orika.CustomMapper;
import ma.glasnost.orika.Mapper;
import ma.glasnost.orika.MappingContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MetaClassMapper <A,B> extends CustomMapper<A,B> {

    private static final Logger LOG = LoggerFactory.getLogger(MetaClassMapper.class);

    Mapper<A, B> customizedMapper;

    ExtendedClassMapper extendedClassMapper;

    MetaClassMapper(Mapper<A, B> customizedMapper) {
        this.customizedMapper = customizedMapper;
        this.extendedClassMapper = Registry.getApplicationContext().getBean("groovyExtendedClassMapper", ExtendedClassMapper.class);
    }

    @Override
    public void mapAtoB(A a, B b, MappingContext context) {
        LOG.debug("mapping {} -> {}",a,b);
        if (customizedMapper != null) customizedMapper.mapAtoB(a, b, context);
        extendedClassMapper.map(a,b,context);
    }

    @Override
    public void mapBtoA(B b, A a, MappingContext context) {
        LOG.debug("mapping {} -> {}",b,a);
        if (customizedMapper != null) customizedMapper.mapBtoA(b, a, context);
        extendedClassMapper.map(b,a,context);
    }

}
