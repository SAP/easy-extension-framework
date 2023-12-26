package com.sap.cx.boosters.easy.webservicescommons.mapper;

import ma.glasnost.orika.MappingContext;
import ma.glasnost.orika.metadata.ClassMapBuilder;

public interface ExtendedClassMapper {

    void map(ClassMapBuilder classMapBuilder, Object source, Object target, MappingContext context);

}
