# Search widget backend

For Story 5 we decided to go with a lower-level approach (flexible search API), compared to our solution in Story 2. This gave us the flexibility needed to implement features such as filtering, pagination and sorting. Still, we kept some of the query/conversion facilities from the commerce packages.

The easyrest endpoint is still a JWT authenticated GET request, with the filter criteria sent through query params, and the return value being a list of matching orders (optionally paginated).

The annotated source:

```groovy
// Base query
query = "SELECT {pk}, {creationtime}, {code} FROM {Order}"
queryParams = new HashMap<String, Object>()

// The base store, hard coded (for now?)
query += " WHERE {store} = ?store"
queryParams.put("store", baseStoreService.getBaseStoreForUid("base store 1"))

// Filter by customer UID
customerUID = parameters.customerUID
if (customerUID != null) {
    if (!userService.isUserExisting(customerUID)) {
        response.body = new Gson().toJson([results: []])
        return response
    } else {
        query += " AND {user} = ?customer"
        queryParams.put("customer", userService.getUserForUID(customerUID))
    }
}

// Filter by order number
orderCode = parameters.orderCode
if (orderCode != null) {
    query += " AND {code} LIKE CONCAT('%', CONCAT(?code, '%'))"
    queryParams.put("code", orderCode)
}

// Filter by order status (a bit messy..)
orderStatus = parameters.orderStatus
if (orderStatus != null) {
    orderStatusEnum = OrderStatus.valueOf(orderStatus)
    try {
        EnumerationManager.getInstance().getEnumerationValue(orderStatusEnum.getType(), orderStatusEnum.getCode())
        queryParams.put("orderStatus", orderStatusEnum)
        query += " AND {status} = ?orderStatus"
    } catch (JaloItemNotFoundException e) {
        response.body = new Gson().toJson([results: []])
        return response
    }
}

// Filter by a date range
def isValidDate(date) {
    try {
        LocalDate.parse(date)
        return true
    } catch (DateTimeParseException e) {
        return false
    }
}

fromDate = parameters.fromDate
if (fromDate != null && isValidDate(fromDate)) {
    query += " AND {creationtime} >= ?fromDate"
    queryParams.put("fromDate", fromDate)
}

toDate = parameters.toDate
if (toDate != null && isValidDate(toDate)) {
    query += " AND {creationtime} <= ?toDate"
    queryParams.put("toDate", toDate)
}

orderBy = parameters.sortingType
if (orderBy != null){
    if(orderBy == "Order Number"){
           query += " ORDER BY {code} "
        }
     if(orderBy == "Customer UID"){
           query += " ORDER BY {user}"
        }
     if(orderBy == "Order Date"){
           query += " ORDER BY {creationtime} "
        }
 }

 sortingDirection = parameters.sortingDirection
 if (sortingDirection != null){
     if (sortingDirection == "Ascending"){
         query += " ASC"
     }
 if (sortingDirection == "Descending"){
     query += " DESC"
    }
}

// Optional pagination
pageSize = parameters.pageSize
currentPage = parameters.currentPage
PageableData pageableData2 = null
if (pageSize != null && currentPage != null) {
    pageableData2 = new PageableData()
    pageableData2.setPageSize(pageSize)
    pageableData2.setCurrentPage(currentPage)
}

// Still using impersonationService from Story 2
impersonationService.executeInContext(new ImpersonationContext(), {
    if (pageableData2 == null) {
        response.body = new Gson().toJson([
            results: flexibleSearchService
                        .search(query, queryParams)
                        .getResult()
                        .stream()
                        .map({orderConverter.convert(it)})
                        .collect(Collectors.toList())
        ])
    } else {
        searchPagedData = pagedFlexibleSearchService.search(query, queryParams, pageableData2)
        response.body = new Gson().toJson([
            results: searchPagedData
                        .getResults()
                        .stream()
                        .map({orderConverter.convert(it)})
                        .collect(Collectors.toList()),
            pagination: searchPagedData.getPagination()
        ])
    }
})
return response
```
