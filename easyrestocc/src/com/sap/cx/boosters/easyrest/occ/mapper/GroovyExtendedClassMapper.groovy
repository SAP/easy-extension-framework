package com.sap.cx.boosters.easyrest.occ.mapper

import ma.glasnost.orika.MappingContext
import org.codehaus.groovy.reflection.ClassInfo
import org.slf4j.Logger
import org.slf4j.LoggerFactory

// REVIEWME: this mighth be rewritten in java
class GroovyExtendedClassMapper implements ExtendedClassMapper {

    private static final Logger LOG = LoggerFactory.getLogger(GroovyExtendedClassMapper)

    @Override
    void map(Object source, Object target, MappingContext context ) {

        LOG.info('mapping {} -> {}',source,target)

        def sourceProperties = ClassInfo.getClassInfo(source.class)?.modifiedExpando?.expandoProperties

        if (sourceProperties) {

            sourceProperties.each { mp ->
                LOG.info('mapping meta property {}',mp.name)
                if (target.hasProperty(mp.name)) {
                    target[mp.name] = source[mp.name]
                }
                LOG.info('Source value {}, target value {}', source[mp.name], )
            }

        }

    }

}
