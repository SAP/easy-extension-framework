# Performance Testing

Comprehensive performance testing is performed on Easy Extensions to assess their impact on JVM memory usage and application response times. These tests ensure that integrating Easy Extensions does not introduce memory inefficiencies or degrade system responsiveness.

## JVM Memory Test

When developing new features with the Easy framework, it is common to make multiple code changes and repeatedly install or uninstall extensions. This test evaluates the effect of frequent install and uninstall operations on JVM metaspace usage.

### JVM Memory Test Setup

#### Easy Extension Configuration for JVM Memory Test

- A large Easy extension loading over 1,000 beans/DTOs was used: [metaspace-test extension](https://github.tools.sap/cx-boosters/easy-extensions/tree/metasapce-test/metaspace-test).
- The extension adds a price conversion service for fetching crypto prices, a Populator for DTO data, and a DataMapper for API responses.
- To measure memory impact, 1,000 DTOs are created and loaded via `EasyBeans.groovy` within the extension.

#### JVM Memory Test Scenario

- The test ran for 2 hours, with install and uninstall operations executed every 10 seconds.

### JVM Memory Test Results

#### Metaspace Classes Count

<img src='metaspaceClassesCount.png' alt='Metaspace Classes Count' />

#### Metaspace Class Loaders

<img src='metaspaceClassLoadersCount.png' alt='Metaspace Class Loaders' />

#### Metaspace Memory Usage

<img src='metaspaceMemoryUsage.png' alt='Metaspace Memory Usage' />

### JVM Memory Test Conclusion

The results demonstrate that repeated installation and uninstallation of extensions does not adversely affect JVM memory usage. Classes are loaded only once unless the extension changes, in which case only the relevant classes are reloaded. This confirms that Easy Extensions manage class loading efficiently, avoiding memory leaks and unnecessary class retention.

## Response Time Validation

A key advantage of the easy-extension-framework is the ability to add new features to out-of-the-box functionality without redeployment. For example, adding a new attribute to the Product API response to display different product prices can be accomplished quickly using the framework.

To ensure this flexibility does not impact performance, response time testing is conducted to measure the effect of extending out-of-the-box features.

### Test Setup

#### Easy Extension Configuration

- The [`alternatecurrency` easy extension](https://github.com/SAP-samples/easy-extension-samples/tree/main/alternatecurrencyprice) was used for performance testing.
- This extension introduces a new price service, DTO, and data mapper to extend the Product API with crypto prices.

#### Test Scenario

- A 1-hour OCC APIs performance test, with and without the `alternatecurrency` extension was conducted which includes browsing, cart and checkout scenarios. 

### Test Results

#### Request Throughput without Easy

<img src='requestThroughputWithoutEasy.png' alt='Request Throughput without Easy' />

#### Request Throughput with Easy

<img src='requestThroughputWithEasy.png' alt='Request Throughput with Easy' />

#### Performance Metrics Comparison

| Metric           | With Easy Extension | Without Easy Extension |
|------------------|---------------------|------------------------|
| #Samples         | 267,582             | 267,483                |
| Average (ms)     | 47.38               | 49.98                  |
| 90th pct (ms)    | 95.00               | 129.00                 |
| 95th pct (ms)    | 183.00              | 223.00                 |
| 99th pct (ms)    | 630.96              | 648.97                 |
| Transactions/s   | 74.29               | 74.08                  |

### Conclusion

The results show that similar throughput is achieved in both scenarios, with and without easy extensions, confirming that the framework does not introduce significant performance overhead.
