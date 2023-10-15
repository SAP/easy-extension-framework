def userService = spring.getBean('userService')

def user = userService.getUserForUID('easyImpExImportTaskTestUser')

user.setName('Modified by Init Script')

def modelService = spring.getBean('modelService')

modelService.save(user)
