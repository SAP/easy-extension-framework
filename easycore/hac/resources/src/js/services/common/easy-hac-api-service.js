export class EasyHacApiService {
  get(url, headers) {
    return fetch(url, {
      method: 'GET',
      headers,
    }).then((response) => {
      if (response.ok) {
        return response.json();
      }

      return response.json().then((errorBody) => {
        const error = new Error('Network response was not ok');
        error.response = errorBody;
        error.status = response.status;
        throw error;
      });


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
        return response.json().then((errorBody) => {
          const error = new Error('Network response was not ok');
          error.response = errorBody;
          error.status = response.status;
          throw error;
        });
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
      return response.json().then((errorBody) => {
        const error = new Error('Network response was not ok');
        error.response = errorBody;
        error.status = response.status;
        throw error;
      });
    });
  }
}
