package com.sap.cx.boosters.easy.webservicescommons.mapper;

import de.hybris.platform.core.Registry;
import ma.glasnost.orika.CustomMapper;
import ma.glasnost.orika.Mapper;
import ma.glasnost.orika.MappingContext;

public class MetaClassMapper <A,B> extends CustomMapper<A,B> {

    Mapper<A, B> customizedMapper;

    ExtendedClassMapper extendedClassMapper;

    MetaClassMapper(Mapper<A, B> customizedMapper) {
        this.customizedMapper = customizedMapper;
        this.extendedClassMapper = Registry.getApplicationContext().getBean("groovyExtendedClassMapper", ExtendedClassMapper.class);
    }

    @Override
    public void mapAtoB(A a, B b, MappingContext context) {
        System.out.printf(">>> mapping %s -> %s%n",a,b);
        if (customizedMapper != null) customizedMapper.mapAtoB(a, b, context);
        extendedClassMapper.map(a,b,context);
    }

    @Override
    public void mapBtoA(B b, A a, MappingContext context) {
        System.out.printf(">>> mapping %s -> %s%n",b,a);
        if (customizedMapper != null) customizedMapper.mapBtoA(b, a, context);
        extendedClassMapper.map(b,a,context);
    }

}
