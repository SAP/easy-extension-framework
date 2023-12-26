package com.sap.cx.boosters.easy.webservicescommons.mapper;

import ma.glasnost.orika.DefaultFieldMapper;
import ma.glasnost.orika.MapperFactory;
import ma.glasnost.orika.metadata.ClassMapBuilder;
import ma.glasnost.orika.metadata.ClassMapBuilderFactory;
import ma.glasnost.orika.metadata.Type;
import ma.glasnost.orika.property.PropertyResolverStrategy;

public class EasyClassMapBuilder<A,B> extends ClassMapBuilder<A,B> {

    public static class Factory extends ClassMapBuilderFactory {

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
            builder.customize(new MetaClassMapper<>(builder));
            return builder;
        }

        @Override
        public <A, B> ClassMapBuilder<A, B> map(Class<A> aType, Type<B> bType) {
            var builder = super.map(aType, bType);
            builder.customize(new MetaClassMapper<>(builder));
            return builder;
        }

        @Override
        public <A, B> ClassMapBuilder<A, B> map(Type<A> aType, Class<B> bType) {
            var builder = super.map(aType, bType);
            builder.customize(new MetaClassMapper<>(builder));
            return builder;
        }

        @Override
        public <A, B> ClassMapBuilder<A, B> map(Class<A> aType, Class<B> bType) {
            var builder = super.map(aType, bType);
            builder.customize(new MetaClassMapper<>(builder));
            return builder;
        }

    }

    public EasyClassMapBuilder(Type<A> aType, Type<B> bType, MapperFactory mapperFactory, PropertyResolverStrategy propertyResolver, DefaultFieldMapper... defaults) {
        super(aType, bType, mapperFactory, propertyResolver, defaults);
    }

}
