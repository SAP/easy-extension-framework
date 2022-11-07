import com.sap.cx.boosters.easytype.constants.EasytypeConstants
import de.hybris.platform.core.enums.TypeOfCollectionEnum
import de.hybris.platform.core.model.type.CollectionTypeModel

CollectionTypeModel collectionType = modelService.create(CollectionTypeModel.class);
collectionType.setCode("AuthMethodsEnumSet")
collectionType.setName("Authentication Methods", commonI18NService.getLocaleForIsoCode("en"))
collectionType.setDescription("Authentication Methods", commonI18NService.getLocaleForIsoCode("en"))
collectionType.setElementType(typeService.getTypeForCode("AuthMethodsEnum"))
collectionType.setTypeOfCollection(TypeOfCollectionEnum.SET);
collectionType.setExtensionName(EasytypeConstants.EXTENSIONNAME)
collectionType.setAutocreate(true)
collectionType.setGenerate(false)

modelService.save(collectionType);