#!/usr/bin/env node
/**
 * Display a summary table of test results
 */
const fs = require('fs');
const path = require('path');

const resultsPath = path.join(__dirname, '.test-results', 'test-results.json');

if (!fs.existsSync(resultsPath)) {
  console.error('❌ Test results file not found. Run tests first with: npm test');
  process.exit(1);
}

const results = JSON.parse(fs.readFileSync(resultsPath, 'utf8'));

// Group tests by file
const testsByFile = {};

results.testResults.forEach((fileResult) => {
  const fileName = fileResult.name.replace(process.cwd(), '').replace(/^\//, '');
  let passed = 0;
  let failed = 0;
  let skipped = 0;

  fileResult.assertionResults.forEach((test) => {
    if (test.status === 'passed') passed++;
    else if (test.status === 'failed') failed++;
    else if (test.status === 'skipped' || test.status === 'pending' || test.status === 'todo') skipped++;
  });

  const total = passed + failed + skipped;
  testsByFile[fileName] = { passed, failed, skipped, total };
});

// Calculate totals
let totalPassed = 0;
let totalFailed = 0;
let totalSkipped = 0;
let totalTests = 0;

Object.values(testsByFile).forEach((stats) => {
  totalPassed += stats.passed;
  totalFailed += stats.failed;
  totalSkipped += stats.skipped;
  totalTests += stats.total;
});

// Print summary table
console.log('\n');
console.log('═══════════════════════════════════════════════════════════════════════════════');
console.log('                               TEST SUMMARY                                    ');
console.log('═══════════════════════════════════════════════════════════════════════════════');
console.log('  File                                                 Passed  Failed  Skipped  Total');
console.log('───────────────────────────────────────────────────────────────────────────────');

// Sort files alphabetically
const sortedFiles = Object.entries(testsByFile).sort(([a], [b]) => a.localeCompare(b));

sortedFiles.forEach(([file, stats]) => {
  const shortFile = file.length > 52 ? '...' + file.slice(-49) : file;
  const passedStr = stats.passed > 0 ? `\x1b[32m${String(stats.passed).padStart(6)}\x1b[0m` : '     -';
  const failedStr = stats.failed > 0 ? `\x1b[31m${String(stats.failed).padStart(6)}\x1b[0m` : '     -';
  const skippedStr = stats.skipped > 0 ? `\x1b[33m${String(stats.skipped).padStart(7)}\x1b[0m` : '      -';
  const totalStr = String(stats.total).padStart(6);

  console.log(`  ${shortFile.padEnd(52)} ${passedStr}  ${failedStr}  ${skippedStr}  ${totalStr}`);
});

console.log('───────────────────────────────────────────────────────────────────────────────');

// Print totals
const passedStr = totalPassed > 0 ? `\x1b[32m${String(totalPassed).padStart(6)}\x1b[0m` : '     -';
const failedStr = totalFailed > 0 ? `\x1b[31m${String(totalFailed).padStart(6)}\x1b[0m` : '     -';
const skippedStr = totalSkipped > 0 ? `\x1b[33m${String(totalSkipped).padStart(7)}\x1b[0m` : '      -';
const totalStr = String(totalTests).padStart(6);

console.log(`  ${'TOTAL'.padEnd(52)} ${passedStr}  ${failedStr}  ${skippedStr}  ${totalStr}`);

console.log('═══════════════════════════════════════════════════════════════════════════════');

// Print status
if (totalFailed > 0) {
  console.log(`\n  ❌ Tests failed: ${totalFailed}/${totalTests}`);
  process.exit(1);
} else if (totalSkipped > 0) {
  console.log(`\n  ✅ All tests passed (${totalSkipped} skipped)`);
} else {
  console.log(`\n  ✅ All ${totalTests} tests passed!`);
}
console.log('\n');
