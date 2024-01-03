package com.sap.cx.boosters.easy.webservicescommons.mapper;

import ma.glasnost.orika.DefaultFieldMapper;
import ma.glasnost.orika.Mapper;
import ma.glasnost.orika.MapperFactory;
import ma.glasnost.orika.metadata.ClassMapBuilder;
import ma.glasnost.orika.metadata.Type;
import ma.glasnost.orika.property.PropertyResolverStrategy;
import org.apache.commons.lang3.reflect.FieldUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.util.ReflectionUtils;

public class EasyClassMapBuilder<A,B> extends ClassMapBuilder<A,B> {

    private static final Logger LOG = LoggerFactory.getLogger(EasyClassMapBuilder.class);

    public static class Factory extends ClassMapBuilder.Factory {

        private <A,B> Mapper<A, B> getCustomizedMapper(ClassMapBuilder<A,B> builder) {
            try {
                // REVIEWME
                var customizedMapper = (Mapper<A, B>)FieldUtils.readField(builder, "customizedMapper",true);
                if (customizedMapper != null) {
                    LOG.info("found customizedMapper %s -> %s",builder,customizedMapper);
                }
                return customizedMapper;
            } catch (IllegalAccessException e) {
                throw new RuntimeException(e);
            }
        }

        @Override
        protected <A, B> ClassMapBuilder<A, B> newClassMapBuilder(
                Type<A> aType,
                Type<B> bType,
                MapperFactory mapperFactory,
                PropertyResolverStrategy propertyResolver,
                DefaultFieldMapper[] defaults) {
            return new EasyClassMapBuilder(aType, bType, mapperFactory, propertyResolver, defaults);
        }

        @Override
        public <A, B> ClassMapBuilder<A, B> map(Type<A> aType, Type<B> bType) {
            var builder =  super.map(aType, bType);
            builder.customize(new MetaClassMapper<>(getCustomizedMapper(builder)));
            return builder;
        }

        @Override
        public <A, B> ClassMapBuilder<A, B> map(Class<A> aType, Type<B> bType) {
            var builder = super.map(aType, bType);
            getCustomizedMapper(builder);
            builder.customize(new MetaClassMapper<>(getCustomizedMapper(builder)));
            return builder;
        }

        @Override
        public <A, B> ClassMapBuilder<A, B> map(Type<A> aType, Class<B> bType) {
            var builder = super.map(aType, bType);
            getCustomizedMapper(builder);
            builder.customize(new MetaClassMapper<>(getCustomizedMapper(builder)));
            return builder;
        }

        @Override
        public <A, B> ClassMapBuilder<A, B> map(Class<A> aType, Class<B> bType) {
            var builder = super.map(aType, bType);
            getCustomizedMapper(builder);
            builder.customize(new MetaClassMapper<>(getCustomizedMapper(builder)));
            return builder;
        }

    }

    public EasyClassMapBuilder(Type<A> aType, Type<B> bType, MapperFactory mapperFactory, PropertyResolverStrategy propertyResolver, DefaultFieldMapper... defaults) {
        super(aType, bType, mapperFactory, propertyResolver, defaults);
    }

}
