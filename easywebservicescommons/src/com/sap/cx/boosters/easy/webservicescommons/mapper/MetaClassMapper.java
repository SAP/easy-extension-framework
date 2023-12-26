package com.sap.cx.boosters.easy.webservicescommons.mapper;

import de.hybris.platform.core.Registry;
import ma.glasnost.orika.CustomMapper;
import ma.glasnost.orika.MappingContext;
import ma.glasnost.orika.metadata.ClassMapBuilder;

public class MetaClassMapper <A,B> extends CustomMapper<A,B> {

    ClassMapBuilder<A, B> classMapBuilder;

    ExtendedClassMapper extendedClassMapper;

    MetaClassMapper(ClassMapBuilder<A, B> classMapBuilder) {
        this.classMapBuilder = classMapBuilder;
        this.extendedClassMapper = Registry.getApplicationContext().getBean("groovyExtendedClassMapper", ExtendedClassMapper.class);
    }

    @Override
    public void mapAtoB(A source, B target, MappingContext context) {
        System.out.printf(">>> mapping %s -> %s%n",source,target);
        extendedClassMapper.map(classMapBuilder,source,target,context);
    }

    @Override
    public void mapBtoA(B source, A target, MappingContext context) {
        System.out.printf(">>> mapping %s -> %s%n",source,target);
        extendedClassMapper.map(classMapBuilder,source,target,context);
    }

}
