# Story 6: Configurable search widget

The purpose of this story was to:
 1. make the existing search widget dynamic (declaratively described and loaded from an easyrest endpoint)
 2. make the backend for the query dynamic as well (support any number of conditions with multiple comparators)

## Search widget

Each control is described by up to 6 fields:
 - `name`: a unique identifier 
 - `label`: the displayed text for the frontend
 - `field`: the corresponding field for the backend
 - `type`: the type of the widget (`text` or `select`)
 - `options`: the options if the widget is a `select`
 - `comparator`: the comparator to use in the query (`<`, `>`, or `==`)

Additionally, the results table is also dynamic and its columns and field accessors are retrieved from the backend.

A new easyrest endpoint thus returns the following JSON structure:

```json
{
    "controls": [
        {
            "label": "Customer UID",
            "name": "customerUID",
            "field": "customerUID",
            "type": "text",
            "comparator": "equals"
        },
        {
            "label": "Order Nr",
            "name": "orderCode",
            "field": "orderCode",
            "type": "text",
            "comparator": "equals"
        },
        {
            "label": "Order Status",
            "name": "orderStatus",
            "field": "orderStatus",
            "type": "select",
            "options": [
                "n/a",
                "Cancelled",
                "Cancelling",
                "Checked Invalided",
                "Checked Valid",
                "Completed",
                "Created",
                "FRAUD_CHECKED",
                "On Validation",
                "ORDER_SPLIT",
                "PAYMENT_AMOUNT_NOT_RESERVED",
                "PAYMENT_AMOUNT_RESERVED",
                "PAYMENT_CAPTURED",
                "PAYMENT_NOT_CAPTURED",
                "Payment Authorized",
                "Payment Not Authorized",
                "Payment Not Voided",
                "SUSPENDED",
                "Tax Not Committed",
                "Tax Not Voided",
                "Tax Not Requoted",
                "WAIT_FRAUD_MANUAL_CHECK"
            ],
            "comparator": "equals"
        },
        {
            "label": "To date",
            "name": "toDate",
            "field": "date",
            "type": "date",
            "comparator": "less"
        },
        {
            "label": "From date",
            "name": "fromDate",
            "field": "date",
            "type": "date",
            "comparator": "greater"
        },
        {
            "label": "Order By",
            "name": "orderBy",
            "field": "orderBy",
            "type": "select",
            "options": [
                "Order Number",
                "Customer UID",
                "Order Date"
            ],
            "comparator": "equals"
        },
        {
            "label": "Sort By",
            "type": "select",
            "name": "order",
            "field": "order",
            "options": [
                "Ascending",
                "Descending"
            ],
            "comparator": "equals"
        },
        {
            "label": "Page Size",
            "type": "select",
            "name": "pageSize",
            "field": "pageSize",
            "options": [
                3,
                10,
                20
            ],
            "comparator": "equals"
        }
    ],
    "results": {
        "columns": [
            {
                "label": "Order Nr",
                "attribute": "code"
            },
            {
                "label": "Date",
                "attribute": "created"
            },
            {
                "label": "Total Price",
                "attribute": "totalPrice.formattedValue"
            },
            {
                "label": "User",
                "attribute": "user.uid"
            }
        ]
    }
}
```

## Dynamic query

The annotated source code for the easyrest endpoint which executes the query:

```groovy
// This time we receive structured data, so we define some classes to model the request body
class SearchFilter {
    String field
    String value
    String comparator
}

class Pagination {
    Integer pageSize
    Integer currentPage
}

class Ordering {
    String orderBy
    String order
}

class RequestBody {
    SearchFilter[] searchFilters
    Pagination pagination
    Ordering ordering
}

def isValidDate(date) {
    try {
        LocalDate.parse(date)
        return true
    } catch (DateTimeParseException e) {
        return false
    }
}


log = org.slf4j.LoggerFactory.getLogger('easyrest')

// Parse the request body
requestBody = null
try {
    requestBody = new Gson().fromJson(new Gson().toJson(body), RequestBody.class)
} catch (Exception e) {
    log.info(e.getMessage())
    response.responseCode = 400
    return response
}

// A unique id to support multiple conditions for the same field (appended to each 'variable name')
globalQueryParamId = 0

// The base query
query = "SELECT {pk}, {creationtime}, {code} FROM {Order}"
queryParams = new HashMap<String, Object>()

// Add the base store
query += " WHERE {store} = ?store"
queryParams.put("store", baseStoreService.getBaseStoreForUid("base store 1"))

// Iterate over the search filters and append a new condition for each
for (searchFilter in requestBody.searchFilters) {
    switch (searchFilter.field) {
        case "customerUID":
            if (searchFilter.comparator != "equals") {
                log.info("Invalid searchFilter.field: ${searchFilter.field}")
                response.responseCode = 400
                return response
            }

            customerUID = searchFilter.value
            if (!userService.isUserExisting(customerUID)) {
                response.body = new Gson().toJson([results: []])
                return response
            }
            
            queryParamId = "customer${globalQueryParamId++}".toString()
            queryParams.put(queryParamId, userService.getUserForUID(customerUID))
            query += " AND {user} = ?${queryParamId}"
            break
        case "orderCode":
            query += " AND {code}"
            orderCode = searchFilter.value
            queryParamId = "code${globalQueryParamId++}".toString()
            queryParams.put(queryParamId, orderCode)
            switch (searchFilter.comparator) {
                case "equals":
                    query += " = ?${queryParamId}"
                    break
                case "contains":
                    query += " LIKE CONCAT('%', CONCAT(?${queryParamId}, '%'))"
                default:
                    log.info("Invalid searchFilter.comparator: ${searchFilter.comparator}")
                    response.responseCode = 400
                    return response
            }

            break
        case "orderStatus":
            if (searchFilter.comparator != "equals") {
                log.info("Invalid searchFilter.comparator: ${searchFilter.comparator}")
                response.responseCode = 400
                return response
            }

            orderStatus = searchFilter.value
            orderStatusEnum = OrderStatus.valueOf(orderStatus)
            try {
                EnumerationManager.getInstance().getEnumerationValue(orderStatusEnum.getType(), orderStatusEnum.getCode())
                queryParamId = "orderStatus${globalQueryParamId++}".toString()
                queryParams.put(queryParamId, orderStatusEnum)
                query += " AND {status} = ?${queryParamId}"
            } catch (JaloItemNotFoundException e) {
                response.body = new Gson().toJson([results: []])
                return response
            }

            break
        case "date":
            date = searchFilter.value
            if (!isValidDate(date)) {
                log.info("Invalid date: ${date}")
                response.responseCode = 400
                return response
            }

            queryParamId = "date${globalQueryParamId++}".toString()
            queryParams.put(queryParamId, date)
            query += " AND {creationtime}"
            switch (searchFilter.comparator) {
                case "equals":
                    query += " = ?${queryParamId}"
                    break
                case "less":
                    query += " < ?${queryParamId}"
                    break
                case "greater":
                    query += " > ?${queryParamId}"
                    break
                default:
                    log.info("Invalid searchFilter.comparator: ${searchFilter.comparator}")
                    response.responseCode = 400
                    return response
            }

            break
        default:
            log.info("Invalid field: ${searchFilter.field}")
            response.responseCode = 400
            return response
    }
}

// Add dynamic ordering as well
ordering = requestBody.ordering
if (ordering != null) {
    switch (ordering.orderBy) {
        case "Order Number":
            query += " ORDER BY {code}"
            break
        case "Customer UID":
            query += " ORDER BY {user}"
            break
        case "Order Date":
            query += " ORDER BY {creationtime}"
            break                                
        default:
            log.info("Invalid ordering.orderBy: ${ordering.orderBy}")
            response.responseCode = 400
            return response
    }

    if (ordering.order == "Ascending") {
        query += " ASC"
    } else if (ordering.order == "Descending") {
        query += " DESC"
    } else {
        log.info("Invalid ordering.order: ${ordering.order}")
        response.responseCode = 400
        return response
    }
}

impersonationService.executeInContext(new ImpersonationContext(), {
    pagination = requestBody.pagination
    if (pagination != null) {
        // This time we use the non-deprecated API
        searchParameter = new PaginatedFlexibleSearchParameter()
        searchParameter.setFlexibleSearchQuery(new FlexibleSearchQuery(query, queryParams))

        inputSearchPageData = new SearchPageData()
        paginationData = new PaginationData()
        paginationData.setPageSize(pagination.pageSize)
        paginationData.setCurrentPage(pagination.currentPage)
        inputSearchPageData.setPagination(paginationData)
        searchParameter.setSearchPageData(inputSearchPageData)

        outputSearchPagedData = paginatedFlexibleSearchService.search(searchParameter)
        response.body = new Gson().toJson([
            results: outputSearchPagedData
                        .getResults()
                        .stream()
                        .map({orderConverter.convert(it)})
                        .collect(Collectors.toList()),
            pagination: outputSearchPagedData.getPagination()
        ])        
    } else {
        response.body = new Gson().toJson([
            results: flexibleSearchService
                        .search(query, queryParams)
                        .getResult()
                        .stream()
                        .map({orderConverter.convert(it)})
                        .collect(Collectors.toList())
        ])
    }
})
return response
```