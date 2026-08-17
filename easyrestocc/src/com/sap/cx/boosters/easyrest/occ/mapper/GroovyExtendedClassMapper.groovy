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

        LOG.debug('mapping {} -> {}',source, target)

        def sourceProperties = ClassInfo.getClassInfo(source.class)?.modifiedExpando?.expandoProperties

        if (sourceProperties) {

            sourceProperties.each { mp ->
                LOG.debug('mapping meta property {}',mp.name)
                if (target.hasProperty(mp.name)) {
                    target[mp.name] = source[mp.name]
                }
                LOG.debug('Source value {}, target value {}', source[mp.name], )
            }

        }

    }

}
