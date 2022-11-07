import groovy.json.JsonSlurper

import java.nio.file.Files
import java.nio.file.Path

def path = Path.of("easytypedeploymenttemplate.sql")

def ydeploymnetsRecordTemplate = Files.readString(path)

def jsonSlurper = new JsonSlurper()
def easyTypesJSON = jsonSlurper.parse(Path.of("easytype.json"))

def extensionName = "easycore"
def superName = "de.hybris.platform.persistence.GenericItem"
def packageName = "de.hybris.platform.persistence"

def typeSystemName = "DEFAULT"
def maxAuditTableNameLength = 22

def tablePrefix= ""

easyTypesJSON.itemtypes.each{ itemType ->

    def deployment = itemType.deployment
    def typeCode = deployment.typecode
    def tableName = deployment.table
    def propsTableName = deployment.propstable

    def code = itemType.code
    def auditTablePostFix = String.format("%ssn", typeCode)
    def auditTableNamePrefixLength = maxAuditTableNameLength - auditTablePostFix.length()
    def auditTableNamePrefix = tableName.length() < auditTableNamePrefixLength ? tableName : tableName.substring(0, auditTableNamePrefixLength - 1)
    def auditTableName = tablePrefix+auditTableNamePrefix + auditTablePostFix

    def result = ydeploymnetsRecordTemplate.replace("\$TABLEPREFIX", tablePrefix).replace("\$TYPECODE", typeCode).replace("\$TABLENAME", tablePrefix+tableName).replace("\$PROPSTABLENAME", tablePrefix+propsTableName).replace("\$NAME", String.format("%s_%s" , extensionName, code)).replace("\$PACKAGENAME", packageName).replace("\$SUPERNAME", superName).replace("\$EXTENSIONNAME", extensionName).replace("\$TYPESYSTEMNAME", typeSystemName).replace("\$AUDITTABLENAME", auditTableName)

    println(result)
}



