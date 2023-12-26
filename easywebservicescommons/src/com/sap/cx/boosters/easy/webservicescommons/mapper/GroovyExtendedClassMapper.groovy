package com.sap.cx.boosters.easy.webservicescommons.mapper

import ma.glasnost.orika.MappingContext
import ma.glasnost.orika.metadata.ClassMapBuilder
import org.codehaus.groovy.reflection.ClassInfo

class GroovyExtendedClassMapper implements ExtendedClassMapper {

    void map(ClassMapBuilder classMapBuilder, Object source, Object target, MappingContext context ) {

        def customizedMapper = classMapBuilder.customizedMapper

        if (customizedMapper) customizedMapper.mapAtoB(source, target, context)

        println ">>> mapping ${source} -> ${target}"

        def sourceProperties = ClassInfo.getClassInfo(source.class)?.modifiedExpando?.expandoProperties

        if (sourceProperties) {

            println ">>> sourceProperties ${sourceProperties.size()}"

            sourceProperties.each { mp ->
                println ">>> mapping ${mp.name}"
                if (target.hasProperty(mp.name)) {
                    target[mp.name] = source[mp.name]
                }
            }

        }

    }

}
