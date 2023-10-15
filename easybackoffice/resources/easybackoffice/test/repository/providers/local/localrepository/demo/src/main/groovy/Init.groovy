package easytype.test.repository.providers.local.localrepository.demo.src.main.groovy

import org.slf4j.LoggerFactory

LOG = LoggerFactory.getLogger("demo");

LOG.info("Init started ...");

def userService = spring.getBean('userService')

def user = userService.getUserForUID('easyImpExImportTaskTestUser')

user.setName('Modified by Init Script')

def modelService = spring.getBean('modelService')

modelService.save(user)

LOG.info("Init completed...");