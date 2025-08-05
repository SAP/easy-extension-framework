import {EasyHacApiService} from "../common/easy-hac-api-service";

export default class EasyExtensionService {

    constructor() {
        this.easyHacApiService = new EasyHacApiService();
    }

    getExtensionsForRepository(repositoryCode, context, headers) {
        const url = `${context}/easyhac/repositories/${repositoryCode}/extensions`;
        return this.easyHacApiService.get(url, headers);
    }

}
