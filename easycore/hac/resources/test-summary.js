#!/usr/bin/env node
/**
 * Display a combined summary table of all test results (Jest + Vitest).
 * Run via: npm run test:all
 */
const fs = require('fs');
const path = require('path');

const jestResultsPath = path.join(__dirname, '.test-results', 'jest-results.json');
const vitestResultsPath = path.join(__dirname, '.test-results', 'vitest-results.json');

function parseResults(filePath) {
  if (!fs.existsSync(filePath)) return null;
  return JSON.parse(fs.readFileSync(filePath, 'utf8'));
}

function buildFileStats(testResults, cwd) {
  const byFile = {};
  testResults.forEach((fileResult) => {
    const fileName = fileResult.name.replace(cwd, '').replace(/^\//, '');
    let passed = 0, failed = 0, skipped = 0;
    fileResult.assertionResults.forEach((t) => {
      if (t.status === 'passed') passed++;
      else if (t.status === 'failed') failed++;
      else skipped++;
    });
    byFile[fileName] = { passed, failed, skipped, total: passed + failed + skipped };
  });
  return byFile;
}

const jestData = parseResults(jestResultsPath);
const vitestData = parseResults(vitestResultsPath);

if (!jestData && !vitestData) {
  console.error('❌ No test results found. Run: npm run test:all');
  process.exit(1);
}

const cwd = process.cwd();
const jestFiles = jestData ? buildFileStats(jestData.testResults, cwd) : {};
const vitestFiles = vitestData ? buildFileStats(vitestData.testResults, cwd) : {};

// ─── rendering helpers ────────────────────────────────────────────────────────
const W = 79;
const SEP_HEAVY = '═'.repeat(W);
const SEP_LIGHT = '─'.repeat(W);
const COL_FILE = 50;

function fmtNum(n, color) {
  if (n === 0) return '    -';
  const s = String(n).padStart(5);
  return `\x1b[${color}m${s}\x1b[0m`;
}

function printRow(label, stats, dimLabel) {
  const short = label.length > COL_FILE ? '...' + label.slice(-(COL_FILE - 3)) : label;
  const display = dimLabel ? `\x1b[2m${short.padEnd(COL_FILE)}\x1b[0m` : short.padEnd(COL_FILE);
  const p = fmtNum(stats.passed, '32');
  const f = fmtNum(stats.failed, '31');
  const s = fmtNum(stats.skipped, '33');
  const t = String(stats.total).padStart(5);
  console.log(`  ${display} ${p}  ${f}  ${s}  ${t}`);
}

function sectionHeader(label) {
  const inner = ` ${label} `;
  const pad = Math.max(0, W - 4 - inner.length);
  console.log(`  \x1b[2m─── ${inner}${'─'.repeat(pad)}\x1b[0m`);
}

function sumStats(filesObj) {
  return Object.values(filesObj).reduce(
    (acc, s) => {
      acc.passed += s.passed; acc.failed += s.failed;
      acc.skipped += s.skipped; acc.total += s.total;
      return acc;
    },
    { passed: 0, failed: 0, skipped: 0, total: 0 }
  );
}

// ─── print table ─────────────────────────────────────────────────────────────
console.log('\n');
console.log(SEP_HEAVY);
console.log('                          COMBINED TEST SUMMARY                              ');
console.log(SEP_HEAVY);
console.log(`  ${'File'.padEnd(COL_FILE)} Passed Failed Skipped Total`);
console.log(SEP_LIGHT);

if (Object.keys(jestFiles).length > 0) {
  sectionHeader('Jest · *.spec.ts');
  Object.entries(jestFiles)
    .sort(([a], [b]) => a.localeCompare(b))
    .forEach(([f, s]) => printRow(f, s, false));
}

if (Object.keys(vitestFiles).length > 0) {
  sectionHeader('Vitest · *.test.ts');
  Object.entries(vitestFiles)
    .sort(([a], [b]) => a.localeCompare(b))
    .forEach(([f, s]) => printRow(f, s, false));
}

console.log(SEP_LIGHT);

const totals = sumStats({ ...jestFiles, ...vitestFiles });
const pT = totals.passed > 0 ? `\x1b[32m${String(totals.passed).padStart(5)}\x1b[0m` : '    -';
const fT = totals.failed > 0 ? `\x1b[31m${String(totals.failed).padStart(5)}\x1b[0m` : '    -';
const sT = totals.skipped > 0 ? `\x1b[33m${String(totals.skipped).padStart(5)}\x1b[0m` : '    -';
const tT = String(totals.total).padStart(5);
console.log(`  ${'TOTAL'.padEnd(COL_FILE)} ${pT}  ${fT}  ${sT}  ${tT}`);

console.log(SEP_HEAVY);

if (totals.failed > 0) {
  console.log(`\n  ❌ Tests failed: ${totals.failed}/${totals.total}\n`);
  process.exit(1);
} else if ([jestData, vitestData].some((data) => data && data.success === false)) {
  // For example a file that can't be loaded: none of its tests is counted
  console.log('\n  ❌ Test run failed, see the errors above\n');
  process.exit(1);
} else if (totals.skipped > 0) {
  console.log(`\n  ✅ All tests passed (${totals.skipped} skipped)\n`);
} else {
  console.log(`\n  ✅ All ${totals.total} tests passed!\n`);
}

