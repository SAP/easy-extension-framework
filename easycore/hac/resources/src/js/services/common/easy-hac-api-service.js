export class EasyHacApiService {
  get(url, headers) {
    return fetch(url, {
      method: 'GET',
      headers,
    }).then((response) => {
      if (response.ok) {
        return response.json();
      }
      return {
        message: response.json() || response.status,
      };
    }).catch((error) => {
      console.error('Error:', error);
      return {
        message: error.message,
      };
    });
  }

  post(url, headers) {
    return fetch(url, {
      method: 'POST',
      headers,
    })
      .then((response) => {
        if (response.ok) {
          return response.json() || [];
        }
        return {
          message: response.json() || response.status,
        };
      }).catch((error) => {
        console.error('Error:', error);
        return {
          message: error.message,
        };
      });
  }

  postEntity(url, headers, entity) {
    return fetch(url, {
      method: 'POST',
      headers,
      body: entity,
    }).then((response) => {
      if (response.ok) {
        return response.json() || [];
      }
      return {
        message: response.json() || response.status,
      };
    }).catch((error) => {
      console.error('Error:', error);
      return {
        message: error.message,
      };
    });
  }
}
